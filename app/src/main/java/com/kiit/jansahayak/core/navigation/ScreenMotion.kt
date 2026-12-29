package com.kiit.jansahayak.core.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.navigation.NavBackStackEntry

private typealias ScreenTransition = AnimatedContentTransitionScope<NavBackStackEntry>

// Short travel keeps text readable and Start/End respects the layout direction.
internal fun ScreenTransition.screenEnter(mitra: Boolean): EnterTransition =
    fadeIn(tween(180, easing = LinearOutSlowInEasing)) +
        slideIntoContainer(
            if (mitra) SlideDirection.Up else SlideDirection.Start,
            tween(if (mitra) 300 else 250, easing = LinearOutSlowInEasing)
        ) { it / if (mitra) 10 else 12 }

internal fun ScreenTransition.screenExit(mitra: Boolean): ExitTransition =
    fadeOut(tween(135)) + if (mitra) {
        scaleOut(targetScale = .98f, animationSpec = tween(170))
    } else {
        slideOutOfContainer(SlideDirection.Start, tween(170)) { it / 24 }
    }

internal fun ScreenTransition.screenReturn(mitra: Boolean): EnterTransition =
    fadeIn(tween(175)) + if (mitra) {
        scaleIn(initialScale = .98f, animationSpec = tween(220))
    } else {
        slideIntoContainer(SlideDirection.End, tween(215, easing = LinearOutSlowInEasing)) { it / 24 }
    }

internal fun ScreenTransition.screenDismiss(mitra: Boolean): ExitTransition =
    fadeOut(tween(155)) +
        slideOutOfContainer(
            if (mitra) SlideDirection.Down else SlideDirection.End,
            tween(205, easing = FastOutSlowInEasing)
        ) { it / if (mitra) 10 else 12 }
