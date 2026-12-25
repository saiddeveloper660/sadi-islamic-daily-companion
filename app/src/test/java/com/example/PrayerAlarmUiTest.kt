package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.notifications.PrayerAlarmScreen
import com.example.ui.i18n.SadiStrings
import com.example.ui.theme.MyApplicationTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class PrayerAlarmUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `3D prayer alarm screen displays logo call-to-prayer message and triggers dismiss`() {
        var dismissed = false
        var markedDone = false
        val enStrings = SadiStrings.forLanguage("en")

        composeTestRule.setContent {
            MyApplicationTheme(themeName = "EMERALD", darkModeOption = "DARK") {
                PrayerAlarmScreen(
                    prayerName = "Fajr",
                    prayerArabicName = "فجر",
                    formattedTime = "5:05 AM",
                    toneTitle = "Default Alarm",
                    strings = enStrings,
                    onDismiss = { dismissed = true },
                    onMarkPrayed = { markedDone = true }
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("prayer_alarm_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("alarm_app_logo").assertIsDisplayed()
        composeTestRule.onNodeWithTag("alarm_message_text").assertIsDisplayed()
        composeTestRule.onNodeWithText(enStrings.alarmRingingMessage).assertIsDisplayed()
        composeTestRule.onNodeWithTag("alarm_mark_done_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("alarm_dismiss_button").performScrollTo().assertIsDisplayed().performClick()

        assertTrue(dismissed)
        assertTrue(!markedDone)
    }
}
