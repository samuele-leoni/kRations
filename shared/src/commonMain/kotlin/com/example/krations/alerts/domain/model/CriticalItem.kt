package com.example.krations.alerts.domain.model

data class CriticalItem(
    val productName: String,
    val reason: CriticalReason,
)