package com.example.krations.core.database

import androidx.room3.Dao
import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.Query
import androidx.room3.Upsert
import androidx.room3.Transaction
import kotlinx.coroutines.flow.Flow

@Entity(
    tableName = "PendingSyncOperation",
    primaryKeys = ["ownerUserId", "entityType", "entityId"],
    indices = [Index(value = ["ownerUserId"])],
)
// Persisted outbox entry identifying the latest local change for one account and entity.
data class PendingSyncOperation(
    val ownerUserId: String,
    val entityType: String,
    val entityId: String,
    val updatedAt: String,
    val revision: Long = 0,
)

object SyncEntityType {
    const val CATEGORY = "category"
    const val PRODUCT = "product"
    const val INVENTORY_BATCH = "inventory_batch"
    const val SHOPPING_LIST_ITEM = "shopping_list_item"
}

@Dao
interface PendingSyncDao {
    @Query("SELECT COUNT(*) FROM PendingSyncOperation WHERE ownerUserId = :ownerUserId")
    fun observePendingCount(ownerUserId: String): Flow<Int>

    @Query("SELECT COUNT(*) FROM PendingSyncOperation WHERE ownerUserId = :ownerUserId")
    suspend fun getPendingCount(ownerUserId: String): Int

    @Query("SELECT * FROM PendingSyncOperation WHERE ownerUserId = :ownerUserId")
    suspend fun getPending(ownerUserId: String): List<PendingSyncOperation>

    @Query(
        "SELECT * FROM PendingSyncOperation WHERE ownerUserId = :ownerUserId " +
            "AND entityType = :entityType AND entityId = :entityId LIMIT 1",
    )
    suspend fun getOperation(ownerUserId: String, entityType: String, entityId: String): PendingSyncOperation?

    @Upsert
    suspend fun upsert(operation: PendingSyncOperation)

    // Keep one pending row per entity and bump its revision whenever another local edit is queued.
    @Transaction
    suspend fun enqueue(ownerUserId: String, entityType: String, entityId: String, updatedAt: String) {
        val previous = getOperation(ownerUserId, entityType, entityId)
        upsert(
            PendingSyncOperation(
                ownerUserId = ownerUserId,
                entityType = entityType,
                entityId = entityId,
                updatedAt = updatedAt,
                revision = (previous?.revision ?: 0) + 1,
            ),
        )
    }

    // A sync can remove an entry only if no newer local edit changed its revision in the meantime.
    @Query(
        "DELETE FROM PendingSyncOperation WHERE ownerUserId = :ownerUserId " +
            "AND entityType = :entityType AND entityId = :entityId AND revision = :revision",
    )
    suspend fun removeIfUnchanged(
        ownerUserId: String,
        entityType: String,
        entityId: String,
        revision: Long,
    )

    // Reassign queued operations when local data is claimed by a newly signed-in account.
    @Query("UPDATE PendingSyncOperation SET ownerUserId = :newOwnerUserId WHERE ownerUserId = :oldOwnerUserId")
    suspend fun movePendingOperations(oldOwnerUserId: String, newOwnerUserId: String)
}
