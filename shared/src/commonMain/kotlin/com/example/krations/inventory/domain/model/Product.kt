package com.example.krations.inventory.domain.model

/**
 * a product owned by a user, together with its stock summed over the live batches
 */
data class Product(
    val id: String,
    val name: String,
    val description: String?,
    val unit: String,
    val iconName: String?,
    val categoryId: String?,
    val minQuantity: Double,
    val expiryAlertDays: Int,
    val stock: Double,
)
