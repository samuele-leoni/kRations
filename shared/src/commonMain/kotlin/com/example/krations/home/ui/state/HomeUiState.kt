package com.example.krations.home.ui.state

import com.example.krations.alerts.domain.model.ExpiringItem
import com.example.krations.alerts.domain.model.LowStockItem

/**
 * the two lists shown by the home screen
 * @param expiringItems the batches already expired or expiring within their alert window, most urgent first
 * @param lowStockItems the products that dropped to or under their minimum quantity
 */
data class HomeUiState(
    val expiringItems: List<ExpiringItem> = emptyList(),
    val lowStockItems: List<LowStockItem> = emptyList(),
)
