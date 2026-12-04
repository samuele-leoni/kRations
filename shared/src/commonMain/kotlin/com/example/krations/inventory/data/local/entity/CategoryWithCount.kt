package com.example.krations.inventory.data.local.entity

import androidx.room3.Embedded

/**
 * a category row joined with the number of products assigned to it that are not deleted
 */
data class CategoryWithCount(
    @Embedded val category: CategoryEntity,
    val productCount: Long,
)
