package com.example.krations.inventory.data.local.dao

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Upsert
import androidx.room3.Update
import com.example.krations.inventory.data.local.entity.InventoryBatchEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface InventoryBatchDao {
    /**
     * the batches the stock of a product is made of
     * @param productId the product id
     * @param ownerUserId the user owning the batches
     * @return a flow of the not deleted batches ordered by expiration date, the ones without
     * expiration date first
     */
    @Query(
        "SELECT * FROM InventoryBatchEntity " +
            "WHERE deletedAt IS NULL AND ownerUserId = :ownerUserId AND productId = :productId " +
            "ORDER BY expirationDate ASC",
    )
    fun getBatchesForProduct(productId: String, ownerUserId: String): Flow<List<InventoryBatchEntity>>

    /**
     * a single batch
     * @param id the batch id
     * @param ownerUserId the user owning the batch
     * @return the batch, or null if it is deleted or owned by someone else
     */
    @Query(
        "SELECT * FROM InventoryBatchEntity " +
            "WHERE id = :id AND ownerUserId = :ownerUserId AND deletedAt IS NULL",
    )
    suspend fun getBatchById(id: String, ownerUserId: String): InventoryBatchEntity?

    /**
     * every batch row of a user, deleted ones included, used to replicate the table
     * @param ownerUserId the user whose rows are read
     * @return all the rows of the user, soft deleted ones included
     */
    @Query("SELECT * FROM InventoryBatchEntity WHERE ownerUserId = :ownerUserId")
    suspend fun getRowsForSync(ownerUserId: String): List<InventoryBatchEntity>

    /**
     * the oldest live batch of a product that shares one expiration date, which is the batch new
     * stock of that product is merged into
     * @param productId the product the batch belongs to
     * @param ownerUserId the user owning the batch
     * @param expirationDate matched as it is, so null looks for the batches that have no date
     * @return the oldest matching batch, null when the product has no batch with that date
     */
    @Query(
        "SELECT * FROM InventoryBatchEntity WHERE productId = :productId AND ownerUserId = :ownerUserId " +
            "AND expirationDate IS :expirationDate AND deletedAt IS NULL ORDER BY createdAt ASC LIMIT 1",
    )
    suspend fun getBatchForProductExpiration(
        productId: String,
        ownerUserId: String,
        expirationDate: String?,
    ): InventoryBatchEntity?

    /**
     * writes back rows coming from a replica, their deletion stamps are kept as they are
     */
    @Upsert
    suspend fun upsertRowsForSync(rows: List<InventoryBatchEntity>)

    @Insert
    suspend fun insertBatch(batch: InventoryBatchEntity)

    @Update
    suspend fun updateBatch(batch: InventoryBatchEntity)

    /**
     * adds delta to the oldest not deleted batch of a product having exactly the given expiration
     * date, this is how stock of the same expiry is kept in a single batch
     * @param delta the quantity to add
     * @param updatedAt the time of the modification
     * @param productId the product id
     * @param ownerUserId the user owning the batch
     * @param expirationDate the expiration date to match, null matches the batches without expiry
     * @return the number of updated rows, 0 when there is no batch to merge the quantity into
     */
    @Query(
        "UPDATE InventoryBatchEntity SET quantity = quantity + :delta, updatedAt = :updatedAt " +
            "WHERE id = (" +
            "SELECT id FROM InventoryBatchEntity " +
            "WHERE productId = :productId AND ownerUserId = :ownerUserId AND deletedAt IS NULL " +
            "AND expirationDate IS :expirationDate " +
            "ORDER BY createdAt ASC LIMIT 1)",
    )
    suspend fun addToBatchQuantity(
        delta: Double,
        updatedAt: String,
        productId: String,
        ownerUserId: String,
        expirationDate: String?,
    ): Int

    /**
     * soft deletes a batch by stamping its deletion time, its quantity leaves the product stock
     * @param deletedAt the time of the deletion
     * @param updatedAt the same time, the row counts as modified too
     * @param id the batch id
     * @param ownerUserId the user owning the batch
     */
    @Query(
        "UPDATE InventoryBatchEntity SET deletedAt = :deletedAt, updatedAt = :updatedAt " +
            "WHERE id = :id AND ownerUserId = :ownerUserId",
    )
    suspend fun deleteBatch(deletedAt: String, updatedAt: String, id: String, ownerUserId: String)
}
