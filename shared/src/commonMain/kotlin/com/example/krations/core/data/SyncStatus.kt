package com.example.krations.core.data

enum class SyncStatus {
    Idle,
    Syncing,
    Synced,
    Pending,
    Failed,
}

/**
 * what the header says about the synchronization, carried as one value: the navigation entries are
 * created once per route, so individual fields handed over separately can stay frozen at the value
 * they had when the route was first drawn
 * @param syncing true while a reconciliation pass is running
 * @param status how the synchronization stands, which decides the line under the title
 * @param pendingChanges how many local changes are still waiting for Supabase
 * @param error the words of a pass that did not go through
 */
data class SyncDisplayState(
    val syncing: Boolean = false,
    val status: SyncStatus = SyncStatus.Idle,
    val pendingChanges: Int = 0,
    val error: String? = null,
)
