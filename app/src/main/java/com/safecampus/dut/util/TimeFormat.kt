package com.safecampus.dut.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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

    fun date(t: Long): String = SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(Date(t))
    fun dateTime(t: Long): String = SimpleDateFormat("d MMM, HH:mm", Locale.getDefault()).format(Date(t))
    fun time(t: Long): String = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(t))
}
