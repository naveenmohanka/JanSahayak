package com.kiit.jansahayak

import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kiit.jansahayak.data.model.Scheme
import com.kiit.jansahayak.features.mitra.AssistantComposer
import com.kiit.jansahayak.features.mitra.AssistantDraft
import com.kiit.jansahayak.features.mitra.AssistantReview
import com.kiit.jansahayak.features.mitra.AssistantState
import com.kiit.jansahayak.features.mitra.AssistantVoiceMode
import com.kiit.jansahayak.features.mitra.AssistantVoiceUi
import com.kiit.jansahayak.features.mitra.MitraContent
import com.kiit.jansahayak.features.mitra.MitraMessage
import com.kiit.jansahayak.features.mitra.MitraUiState
import com.kiit.jansahayak.ui.theme.JanSahayakTheme
import com.kiit.jansahayak.features.documents.*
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

    @Test fun handsFreeRequiresExplicitConsent() {
        var starts = 0
        compose.setContent {
            JanSahayakTheme {
                AssistantComposer(AssistantState(), false,
                    AssistantVoiceUi(AssistantVoiceMode.OFF, false, false, null,
                        {}, { starts++ }, {}), {}, {})
            }
        }
        compose.onNodeWithTag("mitra_hands_free").performClick()
        compose.runOnIdle { assertEquals(0, starts) }
        compose.onNodeWithText("Cancel").performClick()
        compose.runOnIdle { assertEquals(0, starts) }
        compose.onNodeWithTag("mitra_hands_free").performClick()
        compose.onNodeWithText("Start hands-free").performClick()
        compose.runOnIdle { assertEquals(1, starts) }
    }

    @Test fun reviewRequiresExplicitConfirmation() {
        var searches = 0
        compose.setContent {
            JanSahayakTheme {
                AssistantReview(AssistantDraft("Bihar", "Patna", "agriculture"),
                    false, false, {}, { searches++ })
            }
        }
        compose.onNodeWithText("State: Bihar").assertIsDisplayed()
        compose.onNodeWithText("District: Patna").assertIsDisplayed()
        compose.runOnIdle { assertEquals(0, searches) }
        compose.onNodeWithTag("mitra_confirm_search").performClick()
        compose.runOnIdle { assertEquals(1, searches) }
    }

    @Test fun guideActionsRequireExplicitSelection() {
        var action = ""
        compose.setContent {
            JanSahayakTheme {
                com.kiit.jansahayak.features.mitra.GuideActions(2, false, true,
                    { next, _ -> action = next }, {})
            }
        }
        compose.runOnIdle { assertEquals("", action) }
        compose.onNodeWithTag("guide_compare").performClick()
        compose.runOnIdle { assertEquals("compare", action) }
    }

    @Test fun documentChecklistIsManualAndClearsWhenClosed() {
        val scheme = pension.copy(requiredDocuments = listOf("Land Ownership Records", "Bank Passbook"))
        compose.setContent { JanSahayakTheme { DocumentAssistantButton(scheme, false) } }
        compose.onNodeWithTag("document_assistant_pension").performClick()
        val list = compose.onNodeWithTag("document_list")
        list.performScrollToNode(hasTestTag("document_row_0"))
        compose.onNodeWithTag("document_row_0").assertIsOff().performClick().assertIsOn()
        list.performScrollToNode(hasTestTag("document_progress"))
        compose.onNodeWithText("1 ready · 1 to review").assertExists()
        compose.onNodeWithTag("documents_close").performClick()
        compose.onNodeWithTag("document_assistant_pension").performClick()
        compose.onNodeWithText("0 ready · 2 to review").assertExists()
    }

    @Test fun photoSuggestionRequiresExplicitConfirmation() {
        var selected = -1
        compose.setContent {
            JanSahayakTheme {
                DocumentScanPanel(ScanResult(ScanState.SUGGESTION, 0), listOf(DocumentNeed("Passbook")),
                    intArrayOf(), false, {}, { selected = it }, {})
            }
        }
        compose.runOnIdle { assertEquals(-1, selected) }
        compose.onNodeWithTag("document_confirm").performClick()
        compose.runOnIdle { assertEquals(0, selected) }
    }

    @Test fun bundledOcrReadsSyntheticHeadingWithoutPersonalData() {
        val photo = android.graphics.Bitmap.createBitmap(1300, 350, android.graphics.Bitmap.Config.ARGB_8888)
        try {
            val canvas = android.graphics.Canvas(photo)
            canvas.drawColor(android.graphics.Color.WHITE)
            val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                textSize = 68f
                color = android.graphics.Color.BLACK
            }
            canvas.drawText("LAND OWNERSHIP RECORDS", 40f, 175f, paint)
            val image = com.google.mlkit.vision.common.InputImage.fromBitmap(photo, 0)
            val result = classifyImage(image, listOf(DocumentNeed("Bank Passbook"), DocumentNeed("Land Ownership Records")))
            assertEquals(ScanResult(ScanState.SUGGESTION, 1), result)
        } finally {
            photo.recycle()
        }
    }
}
