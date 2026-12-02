package com.example.krations.shoppinglist.domain.model

data class ShoppingListItem(
    val id: String,
    val productId: String?,
    val name: String,
    val quantityNeeded: Double,
    val unit: String,
    val isPurchased: Boolean,
    val purchasedQuantity: Double,
    val purchasedAt: String?,
)

fun ShoppingListItem.isAbout(productName: String, productId: String?): Boolean =
    (productId != null && this.productId == productId) ||
        name.trim().equals(productName.trim(), ignoreCase = true)
