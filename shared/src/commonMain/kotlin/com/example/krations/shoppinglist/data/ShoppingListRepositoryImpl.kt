package com.example.krations.shoppinglist.data

import com.example.krations.core.data.CurrentUserProvider
import com.example.krations.core.database.PendingSyncDao
import com.example.krations.core.database.SyncEntityType
import com.example.krations.shoppinglist.data.local.dao.ShoppingListItemDao
import com.example.krations.shoppinglist.data.local.entity.ShoppingListItemEntity
import com.example.krations.shoppinglist.domain.ShoppingListRepository
import com.example.krations.shoppinglist.domain.model.ShoppingListItem
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlin.time.Clock.System.now
import kotlin.uuid.Uuid

@OptIn(ExperimentalCoroutinesApi::class)
class ShoppingListRepositoryImpl(
    private val dao: ShoppingListItemDao,
    private val currentUserProvider: CurrentUserProvider,
    private val pendingSyncDao: PendingSyncDao,
) : ShoppingListRepository {
    override fun observeItems(): Flow<List<ShoppingListItem>> =
        currentUserProvider.userId.flatMapLatest { userId ->
            dao.getShoppingListItems(userId).map { it.map(ShoppingListItemEntity::toShoppingListItem) }
        }

    override suspend fun getItem(id: String): ShoppingListItem? =
        dao.getItemById(id, currentUserProvider.userId.value)?.toShoppingListItem()

    override suspend fun addItem(
        name: String, quantityNeeded: Double, unit: String, productId: String?
    ) = now().toString().let { timestamp ->
        val userId = currentUserProvider.userId.value
        val item = ShoppingListItemEntity(
            id = Uuid.random().toString(),
            productId = productId,
            name = name.trim(),
            quantityNeeded = quantityNeeded.storableQuantity(),
            unit = unit.storableUnit(),
            isPurchased = false,
            purchasedQuantity = 0.0,
            purchasedAt = null,
            deletedAt = null,
            createdAt = timestamp,
            updatedAt = timestamp,
            ownerUserId = userId,
        )
        dao.insertItem(item)
        // Queue the new local list item for remote synchronization.
        pendingSyncDao.enqueue(userId, SyncEntityType.SHOPPING_LIST_ITEM, item.id, timestamp)
    }

    override suspend fun updateItem(item: ShoppingListItem) {
        val userId = currentUserProvider.userId.value
        val existing = dao.getItemById(item.id, userId) ?: return
        val timestamp = now().toString()
        dao.updateItem(
            existing.copy(
                productId = item.productId,
                name = item.name.trim(),
                quantityNeeded = item.quantityNeeded.storableQuantity(),
                unit = item.unit.storableUnit(),
                isPurchased = item.isPurchased,
                purchasedQuantity = item.purchasedQuantity,
                purchasedAt = item.purchasedAt,
                updatedAt = timestamp,
            )
        )
        // Queue the updated item so its latest state reaches Supabase.
        pendingSyncDao.enqueue(userId, SyncEntityType.SHOPPING_LIST_ITEM, item.id, timestamp)
    }

    override suspend fun deleteItem(id: String) = now().toString().let { timestamp ->
        val userId = currentUserProvider.userId.value
        if (dao.getItemById(id, userId) == null) return@let
        dao.deleteItem(
            deletedAt = timestamp,
            updatedAt = timestamp,
            id = id,
            ownerUserId = userId,
        )
        // Queue the soft delete so it propagates to Supabase.
        pendingSyncDao.enqueue(userId, SyncEntityType.SHOPPING_LIST_ITEM, id, timestamp)
    }

    override suspend fun deletePurchasedItems() {
        val userId = currentUserProvider.userId.value
        val ids = dao.getRowsForSync(userId)
            .filter { it.isPurchased && it.deletedAt == null }
            .map { it.id }
        val timestamp = now().toString()
        dao.deletePurchasedItems(timestamp, userId)
        // Queue every purchased item marked for bulk deletion.
        ids.forEach { pendingSyncDao.enqueue(userId, SyncEntityType.SHOPPING_LIST_ITEM, it, timestamp) }
    }

    override suspend fun setItemPurchased(id: String) {
        val userId = currentUserProvider.userId.value
        if (dao.getItemById(id, userId) == null) return
        val timestamp = now().toString()
        dao.setPurchased(id, timestamp, userId)
        // Queue the updated purchase state for remote synchronization.
        pendingSyncDao.enqueue(userId, SyncEntityType.SHOPPING_LIST_ITEM, id, timestamp)
    }

    override suspend fun setAllItemsPurchased() {
        val userId = currentUserProvider.userId.value
        val ids = dao.getRowsForSync(userId).filter { it.deletedAt == null }.map { it.id }
        val timestamp = now().toString()
        dao.setPurchasedAll(timestamp, userId)
        // Queue every item whose purchase state changed in the bulk update.
        ids.forEach { pendingSyncDao.enqueue(userId, SyncEntityType.SHOPPING_LIST_ITEM, it, timestamp) }
    }

    private companion object {
        /**
         * Supabase refuses a shopping item that has no unit or has nothing to buy, and one refused
         * row fails the push of the whole table: the two columns stay inside those rules before they
         * reach the database
         */
        private const val DEFAULT_UNIT = "unit"
        private const val DEFAULT_QUANTITY = 1.0
    }

    /**
     * a unit the remote accepts, blank text falls back to the placeholder a product uses when it has
     * no unit either
     */
    private fun String.storableUnit(): String = trim().ifEmpty { DEFAULT_UNIT }

    /**
     * a quantity the remote accepts, zero and negative numbers become the default
     */
    private fun Double.storableQuantity(): Double = takeIf { it > 0.0 } ?: DEFAULT_QUANTITY
}
