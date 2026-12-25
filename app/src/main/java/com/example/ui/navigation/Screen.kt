package com.example.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Mosque
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Star
import androidx.compose.ui.graphics.vector.ImageVector

sealed class Screen(
    val route: String,
    val title: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    object Home : Screen(
        route = "home",
        title = "হোম",
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home
    )

    object Prayers : Screen(
        route = "prayers",
        title = "নামাজ",
        selectedIcon = Icons.Filled.Mosque,
        unselectedIcon = Icons.Outlined.Mosque
    )

    object AllFeatures : Screen(
        route = "all_features",
        title = "সব ফিচার",
        selectedIcon = Icons.Filled.Apps,
        unselectedIcon = Icons.Outlined.Apps
    )

    object History : Screen(
        route = "history",
        title = "ইতিহাস",
        selectedIcon = Icons.Filled.History,
        unselectedIcon = Icons.Outlined.History
    )

    object Profile : Screen(
        route = "profile",
        title = "প্রোফাইল",
        selectedIcon = Icons.Filled.Person,
        unselectedIcon = Icons.Outlined.Person
    )

    object Tasbih : Screen(
        route = "tasbih",
        title = "তাসবিহ",
        selectedIcon = Icons.Filled.EventNote,
        unselectedIcon = Icons.Outlined.EventNote
    )

    object Diary : Screen(
        route = "diary",
        title = "ডায়েরি",
        selectedIcon = Icons.Filled.Book,
        unselectedIcon = Icons.Outlined.Book
    )

    object Reports : Screen(
        route = "reports",
        title = "রিপোর্ট",
        selectedIcon = Icons.Filled.Assessment,
        unselectedIcon = Icons.Outlined.Assessment
    )

    object Settings : Screen(
        route = "settings",
        title = "সেটিংস",
        selectedIcon = Icons.Filled.Settings,
        unselectedIcon = Icons.Outlined.Settings
    )

    object QadaLedger : Screen(
        route = "qada_ledger",
        title = "কাজা খতিয়ান",
        selectedIcon = Icons.Filled.Mosque,
        unselectedIcon = Icons.Outlined.Mosque
    )

    object DiaryEdit : Screen(
        route = "diary_edit/{date}",
        title = "ডায়েরি লিখুন",
        selectedIcon = Icons.Filled.Book,
        unselectedIcon = Icons.Outlined.Book
    ) {
        fun createRoute(date: String) = "diary_edit/$date"
    }

    object DeveloperGift : Screen(
        route = "developer_gift",
        title = "ডেভেলপারের উপহার",
        selectedIcon = Icons.Filled.Mosque,
        unselectedIcon = Icons.Outlined.Mosque
    )

    object PrayerStatsDashboard : Screen(
        route = "prayer_stats_dashboard",
        title = "নামাজের পরিসংখ্যান",
        selectedIcon = Icons.Filled.Assessment,
        unselectedIcon = Icons.Outlined.Assessment
    )

    object PrayerHistoryDetail : Screen(
        route = "prayer_history_detail/{filter}",
        title = "বিস্তারিত নামাজ ইতিহাস",
        selectedIcon = Icons.Filled.Assessment,
        unselectedIcon = Icons.Outlined.Assessment
    ) {
        fun createRoute(filter: String) = "prayer_history_detail/$filter"
    }

    object Account : Screen(
        route = "account",
        title = "অ্যাকাউন্ট",
        selectedIcon = Icons.Filled.AccountCircle,
        unselectedIcon = Icons.Filled.AccountCircle
    )

    object Qibla : Screen(
        route = "qibla",
        title = "কিবলা কম্পাস",
        selectedIcon = Icons.Filled.Explore,
        unselectedIcon = Icons.Outlined.Explore
    )

    object NotificationsFeed : Screen(
        route = "notifications_feed",
        title = "নোটিফিকেশন ও বাণী",
        selectedIcon = Icons.Filled.Notifications,
        unselectedIcon = Icons.Outlined.Notifications
    )

    object PrayerTimesDetail : Screen(
        route = "prayer_times_detail",
        title = "নামাজের সময়সূচি",
        selectedIcon = Icons.Filled.Schedule,
        unselectedIcon = Icons.Outlined.Schedule
    )

    object QuranReader : Screen(
        route = "quran_reader",
        title = "আল-কুরআন",
        selectedIcon = Icons.Filled.MenuBook,
        unselectedIcon = Icons.Outlined.MenuBook
    )

    object PracticeTracker : Screen(
        route = "practice_tracker",
        title = "আমল ট্র্যাকার",
        selectedIcon = Icons.Filled.Checklist,
        unselectedIcon = Icons.Outlined.Checklist
    )

    object ZakatCalculator : Screen(
        route = "zakat_calculator",
        title = "যাকাত ও ফিতরা",
        selectedIcon = Icons.Filled.Calculate,
        unselectedIcon = Icons.Outlined.Calculate
    )

    object AsmaUlHusna : Screen(
        route = "asma_ul_husna",
        title = "আসমাউল হুসনা",
        selectedIcon = Icons.Filled.Star,
        unselectedIcon = Icons.Outlined.Star
    )

    object IslamicNames : Screen(
        route = "islamic_names",
        title = "ইসলামিক নাম",
        selectedIcon = Icons.Filled.Person,
        unselectedIcon = Icons.Outlined.Person
    )

    object Bookmarks : Screen(
        route = "bookmarks",
        title = "বুকমার্কস",
        selectedIcon = Icons.Filled.Bookmarks,
        unselectedIcon = Icons.Outlined.Bookmarks
    )

    object FeatureDetail : Screen(
        route = "feature_detail/{featureKey}",
        title = "বিস্তারিত",
        selectedIcon = Icons.Filled.MenuBook,
        unselectedIcon = Icons.Outlined.MenuBook
    ) {
        fun createRoute(featureKey: String) = "feature_detail/$featureKey"
    }
}

val BottomNavItems = listOf(
    Screen.Home,
    Screen.Prayers,
    Screen.AllFeatures,
    Screen.History,
    Screen.Profile
)
