package com.example.krations.shoppinglist.domain

import com.example.krations.shoppinglist.domain.model.ShoppingListItem
import kotlinx.coroutines.flow.Flow

interface ShoppingListRepository {
    fun observeItems(): Flow<List<ShoppingListItem>>
    suspend fun getItem(id: String): ShoppingListItem?
    suspend fun addItem(name: String, quantityNeeded: Double, unit: String, productId: String? = null)
    suspend fun updateItem(item: ShoppingListItem)
    suspend fun deleteItem(id: String)

    /**
     * hides the given items, used by the bulk actions so what is removed is what the user sees on
     * the screen
     * @param ids the items to hide, nothing happens when the list is empty
     */
    suspend fun deleteItems(ids: List<String>)
    suspend fun setItemPurchased(id: String)
}