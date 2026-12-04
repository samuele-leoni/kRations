package com.example.krations.inventory.data.local.dao

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Upsert
import androidx.room3.Update
import com.example.krations.inventory.data.local.entity.ProductEntity
import com.example.krations.inventory.data.local.entity.ProductWithStock
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductDao {
    /**
     * the not deleted products of one user matching a text search and a category selection, each
     * joined with its stock summed over its not deleted batches
     * @param query matched with LIKE against name and description, blank means no text filter
     * @param categoryIds the categories to keep; an empty list matches nothing
     * @param includeUncategorized whether products without a category are kept too
     * @param noCategoryFilter true to ignore the category selection entirely
     * @param ownerUserId the user owning the products
     * @return a flow of products with their total quantity ordered by name ignoring case
     */
    @Query(
        "SELECT p.*, COALESCE(SUM(b.quantity), 0) AS totalQuantity " +
            "FROM ProductEntity p " +
            "LEFT JOIN InventoryBatchEntity b ON b.productId = p.id AND b.ownerUserId = p.ownerUserId " +
            "AND b.deletedAt IS NULL " +
            "WHERE p.deletedAt IS NULL " +
            "AND p.ownerUserId = :ownerUserId " +
            "AND (:noCategoryFilter = 1 OR p.categoryId IN (:categoryIds) " +
            "OR (:includeUncategorized = 1 AND p.categoryId IS NULL)) " +
            "AND (:query = '' OR p.name LIKE '%' || :query || '%' ESCAPE '\\' " +
            "OR p.description LIKE '%' || :query || '%' ESCAPE '\\') " +
            "GROUP BY p.id " +
            "ORDER BY p.name COLLATE NOCASE ASC",
    )
    fun searchProducts(
        query: String,
        categoryIds: List<String>,
        includeUncategorized: Boolean,
        noCategoryFilter: Boolean,
        ownerUserId: String,
    ): Flow<List<ProductWithStock>>

    /**
     * a single product with its stock summed over its not deleted batches
     * @param id the product id
     * @param ownerUserId the user owning the product
     * @return the product with its total quantity, or null if it is deleted or owned by someone else
     */
    @Query(
        "SELECT p.*, COALESCE(SUM(b.quantity), 0) AS totalQuantity " +
            "FROM ProductEntity p " +
            "LEFT JOIN InventoryBatchEntity b ON b.productId = p.id AND b.ownerUserId = p.ownerUserId " +
            "AND b.deletedAt IS NULL " +
            "WHERE p.deletedAt IS NULL " +
            "AND p.id = :id " +
            "AND p.ownerUserId = :ownerUserId " +
            "GROUP BY p.id",
    )
    suspend fun getProductById(id: String, ownerUserId: String): ProductWithStock?

    /**
     * finds a product by name ignoring case and surrounding spaces, the oldest match wins
     * @param name the product name to look for
     * @param ownerUserId the user owning the product
     * @return the first not deleted product with that name, or null if there is none
     */
    @Query(
        "SELECT * FROM ProductEntity " +
            "WHERE ownerUserId = :ownerUserId AND deletedAt IS NULL " +
            "AND TRIM(name) = TRIM(:name) COLLATE NOCASE " +
            "ORDER BY createdAt ASC LIMIT 1",
    )
    suspend fun getProductByName(name: String, ownerUserId: String): ProductEntity?

    /**
     * every product row of a user, deleted ones included, used to replicate the table
     * @param ownerUserId the user whose rows are read
     * @return all the rows of the user, soft deleted ones included
     */
    @Query("SELECT * FROM ProductEntity WHERE ownerUserId = :ownerUserId")
    suspend fun getRowsForSync(ownerUserId: String): List<ProductEntity>

    /**
     * writes back rows coming from a replica, their deletion stamps are kept as they are
     */
    @Upsert
    suspend fun upsertRowsForSync(rows: List<ProductEntity>)

    @Insert
    suspend fun insertProduct(product: ProductEntity)

    @Update
    suspend fun updateProduct(product: ProductEntity)

    /**
     * soft deletes a product by stamping its deletion time, the row is kept
     * @param deletedAt the time of the deletion
     * @param updatedAt the same time, the row counts as modified too
     * @param id the product id
     * @param ownerUserId the user owning the product
     */
    @Query(
        "UPDATE ProductEntity SET deletedAt = :deletedAt, updatedAt = :updatedAt " +
            "WHERE id = :id AND ownerUserId = :ownerUserId",
    )
    suspend fun deleteProduct(deletedAt: String, updatedAt: String, id: String, ownerUserId: String)

    /**
     * hides a product together with the batches that are still live on it, as one transaction: no
     * batch is left in the database without the product it belongs to, and the two writes cannot be
     * seen half done
     * @param deletedAt the time of the deletion, shared by the product and its batches
     * @param updatedAt the same time, the rows count as modified too
     * @param id the product being deleted
     * @param ownerUserId the user owning the rows
     * @return the ids of the batches hidden along with the product, so they can be queued for the
     * sync as well
     */
    @Transaction
    suspend fun deleteProductWithBatches(
        deletedAt: String,
        updatedAt: String,
        id: String,
        ownerUserId: String,
    ): List<String> {
        val batchIds = getLiveBatchIdsOfProduct(productId = id, ownerUserId = ownerUserId)
        hideBatchesOfProduct(
            deletedAt = deletedAt,
            updatedAt = updatedAt,
            productId = id,
            ownerUserId = ownerUserId,
        )
        deleteProduct(
            deletedAt = deletedAt,
            updatedAt = updatedAt,
            id = id,
            ownerUserId = ownerUserId,
        )
        return batchIds
    }

    /**
     * the batches of a product that are still live
     * @param productId the product the batches belong to
     * @param ownerUserId the user owning the batches
     * @return the ids of the batches that would be hidden with the product
     */
    @Query(
        "SELECT id FROM InventoryBatchEntity " +
            "WHERE productId = :productId AND ownerUserId = :ownerUserId AND deletedAt IS NULL",
    )
    suspend fun getLiveBatchIdsOfProduct(productId: String, ownerUserId: String): List<String>

    /**
     * soft deletes every live batch of one product
     * @param productId the product being deleted
     * @return how many batches were hidden along with the product
     */
    @Query(
        "UPDATE InventoryBatchEntity SET deletedAt = :deletedAt, updatedAt = :updatedAt " +
            "WHERE productId = :productId AND ownerUserId = :ownerUserId AND deletedAt IS NULL",
    )
    suspend fun hideBatchesOfProduct(
        deletedAt: String,
        updatedAt: String,
        productId: String,
        ownerUserId: String,
    ): Int
}
