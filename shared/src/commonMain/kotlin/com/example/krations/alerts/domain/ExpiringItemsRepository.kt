package com.example.krations.alerts.domain

import com.example.krations.alerts.domain.model.ExpiringItem
import kotlinx.coroutines.flow.Flow

/**
 * gives the batches with an expiration date, used by the expiration alerts
 */
interface ExpiringItemsRepository {
    /**
     * observes all the batches that have an expiration date, without filtering the
     * expiring ones
     * @return the flow with the items
     */
    fun observeItems(): Flow<List<ExpiringItem>>
}