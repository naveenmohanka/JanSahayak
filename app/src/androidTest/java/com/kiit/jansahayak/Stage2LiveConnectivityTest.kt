package com.kiit.jansahayak

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kiit.jansahayak.data.remote.dto.DiscoverSchemesRequestDto
import com.kiit.jansahayak.data.remote.dto.FarmerProfileDto
import com.kiit.jansahayak.data.repository.RemoteSchemeDiscoveryRepository
import com.kiit.jansahayak.data.repository.SchemeDiscoveryResult
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

/** Synthetic requests only; no real profile data or AI generation. */
@RunWith(AndroidJUnit4::class)
class Stage2LiveConnectivityTest {
    @Test
    fun androidRepositoryReceivesStage2ResultsFromLiveBackend() = runBlocking {
        val repository = RemoteSchemeDiscoveryRepository()
        val general = DiscoverSchemesRequestDto(state = "Bihar", district = "Patna", issue = "agriculture")
        val legacy = repository.discoverSchemes(general)
        assertTrue("General discovery must succeed: ${legacy::class.simpleName}", legacy is SchemeDiscoveryResult.Success)
        val request = general.copy(
            farmerProfile = FarmerProfileDto(familyHasCultivableLand = true, familyHasIncomeTaxPayer = false)
        )
        val result = repository.discoverSchemes(request)
        assertTrue("Farmer discovery must succeed: ${result::class.simpleName}", result is SchemeDiscoveryResult.Success)
        val scheme = (result as SchemeDiscoveryResult.Success).schemes.single { it.id == "PM-KISAN-001" }
        val missing = requireNotNull(scheme.assessmentDetails?.missingInformation)
        assertEquals("UNKNOWN", scheme.eligibilityStatus)
        assertFalse("family_has_income_tax_payer" in missing)
        assertFalse("family_has_cultivable_land" in missing)
        assertTrue("family_is_institutional_landholder" in missing)
        assertEquals(request, repository.latestSuccessfulDiscovery.value?.request)
    }
}
