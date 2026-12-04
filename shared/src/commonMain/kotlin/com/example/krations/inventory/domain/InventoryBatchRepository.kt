package com.example.krations.inventory.domain

import com.example.krations.inventory.domain.model.InventoryBatch
import kotlinx.coroutines.flow.Flow

interface InventoryBatchRepository {
    /**
     * observes the batches the stock of a product is made of
     * @param productId the product id
     * @return a flow of the not deleted batches ordered by expiration date, the batches without
     * expiration date first
     */
    fun observeBatches(productId: String): Flow<List<InventoryBatch>>

    /**
     * adds quantity to the stock of an existing product, the quantity is merged into the live batch
     * with the same expiration date when there is one, the oldest of them when several share it, and
     * a new batch is created otherwise
     * @param productId the product id
     * @param quantity the quantity to add, must be positive
     * @param expirationDate the expiration date of the stock, null for stock without expiry
     * @return Added with the product id, or UnknownProduct if the product is deleted or not owned by
     * the current user
     */
    suspend fun addQuantity(
        productId: String,
        quantity: Double,
        expirationDate: String? = null,
    ): AddQuantityResult

    /**
     * adds quantity to the stock of a product looked up by name, creating the product when it does
     * not exist yet
     * @param productName the product name, trimmed and matched ignoring case
     * @param productUnit the unit used if the product has to be created
     * @param quantity the quantity to add, must be positive
     * @param expirationDate the expiration date of the stock, null for stock without expiry
     * @return Added with the id of the product found, Created with the id of the new product, or
     * UnknownProduct when the name matches no product of the current user and none was created
     */
    suspend fun addQuantity(
        productName: String,
        productUnit: String,
        quantity: Double,
        expirationDate: String? = null,
    ): AddQuantityResult

    /**
     * appends a batch to the stock of a product, without merging it into an existing one, and queues
     * it for the Supabase sync
     * @param productId the product id
     * @param quantity the quantity of the new batch, must be positive
     * @param expirationDate the expiration date of the new batch, null for stock without expiry
     */
    suspend fun addBatch(productId: String, quantity: Double, expirationDate: String? = null)

    /**
     * replaces the quantity of a batch, zero empties it without deleting it; nothing happens when
     * the batch is gone or owned by someone else, and the new quantity is queued for the Supabase
     * sync
     * @param batchId the batch id
     * @param quantity the new quantity, must not be negative
     */
    suspend fun setQuantity(batchId: String, quantity: Double)

    /**
     * changes the expiration date of a batch, which moves it to another group of the stock, and
     * queues it for the Supabase sync; nothing happens when the batch is gone or owned by someone
     * else
     * @param batchId the batch id
     * @param expirationDate the new expiration date, null for stock without expiry
     */
    suspend fun updateBatchExpirationDate(batchId: String, expirationDate: String?)

    /**
     * soft deletes a batch, removing its quantity from the stock of the product, and queues the
     * deletion for the Supabase sync; nothing happens when the batch is gone or owned by someone
     * else
     * @param batchId the batch id
     */
    suspend fun deleteBatch(batchId: String)
}

/**
 * outcome of an addQuantity call
 */
sealed interface AddQuantityResult {
    /**
     * the quantity was added to the stock of a product that already existed
     * @param productId the product that received the quantity
     */
    data class Added(val productId: String) : AddQuantityResult

    /**
     * the product did not exist, it was created and the quantity added to it
     * @param productId the id of the new product
     */
    data class Created(val productId: String) : AddQuantityResult

    /**
     * nothing was added, the product is unknown to the current user
     * @param productId the product that could not be found
     */
    data class UnknownProduct(val productId: String) : AddQuantityResult
}
