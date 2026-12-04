package com.example.krations.alerts.domain

import com.example.krations.alerts.domain.model.ExpiringItem
import kotlinx.datetime.LocalDateTime

/**
 * reschedules the expiration notifications every time the batches change
 */
class RescheduleExpirationRemindersUseCase(
    private val notifier: ExpirationNotifier,
) {
    /**
     * cancels the notifications of the removed batches and of the current ones, then schedules
     * again the current ones, starting from the closest date
     * @param items the current expiring items
     * @param now the current date and time
     * @param removedBatchIds the ids of the batches that are not there anymore
     */
    operator fun invoke(
        items: List<ExpiringItem>,
        now: LocalDateTime,
        removedBatchIds: Set<String> = emptySet(),
    ) {
        removedBatchIds.forEach { notifier.cancel(it) }
        items.forEach { notifier.cancel(it.batchId) }

        items
            .mapNotNull { item ->
                ExpirationRules.reminderDate(item.expirationDate, now, item.expiryAlertDays)
                    ?.let { expirationReminderDate -> item to expirationReminderDate }
            }
            .sortedBy { (_, expirationReminderDate) -> expirationReminderDate }
            .take(MAX_SCHEDULED)
            .forEach { (item, expirationReminderDate) ->
                notifier.schedule(item, expirationReminderDate)
            }
    }

    private companion object {
        // iOS keeps at most 64 pending notifications for each app
        const val MAX_SCHEDULED = 64
    }
}