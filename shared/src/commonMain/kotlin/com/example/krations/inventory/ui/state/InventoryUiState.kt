package com.example.krations.inventory.ui.state

import com.example.krations.inventory.domain.model.Category
import com.example.krations.inventory.domain.model.Product

/**
 * what the inventory screen shows: the products matching the current filters, the categories that
 * can filter them, and how much of every product is already expired
 * @param expiredQuantities expired quantity by product id, left out when a product has none
 */
data class InventoryUiState(
    val products: List<Product> = emptyList(),
    val categories: List<Category> = emptyList(),
    val searchQuery: String = "",
    val selectedCategoryIds: Set<String> = emptySet(),
    val uncategorizedSelected: Boolean = false,
    val expiredQuantities: Map<String, Double> = emptyMap(),
) {
    /**
     * true when the list is narrower than the whole inventory, which decides the empty message
     */
    val hasActiveFilters: Boolean
        get() = searchQuery.isNotBlank() || selectedCategoryIds.isNotEmpty() || uncategorizedSelected
}
