package com.kiit.jansahayak

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kiit.jansahayak.data.repository.ProfilePreferencesRepository
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class GuestOnboardingPersistenceTest {
    @Test
    fun newGuestDoesNotNeedPhoneAndPreferencesSurviveReopen() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val directory = File(context.cacheDir, "guest-test-${UUID.randomUUID()}")
        check(directory.mkdirs())
        val file = File(directory, "profile.preferences_pb")
        suspend fun withRepository(block: suspend (ProfilePreferencesRepository) -> Unit) {
            val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
            try {
                block(ProfilePreferencesRepository(PreferenceDataStoreFactory.create(scope = scope) { file }))
            } finally {
                scope.coroutineContext[Job]?.cancelAndJoin()
            }
        }
        try {
            withRepository {
                assertFalse(it.profile.first().onboardingCompleted)
                it.saveLanguage("Hindi")
                it.completeGuestOnboarding()
            }
            withRepository {
                val restored = it.profile.first()
                assertTrue(restored.onboardingCompleted)
                assertEquals("", restored.mobileNumber)
                assertEquals("Hindi", restored.language)
                // A separately added optional contact is not removed on repeat setup.
                it.saveProfile("Test guest", "0000000000", "")
                it.completeGuestOnboarding()
                assertEquals("0000000000", it.profile.first().mobileNumber)
            }
        } finally {
            directory.deleteRecursively()
        }
        Unit
    }
}
