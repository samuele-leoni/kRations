package com.example.krations.alerts.domain

import com.example.krations.alerts.domain.model.CriticalItem
import kotlinx.coroutines.flow.Flow

interface CriticalItemsRepository {
    fun observeItems(): Flow<List<CriticalItem>>
}