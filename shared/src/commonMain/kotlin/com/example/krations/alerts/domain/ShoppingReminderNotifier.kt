package com.example.krations.alerts.domain

import kotlinx.datetime.LocalDateTime

/**
 * reminds the user to buy the items on the shopping list
 */
interface ShoppingReminderNotifier {
    /**
     * schedules the shopping reminder
     * @param itemNames the names of the items to buy
     * @param reminderDate the date of the reminder
     */
    fun schedule(itemNames: List<String>, reminderDate: LocalDateTime)

    /**
     * cancels the shopping reminder
     */
    fun cancel()
}