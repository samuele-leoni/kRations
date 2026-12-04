package com.example.krations.alerts.domain.model

import kotlinx.datetime.LocalDate

/**
 * an item batch with an expiration date, with the product data needed by the expiration alerts
 */
data class ExpiringItem(
    val batchId: String,
    val productId: String,
    val productName: String,
    val unit: String,
    val quantity: Double,
    val expirationDate: LocalDate,
    val expiryAlertDays: Int,
)