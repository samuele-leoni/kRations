package com.example.krations.alerts.domain

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/**
 * rules for the expiration alerts, to know when an item is expiring, expired or needs
 * replacement and when its reminder is sent
 */
object ExpirationRules {
    /**
     * the time of the day when the reminders are sent, used also by LowStockRules
     */
    val REMINDER_TIME = LocalTime(9, 0)

    /**
     * returns the date of the reminder, without checking if it is already passed
     * @param expiration the expiration date
     * @param expiryAlertDays the number of days before expiration to alert
     * @return the expiration date minus expiryAlertDays, at REMINDER_TIME
     */
    fun reminderDate(expiration: LocalDate, expiryAlertDays: Int): LocalDateTime =
        LocalDateTime(expiration.minus(expiryAlertDays, DateTimeUnit.DAY), REMINDER_TIME)

    /**
     * check if the current item is expiring
     * @param expiration the expiration date
     * @param today the current date
     * @param expiryAlertDays the number of days before expiration to alert
     * @return true if the item is expiring soon, false otherwise
     */
    fun isExpiringSoon(expiration: LocalDate, today: LocalDate, expiryAlertDays: Int): Boolean =
        expiration >= today && expiration <= today.plus(expiryAlertDays, DateTimeUnit.DAY)

    /**
     * check if the item is expired
     * @param expiration the expiration date
     * @param date the date to check
     * @return true if the item is expired, false otherwise
     */
    fun isExpired(expiration: LocalDate, date: LocalDate): Boolean = expiration < date

    /**
     * check if the current product is expiring within the expiryAlertDays or if it is
     * already expired
     * @param expiration the expiration date
     * @param today the current date
     * @param expiryAlertDays the number of days before expiration to alert
     * @return true if the item needs replacement, false otherwise
     */
    fun needsReplacement(expiration: LocalDate, today: LocalDate, expiryAlertDays: Int): Boolean =
        expiration <= today.plus(expiryAlertDays, DateTimeUnit.DAY)

    /**
     * returns the date to be used to schedule the reminder
     * @param expiration the expiration date
     * @param now the current date and time
     * @param expiryAlertDays the number of days before expiration to alert
     * @return the date to be used to schedule the reminder, or null if the item is already
     * expired or if there is no reminder time left before the expiration
     */
    fun reminderDate(expiration: LocalDate, now: LocalDateTime, expiryAlertDays: Int): LocalDateTime? =
        if (expiration < now.date) null
        else reminderDate(expiration, expiryAlertDays).takeIf { it > now }
            ?: nextReminderSlot(now).takeIf { it.date <= expiration }

    /**
     * returns the next REMINDER_TIME after now,
     * today if it is not passed yet, tomorrow otherwise
     * @param now the current date and time
     * @return the next date and time when a reminder can be scheduled
     */
    private fun nextReminderSlot(now: LocalDateTime): LocalDateTime =
        LocalDateTime(now.date, REMINDER_TIME).takeIf { it > now }
            ?: LocalDateTime(now.date.plus(1, DateTimeUnit.DAY), REMINDER_TIME)
}