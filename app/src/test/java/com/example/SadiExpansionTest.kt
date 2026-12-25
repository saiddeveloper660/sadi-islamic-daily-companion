package com.example

import androidx.compose.ui.test.assertContentDescriptionContains
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import com.example.data.local.AppDatabase
import com.example.data.local.PrayerRecord
import com.example.data.local.PrayerStatus
import com.example.data.local.PrayerType
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.PeriodPrayerStats
import com.example.data.repository.TotalPrayerStatsDashboard
import com.example.ui.i18n.SadiStrings
import com.example.ui.util.PrayerTimeUtil
import com.example.ui.util.QiblaSensorHelper
import com.example.ui.util.WorshipRatingCalculator
import com.example.ui.util.WorshipTier
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.LocalDateTime

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class SadiExpansionTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `prayer time schedule calculates sun progress 5 slots and valid remaining percentage`() {
        val noonSample = LocalDateTime.of(2026, 11, 24, 12, 30)
        val schedule = PrayerTimeUtil.computeSchedule(
            now = noonSample,
            latitude = 23.8103,
            longitude = 90.4125,
            cityName = "ঢাকা",
            useHanafiAsr = true,
            useBanglaNumerals = true
        )

        assertEquals(5, schedule.slots.size)
        assertTrue(schedule.sunProgressFraction in 0f..1f)
        assertTrue(schedule.isDaytime)
        assertTrue(schedule.activeRemainingPercent in 1..100)
        assertTrue(schedule.currentPrayer != null)
        assertTrue(schedule.nextPrayer.banglaName.isNotBlank())
        assertTrue(schedule.activeCountdownFormatted.isNotBlank())

        val nightSample = LocalDateTime.of(2026, 11, 24, 21, 30)
        val nightSchedule = PrayerTimeUtil.computeSchedule(
            now = nightSample,
            latitude = 23.8103,
            longitude = 90.4125,
            cityName = "ঢাকা",
            useHanafiAsr = true,
            useBanglaNumerals = true
        )
        assertTrue(!nightSchedule.isDaytime)
        assertTrue(nightSchedule.moonProgressFraction in 0.05f..0.95f)
    }

    @Test
    fun `qibla bearing and distance from Dhaka toward Kaaba are accurate`() {
        val bearing = QiblaSensorHelper.calculateQiblaBearing(
            latitude = 23.8103,
            longitude = 90.4125
        )
        val distanceKm = QiblaSensorHelper.calculateDistanceToMakkahKm(
            latitude = 23.8103,
            longitude = 90.4125
        )

        // Dhaka to Makkah is roughly 277 degrees (West-Northwest) and ~5,180 km
        assertTrue("Expected WNW bearing near 277 deg, got $bearing", bearing in 274f..281f)
        assertTrue("Expected distance ~5100 km, got $distanceKm", distanceKm in 5000..5400)
        assertEquals("পশ্চিম (W)", QiblaSensorHelper.cardinalDirectionBangla(277f))
    }

    @Test
    fun `home screen companion banner routes to developer gift and notifications open quote cards`() {
        composeTestRule.waitForIdle()

        // Open top-left profile edit dialog and save a custom name
        composeTestRule.onNodeWithTag("top_left_profile_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("edit_profile_name_input").performTextReplacement("সাদি টেস্টার")
        composeTestRule.onNodeWithTag("edit_profile_save_button").performClick()
        composeTestRule.waitForIdle()

        // Open Notifications screen from top bar bell
        composeTestRule.onNodeWithTag("notifications_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("notification_quote_card_banner_q1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_back_button").performClick()
        composeTestRule.waitForIdle()

        // Scroll Home list down to the bottom "সাদির সাথী হোন" banner and open DeveloperGift
        composeTestRule.onNodeWithTag("home_lazy_list")
            .performScrollToNode(hasTestTag("home_companion_banner_card"))
        composeTestRule.onNodeWithTag("home_companion_banner_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_companion_banner_card_cta").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("gift_hero_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("gift_lazy_list")
            .performScrollToNode(hasTestTag("gift_voluntary_support_card"))
        composeTestRule.onNodeWithTag("gift_voluntary_support_card").assertIsDisplayed()
    }

    @Test
    fun `all features tab displays 3 categories and opens qibla zakat asma and islamic names`() {
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("nav_item_all_features").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("ইলম ও আমল (Ilm & Amal)").assertIsDisplayed()

        // Open Qibla Compass from Tools category
        composeTestRule.onNodeWithTag("all_features_lazy_list")
            .performScrollToNode(hasTestTag("feature_tile_qibla"))
        composeTestRule.onNodeWithTag("feature_tile_qibla").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("qibla_compass_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_back_button").performClick()
        composeTestRule.waitForIdle()

        // Open Zakat & Fitra Calculator from Services category
        composeTestRule.onNodeWithTag("all_features_lazy_list")
            .performScrollToNode(hasTestTag("feature_tile_zakat"))
        composeTestRule.onNodeWithTag("feature_tile_zakat").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("zakat_result_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_back_button").performClick()
        composeTestRule.waitForIdle()

        // Open Asma-ul-Husna (99 Names)
        composeTestRule.onNodeWithTag("all_features_lazy_list")
            .performScrollToNode(hasTestTag("feature_tile_asma_ul_husna"))
        composeTestRule.onNodeWithTag("feature_tile_asma_ul_husna").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("asma_search_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_back_button").performClick()
        composeTestRule.waitForIdle()

        // Open Islamic Names (Boys & Girls filter)
        composeTestRule.onNodeWithTag("all_features_lazy_list")
            .performScrollToNode(hasTestTag("feature_tile_islamic_names"))
        composeTestRule.onNodeWithTag("feature_tile_islamic_names").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("names_filter_boy").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("names_filter_girl").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("nav_back_button").performClick()
        composeTestRule.waitForIdle()
    }

    @Test
    fun `history and profile tabs show records developer info github share and integrated settings`() {
        composeTestRule.waitForIdle()

        // History Tab
        composeTestRule.onNodeWithTag("nav_item_history").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("history_summary_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("history_tab_filter_remaining_qaza").performClick()
        composeTestRule.waitForIdle()

        // Profile Tab (Developer info, App Share, Language & All Settings)
        composeTestRule.onNodeWithTag("nav_item_profile").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_lazy_list")
            .performScrollToNode(hasTestTag("profile_developer_card"))
        composeTestRule.onNodeWithTag("profile_developer_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("profile_github_button").assertIsDisplayed()

        composeTestRule.onNodeWithTag("settings_lazy_list")
            .performScrollToNode(hasTestTag("profile_app_share_card"))
        composeTestRule.onNodeWithTag("profile_share_app_button").assertIsDisplayed()

        composeTestRule.onNodeWithTag("settings_lazy_list")
            .performScrollToNode(hasTestTag("setting_language_en"))
        composeTestRule.onNodeWithTag("setting_language_en").performScrollTo().assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("setting_language_bn").performScrollTo().assertIsDisplayed().performClick()
    }

    @Test
    fun `moon button next to Sadi toggles between Day and Night mode`() {
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("sadi_brand_badge").assertIsDisplayed()
        composeTestRule.onNodeWithTag("day_night_toggle_button")
            .assertIsDisplayed()
            .assertContentDescriptionContains("রাত মোড", substring = true)
            .performClick()

        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            composeTestRule.onAllNodes(
                hasTestTag("day_night_toggle_button") and hasContentDescription("দিন মোড", substring = true)
            ).fetchSemanticsNodes().isNotEmpty()
        }

        // Clicking again toggles from Night Mode back to Day Mode
        composeTestRule.onNodeWithTag("day_night_toggle_button")
            .assertContentDescriptionContains("দিন মোড", substring = true)
            .performClick()

        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            composeTestRule.onAllNodes(
                hasTestTag("day_night_toggle_button") and hasContentDescription("রাত মোড", substring = true)
            ).fetchSemanticsNodes().isNotEmpty()
        }

        composeTestRule.onNodeWithTag("day_night_toggle_button")
            .assertContentDescriptionContains("রাত মোড", substring = true)
    }

    @Test
    fun `worship rating calculator tiers share text and pdf export work properly`() {
        val enStrings = SadiStrings.forLanguage("en")

        val starter = WorshipRatingCalculator.calculate(
            dashboard = TotalPrayerStatsDashboard(),
            prefs = UserPreferences(),
            dhikrSessionsCount = 0,
            diaryEntriesCount = 0
        )
        assertEquals(WorshipTier.NEW_STARTER, starter.tier)
        assertFalse(starter.hasGoldenMark)

        val lowDashboard = TotalPrayerStatsDashboard(
            allTime = PeriodPrayerStats(
                periodKey = "ALL",
                labelBangla = "All",
                totalRecorded = 10,
                performedOnTime = 1,
                totalMissed = 9,
                totalQaza = 9,
                completedQaza = 0,
                remainingQaza = 9
            ),
            weekly = PeriodPrayerStats(
                periodKey = "WEEKLY",
                labelBangla = "Weekly",
                totalRecorded = 10,
                performedOnTime = 1,
                totalMissed = 9,
                totalQaza = 9,
                completedQaza = 0,
                remainingQaza = 9
            )
        )
        val lowRating = WorshipRatingCalculator.calculate(lowDashboard, UserPreferences())
        assertEquals(WorshipTier.GENTLE_ENCOURAGEMENT, lowRating.tier)
        assertFalse(lowRating.hasGoldenMark)
        assertTrue(WorshipRatingCalculator.inspiringMessage(lowRating.tier, enStrings).contains("despair", ignoreCase = true))

        val apexDashboard = TotalPrayerStatsDashboard(
            allTime = PeriodPrayerStats(
                periodKey = "ALL",
                labelBangla = "All",
                totalRecorded = 12,
                performedOnTime = 12,
                totalMissed = 0,
                totalQaza = 0,
                completedQaza = 0,
                remainingQaza = 0
            ),
            weekly = PeriodPrayerStats(
                periodKey = "WEEKLY",
                labelBangla = "Weekly",
                totalRecorded = 12,
                performedOnTime = 12,
                totalMissed = 0,
                totalQaza = 0,
                completedQaza = 0,
                remainingQaza = 0
            )
        )
        val apexRating = WorshipRatingCalculator.calculate(
            dashboard = apexDashboard,
            prefs = UserPreferences(),
            dhikrSessionsCount = 2,
            diaryEntriesCount = 2
        )
        assertEquals(WorshipTier.APEX_GOLDEN, apexRating.tier)
        assertTrue(apexRating.hasGoldenMark)
        assertTrue(apexRating.isTopGoldenCelebration)

        val shareText = WorshipRatingCalculator.buildShareProfileText(
            userName = "Tester",
            userBio = "Faithful",
            rating = apexRating,
            strings = enStrings,
            useBangla = false
        )
        assertTrue(shareText.contains("Abu Said"))
        assertTrue(shareText.contains("Golden Mark"))
        assertTrue(shareText.contains("Sadi"))

        val pdfResult = runBlocking {
            WorshipRatingCalculator.exportProfileToPdf(
                context = composeTestRule.activity,
                userName = "Tester",
                userBio = "Faithful",
                rating = apexRating,
                strings = enStrings,
                useBangla = false
            )
        }
        assertTrue("Expected PDF export success, got ${pdfResult.exceptionOrNull()}", pdfResult.isSuccess)
        val pdfFile = pdfResult.getOrThrow()
        assertTrue(pdfFile.exists() && pdfFile.length() > 100)
    }

    @Test
    fun `language switches immediately across all 5 languages and profile shows Abu Said and rating actions`() {
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("nav_item_profile").performClick()
        composeTestRule.waitForIdle()

        // Verify Worship Rating card + Share Profile + Export PDF + Developer name "Abu Said"
        composeTestRule.onNodeWithTag("settings_lazy_list")
            .performScrollToNode(hasTestTag("profile_worship_rating_card"))
        composeTestRule.onNodeWithTag("profile_worship_rating_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("profile_share_profile_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("profile_export_pdf_button").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("settings_lazy_list")
            .performScrollToNode(hasTestTag("profile_developer_card"))
        composeTestRule.onNodeWithText("Abu Said").assertIsDisplayed()

        // Switch through EN, AR, UR, HI and verify immediate UI update on bottom nav & headers
        val checks = listOf(
            "en" to "All Features".let { "Features" },
            "ar" to "المزايا",
            "ur" to "فیچرز",
            "hi" to "फीचर्स",
            "bn" to "সব ফিচার"
        )
        checks.forEach { (code, expectedNavFeaturesLabel) ->
            composeTestRule.onNodeWithTag("settings_lazy_list")
                .performScrollToNode(hasTestTag("setting_language_$code"))
            composeTestRule.onNodeWithTag("setting_language_$code").performScrollTo().performClick()
            composeTestRule.waitUntil(timeoutMillis = 3_000L) {
                composeTestRule.onAllNodes(hasText(expectedNavFeaturesLabel))
                    .fetchSemanticsNodes().isNotEmpty()
            }
        }
    }

    @Test
    fun `home screen shows golden mark badge and golden celebration overlay for top rated user`() {
        composeTestRule.waitForIdle()
        val db = AppDatabase.getDatabase(composeTestRule.activity)
        val today = LocalDate.now()
        val yesterday = today.minusDays(1)
        val records = PrayerType.entries.map { type ->
            PrayerRecord(
                date = today.toString(),
                prayerName = type.name,
                status = PrayerStatus.PERFORMED_ON_TIME.name
            )
        } + PrayerType.entries.map { type ->
            PrayerRecord(
                date = yesterday.toString(),
                prayerName = type.name,
                status = PrayerStatus.PERFORMED_ON_TIME.name
            )
        }
        try {
            runBlocking {
                db.prayerDao().insertAll(records)
            }

            composeTestRule.waitUntil(timeoutMillis = 4_000L) {
                composeTestRule.onAllNodes(hasTestTag("home_golden_mark_badge"))
                    .fetchSemanticsNodes().isNotEmpty()
            }
            composeTestRule.onNodeWithTag("home_golden_mark_badge").assertIsDisplayed()
            composeTestRule.onNodeWithTag("home_golden_celebration_overlay").assertIsDisplayed()
        } finally {
            runBlocking {
                db.prayerDao().clearAll()
            }
        }
    }

    @Test
    fun `profile top shows worship rating with preview dialog and bottom holds developer share and google sign in`() {
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("nav_item_profile").performClick()
        composeTestRule.waitForIdle()

        // Worship & Practice Rating is at the very top of Profile (visible immediately without scrolling down)
        composeTestRule.onNodeWithTag("profile_worship_rating_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("profile_preview_rating_button").performScrollTo().assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("worship_rating_preview_dialog").assertIsDisplayed()
        // Tab 0: Exact PDF Paper Replica
        composeTestRule.onNodeWithTag("preview_tab_pdf").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("preview_pdf_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithText("Sadi (সাদি) — Islamic Daily Companion").assertIsDisplayed()

        // Tab 1: Exact Share Text Preview
        composeTestRule.onNodeWithTag("preview_tab_share").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("preview_share_text_content").assertIsDisplayed()

        composeTestRule.onNodeWithTag("profile_preview_share_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("profile_preview_pdf_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("profile_preview_close_button").performClick()
        composeTestRule.waitForIdle()

        // Theme & Auto-Location sit below Worship Rating
        composeTestRule.onNodeWithTag("settings_lazy_list")
            .performScrollToNode(hasTestTag("setting_auto_location_card"))
        composeTestRule.onNodeWithTag("setting_auto_location_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("setting_auto_location_toggle").assertIsDisplayed()
        composeTestRule.onNodeWithTag("setting_refresh_location_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("setting_city_picker_btn").assertIsDisplayed()

        // Developer, App Share, and Google Sign-In are at the bottom of Profile
        composeTestRule.onNodeWithTag("settings_lazy_list")
            .performScrollToNode(hasTestTag("profile_developer_card"))
        composeTestRule.onNodeWithTag("profile_developer_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_lazy_list")
            .performScrollToNode(hasTestTag("profile_app_share_card"))
        composeTestRule.onNodeWithTag("profile_app_share_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_lazy_list")
            .performScrollToNode(hasTestTag("google_sign_in_button"))
        composeTestRule.onNodeWithTag("google_sign_in_button").assertIsDisplayed()
    }

    @Test
    fun `auto location preference persists and home quick tiles and prayers screen render cleanly`() {
        composeTestRule.waitForIdle()
        val repo = UserPreferencesRepository(composeTestRule.activity)
        runBlocking {
            repo.setAutoLocationEnabled(true)
            assertTrue(repo.userPreferencesFlow.first().autoLocationEnabled)
            repo.setAutoLocationEnabled(false)
            assertFalse(repo.userPreferencesFlow.first().autoLocationEnabled)
        }

        // Scroll Home screen to quick-action tiles and verify they render
        composeTestRule.onNodeWithTag("home_lazy_list")
            .performScrollToNode(hasTestTag("home_quick_all_features"))
        composeTestRule.onNodeWithTag("home_quick_qibla").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_quick_quran").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_quick_zakat").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_quick_all_features").assertIsDisplayed()

        // Open Prayers (Salah) tab and verify it renders with live location, alarm controls & prayer cards
        composeTestRule.onNodeWithTag("nav_item_prayers").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("prayers_alarm_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("prayers_alarm_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("prayers_alarm_tone_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("prayers_alarm_test_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("prayers_lazy_list")
            .performScrollToNode(hasTestTag("prayer_card_fajr"))
        composeTestRule.onNodeWithTag("prayer_card_fajr").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `duas data and screen filter chips include Durud Sharif and Istighfar with Bengali fazilat`() {
        val duruds = com.example.data.content.IlmAmalContentData.duas.filter { it.category.contains("দরুদ") }
        val istighfars = com.example.data.content.IlmAmalContentData.duas.filter { it.category.contains("ইস্তিগফার") }
        assertTrue("Expected at least 5 Durud Sharif entries", duruds.size >= 5)
        assertTrue("Expected at least 6 Istighfar entries", istighfars.size >= 6)
        assertTrue(duruds.all { it.fazilatBangla.isNotBlank() && it.banglaMeaning.isNotBlank() })
        assertTrue(istighfars.all { it.fazilatBangla.isNotBlank() && it.banglaMeaning.isNotBlank() })

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("nav_item_all_features").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("all_features_lazy_list")
            .performScrollToNode(hasTestTag("feature_tile_duas"))
        composeTestRule.onNodeWithTag("feature_tile_duas").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("duas_filter_all").assertIsDisplayed()
        composeTestRule.onNodeWithTag("duas_filter_durud").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dua_card_durud_ibrahimi").assertIsDisplayed()

        composeTestRule.onNodeWithTag("duas_filter_istighfar").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dua_card_d_1").assertIsDisplayed()
    }
}
