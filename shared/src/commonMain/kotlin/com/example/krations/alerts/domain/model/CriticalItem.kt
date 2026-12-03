package com.example.krations.alerts.domain.model

/**
 * an item with a CriticalReason to be notified to the user
 */
data class CriticalItem(
    val productName: String,
    val reason: CriticalReason,
)