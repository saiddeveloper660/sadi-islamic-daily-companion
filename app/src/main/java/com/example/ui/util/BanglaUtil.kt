package com.example.ui.util

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

object BanglaUtil {
    private val englishToBanglaDigits = mapOf(
        '0' to '০', '1' to '১', '2' to '২', '3' to '৩', '4' to '৪',
        '5' to '৫', '6' to '৬', '7' to '৭', '8' to '৮', '9' to '৯'
    )

    fun toBangla(number: Any?, useBanglaDigits: Boolean = true): String {
        if (number == null) return ""
        val str = number.toString()
        if (!useBanglaDigits) return str
        val builder = StringBuilder(str.length)
        for (ch in str) {
            builder.append(englishToBanglaDigits[ch] ?: ch)
        }
        return builder.toString()
    }

    private val banglaMonths = arrayOf(
        "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
        "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর"
    )

    private val banglaDaysOfWeek = mapOf(
        java.time.DayOfWeek.SATURDAY to "শনিবার",
        java.time.DayOfWeek.SUNDAY to "রবিবার",
        java.time.DayOfWeek.MONDAY to "সোমবার",
        java.time.DayOfWeek.TUESDAY to "মঙ্গলবার",
        java.time.DayOfWeek.WEDNESDAY to "বুধবার",
        java.time.DayOfWeek.THURSDAY to "বৃহস্পতিবার",
        java.time.DayOfWeek.FRIDAY to "শুক্রবার"
    )

    fun formatBengaliDate(date: LocalDate, useBanglaDigits: Boolean = true): String {
        val day = toBangla(date.dayOfMonth, useBanglaDigits)
        val month = banglaMonths[date.monthValue - 1]
        val year = toBangla(date.year, useBanglaDigits)
        val dayName = banglaDaysOfWeek[date.dayOfWeek] ?: ""
        return "$dayName, $day $month $year"
    }

    fun formatBengaliDateShort(date: LocalDate, useBanglaDigits: Boolean = true): String {
        val day = toBangla(date.dayOfMonth, useBanglaDigits)
        val month = banglaMonths[date.monthValue - 1]
        return "$day $month"
    }

    fun parseDate(dateStr: String): LocalDate {
        return try {
            LocalDate.parse(dateStr, DateTimeFormatter.ISO_LOCAL_DATE)
        } catch (e: Exception) {
            LocalDate.now()
        }
    }

    fun todayDateString(): String = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)

    fun formatTimestamp(timestampMs: Long, useBanglaDigits: Boolean = true): String {
        if (timestampMs <= 0) return "—"
        val instant = java.time.Instant.ofEpochMilli(timestampMs)
        val localDateTime = java.time.LocalDateTime.ofInstant(instant, java.time.ZoneId.systemDefault())
        val datePart = formatBengaliDateShort(localDateTime.toLocalDate(), useBanglaDigits)
        val hour = localDateTime.hour
        val min = localDateTime.minute
        val amPm = if (hour < 12) "সকাল" else if (hour < 16) "দুপুর" else if (hour < 19) "বিকাল" else "রাত"
        val hour12 = if (hour % 12 == 0) 12 else hour % 12
        val minStr = if (min < 10) "0$min" else "$min"
        return "$datePart, $amPm ${toBangla(hour12, useBanglaDigits)}:${toBangla(minStr, useBanglaDigits)}"
    }
}
