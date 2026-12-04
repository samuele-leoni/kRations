package com.example.krations.alerts.domain

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.plus

object LowStockRules {

    /**
     * returns when the low stock digest is sent
     * @param now the current date and time
     * @return today at REMINDER_TIME if it is not passed yet, tomorrow at REMINDER_TIME otherwise
     */
    fun reminderDate(now: LocalDateTime): LocalDateTime {
        val todaySlot = LocalDateTime(now.date, ExpirationRules.REMINDER_TIME)
        return if (todaySlot > now) todaySlot
        else LocalDateTime(now.date.plus(1, DateTimeUnit.DAY), ExpirationRules.REMINDER_TIME)
    }
}
