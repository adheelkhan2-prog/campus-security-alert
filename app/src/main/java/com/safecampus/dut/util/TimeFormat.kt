package com.safecampus.dut.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Dates and times are shown the South African way: 18 Dec 2026, 24-hour clock. */
val SA_LOCALE: Locale = Locale.forLanguageTag("en-ZA")

object TimeFormat {
    fun relative(then: Long, now: Long = System.currentTimeMillis()): String {
        val diff = (now - then).coerceAtLeast(0)
        val min = diff / 60_000
        return when {
            min < 1 -> "just now"
            min < 60 -> "$min min ago"
            min < 24 * 60 -> "${min / 60} h ago"
            min < 7 * 24 * 60 -> "${min / (24 * 60)} d ago"
            else -> date(then)
        }
    }

    fun date(t: Long): String = SimpleDateFormat("d MMM yyyy", SA_LOCALE).format(Date(t))
    fun dateTime(t: Long): String = SimpleDateFormat("d MMM, HH:mm", SA_LOCALE).format(Date(t))
    fun time(t: Long): String = SimpleDateFormat("HH:mm", SA_LOCALE).format(Date(t))
}
