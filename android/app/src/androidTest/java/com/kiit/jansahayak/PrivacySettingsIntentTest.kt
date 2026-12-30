package com.kiit.jansahayak

import android.provider.Settings
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.kiit.jansahayak.features.profile.appDetailsSettingsIntent
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PrivacySettingsIntentTest {
    @Test
    fun opensOnlyThisAppsUserControlledSettings() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val intent = appDetailsSettingsIntent(context.packageName)
        assertEquals(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, intent.action)
        assertEquals("package", intent.data?.scheme)
        assertEquals(context.packageName, intent.data?.schemeSpecificPart)
    }
}
