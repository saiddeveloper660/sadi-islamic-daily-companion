package com.example.data.content

import androidx.compose.runtime.Immutable

@Immutable
data class QuoteBannerItem(
    val id: String,
    val type: String, // "QURAN" or "HADITH"
    val badgeBangla: String,
    val arabicText: String,
    val banglaText: String,
    val referenceBangla: String,
    val reflectionBangla: String = ""
)

object IslamicQuotesData {

    val homeBannerQuotes = listOf(
        QuoteBannerItem(
            id = "banner_q1",
            type = "QURAN",
            badgeBangla = "আল-কুরআন",
            arabicText = "أَقِيمُوا الصَّلَاةَ وَآتُوا الزَّكَاةَ",
            banglaText = "“তোমরা সালাত কায়েম করো এবং যাকাত আদায় করো।”",
            referenceBangla = "সূরা আল-বাকারা • ২:৪৩",
            reflectionBangla = "সালাত মুমিনের প্রতিদিনের রূহানি প্রশান্তি ও আল্লাহর সাথে সরাসরি সংযোগ।"
        ),
        QuoteBannerItem(
            id = "banner_q2",
            type = "QURAN",
            badgeBangla = "আল-কুরআন",
            arabicText = "فَإِنَّ مَعَ الْعُسْرِ يُسْرًا",
            banglaText = "“নিশ্চয়ই কষ্টের সাথেই স্বস্তি রয়েছে।”",
            referenceBangla = "সূরা আল-ইনশিরাহ • ৯৪:৫",
            reflectionBangla = "প্রতিটি কঠিন পরিস্থিতির পরেই আল্লাহর পক্ষ থেকে সহজতা আসে।"
        ),
        QuoteBannerItem(
            id = "banner_h1",
            type = "HADITH",
            badgeBangla = "সহিহ হাদিস",
            arabicText = "أَحَبُّ الأَعْمَالِ إِلَى اللَّهِ أَدْوَمُهَا وَإِنْ قَلَّ",
            banglaText = "“আল্লাহর নিকট সবচেয়ে প্রিয় আমল হলো যা নিয়মিত করা হয়, যদিও তা পরিমাণে কম হয়।”",
            referenceBangla = "সহিহ বুখারি • ৬৪৬৪",
            reflectionBangla = "দৈনিক সামান্য হলেও নিয়মিত নেক আমল ও কাজা আদায়ের চেষ্টা অব্যাহত রাখুন।"
        ),
        QuoteBannerItem(
            id = "banner_q3",
            type = "QURAN",
            badgeBangla = "আল-কুরআন",
            arabicText = "أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ",
            banglaText = "“জেনে রেখো, আল্লাহর স্মরণেই অন্তরসমূহ প্রশান্তি লাভ করে।”",
            referenceBangla = "সূরা আর-রা'দ • ১৩:২৮",
            reflectionBangla = "সকাল-সন্ধ্যা তাসবিহ ও জিকিরে মনকে প্রশান্ত রাখুন।"
        )
    )

    val notificationQuoteCards = homeBannerQuotes + listOf(
        QuoteBannerItem(
            id = "notif_h2",
            type = "HADITH",
            badgeBangla = "হাদিস শরিফ",
            arabicText = "خَيْرُكُمْ مَنْ تَعَلَّمَ الْقُرْآنَ وَعَلَّمَهُ",
            banglaText = "“তোমাদের মধ্যে সর্বোত্তম সেই ব্যক্তি, যে নিজে কুরআন শেখে এবং অন্যকে শেখায়।”",
            referenceBangla = "সহিহ বুখারি • ৫০২৭",
            reflectionBangla = "প্রতিদিন অন্তত একটি আয়াত অর্থসহ পড়ার অভ্যাস গড়ে তুলুন।"
        ),
        QuoteBannerItem(
            id = "notif_h3",
            type = "HADITH",
            badgeBangla = "হাদিস শরিফ",
            arabicText = "مَنْ نَسِيَ صَلَاةً فَلْيُصَلِّهَا إِذَا ذَكَرَهَا",
            banglaText = "“যে ব্যক্তি কোনো নামাজ আদায় করতে ভুলে যায় বা ছুটে যায়, সে যেন স্মরণ হওয়া মাত্র তা আদায় করে নেয়।”",
            referenceBangla = "সহিহ বুখারি • ৫৯৭, সহিহ মুসলিম • ৬৮৪",
            reflectionBangla = "কাজা নামাজ জমে থাকলে দ্রুত নিয়ত করে আদায় শুরু করা উত্তম।"
        ),
        QuoteBannerItem(
            id = "notif_q4",
            type = "QURAN",
            badgeBangla = "আল-কুরআন",
            arabicText = "رَبِّ اجْعَلْنِي مُقِيمَ الصَّلَاةِ وَمِن ذُرِّيَّتِي",
            banglaText = "“হে আমার প্রতিপালক! আমাকে সালাত কায়েমকারী বানিয়ে দিন এবং আমার বংশধরদের মধ্য থেকেও।”",
            referenceBangla = "সূরা ইবরাহিম • ১৪:৪০",
            reflectionBangla = "ইবরাহিম (আ.)-এর এই দোয়া প্রতিদিন নামাজের পর পাঠ করুন।"
        ),
        QuoteBannerItem(
            id = "notif_h4",
            type = "HADITH",
            badgeBangla = "হাদিস শরিফ",
            arabicText = "الصَّلَاةُ نُورٌ",
            banglaText = "“নামাজ হলো নূর (আলো), দান হলো প্রমাণ এবং ধৈর্য হলো জ্যোতি।”",
            referenceBangla = "সহিহ মুসলিম • ২২৩",
            reflectionBangla = "সময়মতো সালাত আদায় মুমিনের জীবন আলোকিত করে।"
        )
    )
}
