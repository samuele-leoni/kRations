package com.example.krations.home.ui.state

import com.example.krations.alerts.domain.model.ExpiringItem
import com.example.krations.alerts.domain.model.LowStockItem

data class HomeUiState(
    val expiringItems: List<ExpiringItem> = emptyList(),
    val lowStockItems: List<LowStockItem> = emptyList(),
)
