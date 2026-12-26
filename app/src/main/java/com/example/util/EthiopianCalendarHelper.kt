package com.example.util

import java.util.Calendar

/**
 * Exact Julian Day Number (JDN) conversion between Gregorian and Ethiopian calendars.
 * Handles all 13 Ethiopian months (12 × 30 days + Pagume 5 or 6 days on leap years).
 */
data class EthiopianDate(
    val year: Int,
    val month: Int, // 1..13
    val day: Int,   // 1..30 (or 1..5/6 for Pagume)
) {
    fun formatted(includeSuffix: Boolean = true): String {
        val dd = day.toString().padStart(2, '0')
        val mm = month.toString().padStart(2, '0')
        return if (includeSuffix) "$dd/$mm/$year ዓ.ም." else "$dd/$mm/$year"
    }

    fun displayWithMonthName(): String =
        "${EthiopianCalendarHelper.monthNameAmharic(month)} $day, $year ዓ.ም."
}

object EthiopianCalendarHelper {
    private const val ETHIOPIC_EPOCH_JDN = 1723856L

    val AMHARIC_MONTHS: List<String> = listOf(
        "መስከረም", "ጥቅምት", "ኅዳር", "ታኅሣሥ", "ጥር", "የካቲት",
        "መጋቢት", "ሚያዝያ", "ግንቦት", "ሰኔ", "ሐምሌ", "ነሐሴ", "ጳጉሜ",
    )

    val ENGLISH_MONTHS: List<String> = listOf(
        "Meskerem", "Tikimt", "Hidar", "Tahsas", "Tir", "Yekatit",
        "Megabit", "Miazia", "Ginbot", "Sene", "Hamle", "Nehase", "Pagume",
    )

    fun monthNameAmharic(month: Int): String =
        AMHARIC_MONTHS.getOrElse((month - 1).coerceIn(0, 12)) { "መስከረም" }

    fun monthNameEnglish(month: Int): String =
        ENGLISH_MONTHS.getOrElse((month - 1).coerceIn(0, 12)) { "Meskerem" }

    fun isEthiopianLeapYear(ethYear: Int): Boolean =
        Math.floorMod(ethYear, 4) == 3

    fun daysInMonth(ethYear: Int, month: Int): Int = when {
        month in 1..12 -> 30
        month == 13 -> if (isEthiopianLeapYear(ethYear)) 6 else 5
        else -> 30
    }

    fun todayEthiopian(): EthiopianDate {
        val cal = Calendar.getInstance()
        return fromGregorian(
            year = cal.get(Calendar.YEAR),
            month1Based = cal.get(Calendar.MONTH) + 1,
            day = cal.get(Calendar.DAY_OF_MONTH),
        )
    }

    fun fromGregorian(year: Int, month1Based: Int, day: Int): EthiopianDate {
        val jdn = gregorianToJdn(year, month1Based, day)
        return jdnToEthiopian(jdn)
    }

    fun toGregorian(ethDate: EthiopianDate): Triple<Int, Int, Int> {
        val jdn = ethiopianToJdn(ethDate.year, ethDate.month, ethDate.day)
        return jdnToGregorian(jdn)
    }

    fun toEpochMillis(ethDate: EthiopianDate, hour24: Int = 9, minute: Int = 0): Long {
        val (gYear, gMonth, gDay) = toGregorian(ethDate)
        return Calendar.getInstance().apply {
            set(Calendar.YEAR, gYear)
            set(Calendar.MONTH, gMonth - 1)
            set(Calendar.DAY_OF_MONTH, gDay)
            set(Calendar.HOUR_OF_DAY, hour24.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun parseEthiopianDate(raw: String): EthiopianDate? {
        val match = Regex("(\\d{1,2})[/\\-.](\\d{1,2})[/\\-.](\\d{4})").find(raw.trim()) ?: return null
        val d = match.groupValues[1].toIntOrNull() ?: return null
        val m = match.groupValues[2].toIntOrNull() ?: return null
        val y = match.groupValues[3].toIntOrNull() ?: return null
        if (m !in 1..13) return null
        val maxDay = daysInMonth(y, m)
        if (d !in 1..maxDay) return null
        return EthiopianDate(year = y, month = m, day = d)
    }

    internal fun gregorianToJdn(year: Int, month: Int, day: Int): Long {
        val a = (14 - month) / 12
        val y = year + 4800 - a
        val m = month + 12 * a - 3
        return day.toLong() +
            ((153L * m + 2L) / 5L) +
            365L * y +
            (y / 4L) -
            (y / 100L) +
            (y / 400L) -
            32045L
    }

    internal fun jdnToGregorian(jdn: Long): Triple<Int, Int, Int> {
        val a = jdn + 32044L
        val b = (4L * a + 3L) / 146097L
        val c = a - (146097L * b) / 4L
        val d = (4L * c + 3L) / 1461L
        val e = c - (1461L * d) / 4L
        val m = (5L * e + 2L) / 153L
        val day = (e - (153L * m + 2L) / 5L + 1L).toInt()
        val month = (m + 3L - 12L * (m / 10L)).toInt()
        val year = (100L * b + d - 4800L + (m / 10L)).toInt()
        return Triple(year, month, day)
    }

    internal fun ethiopianToJdn(year: Int, month: Int, day: Int): Long {
        return ETHIOPIC_EPOCH_JDN +
            365L +
            365L * (year.toLong() - 1L) +
            (year.toLong() / 4L) +
            30L * (month.toLong() - 1L) +
            day.toLong() - 1L
    }

    internal fun jdnToEthiopian(jdn: Long): EthiopianDate {
        val r = Math.floorMod(jdn - ETHIOPIC_EPOCH_JDN, 1461L)
        val n = Math.floorMod(r, 365L) + 365L * (r / 1460L)
        val year = (4L * Math.floorDiv(jdn - ETHIOPIC_EPOCH_JDN, 1461L) +
            (r / 365L) - (r / 1460L)).toInt()
        val month = (n / 30L + 1L).toInt()
        val day = (Math.floorMod(n, 30L) + 1L).toInt()
        return EthiopianDate(year = year, month = month, day = day)
    }
}
