package com.example.krations.alerts.domain

import com.example.krations.alerts.domain.model.LowStockItem
import kotlinx.coroutines.flow.Flow

interface LowStockItemsRepository {
    /**
     * observes the products that need to be restocked
     * @return the products under their minimum quantity, empty when the stock is fine
     */
    fun observeItems(): Flow<List<LowStockItem>>
}
