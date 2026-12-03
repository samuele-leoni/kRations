package com.example.krations.alerts.domain

import com.example.krations.alerts.domain.model.LowStockItem
import kotlinx.datetime.LocalDateTime

class RescheduleLowStockRemindersUseCase(
    private val notifier: LowStockNotifier,
) {

    /**
     * replaces the pending digest with the one for the current products, so the notification
     * always reports the latest stock
     * @param items the products that need restocking right now
     * @param now the current date and time
     */
    operator fun invoke(items: List<LowStockItem>, now: LocalDateTime) {
        notifier.cancel()
        if (items.isEmpty()) return

        notifier.schedule(items, LowStockRules.reminderDate(now))
    }
}
