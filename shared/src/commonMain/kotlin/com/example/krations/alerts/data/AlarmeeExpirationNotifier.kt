package com.example.krations.alerts.data

import com.example.krations.alerts.domain.EXPIRATION_CHANNEL_ID
import com.example.krations.alerts.domain.ExpirationNotifier
import com.example.krations.alerts.domain.model.ExpiringItem
import com.tweener.alarmee.AlarmeeService
import com.tweener.alarmee.model.Alarmee
import com.tweener.alarmee.model.AndroidNotificationConfiguration
import com.tweener.alarmee.model.AndroidNotificationPriority
import com.tweener.alarmee.model.IosNotificationConfiguration
import kotlinx.datetime.LocalDateTime

/**
 * schedules and cancels the expiration notifications with Alarmee, one for each batch
 */
class AlarmeeExpirationNotifier(
    private val alarmeeService: AlarmeeService,
) : ExpirationNotifier {

    /**
     * schedules the notification of the batch, using the batch id as uuid
     * @param item the expiring item
     * @param expirationReminderDate the date of the notification
     */
    override fun schedule(item: ExpiringItem, expirationReminderDate: LocalDateTime) {
        alarmeeService.local.schedule(
            alarmee = Alarmee(
                uuid = item.batchId,
                notificationTitle = "Expiring soon",
                notificationBody = "${item.productName} expires on ${item.expirationDate}",
                scheduledDateTime = expirationReminderDate,
                androidNotificationConfiguration = AndroidNotificationConfiguration(
                    priority = AndroidNotificationPriority.DEFAULT,
                    channelId = EXPIRATION_CHANNEL_ID,
                ),
                iosNotificationConfiguration = IosNotificationConfiguration(),
            )
        )
    }

    override fun cancel(batchId: String) {
        alarmeeService.local.cancel(uuid = batchId)
    }
}