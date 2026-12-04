package com.example.krations

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.krations.core.data.ConnectivityMonitor
import com.example.krations.core.data.CurrentUserProvider
import com.example.krations.core.data.SyncStatus
import com.example.krations.core.data.SupabaseSyncEngine
import com.example.krations.core.database.PendingSyncDao
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.debounce
import com.example.krations.core.database.LocalDataOwnershipMigrator
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

// Current authentication and synchronization state for the app.
// The root route uses it to show loading, account, sync progress, pending changes,
// and user-facing feedback.
data class AuthUiState(
    val initializing: Boolean = true,
    val authenticated: Boolean = false,
    val email: String? = null,
    val loading: Boolean = false,
    val syncing: Boolean = false,
    val syncStatus: SyncStatus = SyncStatus.Idle,
    val pendingChanges: Int = 0,
    val message: String? = null,
    val error: String? = null,
    // what the synchronization has to say, kept apart from the sign in messages: the header shows it
    // under the title, and a failed sign in must not be read as a failed sync
    val syncError: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class AuthViewModel(
    private val supabase: SupabaseClient,
    private val currentUserProvider: CurrentUserProvider,
    private val localDataOwnershipMigrator: LocalDataOwnershipMigrator,
    private val supabaseSyncEngine: SupabaseSyncEngine,
    private val pendingSyncDao: PendingSyncDao,
    private val connectivityMonitor: ConnectivityMonitor,
) : ViewModel() {
    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState = _uiState.asStateFlow()
    private var syncRequestedWhileRunning = false
    private var syncJob: Job? = null

    // how long one reconciliation pass may take before it is given up on
    private val syncTimeout = 45.seconds

    // Observe session, connectivity, queued edits, and Realtime events to keep app sync state current.
    init {
        viewModelScope.launch {
            connectivityMonitor.isOnline.collect { isOnline ->
                val state = _uiState.value
                if (isOnline && state.authenticated && state.pendingChanges > 0) {
                    synchronizeNow()
                }
            }
        }
        viewModelScope.launch {
            currentUserProvider.userId
                .flatMapLatest { userId ->
                    if (userId == "local-user") emptyFlow()
                    else supabaseSyncEngine.observeRemoteChanges(userId)
                }
                .retryWhen { _, attempt ->
                    delay((attempt.coerceAtMost(5L) + 1L).seconds)
                    true
                }
                .debounce(500.milliseconds)
                .collect {
                    if (_uiState.value.authenticated) synchronizeNow()
                }
        }
        viewModelScope.launch {
            currentUserProvider.userId
                .flatMapLatest { userId ->
                    pendingSyncDao.observePendingCount(userId).debounce(700.milliseconds)
                }
                .collect { pendingCount ->
                    _uiState.update { state ->
                        state.copy(
                            pendingChanges = pendingCount,
                            syncStatus = when {
                                state.syncing -> SyncStatus.Syncing
                                state.syncStatus == SyncStatus.Failed -> SyncStatus.Failed
                                pendingCount > 0 -> SyncStatus.Pending
                                else -> state.syncStatus
                            },
                        )
                    }
                    if (pendingCount > 0 && _uiState.value.authenticated) synchronizeNow()
                }
        }
        viewModelScope.launch {
            supabase.auth.sessionStatus.collect { status ->
                when (status) {
                    SessionStatus.Initializing ->
                        _uiState.update { it.copy(initializing = true) }
                    is SessionStatus.Authenticated -> {
                        val userId = status.session.user?.id
                        if (userId.isNullOrBlank()) {
                            currentUserProvider.setAuthenticatedUser(null)
                            _uiState.update {
                                it.copy(
                                    initializing = false,
                                    authenticated = false,
                                    email = null,
                                    loading = false,
                                    error = "Could not identify the signed-in account.",
                                )
                            }
                        } else {
                            // Assign existing local records to this account before syncing them.
                            runCatching { localDataOwnershipMigrator.moveLocalDataTo(userId) }
                                .onSuccess {
                                    currentUserProvider.setAuthenticatedUser(userId)
                                    _uiState.update {
                                        it.copy(
                                            initializing = false,
                                            authenticated = true,
                                            email = status.session.user?.email,
                                            loading = false,
                                            error = null,
                                        )
                                    }
                                    synchronizeNow()
                                }
                                .onFailure { error ->
                                    currentUserProvider.setAuthenticatedUser(null)
                                    _uiState.update {
                                        it.copy(
                                            initializing = false,
                                            authenticated = false,
                                            email = null,
                                            loading = false,
                                            error = localDataAssignmentError(error),
                                        )
                                    }
                                }
                        }
                    }
                    is SessionStatus.NotAuthenticated -> {
                        currentUserProvider.setAuthenticatedUser(null)
                        _uiState.update {
                            it.copy(
                                initializing = false,
                                authenticated = false,
                                email = null,
                                loading = false,
                                syncing = false,
                                syncStatus = SyncStatus.Idle,
                                pendingChanges = 0,
                            )
                        }
                    }
                    is SessionStatus.RefreshFailure -> {
                        currentUserProvider.setAuthenticatedUser(null)
                        _uiState.update {
                            it.copy(
                                initializing = false,
                                authenticated = false,
                                email = null,
                                loading = false,
                                syncing = false,
                                syncStatus = SyncStatus.Idle,
                                pendingChanges = 0,
                                error = "Your session expired. Please sign in again.",
                            )
                        }
                    }
                }
            }
        }
    }

    // Run one sync at a time; queue another pass if a trigger arrives while it is running.
    fun synchronizeNow() {
        val userId = currentUserProvider.userId.value
        if (userId == "local-user") return
        if (_uiState.value.syncing) {
            syncRequestedWhileRunning = true
            return
        }

        syncRequestedWhileRunning = false
        _uiState.update {
            it.copy(
                syncing = true,
                syncStatus = SyncStatus.Syncing,
                error = null,
                syncError = null,
            )
        }
        syncJob = viewModelScope.launch {
            var succeeded = false
            try {
                withTimeout(syncTimeout) {
                    supabaseSyncEngine.synchronize(userId)
                }
                succeeded = true
                val pendingCount = pendingSyncDao.getPendingCount(userId)
                _uiState.update {
                    it.copy(
                        pendingChanges = pendingCount,
                        syncStatus = if (pendingCount == 0) SyncStatus.Synced else SyncStatus.Pending,
                    )
                }
            } catch (_: TimeoutCancellationException) {
                println("synchronization gave up after ${syncTimeout}s without finishing")
                _uiState.update {
                    it.copy(
                        syncStatus = SyncStatus.Failed,
                        syncError = "Synchronization timed out. Check your connection and try again.",
                    )
                }
            } catch (error: kotlinx.coroutines.CancellationException) {
                throw error
            } catch (error: Exception) {
                println("synchronization failed: ${error::class.simpleName}: ${error.message}")
                _uiState.update {
                    it.copy(
                        syncStatus = SyncStatus.Failed,
                        syncError = synchronizationError(error),
                    )
                }
            } finally {
                val requestedDuringPass = syncRequestedWhileRunning
                syncRequestedWhileRunning = false
                // the flag comes down first, and the "Syncing" label with it: the line under the title
                // is drawn from syncStatus, so a pass that is over must never leave it at Syncing,
                // which is what kept the spinner on screen while nothing was running
                _uiState.update {
                    it.copy(
                        syncing = false,
                        syncStatus = if (it.syncStatus == SyncStatus.Syncing) {
                            SyncStatus.Idle
                        } else {
                            it.syncStatus
                        },
                    )
                }
                syncJob = null
                // a change queued during this pass, or rows still sitting in the outbox, need one more
                // pass: the queue is re-read instead of trusting the flag the triggers set
                val queued = runCatching { pendingSyncDao.getPendingCount(userId) }.getOrDefault(0)
                if (succeeded && (requestedDuringPass || queued > 0)) synchronizeNow()
            }
        }
        // a pass that outlives its own timeout must not hold the status hostage: the spinner and the
        // disabled button would never come back, and no later change would be pushed
        viewModelScope.launch {
            delay(syncTimeout + 5.seconds)
            if (!_uiState.value.syncing) return@launch
            println("synchronization is still marked running after ${syncTimeout + 5.seconds}, giving up on it")
            syncJob?.cancel()
            syncJob = null
            _uiState.update {
                it.copy(
                    syncing = false,
                    syncStatus = SyncStatus.Failed,
                    syncError = "Synchronization is taking too long. Check your connection and try again.",
                )
            }
        }
    }

    // Sign in to an existing account; authenticate() handles validation and friendly errors.
    fun signIn(email: String, password: String) = authenticate(email, password) {
        supabase.auth.signInWith(Email) {
            this.email = email.trim()
            this.password = password
        }
    }

    // Create an account; email confirmation is required before a session is created.
    fun signUp(email: String, password: String) = authenticate(email, password, signingUp = true) {
        supabase.auth.signUpWith(Email, redirectUrl = AndroidAuthRedirect.url) {
            this.email = email.trim()
            this.password = password
        }
        if (supabase.auth.currentSessionOrNull() == null) {
            _uiState.update {
                it.copy(message = "Check your email to confirm your account, then sign in.")
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            _uiState.update { it.copy(loading = true, error = null, message = null) }
            runCatching { supabase.auth.signOut() }.onFailure { error ->
                println("sign out failed: ${error::class.simpleName}: ${error.message}")
                _uiState.update {
                    it.copy(loading = false, error = "Could not sign out. Please try again.")
                }
            }
        }
    }

    fun clearFeedback() = _uiState.update { it.copy(message = null, error = null, syncError = null) }

    // Map Supabase and network failures to concise messages that are safe to show in the UI.
    private fun authenticationError(error: Throwable, signingUp: Boolean): String {
        val details = error.message.orEmpty().lowercase()
        return when {
            details.contains("invalid login credentials") ||
                details.contains("invalid_credentials") ||
                details.contains("email or password") ->
                "Email or password is incorrect."

            details.contains("email not confirmed") ||
                details.contains("email_not_confirmed") ->
                "Please confirm your email address before signing in."

            details.contains("user already registered") ||
                details.contains("user_already_exists") ->
                "An account with this email already exists. Try signing in."

            details.contains("weak_password") ||
                details.contains("password should be at least") ->
                "Choose a stronger password and try again."

            details.contains("rate limit") ||
                details.contains("too many requests") ||
                details.contains("429") ->
                "Too many attempts. Please wait a little and try again."

            isConnectionError(details) ->
                "Couldn't connect. Check your internet connection and try again."

            signingUp ->
                "Couldn't create your account. Check your details and try again."

            else ->
                "Couldn't sign you in. Check your email and password and try again."
        }
    }

    private fun synchronizationError(error: Throwable): String =
        if (isConnectionError(error.message.orEmpty().lowercase())) {
            "Couldn't sync because the connection was lost. Check your internet and try again."
        } else {
            "Synchronization couldn't be completed. Please try again."
        }

    private fun localDataAssignmentError(error: Throwable): String =
        if (isConnectionError(error.message.orEmpty().lowercase())) {
            "Couldn't connect your local data to this account. Check your internet and try again."
        } else {
            "Couldn't connect your local data to this account. Please try again."
        }

    private fun isConnectionError(details: String): Boolean =
        listOf(
            "network",
            "connection",
            "timed out",
            "timeout",
            "unable to resolve host",
            "failed to connect",
            "no address associated with hostname",
        ).any(details::contains)

    // Validate credentials locally before calling Supabase, then convert failures for the UI.
    private fun authenticate(email: String, password: String, signingUp: Boolean = false, action: suspend () -> Unit) {
        val normalizedEmail = email.trim()
        if (normalizedEmail.isBlank() || '@' !in normalizedEmail) {
            _uiState.update { it.copy(error = "Enter a valid email address.", message = null) }
            return
        }
        if (password.isBlank()) {
            _uiState.update { it.copy(error = "Enter your password.", message = null) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(loading = true, error = null, message = null) }
            runCatching { action() }
                .onSuccess { _uiState.update { it.copy(loading = false) } }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(loading = false, error = authenticationError(error, signingUp = signingUp))
                    }
                }
        }
    }
}
