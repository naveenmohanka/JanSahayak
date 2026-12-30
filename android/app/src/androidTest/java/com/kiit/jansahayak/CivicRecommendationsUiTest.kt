package com.kiit.jansahayak

import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kiit.jansahayak.data.remote.dto.NormalizedSchemeDto
import com.kiit.jansahayak.data.remote.dto.RecommendationResultDto
import com.kiit.jansahayak.data.remote.dto.RecommendationRowDto
import com.kiit.jansahayak.features.schemes.EligibilityField
import com.kiit.jansahayak.features.schemes.ProfileRecommendationForm
import com.kiit.jansahayak.features.schemes.ProfileRecommendationResults
import com.kiit.jansahayak.features.schemes.RecommendationFormActions
import com.kiit.jansahayak.features.schemes.RecommendationFormState
import com.kiit.jansahayak.ui.theme.JanSahayakTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CivicRecommendationsUiTest {
    @get:Rule val compose = createComposeRule()

    @Test fun optionalFormKeepsActionsAndCategorySelection() {
        var location by mutableStateOf("")
        var category by mutableStateOf("")
        var imports = 0
        var submits = 0
        var more = 0
        compose.setContent {
            JanSahayakTheme {
                ProfileRecommendationForm(
                    RecommendationFormState(state = location, category = category,
                        categories = listOf("pension", "agriculture"),
                        fields = listOf(EligibilityField("age", "number", emptyList())),
                        canShowMore = true),
                    false, {}, RecommendationFormActions(
                        { location = it }, {}, { category = it }, { _, _ -> }, { more++ },
                        { imports++ }, { submits++ }, { location = ""; category = "" })
                )
            }
        }
        val list = compose.onNodeWithTag("recommendation_form")
        list.performScrollToNode(hasTestTag("recommendation_state"))
        compose.onNodeWithTag("recommendation_state").performTextInput("Bihar")
        compose.onNodeWithTag("recommendation_state").performImeAction()
        compose.waitForIdle()
        list.performScrollToNode(hasText("Use saved farmer details"))
        compose.onNodeWithText("Use saved farmer details").performClick()
        list.performScrollToNode(hasTestTag("recommendation_category_pension"))
        compose.onNodeWithTag("recommendation_category_pension").performClick().assertIsSelected()
        list.performScrollToNode(hasText("Show more optional questions"))
        compose.onNodeWithText("Show more optional questions").performClick()
        list.performScrollToNode(hasText("Find schemes for me"))
        compose.onNodeWithText("Find schemes for me").assertIsEnabled().performClick()
        compose.runOnIdle {
            assertEquals("Bihar", location)
            assertEquals("pension", category)
            assertEquals(1, imports)
            assertEquals(1, more)
            assertEquals(1, submits)
        }
        list.performScrollToNode(hasText("Clear answers"))
        compose.onNodeWithText("Clear answers").performClick()
        compose.runOnIdle { assertEquals("", location); assertEquals("", category) }
    }

    @Test fun resultsOpenCorrectSchemeAndKeepNotMetCollapsed() {
        val first = scheme("first", "Pension example")
        val second = scheme("second", "Health example")
        val result = RecommendationResultDto("curated_active", 2, 0,
            mapOf("UNKNOWN" to 1, "NOT_ELIGIBLE" to 1),
            listOf(
                RecommendationRowDto(first, "UNKNOWN", "UNKNOWN", listOf("age"), "Need age", null),
                RecommendationRowDto(second, "NOT_ELIGIBLE", "KNOWN", emptyList(), "Conditions not met", null)
            ))
        var opened = ""
        compose.setContent {
            JanSahayakTheme { ProfileRecommendationResults(result, false, {}) { opened = it.id } }
        }
        val list = compose.onNodeWithTag("recommendation_results")
        list.performScrollToNode(hasTestTag("recommendation_card_first"))
        list.performScrollToNode(hasText("Geographic applicability unconfirmed"))
        compose.onNodeWithText("Geographic applicability unconfirmed").assertIsDisplayed()
        compose.onNodeWithTag("recommendation_card_first").performClick()
        compose.runOnIdle { assertEquals("first", opened) }
        list.performScrollToNode(hasTestTag("recommendation_toggle_not_met"))
        compose.onNodeWithTag("recommendation_card_second").assertDoesNotExist()
        compose.onNodeWithTag("recommendation_toggle_not_met").performClick()
        list.performScrollToNode(hasTestTag("recommendation_card_second"))
        compose.onNodeWithTag("recommendation_card_second").performClick()
        compose.runOnIdle { assertEquals("second", opened) }
    }

    private fun scheme(id: String, name: String) = NormalizedSchemeDto(
        id = id, name = name, classification = "VERIFIED_SCHEME", governmentLevel = "central",
        states = emptyList(), districts = emptyList(), scopeKnown = true, category = "pension",
        description = null, benefits = emptyList(), documents = emptyList(), evidence = emptyList(),
        conditions = emptyList(), groups = emptyList(), informationUrl = null, applicationUrl = null,
        deadline = null, sources = emptyList(), verifiedAt = null, freshness = null
    )
}
