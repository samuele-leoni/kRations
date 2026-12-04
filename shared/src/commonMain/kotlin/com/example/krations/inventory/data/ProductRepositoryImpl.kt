package com.example.krations.inventory.data

import com.example.krations.core.data.CurrentUserProvider
import com.example.krations.core.database.PendingSyncDao
import com.example.krations.core.database.SyncEntityType
import com.example.krations.inventory.data.local.dao.ProductDao
import com.example.krations.inventory.data.local.entity.ProductEntity
import com.example.krations.inventory.data.local.entity.ProductWithStock
import com.example.krations.inventory.domain.ProductRepository
import com.example.krations.inventory.domain.model.Product
import kotlin.time.Clock.System.now
import kotlin.uuid.Uuid
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

/**
 * ProductRepository on top of the local database, every read and write is scoped to the current user
 * and soft deleted rows stay invisible
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ProductRepositoryImpl(
    private val productDao: ProductDao,
    private val currentUserProvider: CurrentUserProvider,
    private val pendingSyncDao: PendingSyncDao,
) : ProductRepository {

    /**
     * an empty category selection means no category filter, the sentinel keeps the query valid and
     * the flag disables the filter altogether
     */
    override fun observeProducts(
        query: String,
        categoryIds: Set<String>,
        includeUncategorized: Boolean,
    ): Flow<List<Product>> {
        val ids = categoryIds.toList().ifEmpty { listOf(NO_CATEGORY_SENTINEL) }
        val noCategoryFilter = categoryIds.isEmpty() && !includeUncategorized
        return currentUserProvider.userId.flatMapLatest { userId ->
            productDao.searchProducts(query.trim(), ids, includeUncategorized, noCategoryFilter, userId)
                .map { rows -> rows.map(ProductWithStock::toProduct) }
        }
    }

    override fun observeAllProducts(): Flow<List<Product>> =
        observeProducts(query = "", categoryIds = emptySet(), includeUncategorized = false)

    override suspend fun getProduct(id: String): Product? =
        productDao.getProductById(id, currentUserProvider.userId.value)?.toProduct()

    override suspend fun addProduct(
        name: String,
        description: String?,
        unit: String,
        categoryId: String?,
        minQuantity: Double,
        expiryAlertDays: Int,
    ): String {
        val id = Uuid.random().toString()
        val timestamp = now().toString()
        val userId = currentUserProvider.userId.value
        productDao.insertProduct(
            ProductEntity(
                id = id,
                ownerUserId = userId,
                categoryId = categoryId,
                name = name,
                description = description,
                iconName = null,
                unit = unit,
                minQuantity = minQuantity,
                expiryAlertDays = expiryAlertDays,
                createdAt = timestamp,
                updatedAt = timestamp,
                deletedAt = null,
            ),
        )
        // Queue the new local product for the next Supabase sync.
        pendingSyncDao.enqueue(userId, SyncEntityType.PRODUCT, id, timestamp)
        return id
    }

    override suspend fun updateProduct(product: Product) {
        val userId = currentUserProvider.userId.value
        val existing = productDao.getProductById(product.id, userId)?.product ?: return
        val timestamp = now().toString()
        productDao.updateProduct(
            existing.copy(
                categoryId = product.categoryId,
                name = product.name,
                description = product.description,
                iconName = product.iconName,
                unit = product.unit,
                minQuantity = product.minQuantity,
                expiryAlertDays = product.expiryAlertDays,
                updatedAt = timestamp,
            ),
        )
        // Queue this local update so the remote product receives its latest revision.
        pendingSyncDao.enqueue(userId, SyncEntityType.PRODUCT, product.id, timestamp)
    }

    override suspend fun deleteProduct(id: String) = now().toString().let { timestamp ->
        val userId = currentUserProvider.userId.value
        val existing = productDao.getProductById(id, userId) ?: return@let
        productDao.deleteProduct(
            deletedAt = timestamp,
            updatedAt = timestamp,
            id = id,
            ownerUserId = userId,
        )
        // Queue the soft delete so it propagates to Supabase during reconciliation.
        pendingSyncDao.enqueue(userId, SyncEntityType.PRODUCT, existing.product.id, timestamp)
    }

    private companion object {
        /**
         * placeholder category id used when no category is selected, an empty list would make the
         * IN clause of the query match nothing
         */
        private const val NO_CATEGORY_SENTINEL = "no-category-selected"
    }
}
