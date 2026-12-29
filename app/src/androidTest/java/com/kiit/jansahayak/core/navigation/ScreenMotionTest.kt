package com.kiit.jansahayak.core.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ScreenMotionTest {
    @get:Rule val compose = createComposeRule()
    private lateinit var controller: NavHostController

    @Test fun dockPagesStayOpaqueAndShareAnEdgeInBothDirections() {
        compose.setContent {
            controller = rememberNavController()
            Box(Modifier.size(240.dp, 120.dp).testTag("viewport").background(Color.Blue)) {
                NavHost(
                    controller, startDestination = Routes.HOME,
                    enterTransition = { screenEnter(false) },
                    exitTransition = { screenExit(false) },
                    popEnterTransition = { screenReturn(false) },
                    popExitTransition = { screenDismiss(false) }
                ) {
                    composable(Routes.HOME) { Box(Modifier.fillMaxSize().background(Color.Red)) }
                    composable(Routes.SCHEMES) { Box(Modifier.fillMaxSize().background(Color.Green)) }
                }
            }
        }
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        compose.runOnIdle { controller.navigate(Routes.SCHEMES) }
        val first = boundaryAfter(96)
        val second = boundaryAfter(80)
        assertTrue("New page should move left", second < first)
        compose.mainClock.advanceTimeBy(500)
        compose.runOnIdle { controller.popBackStack() }
        val backStart = boundaryAfter(96)
        val backEnd = boundaryAfter(80)
        assertTrue("Back should reveal Home from the left", backStart < backEnd)
        compose.mainClock.autoAdvance = true
    }

    private fun boundaryAfter(ms: Long): Int {
        compose.mainClock.advanceTimeBy(ms)
        val pixels = compose.onNodeWithTag("viewport").captureToImage().toPixelMap()
        val y = pixels.height / 2
        val edge = (0 until pixels.width).first { pixels[it, y].green > .9f }
        assertTrue(edge > 0)
        for (x in 0 until pixels.width) {
            val color = pixels[x, y]
            assertTrue("Exposed background at x=$x", color.blue < .05f)
            assertTrue(if (x < edge) color.red > .9f else color.green > .9f)
        }
        return edge
    }
}
