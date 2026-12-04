package com.example.krations.inventory.data

import com.example.krations.core.data.CurrentUserProvider
import com.example.krations.core.database.PendingSyncDao
import com.example.krations.core.database.SyncEntityType
import com.example.krations.inventory.data.local.dao.InventoryBatchDao
import com.example.krations.inventory.data.local.dao.ProductDao
import com.example.krations.inventory.data.local.entity.InventoryBatchEntity
import com.example.krations.inventory.data.local.entity.ProductEntity
import com.example.krations.inventory.domain.AddQuantityResult
import com.example.krations.inventory.domain.InventoryBatchRepository
import com.example.krations.inventory.domain.model.InventoryBatch
import kotlin.time.Clock.System.now
import kotlin.uuid.Uuid
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

/**
 * InventoryBatchRepository on top of the local database, the stock of a product is kept in batches
 * that are merged per expiration date, every read and write is scoped to the current user
 */
@OptIn(ExperimentalCoroutinesApi::class)
class InventoryBatchRepositoryImpl(
    private val batchDao: InventoryBatchDao,
    private val productDao: ProductDao,
    private val currentUserProvider: CurrentUserProvider,
    private val pendingSyncDao: PendingSyncDao,
) : InventoryBatchRepository {

    override fun observeBatches(productId: String): Flow<List<InventoryBatch>> =
        currentUserProvider.userId.flatMapLatest { userId ->
            batchDao.getBatchesForProduct(productId, userId).map { rows ->
                rows.map(InventoryBatchEntity::toBatch)
            }
        }

    override suspend fun addQuantity(
        productId: String,
        quantity: Double,
        expirationDate: String?,
    ): AddQuantityResult {
        require(quantity > 0.0) { "addQuantity needs a positive quantity, got $quantity" }
        val userId = currentUserProvider.userId.value
        if (productDao.getProductRowById(productId, userId) == null) {
            return AddQuantityResult.UnknownProduct(productId)
        }

        val timestamp = now().toString()
        addToStock(productId, quantity, expirationDate, timestamp, userId)
        return AddQuantityResult.Added(productId)
    }

    override suspend fun addQuantity(
        productName: String,
        productUnit: String,
        quantity: Double,
        expirationDate: String?,
    ): AddQuantityResult {
        require(quantity > 0.0) { "addQuantity needs a positive quantity, got $quantity" }

        val name = productName.trim()
        require(name.isNotEmpty()) { "addQuantity needs a product name, got \"$productName\"" }

        val userId = currentUserProvider.userId.value
        val timestamp = now().toString()
        val existing = productDao.getProductByName(name, userId)
        if (existing != null) {
            addToStock(existing.id, quantity, expirationDate, timestamp, userId)
            return AddQuantityResult.Added(existing.id)
        }

        val productId = Uuid.random().toString()
        productDao.insertProduct(
            ProductEntity(
                id = productId,
                ownerUserId = userId,
                categoryId = null,
                name = name,
                description = null,
                iconName = null,
                unit = productUnit.trim().ifEmpty { "unit" },
                createdAt = timestamp,
                updatedAt = timestamp,
                deletedAt = null,
            ),
        )
        // Queue the new product before its initial stock batch is added and queued.
        pendingSyncDao.enqueue(userId, SyncEntityType.PRODUCT, productId, timestamp)
        addToStock(productId, quantity, expirationDate, timestamp, userId)
        return AddQuantityResult.Created(productId)
    }

    override suspend fun addBatch(productId: String, quantity: Double, expirationDate: String?) {
        require(quantity > 0.0) { "addBatch needs a positive quantity, got $quantity" }
        val userId = currentUserProvider.userId.value
        if (productDao.getProductRowById(productId, userId) == null) return

        val timestamp = now().toString()
        val batchId = insertBatch(productId, quantity, expirationDate, timestamp, userId)
        // Queue the newly inserted batch for remote synchronization.
        pendingSyncDao.enqueue(userId, SyncEntityType.INVENTORY_BATCH, batchId, timestamp)
    }

    override suspend fun setQuantity(batchId: String, quantity: Double) {
        require(quantity >= 0.0) { "setQuantity needs a quantity not lower than zero, got $quantity" }
        val userId = currentUserProvider.userId.value
        val existing = batchDao.getBatchById(batchId, userId) ?: return
        val timestamp = now().toString()
        batchDao.updateBatch(existing.copy(quantity = quantity, updatedAt = timestamp))
        // Queue the batch after changing its quantity.
        pendingSyncDao.enqueue(userId, SyncEntityType.INVENTORY_BATCH, batchId, timestamp)
    }

    override suspend fun updateBatchExpirationDate(batchId: String, expirationDate: String?) {
        val userId = currentUserProvider.userId.value
        batchDao.getBatchById(batchId, userId)?.let { existing ->
            val timestamp = now().toString()
            batchDao.updateBatch(existing.copy(expirationDate = expirationDate, updatedAt = timestamp))
            // Queue the batch after changing its expiration date.
            pendingSyncDao.enqueue(userId, SyncEntityType.INVENTORY_BATCH, batchId, timestamp)
        }
    }

    override suspend fun deleteBatch(batchId: String) = now().toString().let { timestamp ->
        val userId = currentUserProvider.userId.value
        if (batchDao.getBatchById(batchId, userId) == null) return@let
        batchDao.deleteBatch(
            deletedAt = timestamp,
            updatedAt = timestamp,
            id = batchId,
            ownerUserId = userId,
        )
        // Queue the soft delete so it propagates to Supabase.
        pendingSyncDao.enqueue(userId, SyncEntityType.INVENTORY_BATCH, batchId, timestamp)
    }

    /**
     * merges the quantity into the live batch of the product having the same expiration date, a new
     * batch is created when there is none
     * @param productId the product id
     * @param quantity the quantity to add
     * @param expirationDate the expiration date of the stock, null for stock without expiry
     * @param timestamp the time of the modification
     * @param userId the user owning the batch
     */
    private suspend fun addToStock(
        productId: String,
        quantity: Double,
        expirationDate: String?,
        timestamp: String,
        userId: String,
    ) {
        val existing = batchDao.getBatchForProductExpiration(productId, userId, expirationDate)
        val incremented = batchDao.addToBatchQuantity(
            delta = quantity,
            updatedAt = timestamp,
            productId = productId,
            ownerUserId = userId,
            expirationDate = expirationDate,
        )
        val batchId = if (incremented == 0) {
            insertBatch(productId, quantity, expirationDate, timestamp, userId)
        } else {
            existing?.id
        }
        if (batchId != null) {
            // Queue the inserted or incremented stock batch.
            pendingSyncDao.enqueue(userId, SyncEntityType.INVENTORY_BATCH, batchId, timestamp)
        }
    }

    /**
     * appends a fresh batch to the stock of a product
     * @param productId the product id
     * @param quantity the quantity of the new batch
     * @param expirationDate the expiration date of the new batch, null for stock without expiry
     * @param timestamp the creation time
     * @param userId the user owning the batch
     */
    private suspend fun insertBatch(
        productId: String,
        quantity: Double,
        expirationDate: String?,
        timestamp: String,
        userId: String,
    ): String {
        val batchId = Uuid.random().toString()
        batchDao.insertBatch(
            InventoryBatchEntity(
                id = batchId,
                ownerUserId = userId,
                productId = productId,
                quantity = quantity,
                expirationDate = expirationDate,
                createdAt = timestamp,
                updatedAt = timestamp,
                deletedAt = null,
            ),
        )
        return batchId
    }
}
