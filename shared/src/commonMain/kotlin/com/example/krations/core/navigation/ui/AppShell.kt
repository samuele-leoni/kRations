package com.example.krations.core.navigation.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import com.example.krations.core.data.SyncStatus
import com.example.krations.core.navigation.AppNavigation
import com.example.krations.core.navigation.rememberAppNavigationState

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
