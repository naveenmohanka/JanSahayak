package com.kiit.jansahayak

import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kiit.jansahayak.data.model.Scheme
import com.kiit.jansahayak.features.mitra.MitraContent
import com.kiit.jansahayak.features.mitra.MitraMessage
import com.kiit.jansahayak.features.mitra.MitraUiState
import com.kiit.jansahayak.ui.theme.JanSahayakTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CivicMitraUiTest {
    @get:Rule val compose = createComposeRule()

    private val pension = Scheme(id = "pension", name = "Pension example", category = "pension",
        description = "", benefits = "", eligibility = emptyList(), requiredDocuments = emptyList())
    private val health = pension.copy(id = "health", name = "Health example")

    @Test fun emptyStateOffersRealDiscoveryAction() {
        var discoveries = 0
        compose.setContent {
            JanSahayakTheme {
                MitraContent(MitraUiState(), "English", {}, {}, {}, {}, {}, {}, {},
                    onDiscoverSchemes = { discoveries++ })
            }
        }
        compose.onNodeWithTag("mitra_input").assertDoesNotExist()
        compose.onNodeWithTag("mitra_chat").performScrollToNode(hasTestTag("mitra_discover"))
        compose.onNodeWithTag("mitra_discover").performClick()
        compose.runOnIdle { assertEquals(1, discoveries) }
    }

    @Test fun schemeSearchSelectsActualSchemeId() {
        var schemeId by mutableStateOf("")
        compose.setContent {
            JanSahayakTheme {
                MitraContent(MitraUiState(availableSchemes = listOf(pension, health), selectedSchemeId = schemeId),
                    "English", {}, {}, { schemeId = it }, {}, {}, {}, {})
            }
        }
        compose.onNodeWithTag("mitra_input").assertIsNotEnabled()
        compose.onNodeWithTag("mitra_scheme_selector").performClick()
        compose.onNodeWithTag("mitra_scheme_search").performTextInput("Health")
        compose.onNodeWithTag("mitra_scheme_pension").assertDoesNotExist()
        compose.onNodeWithTag("mitra_scheme_health").performClick()
        compose.runOnIdle { assertEquals("health", schemeId) }
        compose.onNodeWithTag("mitra_input").assertIsEnabled()
    }

    @Test fun suggestionsAndVoiceUseCallbacks() {
        var question = ""
        var voiceCalls = 0
        compose.setContent {
            JanSahayakTheme {
                MitraContent(MitraUiState(availableSchemes = listOf(pension), selectedSchemeId = pension.id),
                    "English", {}, {}, {}, {}, {}, { voiceCalls++ }, { question = it })
            }
        }
        val chat = compose.onNodeWithTag("mitra_chat")
        chat.performScrollToNode(hasTestTag("mitra_privacy"))
        compose.onNodeWithTag("mitra_privacy").assertIsDisplayed()
        chat.performScrollToNode(hasTestTag("mitra_question_2"))
        compose.onNodeWithTag("mitra_question_2").performClick()
        compose.onNodeWithContentDescription("Speak").performClick()
        compose.runOnIdle {
            assertEquals("What documents do I need?", question)
            assertEquals(1, voiceCalls)
        }
    }

    @Test fun editableDraftAndLanguageSwitchWork() {
        var draft by mutableStateOf("")
        var sent = ""
        var language by mutableStateOf("English")
        compose.setContent {
            JanSahayakTheme {
                MitraContent(MitraUiState(availableSchemes = listOf(pension), selectedSchemeId = pension.id,
                    messageInput = draft, messages = listOf(MitraMessage("assistant", "Example response"))),
                    language, { language = it }, {}, {}, { draft = it }, { sent = draft }, {}, {})
            }
        }
        compose.onNodeWithContentDescription("Send message").assertIsNotEnabled()
        compose.onNodeWithTag("mitra_input").performTextInput("Benefits?")
        compose.onNodeWithContentDescription("Send message").performClick()
        compose.runOnIdle { assertEquals("Benefits?", sent) }
        compose.onNodeWithText("हिन्दी").performClick()
        compose.onNodeWithContentDescription("भेजें").assertExists()
    }
}
