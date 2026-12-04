package com.example.krations.alerts.data

import com.example.krations.alerts.domain.LOW_STOCK_CHANNEL_ID
import com.example.krations.alerts.domain.LowStockNotifier
import com.example.krations.alerts.domain.model.LowStockItem
import com.example.krations.core.ui.utils.formatQuantity
import com.tweener.alarmee.AlarmeeService
import com.tweener.alarmee.model.Alarmee
import com.tweener.alarmee.model.AndroidNotificationConfiguration
import com.tweener.alarmee.model.AndroidNotificationPriority
import com.tweener.alarmee.model.IosNotificationConfiguration
import kotlinx.datetime.LocalDateTime

/**
 * low stock notifier using alarmee, one digest notification for all the products, kept under a
 * fixed uuid so the app has a single low stock alarm at a time
 */
class AlarmeeLowStockNotifier(
    private val alarmeeService: AlarmeeService,
) : LowStockNotifier {

    /**
     * schedules the digest, its body lists the products to restock
     * @param items the products to report
     * @param reminderDate when the digest is sent
     */
    override fun schedule(items: List<LowStockItem>, reminderDate: LocalDateTime) {
        alarmeeService.local.schedule(
            alarmee = Alarmee(
                uuid = DIGEST_UUID,
                notificationTitle = "Low stock",
                notificationBody = digestBody(items),
                scheduledDateTime = reminderDate,
                androidNotificationConfiguration = AndroidNotificationConfiguration(
                    priority = AndroidNotificationPriority.DEFAULT,
                    channelId = LOW_STOCK_CHANNEL_ID,
                ),
                iosNotificationConfiguration = IosNotificationConfiguration(),
            )
        )
    }

    /**
     * removes the pending digest, if any
     */
    override fun cancel() {
        alarmeeService.local.cancel(uuid = DIGEST_UUID)
    }

    /**
     * builds the body of the digest, listing at most MAX_LISTED_ITEMS products and counting
     * the ones left out instead of showing them
     * @param items the products to report
     * @return the text of the notification, like "rice (1/5 kg) and 3 more"
     */
    private fun digestBody(items: List<LowStockItem>): String {
        val listed = items.take(MAX_LISTED_ITEMS).joinToString(separator = ", ") { item ->
            "${item.productName} (${item.stock.formatQuantity()}/${item.minQuantity.formatQuantity()} ${item.unit})"
        }
        val hidden = items.size - MAX_LISTED_ITEMS
        return if (hidden > 0) "$listed and $hidden more" else listed
    }

    private companion object {
        // the id of the single low stock alarm, so the app never has two digests waiting
        const val DIGEST_UUID = "low-stock-digest"

        // how many products the digest body names, the ones left out are only counted
        const val MAX_LISTED_ITEMS = 4
    }
}
