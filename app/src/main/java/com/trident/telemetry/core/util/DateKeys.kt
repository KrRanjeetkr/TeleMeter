package com.trident.telemetry.core.util

import java.util.Calendar
import java.util.Locale

/**
 * Centralized day-boundary + date-key helpers so every telemetry source agrees on
 * what "today" means in device-local time.
 */
object DateKeys {

    /** Epoch millis for 00:00:00.000 of the day containing [whenMillis] (device local). */
    fun startOfDayMillis(whenMillis: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = whenMillis
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    /** Epoch millis for 00:00 of the day that is [daysAgo] days before [whenMillis]. */
    fun startOfDayMillisDaysAgo(daysAgo: Int, whenMillis: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = startOfDayMillis(whenMillis)
        cal.add(Calendar.DAY_OF_YEAR, -daysAgo)
        return cal.timeInMillis
    }

    /** YYYY-MM-DD key for the day containing [whenMillis]. */
    fun dateKey(whenMillis: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance()
        cal.timeInMillis = whenMillis
        return String.format(
            Locale.US,
            "%04d-%02d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    /** YYYY-MM-DD key for [daysAgo] days before today. */
    fun dateKeyDaysAgo(daysAgo: Int): String =
        dateKey(startOfDayMillisDaysAgo(daysAgo))

    /** Hour-of-day (0..23) for [whenMillis]. */
    fun hourOfDay(whenMillis: Long): Int {
        val cal = Calendar.getInstance()
        cal.timeInMillis = whenMillis
        return cal.get(Calendar.HOUR_OF_DAY)
    }
}
