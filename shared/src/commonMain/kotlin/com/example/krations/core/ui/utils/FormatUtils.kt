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