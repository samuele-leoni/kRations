package com.example.krations.core.navigation.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.krations.core.navigation.NavSection
import com.example.krations.core.data.SyncStatus
import com.example.krations.profile.ui.ProfileIcon

@Composable
fun SectionScaffold(
    section: NavSection,
    onSelectSection: (NavSection) -> Unit,
    onProfileClick: () -> Unit,
    onSyncClick: () -> Unit,
    isSyncing: State<Boolean>,
    syncStatus: SyncStatus = SyncStatus.Idle,
    pendingChanges: Int = 0,
    syncError: String? = null,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            Box(
                modifier = Modifier.windowInsetsPadding(
                    WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top),
                ),
            ) {
                AppHeader(
                    title = section.headerTitle,
                    syncStatus = syncStatus,
                    pendingChanges = pendingChanges,
                    syncError = syncError,
                    navigationIcon = {
                        IconButton(
                            onClick = onProfileClick,
                            modifier = Modifier.semantics {
                                contentDescription = "Profile and account access"
                            },
                        ) {
                            ProfileIcon(color = MaterialTheme.colorScheme.onSurface)
                        }
                    },
                    actions = {
                        SyncAction(onClick = onSyncClick, isSyncing = isSyncing)
                    },
                )
            }
        },
        bottomBar = {
            AppFooter(
                selected = section,
                onSelect = onSelectSection,
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
            content = content,
        )
    }
}
