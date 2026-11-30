package com.example.krations.alerts.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.example.krations.alerts.domain.CriticalItemsRepository
import com.example.krations.alerts.domain.RescheduleCriticalRemindersUseCase
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.koin.compose.koinInject
import kotlin.time.Clock.System.now

/**
 * reschedules the critical notifications every time the critical items change
 */
@Composable
fun CriticalRemindersEffect() {
    val criticalItemsRepository = koinInject<CriticalItemsRepository>()
    val rescheduleCriticalReminders = koinInject<RescheduleCriticalRemindersUseCase>()

    LaunchedEffect(Unit) {
        criticalItemsRepository.observeItems().collect { items ->
            rescheduleCriticalReminders(
                items,
                now().toLocalDateTime(TimeZone.currentSystemDefault())
            )
        }
    }
}