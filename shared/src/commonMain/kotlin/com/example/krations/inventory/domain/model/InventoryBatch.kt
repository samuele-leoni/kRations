package com.example.krations.inventory.domain.model

/**
 * a quantity of stock of a product, all the stock of the product sharing one expiration date
 */
data class InventoryBatch(
    val id: String,
    val productId: String,
    val quantity: Double,
    val expirationDate: String?,
)
