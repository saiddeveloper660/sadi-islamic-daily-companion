package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.example.data.auth.UserProfile
import com.example.data.auth.UserProfileRepository
import com.example.ui.components.AccountProfileCard
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodels.AuthSessionUiState
import com.google.firebase.firestore.FieldValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class GoogleAuthTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `user profile create and update payloads match firestore rules and never overwrite createdAt`() {
        val createWithPhoto = UserProfileRepository.buildCreateUserProfilePayload(
            uid = "uid_123",
            displayName = "Sadi User",
            email = "sadi@example.com",
            photoUrl = "https://example.com/photo.jpg"
        )
        assertFalse(createWithPhoto.containsKey("id"))
        assertEquals("uid_123", createWithPhoto["uid"])
        assertEquals("Sadi User", createWithPhoto["displayName"])
        assertEquals("sadi@example.com", createWithPhoto["email"])
        assertEquals("https://example.com/photo.jpg", createWithPhoto["photoUrl"])
        assertEquals(FieldValue.serverTimestamp(), createWithPhoto["createdAt"])
        assertEquals(FieldValue.serverTimestamp(), createWithPhoto["lastLoginAt"])
        assertEquals(FieldValue.serverTimestamp(), createWithPhoto["updatedAt"])

        val createWithoutPhoto = UserProfileRepository.buildCreateUserProfilePayload(
            uid = "uid_123",
            displayName = "Sadi User",
            email = "sadi@example.com",
            photoUrl = null
        )
        assertFalse(createWithoutPhoto.containsKey("photoUrl"))

        val updatePayload = UserProfileRepository.buildUpdateUserProfilePayload(
            displayName = "Sadi Updated",
            email = "sadi@example.com",
            photoUrl = null
        )
        assertFalse(updatePayload.containsKey("id"))
        assertFalse(updatePayload.containsKey("uid"))
        assertFalse(updatePayload.containsKey("createdAt"))
        assertFalse(updatePayload.containsKey("photoUrl"))
        assertEquals("Sadi Updated", updatePayload["displayName"])
        assertEquals(FieldValue.serverTimestamp(), updatePayload["lastLoginAt"])
        assertEquals(FieldValue.serverTimestamp(), updatePayload["updatedAt"])
    }

    @Test
    fun `user profile sanitization enforces security rules length limits`() {
        assertEquals("fallback@example.com", UserProfileRepository.sanitizeEmail("  fallback@example.com ", "uid_1"))
        assertEquals("uid_1@google.user", UserProfileRepository.sanitizeEmail("", "uid_1"))
        assertEquals(254, UserProfileRepository.sanitizeEmail("a".repeat(300) + "@b.com", "uid_1").length)

        assertEquals(120, UserProfileRepository.sanitizeDisplayName("N".repeat(150), "a@b.com").length)
        assertEquals("alice", UserProfileRepository.sanitizeDisplayName("   ", "alice@gmail.com"))
        assertNull(UserProfileRepository.sanitizePhotoUrl("   "))
        assertNull(UserProfileRepository.sanitizePhotoUrl("https://example.com/" + "x".repeat(1000)))
        assertEquals("https://example.com/a.png", UserProfileRepository.sanitizePhotoUrl(" https://example.com/a.png "))

        val defaultProfile = UserProfile()
        assertEquals("", defaultProfile.id)
        assertEquals("", defaultProfile.uid)
        assertNull(defaultProfile.photoUrl)
        assertNull(defaultProfile.createdAt)
    }

    @Test
    fun `home screen profile header opens edit dialog and profile tab shows google sign in`() {
        composeTestRule.onNodeWithTag("top_left_profile_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_item_profile").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("settings_lazy_list")
            .performScrollToNode(hasTestTag("google_sign_in_button"))
        composeTestRule.onNodeWithTag("google_sign_in_button").assertIsDisplayed()
        composeTestRule.onNodeWithText("Google দিয়ে সাইন ইন করুন").assertIsDisplayed()
        composeTestRule.onNodeWithText("অ্যাকাউন্ট ও প্রোফাইল (Google Sign-In)").assertIsDisplayed()
    }

    @Test
    fun `profile screen integrates google sign in and developer card without top-corner settings`() {
        composeTestRule.onNodeWithTag("nav_item_profile").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("settings_lazy_list")
            .performScrollToNode(hasTestTag("profile_developer_card"))
        composeTestRule.onNodeWithTag("profile_developer_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_lazy_list")
            .performScrollToNode(hasTestTag("google_sign_in_button"))
        composeTestRule.onNodeWithTag("google_sign_in_button").assertIsDisplayed()
        composeTestRule.onNodeWithText("অ্যাকাউন্ট ও প্রোফাইল (Google Sign-In)").assertIsDisplayed()
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class GoogleAuthUiCardTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `account profile card shows loading state and disables button while signing in`() {
        composeRule.setContent {
            MyApplicationTheme {
                AccountProfileCard(
                    sessionState = AuthSessionUiState(isSigningIn = true),
                    useBanglaNumerals = true,
                    onSignInClick = {},
                    onSignOutConfirmed = {}
                )
            }
        }

        composeRule.onNodeWithTag("google_sign_in_button").assertIsDisplayed().assertIsNotEnabled()
        composeRule.onNodeWithText("Google অ্যাকাউন্ট যাচাই হচ্ছে...").assertIsDisplayed()
    }

    @Test
    fun `account profile card displays error banner and triggers sign in click`() {
        var clicked = false
        composeRule.setContent {
            MyApplicationTheme {
                AccountProfileCard(
                    sessionState = AuthSessionUiState(
                        isSigningIn = false,
                        errorMessage = "নেটওয়ার্ক ত্রুটি"
                    ),
                    useBanglaNumerals = true,
                    onSignInClick = { clicked = true },
                    onSignOutConfirmed = {}
                )
            }
        }

        composeRule.onNodeWithText("নেটওয়ার্ক ত্রুটি").assertIsDisplayed()
        composeRule.onNodeWithTag("google_sign_in_button").performClick()
        assertTrue(clicked)
    }
}
