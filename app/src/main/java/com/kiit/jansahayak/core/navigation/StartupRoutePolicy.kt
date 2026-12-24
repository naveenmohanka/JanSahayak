package com.kiit.jansahayak.core.navigation

internal fun guestStartRoute(onboardingCompleted: Boolean): String =
    if (onboardingCompleted) Routes.HOME else Routes.LANGUAGE_SELECTION

/** Guest development mode avoids both Firebase and demo-session network checks. */
internal suspend fun resolveStartRoute(
    authenticationRequired: Boolean,
    guestOnboardingCompleted: Boolean,
    hasAuthenticatedSession: suspend () -> Boolean
): String {
    if (!authenticationRequired) return guestStartRoute(guestOnboardingCompleted)
    return if (hasAuthenticatedSession()) Routes.HOME else Routes.PHONE_AUTH
}
