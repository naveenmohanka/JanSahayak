package com.kiit.jansahayak

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kiit.jansahayak.data.remote.api.MitraAssistantApi
import com.kiit.jansahayak.features.mitra.*
import com.kiit.jansahayak.features.mitra.workspace.*
import com.kiit.jansahayak.ui.theme.JanSahayakTheme
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.IOException

@RunWith(AndroidJUnit4::class)
class DemoColdStartTest {
    @get:Rule val compose = createComposeRule()

    @Test fun delayedServerOfflineGuideAndManualRetry() {
        val gate = CompletableDeferred<Unit>()
        var calls = 0
        val api = object : MitraAssistantApi {
            override suspend fun workspace(request: WorkspaceRequest): WorkspaceResponse = error("Unexpected")
            override suspend fun guide(request: GuideRequest): GuideAnswer = error("Unexpected")
            override suspend fun interpret(request: AssistantTurn): AssistantAnswer {
                calls++
                if (calls == 1) {
                    gate.await()
                    throw IOException("Simulated cold start")
                }
                return AssistantAnswer(AssistantDraft(issue = "education", state = "Bihar"), "district", "")
            }
        }
        val vm = MitraAssistantViewModel(api)
        compose.setContent { JanSahayakTheme { MitraAssistantScreen(vm, "English", {}, {}, {}) } }
        compose.runOnIdle {
            vm.setInput("Main Bihar ka student hoon college fees mein help chahiye")
            vm.send(false)
            vm.send(false)
        }
        compose.onNodeWithTag("mitra_loading").assertExists()
        compose.onNodeWithTag("busy_offline").performScrollTo().performClick()
        compose.onNodeWithTag("local_guide").performScrollToIndex(1)
        compose.waitUntil(10000) { compose.onAllNodesWithTag("student_guide").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("student_BR-BSCC-001").performScrollTo().performClick()
        compose.onNodeWithText("Proof of admission", substring = true).assertExists()
        compose.onNodeWithText("Back").performClick()
        compose.runOnIdle { assertEquals(1, calls); gate.complete(Unit) }
        compose.waitUntil(10000) { vm.state.value.retryIntake && !vm.state.value.busy }
        compose.onNodeWithTag("mitra_retry").performScrollTo().performClick()
        compose.waitUntil(10000) { vm.state.value.draft.state == "Bihar" }
        compose.runOnIdle {
            assertEquals(2, calls)
            assertEquals(1, vm.state.value.messages.count { it.role == "user" })
            assertFalse(vm.state.value.retryIntake)
            assertFalse(vm.state.value.busy)
        }
    }
}
