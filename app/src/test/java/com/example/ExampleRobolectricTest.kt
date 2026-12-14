package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.domain.model.FlowerItem
import com.example.domain.model.LetterItem
import com.example.domain.model.LetterStatus
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.GardenScreen
import com.example.ui.screens.LettersScreen
import com.example.ui.theme.IvannaWorldTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xhdpi")
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `app_name string matches IVANNA WORLD`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("IVANNA WORLD", context.getString(R.string.app_name))
    }

    @Test
    fun `auth screen displays email password inputs and toggle`() {
        composeRule.setContent {
            IvannaWorldTheme(reduceAnimations = true) {
                AuthScreen(
                    isBackendConfigured = true,
                    isLoading = false,
                    errorMessage = null,
                    recoveryMessage = null,
                    onSignIn = { _, _ -> },
                    onRecoverPassword = {},
                    onClearMessages = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("auth_email_input").assertIsDisplayed()
        composeRule.onNodeWithTag("auth_password_input").assertIsDisplayed()
        composeRule.onNodeWithTag("toggle_password_visibility").assertIsDisplayed()
        composeRule.onNodeWithTag("sign_in_button").assertIsDisplayed()
    }

    @Test
    fun `garden screen discovers flower and reveals hidden message`() {
        var discoveredId: String? = null
        val sampleFlower = FlowerItem(
            id = "f1",
            name = "Loto estelar",
            speciesKey = "loto_estelar",
            meaning = "Luz eterna",
            hiddenMessage = "Siempre iluminas mi cielo.",
            isActive = true,
            sortOrder = 1,
            isDiscovered = false
        )
        composeRule.setContent {
            IvannaWorldTheme(reduceAnimations = true) {
                GardenScreen(
                    flowers = listOf(sampleFlower),
                    onDiscoverFlower = { discoveredId = it.id }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("flower_card_loto_estelar").performClick()
        composeRule.waitForIdle()
        assertEquals("f1", discoveredId)
        composeRule.onNodeWithText("Siempre iluminas mi cielo.").assertIsDisplayed()
    }

    @Test
    fun `letters screen opens envelope and invokes favorite toggle`() {
        var favToggled = false
        val letter = LetterItem(
            id = "let1",
            title = "Primera Estrella",
            body = "Gracias por existir en mi vida.",
            coverImagePath = null,
            status = LetterStatus.PUBLISHED,
            publishedAt = "2026-12-13T10:00:00Z",
            createdAt = "2026-12-13T10:00:00Z",
            isFavorite = false
        )
        composeRule.setContent {
            IvannaWorldTheme(reduceAnimations = true) {
                LettersScreen(
                    letters = listOf(letter),
                    onToggleFavorite = { favToggled = true }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("letter_fav_let1").performClick()
        assertTrue(favToggled)
        composeRule.onNodeWithTag("letter_envelope_let1").performClick()
        composeRule.mainClock.advanceTimeBy(600)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("close_letter_dialog").assertIsDisplayed()
    }
}
