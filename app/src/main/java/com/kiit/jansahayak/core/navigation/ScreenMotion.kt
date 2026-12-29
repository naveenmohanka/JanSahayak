package com.kiit.jansahayak.core.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.ui.unit.IntOffset
import androidx.navigation.NavBackStackEntry

private typealias ScreenTransition = AnimatedContentTransitionScope<NavBackStackEntry>

private val dockRoutes = setOf(Routes.HOME, Routes.SCHEMES, Routes.SAVED, Routes.PROFILE)
private val settle = CubicBezierEasing(.24f, .08f, .18f, 1f)
private val forward = tween<IntOffset>(durationMillis = 370, easing = settle)
private val back = tween<IntOffset>(durationMillis = 330, easing = settle)

// Both layers share one timeline. The opaque front page covers the trailing page
// throughout the move, so text never crossfades or exposes the NavHost background.
private fun ScreenTransition.rearTravel(distance: Int, mitra: Boolean): Int = when {
    mitra -> distance / 10
    initialState.destination.route in dockRoutes && targetState.destination.route in dockRoutes ->
        distance // Adjacent dock pages travel together, edge to edge.
    else -> distance / 4 // Details move over the list and reveal it again on Back.
}

internal fun ScreenTransition.screenEnter(mitra: Boolean): EnterTransition =
    slideIntoContainer(if (mitra) SlideDirection.Up else SlideDirection.Start, forward)

internal fun ScreenTransition.screenExit(mitra: Boolean): ExitTransition =
    slideOutOfContainer(if (mitra) SlideDirection.Up else SlideDirection.Start, forward) {
        rearTravel(it, mitra)
    }

internal fun ScreenTransition.screenReturn(mitra: Boolean): EnterTransition =
    slideIntoContainer(if (mitra) SlideDirection.Down else SlideDirection.End, back) {
        rearTravel(it, mitra)
    }

internal fun ScreenTransition.screenDismiss(mitra: Boolean): ExitTransition =
    slideOutOfContainer(if (mitra) SlideDirection.Down else SlideDirection.End, back)
