package com.example.krations.inventory.data.local.entity

import androidx.room3.Embedded

/**
 * a product row joined with the quantity summed over its batches that are not deleted
 */
data class ProductWithStock(
    @Embedded val product: ProductEntity,
    val totalQuantity: Double,
)
