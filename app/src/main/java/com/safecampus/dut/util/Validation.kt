package com.safecampus.dut.util

object Validation {
    private val EMAIL = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    private val SA_PHONE = Regex("^(\\+27|0)[1-9][0-9]{8}$")

    fun email(value: String): String? = when {
        value.isBlank() -> "Enter your email address"
        !EMAIL.matches(value.trim()) -> "Enter a valid email address"
        else -> null
    }

    fun password(value: String): String? = when {
        value.length < 8 -> "Use at least 8 characters"
        value.none { it.isUpperCase() } -> "Add an uppercase letter"
        value.none { it.isLowerCase() } -> "Add a lowercase letter"
        value.none { it.isDigit() } -> "Add a number"
        else -> null
    }

    /** 0 to 4: how strong a password looks, for the strength bar on the sign-up form. */
    fun passwordStrength(value: String): Int {
        if (value.isEmpty()) return 0
        var score = 0
        if (value.length >= 8) score++
        if (value.length >= 12) score++
        if (value.any { it.isUpperCase() } && value.any { it.isLowerCase() }) score++
        if (value.any { it.isDigit() }) score++
        if (value.any { !it.isLetterOrDigit() }) score++
        return score.coerceAtMost(4)
    }

    fun normalisePhone(value: String): String = value.filter { it.isDigit() || it == '+' }

    fun phone(value: String): String? = when {
        value.isBlank() -> "Enter a phone number"
        !SA_PHONE.matches(normalisePhone(value)) -> "Enter a South African number, e.g. 0821234567"
        else -> null
    }

    fun name(value: String): String? = when {
        value.trim().length < 2 -> "Enter your full name"
        else -> null
    }

    /** DUT student numbers are 8 digits; staff numbers vary, so staff may use 5 to 10 digits. */
    fun studentNumber(value: String, staff: Boolean): String? {
        val v = value.trim()
        return when {
            v.isEmpty() -> if (staff) "Enter your staff number" else "Enter your student number"
            !v.all { it.isDigit() } -> "Use digits only"
            !staff && v.length != 8 -> "Student numbers have 8 digits"
            staff && v.length !in 5..10 -> "Staff numbers have 5 to 10 digits"
            else -> null
        }
    }
}
