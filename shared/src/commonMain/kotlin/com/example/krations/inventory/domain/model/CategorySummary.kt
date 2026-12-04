package com.example.krations.inventory.domain.model

/**
 * a category together with how many live products are currently assigned to it
 */
data class CategorySummary(
    val category: Category,
    val productCount: Int,
)
