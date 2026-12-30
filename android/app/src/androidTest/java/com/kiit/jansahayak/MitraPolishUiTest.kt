package com.kiit.jansahayak

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kiit.jansahayak.features.mitra.LiveSetup
import com.kiit.jansahayak.features.mitra.LiveControls
import com.kiit.jansahayak.features.mitra.AssistantComposer
import com.kiit.jansahayak.features.mitra.AssistantQuickActions
import com.kiit.jansahayak.features.mitra.AssistantState
import com.kiit.jansahayak.features.mitra.AssistantVoiceMode
import com.kiit.jansahayak.features.mitra.AssistantVoiceUi
import com.kiit.jansahayak.features.mitra.AssistantWelcome
import com.kiit.jansahayak.features.mitra.MitraHeader
import com.kiit.jansahayak.features.mitra.workspace.FamilyInput
import com.kiit.jansahayak.features.mitra.workspace.FamilyInputCard
import com.kiit.jansahayak.features.mitra.workspace.WorkspaceHeader
import com.kiit.jansahayak.features.mitra.workspace.WorkspaceLocationCard
import com.kiit.jansahayak.features.mitra.workspace.WorkspaceTabs
import com.kiit.jansahayak.ui.theme.HomeCream
import com.kiit.jansahayak.ui.theme.JanSahayakTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MitraPolishUiTest {
    @get:Rule val compose = createComposeRule()

    @OptIn(ExperimentalTestApi::class)
    @Test fun headersUseHomeCreamAndRetainLanguageAndBackControls() {
        val language = mutableStateOf("English")
        var back = 0
        compose.setContent {
            JanSahayakTheme {
                Column {
                    MitraHeader(language.value, { language.value = it }) { back++ }
                    WorkspaceHeader(language.value == "Hindi") { back++ }
                }
            }
        }
        fun assertCream(tag: String) {
            val pixels = compose.onNodeWithTag(tag).captureToImage().toPixelMap()
            // The empty upper corner is the same solid cream as the Home header.
            assertEquals(HomeCream.toArgb(), pixels[1, 1].toArgb())
        }
        assertCream("mitra_header")
        assertCream("workspace_header")
        compose.onNodeWithText("ENG").assertIsSelected()
        compose.onNodeWithText("EN").assertDoesNotExist()
        compose.onNodeWithText("हिन्दी").performClick()
        compose.onNodeWithText("मित्र").assertIsDisplayed()
        assertCream("mitra_header")
        assertCream("workspace_header")
        compose.onNodeWithContentDescription("वापस").performClick()
        compose.onNodeWithContentDescription("मित्र पर वापस").performClick()
        compose.runOnIdle { assertEquals(2, back) }
        compose.onNodeWithText("ENG").performClick()
        compose.onNodeWithText("Ask Mitra").assertIsDisplayed()
    }

    @Test fun compactActionsRetainCallbacksAndBusyState() {
        val enabled = mutableStateOf(true)
        val hi = mutableStateOf(false)
        val calls = mutableListOf<String>()
        compose.setContent {
            JanSahayakTheme {
                Box(Modifier.width(320.dp)) {
                    AssistantQuickActions(hi.value, enabled.value, { calls.add("family") },
                        { calls.add("scheme") }, { calls.add("reset") })
                }
            }
        }
        compose.onNodeWithTag("mitra_new_chat").assertTextEquals("New chat")
        listOf("mitra_family", "mitra_scheme_chat", "mitra_new_chat").forEach {
            compose.onNodeWithTag(it).assertIsDisplayed().performClick()
        }
        compose.runOnIdle {
            assertEquals(listOf("family", "scheme", "reset"), calls)
            enabled.value = false
            hi.value = true
        }
        compose.onNodeWithTag("mitra_family").assertIsNotEnabled()
        compose.onNodeWithText("योजना चैट").assertIsDisplayed()
        compose.onNodeWithTag("mitra_new_chat").assertTextEquals("नई चैट").assertIsNotEnabled()
    }

    @Test fun starterFillsDraftWithoutSending() {
        var draft = ""
        var voiceCalls = 0
        compose.setContent {
            JanSahayakTheme {
                Box(Modifier.width(320.dp)) {
                    AssistantWelcome(false, true, { voiceCalls++ }, true) { draft = it }
                }
            }
        }
        compose.onNodeWithTag("mitra_example_student").performClick()
        compose.runOnIdle {
            assertEquals("I need a scholarship", draft)
            assertEquals(0, voiceCalls)
        }
        compose.onNodeWithText("Mitra Live").performClick()
        compose.runOnIdle { assertEquals(1, voiceCalls) }
    }

    @Test fun livePreviewDoesNotStartRecordingAndTalkNowInterruptsSpeech() {
        var previews = 0
        var interruptions = 0
        val running = mutableStateOf(false)
        compose.setContent {
            JanSahayakTheme {
                val idle = AssistantVoiceUi(AssistantVoiceMode.OFF, false, false, null,
                    {}, { running.value = true }, {}, preview = { previews++ }, interrupt = { interruptions++ })
                if (running.value) LiveControls(false, idle.copy(mode = AssistantVoiceMode.HANDS_FREE, speaking = true), false)
                else LiveSetup(false, idle) {}
            }
        }
        compose.onNodeWithText("Auto").performClick()
        compose.runOnIdle {
            assertEquals(1, previews)
            assertEquals(false, running.value)
        }
        compose.onNodeWithTag("live_start").performClick()
        compose.onNodeWithText("Talk now").performClick()
        compose.runOnIdle { assertEquals(1, interruptions) }
    }

    @Test fun workspaceTabsShowSelectedSectionAndBackCallback() {
        val selected = mutableStateOf("family")
        val hi = mutableStateOf(false)
        var back = 0
        compose.setContent {
            JanSahayakTheme {
                Column(Modifier.width(320.dp)) {
                    WorkspaceHeader(hi.value) { back++ }
                    WorkspaceTabs(hi.value, selected.value) { selected.value = it }
                }
            }
        }
        compose.onNodeWithTag("workspace_tab_family").assertIsSelected()
        compose.onNodeWithTag("workspace_tab_tasks").performClick().assertIsSelected()
        compose.onNodeWithTag("workspace_tab_memory").performClick().assertIsSelected()
        compose.onNodeWithContentDescription("Back to Mitra").performClick()
        compose.runOnIdle {
            assertEquals(1, back)
            hi.value = true
        }
        compose.onNodeWithText("स्मृति").assertIsDisplayed()
        compose.onNodeWithContentDescription("मित्र पर वापस").assertIsDisplayed()
    }

    @Test fun workspaceLocationInputsRemainEditable() {
        val state = mutableStateOf("")
        val district = mutableStateOf("")
        compose.setContent {
            JanSahayakTheme {
                Column(Modifier.width(320.dp)) {
                    WorkspaceLocationCard(false, state.value, district.value,
                        { state.value = it }, { district.value = it })
                }
            }
        }
        compose.onNodeWithTag("workspace_state").performTextInput("Bihar")
        compose.onNodeWithTag("workspace_district").performTextInput("Patna")
        compose.runOnIdle {
            assertEquals("Bihar", state.value)
            assertEquals("Patna", district.value)
        }
    }

    @Test fun memberFormRetainsInputsAndValidation() {
        val member = mutableStateOf(FamilyInput("Member 1"))
        compose.setContent {
            JanSahayakTheme {
                Box(Modifier.width(320.dp)) {
                    FamilyInputCard(member.value, false, { member.value = it }, {}, false)
                }
            }
        }
        compose.onNodeWithTag("workspace_member_need").performTextInput("Pension")
        compose.onNodeWithTag("workspace_member_age").performTextInput("61")
        compose.runOnIdle {
            assertEquals("Pension", member.value.need)
            assertEquals("61", member.value.age)
            assertEquals(true, member.value.valid())
        }
    }

    @Test fun composerKeepsDisabledSendVisibleAndRequiresText() {
        val draft = mutableStateOf("")
        var sent = ""
        compose.setContent {
            JanSahayakTheme {
                Box(Modifier.width(320.dp)) {
                    AssistantComposer(AssistantState(input = draft.value), false,
                        AssistantVoiceUi(AssistantVoiceMode.OFF, false, false, null, {}, {}, {}),
                        { draft.value = it }, { sent = draft.value })
                }
            }
        }
        compose.onNodeWithContentDescription("Send message").assertIsDisplayed().assertIsNotEnabled()
        compose.onNodeWithTag("mitra_assistant_input").performTextInput("Pension")
        compose.onNodeWithContentDescription("Send message").assertIsEnabled().performClick()
        compose.runOnIdle { assertEquals("Pension", sent) }
    }
}
