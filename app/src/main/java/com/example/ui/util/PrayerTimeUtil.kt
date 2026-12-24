package com.example.ui.util

import androidx.compose.runtime.Immutable
import com.example.data.local.PrayerType
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan

@Immutable
data class PrayerSlotInfo(
    val prayerType: PrayerType,
    val labelBangla: String,
    val labelEnglish: String,
    val startTime: LocalTime,
    val endTime: LocalTime,
    val formattedStart: String,
    val formattedEnd: String,
    val isCurrent: Boolean,
    val isPassed: Boolean,
    val remainingPercent: Int, // 100 = upcoming full, 1..99 = active remaining %, 0 = passed
    val remainingDurationText: String
)

@Immutable
data class DailySolarAndPrayerSchedule(
    val date: LocalDate,
    val cityName: String,
    val sunrise: LocalTime,
    val sunset: LocalTime,
    val solarNoon: LocalTime,
    val sehriEnd: LocalTime,
    val iftarTime: LocalTime,
    val isDaytime: Boolean,
    val sunProgressFraction: Float, // 0f at sunrise, 1f at sunset
    val moonProgressFraction: Float = 0.5f, // 0f at sunset, 1f at sunrise
    val sunElevationLabel: String,
    val currentPrayer: PrayerType?,
    val nextPrayer: PrayerType,
    val nextPrayerTime: LocalTime,
    val activeRemainingMinutes: Long,
    val activeRemainingPercent: Int,
    val activeCountdownFormatted: String,
    val slots: List<PrayerSlotInfo>
)

@Immutable
data class CityPreset(
    val id: String,
    val nameBangla: String,
    val nameEnglish: String,
    val latitude: Double,
    val longitude: Double,
    val timeZoneId: String = "Asia/Dhaka"
)

object PrayerTimeUtil {

    val cityPresets = listOf(
        CityPreset("dhaka", "ঢাকা, বাংলাদেশ", "Dhaka, Bangladesh", 23.8103, 90.4125, "Asia/Dhaka"),
        CityPreset("chattogram", "চট্টগ্রাম, বাংলাদেশ", "Chattogram, Bangladesh", 22.3569, 91.7832, "Asia/Dhaka"),
        CityPreset("sylhet", "সিলেট, বাংলাদেশ", "Sylhet, Bangladesh", 24.8949, 91.8687, "Asia/Dhaka"),
        CityPreset("rajshahi", "রাজশাহী, বাংলাদেশ", "Rajshahi, Bangladesh", 24.3745, 88.6042, "Asia/Dhaka"),
        CityPreset("khulna", "খুলনা, বাংলাদেশ", "Khulna, Bangladesh", 22.8456, 89.5403, "Asia/Dhaka"),
        CityPreset("barishal", "বরিশাল, বাংলাদেশ", "Barishal, Bangladesh", 22.7010, 90.3535, "Asia/Dhaka"),
        CityPreset("rangpur", "রংপুর, বাংলাদেশ", "Rangpur, Bangladesh", 25.7439, 89.2752, "Asia/Dhaka"),
        CityPreset("mymensingh", "ময়মনসিংহ, বাংলাদেশ", "Mymensingh, Bangladesh", 24.7471, 90.4203, "Asia/Dhaka"),
        CityPreset("makkah", "মক্কা, সৌদি আরব", "Makkah, Saudi Arabia", 21.4225, 39.8262, "Asia/Riyadh"),
        CityPreset("madinah", "মদিনা, সৌদি আরব", "Madinah, Saudi Arabia", 24.4672, 39.6112, "Asia/Riyadh"),
        CityPreset("london", "লন্ডন, যুক্তরাজ্য", "London, UK", 51.5072, -0.1276, "Europe/London"),
        CityPreset("new_york", "নিউ ইয়র্ক, যুক্তরাষ্ট্র", "New York, USA", 40.7128, -74.0060, "America/New_York")
    )

    private fun resolveEffectiveZoneId(
        latitude: Double,
        longitude: Double,
        explicitZoneId: ZoneId?
    ): ZoneId {
        if (explicitZoneId != null) return explicitZoneId
        val matchedPreset = cityPresets.firstOrNull {
            abs(it.latitude - latitude) < 0.05 && abs(it.longitude - longitude) < 0.05
        }
        if (matchedPreset != null) {
            return runCatching { ZoneId.of(matchedPreset.timeZoneId) }.getOrDefault(ZoneId.systemDefault())
        }
        val sysZone = ZoneId.systemDefault()
        val sysOffsetHours = ZonedDateTime.now(sysZone).offset.totalSeconds / 3600.0
        val approxSolarOffset = (longitude / 15.0).roundToInt()
        return if (abs(approxSolarOffset - sysOffsetHours) > 2.5) {
            ZoneOffset.ofHours(approxSolarOffset.coerceIn(-12, 14))
        } else {
            sysZone
        }
    }

    fun computeSchedule(
        now: LocalDateTime = LocalDateTime.now(),
        latitude: Double = 23.8103,
        longitude: Double = 90.4125,
        cityName: String = "ঢাকা, বাংলাদেশ",
        useHanafiAsr: Boolean = true,
        useBanglaNumerals: Boolean = true,
        zoneId: ZoneId? = null
    ): DailySolarAndPrayerSchedule {
        val date = now.toLocalDate()
        val effectiveZone = resolveEffectiveZoneId(latitude, longitude, zoneId)
        val timeZoneOffsetHours = ZonedDateTime.of(date, LocalTime.NOON, effectiveZone).offset.totalSeconds / 3600.0

        val jd = julianDate(date.year, date.monthValue, date.dayOfMonth) - longitude / (15.0 * 24.0)
        val fajrHours = computeSunTime(jd, latitude, longitude, timeZoneOffsetHours, 18.0, isMorning = true)
        val sunriseHours = computeSunTime(jd, latitude, longitude, timeZoneOffsetHours, 0.833, isMorning = true)
        val dhuhrHours = computeDhuhr(jd, longitude, timeZoneOffsetHours)
        val asrShadowFactor = if (useHanafiAsr) 2.0 else 1.0
        val asrHours = computeAsrTime(jd, latitude, longitude, timeZoneOffsetHours, asrShadowFactor)
        val sunsetHours = computeSunTime(jd, latitude, longitude, timeZoneOffsetHours, 0.833, isMorning = false)
        val maghribHours = sunsetHours + (2.0 / 60.0) // +2m ihtiyat safety margin
        val ishaHours = computeSunTime(jd, latitude, longitude, timeZoneOffsetHours, 18.0, isMorning = false)

        val fajr = hoursToLocalTime(fajrHours)
        val sunrise = hoursToLocalTime(sunriseHours)
        val dhuhr = hoursToLocalTime(dhuhrHours + (2.0 / 60.0))
        val asr = hoursToLocalTime(asrHours)
        val sunset = hoursToLocalTime(sunsetHours)
        val maghrib = hoursToLocalTime(maghribHours)
        val isha = hoursToLocalTime(ishaHours)
        val sehriEnd = fajr.minusMinutes(5)

        val currentTime = now.toLocalTime()

        // Solar arc progress from Sunrise to Sunset
        val sunriseMin = sunrise.toSecondOfDay()
        val sunsetMin = sunset.toSecondOfDay()
        val nowSec = currentTime.toSecondOfDay()
        val isDaytime = nowSec in sunriseMin..sunsetMin
        val sunProgressFraction = if (sunsetMin > sunriseMin) {
            when {
                nowSec < sunriseMin -> 0f
                nowSec > sunsetMin -> 1f
                else -> (nowSec - sunriseMin).toFloat() / (sunsetMin - sunriseMin).toFloat()
            }
        } else 0.5f

        val nightTotalSecs = ((86400 - sunsetMin) + sunriseMin).coerceAtLeast(3600)
        val moonProgressFraction = if (!isDaytime) {
            val elapsedNight = if (nowSec > sunsetMin) (nowSec - sunsetMin) else (86400 - sunsetMin + nowSec)
            (elapsedNight.toFloat() / nightTotalSecs.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }

        val sunElevationLabel = when {
            nowSec < sunriseMin -> "ভোর / সূর্যোদয়ের অপেক্ষায়"
            sunProgressFraction < 0.25f -> "পূর্বাহ্ণ • সকালের সূর্য"
            sunProgressFraction < 0.58f -> "মধ্যাহ্ন • শীর্ষ সূর্য"
            sunProgressFraction < 0.88f -> "অপরাহ্ণ • পশ্চিম আকাশে সূর্য"
            nowSec <= sunsetMin -> "গোধূলি • সূর্যাস্তের নিকটবর্তী"
            else -> "রাত্রিকাল • সূর্য অস্তমিত"
        }

        // Define prayer windows
        val fajrStart = fajr
        val fajrEnd = sunrise
        val dhuhrStart = dhuhr
        val dhuhrEnd = asr
        val asrStart = asr
        val asrEnd = sunset
        val maghribStart = maghrib
        val maghribEnd = isha
        val ishaStart = isha
        val ishaEnd = fajr

        data class WindowDef(
            val type: PrayerType,
            val labelEn: String,
            val start: LocalTime,
            val end: LocalTime,
            val crossesMidnight: Boolean = false
        )

        val windows = listOf(
            WindowDef(PrayerType.FAJR, "Fajr", fajrStart, fajrEnd),
            WindowDef(PrayerType.DHUHR, "Dhuhr", dhuhrStart, dhuhrEnd),
            WindowDef(PrayerType.ASR, "Asr", asrStart, asrEnd),
            WindowDef(PrayerType.MAGHRIB, "Maghrib", maghribStart, maghribEnd),
            WindowDef(PrayerType.ISHA, "Isha", ishaStart, ishaEnd, crossesMidnight = true)
        )

        var activePrayer: PrayerType? = null
        var nextPrayer = PrayerType.FAJR
        var nextPrayerTime = fajr
        var activeRemainingMinutes = 0L
        var activeRemainingPercent = 100

        val slots = windows.map { w ->
            val startSec = w.start.toSecondOfDay()
            val endSec = w.end.toSecondOfDay()
            val isActive: Boolean
            val isPassed: Boolean
            val totalSecs: Int
            val remSecs: Int

            if (!w.crossesMidnight) {
                isActive = nowSec in startSec until endSec
                isPassed = nowSec >= endSec
                totalSecs = (endSec - startSec).coerceAtLeast(60)
                remSecs = when {
                    isActive -> (endSec - nowSec).coerceAtLeast(0)
                    isPassed -> 0
                    else -> totalSecs
                }
            } else {
                // Isha: from ishaStart -> 24:00 OR 00:00 -> fajrStart
                isActive = nowSec >= startSec || nowSec < endSec
                isPassed = !isActive && nowSec >= endSec && nowSec < startSec
                totalSecs = ((86400 - startSec) + endSec).coerceAtLeast(60)
                remSecs = when {
                    nowSec >= startSec -> (86400 - nowSec) + endSec
                    nowSec < endSec -> endSec - nowSec
                    else -> totalSecs
                }
            }

            val pct = when {
                isPassed -> 0
                isActive -> ((remSecs * 100.0) / totalSecs.toDouble()).toInt().coerceIn(1, 100)
                else -> 100
            }

            if (isActive) {
                activePrayer = w.type
                activeRemainingMinutes = (remSecs / 60L).coerceAtLeast(0L)
                activeRemainingPercent = pct
            }

            val remText = when {
                isPassed -> "সময় শেষ"
                isActive -> "${formatDurationShort(remSecs.toLong(), useBanglaNumerals)} বাকি (${BanglaUtil.toBangla(pct, useBanglaNumerals)}%)"
                else -> {
                    val waitSecs = if (startSec > nowSec) startSec - nowSec else (86400 - nowSec) + startSec
                    "${formatDurationShort(waitSecs.toLong(), useBanglaNumerals)} পর শুরু"
                }
            }

            PrayerSlotInfo(
                prayerType = w.type,
                labelBangla = w.type.banglaName,
                labelEnglish = w.labelEn,
                startTime = w.start,
                endTime = w.end,
                formattedStart = formatTime12Hour(w.start, useBanglaNumerals),
                formattedEnd = formatTime12Hour(w.end, useBanglaNumerals),
                isCurrent = isActive,
                isPassed = isPassed,
                remainingPercent = pct,
                remainingDurationText = remText
            )
        }

        // Determine next upcoming prayer
        when {
            currentTime.isBefore(fajr) -> {
                nextPrayer = PrayerType.FAJR
                nextPrayerTime = fajr
            }
            currentTime.isBefore(dhuhr) -> {
                nextPrayer = PrayerType.DHUHR
                nextPrayerTime = dhuhr
            }
            currentTime.isBefore(asr) -> {
                nextPrayer = PrayerType.ASR
                nextPrayerTime = asr
            }
            currentTime.isBefore(maghrib) -> {
                nextPrayer = PrayerType.MAGHRIB
                nextPrayerTime = maghrib
            }
            currentTime.isBefore(isha) -> {
                nextPrayer = PrayerType.ISHA
                nextPrayerTime = isha
            }
            else -> {
                nextPrayer = PrayerType.FAJR
                nextPrayerTime = fajr
            }
        }

        if (activePrayer == null) {
            val waitDurationSecs = if (nextPrayerTime.isAfter(currentTime)) {
                Duration.between(currentTime, nextPrayerTime).seconds
            } else {
                86400L - currentTime.toSecondOfDay() + nextPrayerTime.toSecondOfDay()
            }.coerceAtLeast(0L)
            activeRemainingMinutes = waitDurationSecs / 60L
            // Percent of gap between previous event (sunrise or fajr) until next prayer
            val totalGapSecs = Duration.between(sunrise, dhuhr).seconds.coerceAtLeast(3600L)
            activeRemainingPercent = ((waitDurationSecs * 100.0) / totalGapSecs).toInt().coerceIn(1, 100)
        }

        val activeCountdownFormatted = formatDurationShort(activeRemainingMinutes * 60L, useBanglaNumerals)

        return DailySolarAndPrayerSchedule(
            date = date,
            cityName = cityName,
            sunrise = sunrise,
            sunset = sunset,
            solarNoon = dhuhr,
            sehriEnd = sehriEnd,
            iftarTime = maghrib,
            isDaytime = isDaytime,
            sunProgressFraction = sunProgressFraction,
            moonProgressFraction = moonProgressFraction,
            sunElevationLabel = sunElevationLabel,
            currentPrayer = activePrayer,
            nextPrayer = nextPrayer,
            nextPrayerTime = nextPrayerTime,
            activeRemainingMinutes = activeRemainingMinutes,
            activeRemainingPercent = activeRemainingPercent,
            activeCountdownFormatted = activeCountdownFormatted,
            slots = slots
        )
    }

    fun formatTime12Hour(time: LocalTime, useBanglaNumerals: Boolean): String {
        val hour24 = time.hour
        val minute = time.minute
        val period = when {
            hour24 < 5 -> "রাত"
            hour24 < 12 -> "সকাল"
            hour24 < 16 -> "দুপুর"
            hour24 < 18 -> "বিকাল"
            hour24 < 20 -> "সন্ধ্যা"
            else -> "রাত"
        }
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        val raw = String.format("%d:%02d", hour12, minute)
        return "${BanglaUtil.toBangla(raw, useBanglaNumerals)} $period"
    }

    private fun formatDurationShort(seconds: Long, useBanglaNumerals: Boolean): String {
        val totalMins = (seconds / 60L).coerceAtLeast(1L)
        val hrs = totalMins / 60L
        val mins = totalMins % 60L
        return if (hrs > 0) {
            "${BanglaUtil.toBangla(hrs.toInt(), useBanglaNumerals)} ঘ. ${BanglaUtil.toBangla(mins.toInt(), useBanglaNumerals)} মি."
        } else {
            "${BanglaUtil.toBangla(mins.toInt(), useBanglaNumerals)} মি."
        }
    }

    private fun julianDate(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    private fun sunDeclinationAndEqTime(jd: Double): Pair<Double, Double> {
        val d = jd - 2451545.0
        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * sinDeg(g) + 0.020 * sinDeg(2 * g))
        val e = 23.439 - 0.00000036 * d
        val ra = atan2Deg(cosDeg(e) * sinDeg(l), cosDeg(l)) / 15.0
        val eqt = q / 15.0 - fixHour(ra)
        val decl = asinDeg(sinDeg(e) * sinDeg(l))
        return decl to eqt
    }

    private fun computeDhuhr(jd: Double, longitude: Double, timeZone: Double): Double {
        val (_, eqt) = sunDeclinationAndEqTime(jd + 0.5)
        return fixHour(12.0 + timeZone - longitude / 15.0 - eqt)
    }

    private fun computeSunTime(
        jd: Double,
        latitude: Double,
        longitude: Double,
        timeZone: Double,
        angle: Double,
        isMorning: Boolean
    ): Double {
        val offset = if (isMorning) 0.25 else 0.75
        val (decl, eqt) = sunDeclinationAndEqTime(jd + offset)
        val midday = fixHour(12.0 + timeZone - longitude / 15.0 - eqt)
        val numerator = -sinDeg(angle) - sinDeg(decl) * sinDeg(latitude)
        val denominator = cosDeg(decl) * cosDeg(latitude)
        val cosVal = (numerator / denominator).coerceIn(-0.9999, 0.9999)
        val t = acosDeg(cosVal) / 15.0
        return if (isMorning) midday - t else midday + t
    }

    private fun computeAsrTime(
        jd: Double,
        latitude: Double,
        longitude: Double,
        timeZone: Double,
        shadowFactor: Double
    ): Double {
        val (decl, eqt) = sunDeclinationAndEqTime(jd + 0.65)
        val midday = fixHour(12.0 + timeZone - longitude / 15.0 - eqt)
        val angle = -acotDeg(shadowFactor + tanDeg(kotlin.math.abs(latitude - decl)))
        val numerator = -sinDeg(angle) - sinDeg(decl) * sinDeg(latitude)
        val denominator = cosDeg(decl) * cosDeg(latitude)
        val cosVal = (numerator / denominator).coerceIn(-0.9999, 0.9999)
        val t = acosDeg(cosVal) / 15.0
        return midday + t
    }

    private fun hoursToLocalTime(hours: Double): LocalTime {
        val normalized = fixHour(hours)
        val totalSeconds = (normalized * 3600.0).toInt().coerceIn(0, 86399)
        return LocalTime.ofSecondOfDay(totalSeconds.toLong())
    }

    private fun fixAngle(a: Double): Double {
        val res = a % 360.0
        return if (res < 0) res + 360.0 else res
    }

    private fun fixHour(h: Double): Double {
        val res = h % 24.0
        return if (res < 0) res + 24.0 else res
    }

    private fun sinDeg(d: Double) = sin(d * PI / 180.0)
    private fun cosDeg(d: Double) = cos(d * PI / 180.0)
    private fun tanDeg(d: Double) = tan(d * PI / 180.0)
    private fun asinDeg(x: Double) = asin(x.coerceIn(-1.0, 1.0)) * 180.0 / PI
    private fun acosDeg(x: Double) = acos(x.coerceIn(-1.0, 1.0)) * 180.0 / PI
    private fun atan2Deg(y: Double, x: Double) = atan2(y, x) * 180.0 / PI
    private fun acotDeg(x: Double) = atan(1.0 / x) * 180.0 / PI
}
