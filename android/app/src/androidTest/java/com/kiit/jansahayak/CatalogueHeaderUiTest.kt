package com.kiit.jansahayak

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kiit.jansahayak.features.schemes.CatalogueHeader
import com.kiit.jansahayak.features.schemes.CatalogueSearchActions
import com.kiit.jansahayak.features.schemes.NormalizedFilters
import com.kiit.jansahayak.data.repository.NormalizedQuery
import com.kiit.jansahayak.ui.theme.JanSahayakTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CatalogueHeaderUiTest {
    @get:Rule val compose = createComposeRule()

    @Test fun searchAndFiltersHighlightOnlyTheOpenMode() {
        val open = mutableStateOf(false)
        val hindi = mutableStateOf(false)
        var searches = 0
        var clears = 0
        fun search() { searches++; open.value = false }
        compose.setContent {
            JanSahayakTheme {
                Column(Modifier.width(320.dp)) {
                    CatalogueSearchActions(hindi.value, open.value, ::search,
                        { open.value = !open.value }, { clears++; open.value = false })
                    if (open.value) NormalizedFilters(NormalizedQuery(), {}, hindi.value, ::search)
                }
            }
        }
        val search = compose.onNodeWithTag("catalogue_search")
        val filters = compose.onNodeWithTag("catalogue_filters")
        search.assertIsSelected()
        filters.assertIsNotSelected().performClick().assertIsSelected()
        search.assertIsNotSelected()
        compose.onNodeWithText("Apply filters").assertIsDisplayed()
        compose.runOnIdle { assertEquals(0, searches) }
        compose.onNodeWithText("Apply filters").performClick()
        search.assertIsSelected()
        filters.assertIsNotSelected()
        filters.performClick()
        compose.onNodeWithTag("catalogue_clear").performClick()
        search.assertIsSelected()
        filters.assertIsNotSelected()
        filters.performClick().performClick().assertIsNotSelected()
        search.assertIsSelected()
        compose.runOnIdle {
            assertEquals(1, searches)
            assertEquals(1, clears)
            hindi.value = true
        }
        filters.performClick().assertIsSelected()
        compose.onNodeWithText("फ़िल्टर लागू करें").assertIsDisplayed()
        search.performClick().assertIsSelected()
        filters.assertIsNotSelected()
        compose.runOnIdle { assertEquals(2, searches) }
    }

    @Test fun compactHeaderRetainsBothLanguagesAndBackAction() {
        val hindi = mutableStateOf(false)
        var backClicks = 0
        compose.setContent {
            JanSahayakTheme {
                Box(Modifier.width(320.dp)) {
                    CatalogueHeader(hindi.value) { backClicks++ }
                }
            }
        }
        compose.onNodeWithText("Scheme catalogue").assertIsDisplayed()
        compose.onNodeWithText("Verified schemes · recent closures").assertIsDisplayed()
        compose.onNodeWithContentDescription("Back").performClick()
        compose.runOnIdle {
            assertEquals(1, backClicks)
            hindi.value = true
        }
        compose.onNodeWithText("योजना सूची").assertIsDisplayed()
        compose.onNodeWithText("सत्यापित योजनाएँ · हाल में बंद आवेदन").assertIsDisplayed()
        compose.onNodeWithContentDescription("वापस").performClick()
        compose.runOnIdle { assertEquals(2, backClicks) }
    }
}
