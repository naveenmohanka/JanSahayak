package com.kiit.jansahayak

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kiit.jansahayak.data.remote.dto.FarmerProfileDto
import com.kiit.jansahayak.data.repository.ProfilePreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class FarmerProfilePersistenceTest {
    @Test
    fun savedAnswersSurviveReopeningDataStoreAndUnknownIsNotFalse() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        // Isolated temporary storage; never change the app's real profile.
        val directory = File(context.cacheDir, "farmer-test-${UUID.randomUUID()}")
        check(directory.mkdirs())
        val file = File(directory, "test.preferences_pb")
        val profile = FarmerProfileDto(
            state = "Bihar", district = "Patna",
            familyHasCultivableLand = true,
            familyHasIncomeTaxPayer = false
        )
        suspend fun withRepository(block: suspend (ProfilePreferencesRepository) -> Unit) {
            val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
            try {
                val store = PreferenceDataStoreFactory.create(scope = scope) { file }
                block(ProfilePreferencesRepository(store))
            } finally {
                scope.coroutineContext[Job]?.cancelAndJoin()
            }
        }
        try {
            withRepository { it.saveFarmerProfile(profile) }
            withRepository {
                val restored = it.farmerProfile.first()
                assertEquals(profile, restored)
                assertEquals(false, restored?.familyHasIncomeTaxPayer)
                assertNull(restored?.familyHasExcludedPensioner)
                it.clearFarmerProfile()
                assertNull(it.farmerProfile.first())
            }
        } finally {
            directory.deleteRecursively()
        }
        Unit
    }
}
