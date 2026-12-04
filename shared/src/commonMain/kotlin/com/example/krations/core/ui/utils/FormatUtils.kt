package com.example.krations.core.ui.utils

import kotlinx.datetime.LocalDate
import kotlin.math.round
import kotlin.time.Duration.Companion.milliseconds

internal fun Double.formatQuantity(): String {
    val rounded = toTwoDecimals()
    return if (rounded % 1.0 == 0.0) rounded.toLong().toString() else rounded.toString()
}

internal fun Double.toTwoDecimals(): Double = round(this * 100) / 100

/**
 * converts the date picker millis to an iso date
 * @return the date in the yyyy-mm-dd format
 */
internal fun Long.formatDate(): String =
    LocalDate.fromEpochDays(milliseconds.inWholeDays.toInt()).toString()

internal fun String.formatExpirationLabel(): String {
    val parts = split("-")
    if (parts.size != 3) return "Exp. $this"
    val month = parts[1].toIntOrNull()?.let { MONTH_NAMES.getOrNull(it - 1) } ?: return "Exp. $this"
    return "Exp. $month ${parts[2].toIntOrNull() ?: "??"}, ${parts[0]}"
}

private val MONTH_NAMES = listOf(
    "Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec",
)