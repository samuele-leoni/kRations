package com.example.krations.alerts.domain

import com.example.krations.alerts.domain.model.CriticalItem
import kotlinx.datetime.LocalDateTime

/**
 * notifies the user about expired or out of stock products
 */
interface CriticalNotifier {
    /**
     * schedules the critical notifications
     * @param items the critical items
     * @param reminderDate the date of the notifications
     */
    fun schedule(items: List<CriticalItem>, reminderDate: LocalDateTime)

    /**
     * cancels the critical notifications
     */
    fun cancel()
}