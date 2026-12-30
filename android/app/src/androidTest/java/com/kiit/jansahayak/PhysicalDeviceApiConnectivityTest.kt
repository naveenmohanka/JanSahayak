
package com.kiit.jansahayak

import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.gson.Gson
import com.kiit.jansahayak.data.remote.dto.DiscoverSchemesRequestDto
import com.kiit.jansahayak.data.repository.RemoteSchemeDiscoveryRepository
import com.kiit.jansahayak.data.repository.SchemeDiscoveryResult
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Ignore
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PhysicalDeviceApiConnectivityTest {

    @Ignore("Live backend integration test; run separately when backend is available.")
    @Test
    fun repositoryPostsDiscoveryRequestToBackend() {
        runBlocking {
            val result = RemoteSchemeDiscoveryRepository().discoverSchemes(
                DiscoverSchemesRequestDto(
                    state = "Jharkhand",
                    district = "East Singhbhum",
                    panchayat = "Mango",
                    issue = "agriculture",
                    income = 200000.0,
                    occupation = "farmer"
                )
            )

            assertTrue(
                "Expected HTTP success, got $result",
                result is SchemeDiscoveryResult.Success
            )

            result as SchemeDiscoveryResult.Success

            Log.i(
                LOG_TAG,
                "HTTP ${result.statusCode}: ${Gson().toJson(result.schemes)}"
            )
        }
    }

    private companion object {
        const val LOG_TAG = "JanSahayakApiTest"
    }
}
