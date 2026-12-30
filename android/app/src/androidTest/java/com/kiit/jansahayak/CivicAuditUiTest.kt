package com.kiit.jansahayak

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kiit.jansahayak.data.repository.ProfilePreferencesRepository
import com.kiit.jansahayak.features.profile.ProfileScreen
import com.kiit.jansahayak.features.profile.ProfileViewModel
import com.kiit.jansahayak.features.schemes.EligibilityField
import com.kiit.jansahayak.features.schemes.EligibilityInput
import com.kiit.jansahayak.features.schemes.SchemeCategoryFilter
import com.kiit.jansahayak.ui.theme.JanSahayakTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.Flow
import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CivicAuditUiTest {
    @get:Rule val compose = createComposeRule()

    @Test fun profileSaveFailureKeepsDialogAndDraftForRetry() {
        val repo = ProfilePreferencesRepository(FailingOnceStore())
        compose.setContent {
            JanSahayakTheme {
                val vm: ProfileViewModel = viewModel(initializer = { ProfileViewModel(repo) })
                ProfileScreen(onBack = {}, onAboutClick = {}, viewModel = vm)
            }
        }
        compose.onNodeWithText("Edit Profile").performClick()
        compose.onAllNodes(hasSetTextAction())[0].performTextInput("Audit Tester")
        compose.onNodeWithText("Save").performClick()
        compose.onNodeWithText("Could not save profile. Please try again.").assertExists()
        compose.onNodeWithText("Audit Tester").assertExists()
        compose.onNodeWithText("Save").assertIsEnabled().performClick()
        compose.waitUntil(timeoutMillis = 5000) {
            compose.onAllNodesWithText("Save").fetchSemanticsNodes().isEmpty()
        }
        compose.waitUntil(timeoutMillis = 5000) {
            compose.onAllNodesWithText("Audit Tester").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test fun aboutOptionNavigatesInsteadOfShowingTheOldDialog() {
        val repo = ProfilePreferencesRepository(FailingOnceStore())
        var opened = false
        compose.setContent {
            JanSahayakTheme {
                val vm: ProfileViewModel = viewModel(initializer = { ProfileViewModel(repo) })
                ProfileScreen(onBack = {}, onAboutClick = { opened = true }, viewModel = vm)
            }
        }
        compose.onNodeWithTag("profile_list").performScrollToNode(hasText("About JanSahayak"))
        compose.onNodeWithText("About JanSahayak").performClick()
        compose.runOnIdle { assertEquals(true, opened) }
        compose.onNodeWithText("Close").assertDoesNotExist()
    }

    @Test fun hindiLabelsKeepOriginalSelectionValues() {
        var answer by mutableStateOf("")
        var categoryClicks = 0
        compose.setContent {
            JanSahayakTheme {
                Column {
                    EligibilityInput(EligibilityField("gender", "text", emptyList()), answer, true, true) { answer = it }
                    SchemeCategoryFilter("pension", false, true) { categoryClicks++ }
                }
            }
        }
        compose.onNodeWithText("लिंग").assertIsDisplayed()
        compose.onNodeWithText("महिला").performClick()
        compose.onNodeWithText("पेंशन").performClick()
        compose.runOnIdle {
            assertEquals("female", answer)
            assertEquals(1, categoryClicks)
        }
    }

    private class FailingOnceStore : DataStore<Preferences> {
        private val values = MutableStateFlow(emptyPreferences())
        private var fail = true
        override val data: Flow<Preferences> = values

        override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences {
            if (fail) {
                fail = false
                throw IOException("Test storage unavailable")
            }
            val updated = transform(values.value)
            values.value = updated
            return updated
        }
    }
}
