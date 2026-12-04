package com.example.krations.core.navigation.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.materialsymbols.MaterialSymbols
import com.composables.icons.materialsymbols.rounded.Sync
import com.example.krations.core.data.SyncStatus

/**
 * the header of a section: the account icon on the left, the title in the middle and the actions on
 * the right, with one line under that row when the synchronization has something to say
 * @param title the words in the middle of the header
 * @param syncStatus how the synchronization stands, which decides the line under the title
 * @param pendingChanges how many local changes are still waiting for Supabase, counted in that line
 * @param syncError the words of a synchronization that did not go through, used when the status is
 * Failed
 * @param navigationIcon what to draw on the left, nothing when the screen has nothing there
 * @param actions what to draw on the right, the synchronization action in every section
 */
@Composable
fun AppHeader(
    title: String,
    syncStatus: SyncStatus = SyncStatus.Idle,
    pendingChanges: Int = 0,
    syncError: String? = null,
    modifier: Modifier = Modifier,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            navigationIcon()
            Text(
                text = title,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
                content = actions,
            )
        }

        // the line under the title is there only when there is something to say, which makes the
        // header grow and shrink as the synchronization moves
        val statusMessage = when (syncStatus) {
            SyncStatus.Idle -> null
            SyncStatus.Syncing -> "Syncing changes…"
            SyncStatus.Synced -> "Synced"
            SyncStatus.Pending -> if (pendingChanges == 1) {
                "1 change waiting to sync"
            } else {
                "$pendingChanges changes waiting to sync"
            }
            SyncStatus.Failed -> syncError ?: "Synchronization failed. Tap to retry."
        }
        statusMessage?.let { message ->
            Text(
                text = message,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 2.dp),
                color = if (syncStatus == SyncStatus.Failed) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                style = MaterialTheme.typography.labelSmall,
                textAlign = TextAlign.End,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * the button that asks for a synchronization now: while one is running it shows a spinner and is
 * disabled, so a second one cannot start on top of it
 * @param onClick starts a synchronization
 * @param isSyncing whether a synchronization is running right now
 */
@Composable
fun SyncAction(
    onClick: () -> Unit,
    isSyncing: State<Boolean>,
    modifier: Modifier = Modifier,
) {
    val syncing = isSyncing.value
    IconButton(
        onClick = onClick,
        enabled = !syncing,
        modifier = modifier.semantics {
            contentDescription = if (syncing) "Synchronization in progress" else "Synchronize now"
        },
    ) {
        if (syncing) {
            CircularProgressIndicator(
                modifier = Modifier.padding(4.dp),
                strokeWidth = 2.dp,
            )
        } else {
            Icon(
                imageVector = MaterialSymbols.Rounded.Sync,
                contentDescription = null,
            )
        }
    }
}
