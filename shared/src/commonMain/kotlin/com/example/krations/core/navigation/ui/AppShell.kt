package com.example.krations.core.navigation.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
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
    // the navigation hands the flag to the entries, which read it when they are drawn, so it has to
    // be the value of the moment and not the one of the composition that created it
    val syncingState = rememberUpdatedState(isSyncing)

    AppNavigation(
        state = navigationState,
        onProfileClick = onProfileClick,
        onSyncClick = onSyncClick,
        isSyncing = syncingState,
        syncStatus = syncStatus,
        pendingChanges = pendingChanges,
        syncError = syncError,
    )
}
