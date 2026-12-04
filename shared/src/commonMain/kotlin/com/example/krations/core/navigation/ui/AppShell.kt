package com.example.krations.core.navigation.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import com.example.krations.core.data.SyncDisplayState
import com.example.krations.core.data.SyncStatus
import com.example.krations.core.navigation.AppNavigation
import com.example.krations.core.navigation.rememberAppNavigationState

/**
 * what the signed in app looks like: it owns the navigation state and hands it to [AppNavigation]
 * together with the header actions and the state of the synchronization
 * @param onProfileClick opens the account menu, or the sign in screen when there is no account
 * @param onSyncClick asks for a synchronization now
 * @param isSyncing true while a synchronization is running
 * @param syncStatus how the synchronization stands, shown under the title
 * @param pendingChanges how many local changes are still waiting for Supabase
 * @param syncError the message of a synchronization that did not go through
 */
@Composable
fun AppShell(
    onProfileClick: () -> Unit,
    onSyncClick: () -> Unit,
    isSyncing: Boolean,
    syncStatus: SyncStatus,
    pendingChanges: Int,
    syncError: String?,
) {
    val navigationState = rememberAppNavigationState()
    // the entries of the navigation are created once per route and read the synchronization state
    // when they are drawn: passed as plain values it would stay frozen at whatever it was when the
    // route opened, which is how the header can keep saying "Syncing changes…" over an idle queue
    val syncState = rememberUpdatedState(
        SyncDisplayState(
            syncing = isSyncing,
            status = syncStatus,
            pendingChanges = pendingChanges,
            error = syncError,
        ),
    )

    AppNavigation(
        state = navigationState,
        onProfileClick = onProfileClick,
        onSyncClick = onSyncClick,
        syncState = syncState,
    )
}
