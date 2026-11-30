package com.example.krations.alerts.domain

import com.example.krations.alerts.domain.model.CriticalItem
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes

/**
 * reschedules the critical notifications
 */
class RescheduleCriticalRemindersUseCase(private val notifier: CriticalNotifier) {
    /**
     * cancels the old notifications and schedules the new ones at the next REMINDER_TIME
     * @param items the critical items
     * @param now the current date and time
     */
    operator fun invoke(
        items: List<CriticalItem>,
        now: LocalDateTime,
    ) {
        val reminderDate = (Clock.System.now() + 1.minutes).toLocalDateTime(TimeZone.currentSystemDefault())
        notifier.cancel()
        items.takeIf { it.isNotEmpty() }?.let { notifier.schedule(it, reminderDate) }
    }
}