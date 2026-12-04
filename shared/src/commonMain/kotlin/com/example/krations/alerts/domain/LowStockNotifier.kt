package com.example.krations.alerts.domain

import com.example.krations.alerts.domain.model.LowStockItem
import kotlinx.datetime.LocalDateTime

interface LowStockNotifier {

    /**
     * schedules one digest notification for all the products that need restocking
     * @param items the products to report
     * @param reminderDate when the digest is sent
     */
    fun schedule(items: List<LowStockItem>, reminderDate: LocalDateTime)

    /**
     * removes the pending digest, if any
     */
    fun cancel()
}
