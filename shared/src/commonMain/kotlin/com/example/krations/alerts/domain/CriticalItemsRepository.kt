package com.example.krations.alerts.domain

import com.example.krations.alerts.domain.model.CriticalItem
import kotlinx.coroutines.flow.Flow

/**
 * gives the critical items, the expired ones and the out of stock ones
 */
interface CriticalItemsRepository {
    /**
     * observes the items that are expired or out of stock
     * @return the flow with the critical items
     */
    fun observeItems(): Flow<List<CriticalItem>>
}