package com.example.krations.alerts.domain.model

/**
 * a product that dropped to or under its minimum quantity, carrying what the notifications
 * and the home screen need to show and to restock it
 */
data class LowStockItem(
    val productId: String,
    val productName: String,
    val unit: String,
    val stock: Double,
    val minQuantity: Double,
    val iconName: String?,
)
