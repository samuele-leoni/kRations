package com.example.krations.alerts.data

import com.example.krations.alerts.domain.CRITICAL_CHANNEL_ID
import com.example.krations.alerts.domain.CriticalNotifier
import com.example.krations.alerts.domain.model.CriticalItem
import com.example.krations.alerts.domain.model.CriticalReason
import com.tweener.alarmee.AlarmeeService
import com.tweener.alarmee.model.Alarmee
import com.tweener.alarmee.model.AndroidNotificationConfiguration
import com.tweener.alarmee.model.AndroidNotificationPriority
import com.tweener.alarmee.model.IosNotificationConfiguration
import kotlinx.datetime.LocalDateTime

/**
 * critical notifier using alarmee, one notification for each reason
 */
class AlarmeeCriticalNotifier(
    private val alarmeeService: AlarmeeService
) : CriticalNotifier {
    /**
     * schedules a notification for each reason found in the items
     * @param items the critical items
     * @param reminderDate the date of the notifications
     */
    override fun schedule(items: List<CriticalItem>, reminderDate: LocalDateTime) {
        items.groupBy { it.reason }.forEach { (reason, item) ->
            alarmeeService.local.schedule(
                alarmee = Alarmee(
                    uuid = uuid(reason),
                    notificationTitle = when (reason) {
                        CriticalReason.Expired -> "Expired products"
                        CriticalReason.OutOfStock -> "Out of stock products"
                    },
                    notificationBody = buildNotificationBody(item.map { it.productName }),
                    scheduledDateTime = reminderDate,
                    androidNotificationConfiguration = AndroidNotificationConfiguration(
                        priority = AndroidNotificationPriority.HIGH,
                        channelId = CRITICAL_CHANNEL_ID,
                    ),
                    iosNotificationConfiguration = IosNotificationConfiguration(),
                )
            )
        }
    }

    /**
     * cancels the notifications of all the reasons
     */
    override fun cancel() = CriticalReason.entries.forEach { alarmeeService.local.cancel(uuid = uuid(it)) }

    /**
     * builds the body of the notification, one product per line
     * @param productNames the names of the products
     * @return the first MAX_LISTED_ITEMS names and the count of the remaining ones
     */
    private fun buildNotificationBody(productNames: List<String>): String {
        val listedItems = productNames.take(MAX_LISTED_ITEMS)
        val listedItemsString = listedItems.joinToString(separator = "\n") { "- $it" }
        val remainingCount = productNames.size - listedItems.size
        val remainingItemsString = if (remainingCount > 0) "\n...and $remainingCount more" else ""
        return "$listedItemsString$remainingItemsString"
    }

    /**
     * returns the uuid of the notification for the given reason
     * @param reason the critical reason
     * @return the uuid of the notification
     */
    private fun uuid(reason: CriticalReason) = "$DIGEST_UUID-${reason.name}"

    private companion object {
        private const val DIGEST_UUID = "critical-digest"
        private const val MAX_LISTED_ITEMS = 4
    }
}