package com.kiit.jansahayak

import com.kiit.jansahayak.core.navigation.Routes
import com.kiit.jansahayak.core.navigation.resolveStartRoute
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class StartupRoutePolicyTest {
    @Test fun firstGuestLaunchStartsLanguageSelectionWithoutAuth() = runBlocking {
        assertEquals(Routes.LANGUAGE_SELECTION, resolveStartRoute(false, false) {
            error("Guest mode must not call authentication")
        })
    }

    @Test fun returningGuestGoesHomeWithoutAuth() = runBlocking {
        assertEquals(Routes.HOME, resolveStartRoute(false, true) {
            error("Guest mode must not call authentication")
        })
    }

    @Test fun enabledAuthRequiresValidSessionEvenAfterGuestOnboarding() = runBlocking {
        assertEquals(Routes.PHONE_AUTH, resolveStartRoute(true, true) { false })
        assertEquals(Routes.HOME, resolveStartRoute(true, false) { true })
    }
}
