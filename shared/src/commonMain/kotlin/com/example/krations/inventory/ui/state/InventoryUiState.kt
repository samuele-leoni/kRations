package com.example.krations.inventory.ui.state

import com.example.krations.inventory.domain.model.Category
import com.example.krations.inventory.domain.model.Product

/**
 * what the inventory screen shows: the products matching the current filters and the categories that
 * can filter them; each product carries its usable stock and the expired part of it
 * @param unusableOnly true when only the products holding an expired batch are listed
 */
data class InventoryUiState(
    val products: List<Product> = emptyList(),
    val categories: List<Category> = emptyList(),
    val searchQuery: String = "",
    val selectedCategoryIds: Set<String> = emptySet(),
    val uncategorizedSelected: Boolean = false,
    val unusableOnly: Boolean = false,
) {
    /**
     * true when the list is narrower than the whole inventory, which decides the empty message
     */
    val hasActiveFilters: Boolean
        get() = searchQuery.isNotBlank() || selectedCategoryIds.isNotEmpty() ||
            uncategorizedSelected || unusableOnly
}
