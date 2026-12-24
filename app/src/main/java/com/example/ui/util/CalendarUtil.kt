package com.example.ui.util

import androidx.compose.runtime.Immutable
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.chrono.HijrahDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoField
import java.time.temporal.ChronoUnit
import java.util.Locale

@Immutable
data class TripleCalendarDate(
    val gregorianDate: LocalDate,
    val isoDate: String,
    val englishWeekday: String,
    val banglaWeekday: String,
    val arabicWeekday: String,
    val englishFormatted: String,          // e.g. "11 November 2026"
    val englishWithWeekday: String,        // e.g. "Wednesday, 11 November 2026"
    val bengaliDay: Int,
    val bengaliMonthName: String,          // e.g. "কার্তিক"
    val bengaliYear: Int,
    val bengaliFormatted: String,          // e.g. "২৬ কার্তিক ১৪৩৩"
    val bengaliWithWeekday: String,        // e.g. "বুধবার, ২৬ কার্তিক ১৪৩৩"
    val hijriDay: Int,
    val hijriMonth: Int,
    val hijriYear: Int,
    val hijriMonthEnglish: String,         // e.g. "Jumada al-Awwal"
    val hijriMonthBangla: String,          // e.g. "জুমাদাল উলা"
    val hijriMonthArabic: String,          // e.g. "جمادى الأولى"
    val hijriEnglishFormatted: String,     // e.g. "30 Jumada al-Awwal 1448"
    val hijriBanglaFormatted: String,      // e.g. "৩০ জুমাদাল উলা ১৪৪৮"
    val hijriArabicFormatted: String       // e.g. "٣٠ جمادى الأولى ١٤٤٨"
)

object CalendarUtil {

    private val englishDateFormatter = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH)
    private val englishFullFormatter = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.ENGLISH)

    private val bengaliCalendarMonths = arrayOf(
        "বৈশাখ",
        "জ্যৈষ্ঠ",
        "আষাঢ়",
        "শ্রাবণ",
        "ভাদ্র",
        "আশ্বিন",
        "কার্তিক",
        "অগ্রহায়ণ",
        "পৌষ",
        "মাঘ",
        "ফাল্গুন",
        "চৈত্র"
    )

    private val hijriMonthsEnglish = arrayOf(
        "Muharram",
        "Safar",
        "Rabi al-Awwal",
        "Rabi al-Thani",
        "Jumada al-Awwal",
        "Jumada al-Thani",
        "Rajab",
        "Sha'ban",
        "Ramadan",
        "Shawwal",
        "Dhu al-Qi'dah",
        "Dhu al-Hijjah"
    )

    private val hijriMonthsBangla = arrayOf(
        "মহররম",
        "সফর",
        "রবিউল আউয়াল",
        "রবিউস সানি",
        "জুমাদাল উলা",
        "জুমাদাস সানি",
        "রজব",
        "শাবান",
        "রমজান",
        "শাওয়াল",
        "জিলকদ",
        "জিলহজ"
    )

    private val hijriMonthsArabic = arrayOf(
        "محرم",
        "صفر",
        "ربيع الأول",
        "ربيع الثاني",
        "جمادى الأولى",
        "جمادى الآخرة",
        "رجب",
        "شعبان",
        "رمضان",
        "شوال",
        "ذو القعدة",
        "ذو الحجة"
    )

    private val banglaWeekdays = mapOf(
        DayOfWeek.SATURDAY to "শনিবার",
        DayOfWeek.SUNDAY to "রবিবার",
        DayOfWeek.MONDAY to "সোমবার",
        DayOfWeek.TUESDAY to "মঙ্গলবার",
        DayOfWeek.WEDNESDAY to "বুধবার",
        DayOfWeek.THURSDAY to "বৃহস্পতিবার",
        DayOfWeek.FRIDAY to "শুক্রবার"
    )

    private val englishWeekdays = mapOf(
        DayOfWeek.SATURDAY to "Saturday",
        DayOfWeek.SUNDAY to "Sunday",
        DayOfWeek.MONDAY to "Monday",
        DayOfWeek.TUESDAY to "Tuesday",
        DayOfWeek.WEDNESDAY to "Wednesday",
        DayOfWeek.THURSDAY to "Thursday",
        DayOfWeek.FRIDAY to "Friday"
    )

    private val arabicWeekdays = mapOf(
        DayOfWeek.SATURDAY to "السبت",
        DayOfWeek.SUNDAY to "الأحد",
        DayOfWeek.MONDAY to "الإثنين",
        DayOfWeek.TUESDAY to "الثلاثاء",
        DayOfWeek.WEDNESDAY to "الأربعاء",
        DayOfWeek.THURSDAY to "الخميس",
        DayOfWeek.FRIDAY to "الجمعة"
    )

    private val arabicIndicDigits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')

    fun toArabicIndic(number: Int): String {
        val str = number.toString()
        val sb = StringBuilder(str.length)
        for (ch in str) {
            if (ch in '0'..'9') {
                sb.append(arabicIndicDigits[ch - '0'])
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun getBanglaWeekday(dayOfWeek: DayOfWeek): String = banglaWeekdays[dayOfWeek] ?: ""

    fun getEnglishWeekday(dayOfWeek: DayOfWeek): String = englishWeekdays[dayOfWeek] ?: ""

    fun getArabicWeekday(dayOfWeek: DayOfWeek): String = arabicWeekdays[dayOfWeek] ?: ""

    /**
     * Converts a Gregorian LocalDate to Revised Bengali Calendar (Bangla Academy 2019).
     * - Pohela Boishakh is fixed on 14 April.
     * - Boishakh to Ashwin: 31 days each.
     * - Kartik to Magh & Chaitra: 30 days each.
     * - Falgun: 30 days (31 days in Gregorian leap years).
     */
    fun toBengaliCalendar(date: LocalDate): Triple<Int, String, Int> {
        val boishakh1ThisYear = LocalDate.of(date.year, 4, 14)
        val startOfBanglaYear: LocalDate
        val banglaYear: Int

        if (!date.isBefore(boishakh1ThisYear)) {
            startOfBanglaYear = boishakh1ThisYear
            banglaYear = date.year - 593
        } else {
            startOfBanglaYear = LocalDate.of(date.year - 1, 4, 14)
            banglaYear = date.year - 594
        }

        // The Gregorian year that contains Feb/Mar of this Bengali year is startOfBanglaYear.year + 1
        val isFalgunLeap = LocalDate.of(startOfBanglaYear.year + 1, 1, 1).isLeapYear
        val monthLengths = intArrayOf(
            31, 31, 31, 31, 31, 31,
            30, 30, 30, 30,
            if (isFalgunLeap) 31 else 30,
            30
        )

        var remainingDays = ChronoUnit.DAYS.between(startOfBanglaYear, date).toInt()
        var monthIndex = 0
        while (monthIndex < 11 && remainingDays >= monthLengths[monthIndex]) {
            remainingDays -= monthLengths[monthIndex]
            monthIndex++
        }
        val banglaDay = remainingDays + 1
        return Triple(banglaDay, bengaliCalendarMonths[monthIndex], banglaYear)
    }

    fun toHijriDate(date: LocalDate, hijriOffsetDays: Int = 0): Triple<Int, Int, Int> {
        val adjusted = date.plusDays(hijriOffsetDays.coerceIn(-2, 2).toLong())
        val hijrah = HijrahDate.from(adjusted)
        val day = hijrah.get(ChronoField.DAY_OF_MONTH)
        val month = hijrah.get(ChronoField.MONTH_OF_YEAR)
        val year = hijrah.get(ChronoField.YEAR)
        return Triple(day, month, year)
    }

    fun getTripleCalendarDate(
        date: LocalDate = LocalDate.now(),
        hijriOffsetDays: Int = 0,
        useBanglaNumerals: Boolean = true
    ): TripleCalendarDate {
        val engWeekday = getEnglishWeekday(date.dayOfWeek)
        val bngWeekday = getBanglaWeekday(date.dayOfWeek)
        val arbWeekday = getArabicWeekday(date.dayOfWeek)

        val englishFormatted = date.format(englishDateFormatter)
        val englishWithWeekday = date.format(englishFullFormatter)

        val (bDay, bMonthName, bYear) = toBengaliCalendar(date)
        val bDayStr = BanglaUtil.toBangla(bDay, useBanglaNumerals)
        val bYearStr = BanglaUtil.toBangla(bYear, useBanglaNumerals)
        val bengaliFormatted = "$bDayStr $bMonthName $bYearStr"
        val bengaliWithWeekday = "$bngWeekday, $bengaliFormatted"

        val (hDay, hMonth, hYear) = toHijriDate(date, hijriOffsetDays)
        val hMonthIndex = (hMonth - 1).coerceIn(0, 11)
        val hMonthEng = hijriMonthsEnglish[hMonthIndex]
        val hMonthBng = hijriMonthsBangla[hMonthIndex]
        val hMonthArb = hijriMonthsArabic[hMonthIndex]

        val hijriEnglishFormatted = "$hDay $hMonthEng $hYear"
        val hijriBanglaFormatted = "${BanglaUtil.toBangla(hDay, useBanglaNumerals)} $hMonthBng ${BanglaUtil.toBangla(hYear, useBanglaNumerals)}"
        val hijriArabicFormatted = "${toArabicIndic(hDay)} $hMonthArb ${toArabicIndic(hYear)}"

        return TripleCalendarDate(
            gregorianDate = date,
            isoDate = date.toString(),
            englishWeekday = engWeekday,
            banglaWeekday = bngWeekday,
            arabicWeekday = arbWeekday,
            englishFormatted = englishFormatted,
            englishWithWeekday = englishWithWeekday,
            bengaliDay = bDay,
            bengaliMonthName = bMonthName,
            bengaliYear = bYear,
            bengaliFormatted = bengaliFormatted,
            bengaliWithWeekday = bengaliWithWeekday,
            hijriDay = hDay,
            hijriMonth = hMonth,
            hijriYear = hYear,
            hijriMonthEnglish = hMonthEng,
            hijriMonthBangla = hMonthBng,
            hijriMonthArabic = hMonthArb,
            hijriEnglishFormatted = hijriEnglishFormatted,
            hijriBanglaFormatted = hijriBanglaFormatted,
            hijriArabicFormatted = hijriArabicFormatted
        )
    }

    /**
     * Returns an indicative upcoming or current waqt label based on local time of day
     * (offline fallback without location permissions).
     */
    fun getIndicativeWaqtLabel(time: LocalTime = LocalTime.now()): String {
        val hour = time.hour
        return when {
            hour < 5 -> "পরবর্তী: ফজর"
            hour < 12 -> "পরবর্তী: যোহর"
            hour < 15 -> "পরবর্তী: আসর"
            hour < 18 -> "পরবর্তী: মাগরিব"
            hour < 20 -> "পরবর্তী: এশা"
            else -> "পরবর্তী: ফজর (আগামীকাল)"
        }
    }
}
