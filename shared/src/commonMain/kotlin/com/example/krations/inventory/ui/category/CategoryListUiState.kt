package com.example.krations.inventory.ui.category

import com.example.krations.inventory.domain.model.CategorySummary

/**
 * the category list with the message of the last refused delete
 * @param notice what blocked the last delete, null when there is nothing to report
 */
data class CategoryListUiState(
    val categories: List<CategorySummary> = emptyList(),
    val notice: String? = null,
)
