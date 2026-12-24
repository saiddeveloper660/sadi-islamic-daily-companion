package com.example.data.local

enum class PrayerType(
    val banglaName: String,
    val englishName: String,
    val arabicName: String,
    val fardRakat: Int,
    val orderIndex: Int
) {
    FAJR("ফজর", "Fajr", "الفجر", 2, 1),
    DHUHR("যোহর", "Dhuhr", "الظهر", 4, 2),
    ASR("আসর", "Asr", "العصر", 4, 3),
    MAGHRIB("মাগরিব", "Maghrib", "المغرب", 3, 4),
    ISHA("এশা", "Isha", "العشاء", 4, 5);

    companion object {
        fun fromName(name: String?): PrayerType {
            return entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: FAJR
        }
    }
}

enum class PrayerStatus(
    val banglaLabel: String,
    val englishLabel: String,
    val description: String
) {
    NOT_RECORDED("অনির্ধারিত", "Not Recorded", "এখনও চিহ্নিত করা হয়নি"),
    PERFORMED_ON_TIME("আদায় হয়েছে", "Performed On Time", "ওয়াক্তমতো সঠিক সময়ে আদায়"),
    MISSED("ছুটে গেছে / বাকি কাজা", "Missed (Remaining Qaza)", "সময়মতো আদায় হয়নি, কাজা বাকি"),
    QADA_COMPLETED("কাজা আদায় সম্পন্ন", "Qaza Completed", "পূর্বে ছুটে যাওয়া নামাজ পরবর্তীতে কাজা হিসেবে আদায়");

    companion object {
        fun fromName(name: String?): PrayerStatus {
            return entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: NOT_RECORDED
        }
    }
}
