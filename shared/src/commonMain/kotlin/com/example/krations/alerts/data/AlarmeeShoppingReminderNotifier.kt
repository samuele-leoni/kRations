package com.example.krations.alerts.data

import com.example.krations.alerts.domain.SHOPPING_REMINDER_CHANNEL_ID
import com.example.krations.alerts.domain.ShoppingReminderNotifier
import com.tweener.alarmee.AlarmeeService
import com.tweener.alarmee.model.Alarmee
import com.tweener.alarmee.model.AndroidNotificationConfiguration
import com.tweener.alarmee.model.AndroidNotificationPriority
import com.tweener.alarmee.model.IosNotificationConfiguration
import kotlinx.datetime.LocalDateTime

/**
 * schedules and cancels the shopping reminder with Alarmee, there is only one reminder at a time
 */
class AlarmeeShoppingReminderNotifier(private val alarmeeService: AlarmeeService) :
    ShoppingReminderNotifier {
    override fun schedule(itemNames: List<String>, reminderDate: LocalDateTime) = alarmeeService.local.schedule(
        alarmee = Alarmee(
            uuid = REMINDER_UUID,
            notificationTitle = "Shopping reminder",
            notificationBody = itemNames.toNotificationBody(),
            scheduledDateTime = reminderDate,
            androidNotificationConfiguration = AndroidNotificationConfiguration(
                priority = AndroidNotificationPriority.DEFAULT,
                channelId = SHOPPING_REMINDER_CHANNEL_ID
            ),
            iosNotificationConfiguration = IosNotificationConfiguration()
        )
    )

    override fun cancel() = alarmeeService.local.cancel(uuid = REMINDER_UUID)

    private companion object {
        // fixed uuid, so a new reminder replaces the old one
        private const val REMINDER_UUID = "shopping-reminder"
    }
}