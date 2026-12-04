package com.example.krations.inventory.domain.model

/**
 * a product owned by a user, together with what its live batches hold
 * @param stock what can still be used: the batches that are not deleted and not past their
 * expiration date, which is the number every stock decision is taken on
 * @param expiredStock the part of the stock whose batch is past its expiration date, kept on the
 * product so the screen can say why the usable amount dropped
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
    val expiredStock: Double = 0.0,
)
