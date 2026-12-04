package com.example.krations.inventory.domain

import com.example.krations.inventory.domain.model.Product
import kotlinx.coroutines.flow.Flow

interface ProductRepository {
    /**
     * observes the products matching a text search, a category selection and the unusable filter
     * @param query text matched against name and description ignoring case, blank means no text filter
     * @param categoryIds the categories to keep, an empty set means no category filter
     * @param includeUncategorized whether products without a category are kept too
     * @param unusableOnly true to keep only the products holding a batch that went past its
     * expiration date, which is the filter behind the Unusable chip
     * @return a flow of the current user's not deleted products ordered by name, each with its stock
     */
    fun observeProducts(
        query: String,
        categoryIds: Set<String>,
        includeUncategorized: Boolean,
        unusableOnly: Boolean = false,
    ): Flow<List<Product>>

    /**
     * observes the whole inventory of the current user without filters
     * @return a flow of the not deleted products ordered by name, each with its stock
     */
    fun observeAllProducts(): Flow<List<Product>>

    /**
     * reads a single product
     * @param id the product id
     * @return the product, or null if it is deleted or not owned by the current user
     */
    suspend fun getProduct(id: String): Product?

    /**
     * creates a product with empty stock owned by the current user, and queues it for the Supabase
     * sync
     * @param name the product name
     * @param description optional free text describing the product
     * @param unit the unit quantities of this product are counted in
     * @param categoryId the category the product belongs to, null for uncategorized
     * @param minQuantity the quantity below which the product counts as low
     * @param expiryAlertDays the number of days before expiration to alert about
     * @return the id of the new product
     */
    suspend fun addProduct(
        name: String,
        description: String?,
        unit: String,
        categoryId: String?,
        minQuantity: Double,
        expiryAlertDays: Int,
    ): String

    /**
     * overwrites the stored product with the same id, stock is not editable here; nothing happens
     * when the product is gone or owned by someone else
     * @param product the product to save
     */
    suspend fun updateProduct(product: Product)

    /**
     * soft deletes the product by stamping its deletion time, doing nothing when the product is
     * already gone or owned by someone else
     * @param id the product id
     */
    suspend fun deleteProduct(id: String)
}
