package com.example.krations.inventory.data.local.entity

import androidx.room3.Embedded

/**
 * a product row joined with the quantities summed over its batches that are not deleted
 * @param product the product row
 * @param totalQuantity every live batch of the product, expired ones included
 * @param expiredQuantity the part of that total whose batch is past its expiration date, which is
 * not usable anymore
 */
data class ProductWithStock(
    @Embedded val product: ProductEntity,
    val totalQuantity: Double,
    val expiredQuantity: Double,
)
