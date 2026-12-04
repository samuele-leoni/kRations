package com.example.krations.alerts.domain

import com.example.krations.alerts.domain.model.ExpiringItem
import kotlinx.datetime.LocalDateTime

/**
 * notifies the user about the batches that are expiring
 */
interface ExpirationNotifier {
    /**
     * schedules the expiration notification of the batch
     * @param item the expiring item
     * @param expirationReminderDate the date of the notification
     */
    fun schedule(item: ExpiringItem, expirationReminderDate: LocalDateTime)

    /**
     * cancels the expiration notification of the batch
     * @param batchId the id of the batch
     */
    fun cancel(batchId: String)
}