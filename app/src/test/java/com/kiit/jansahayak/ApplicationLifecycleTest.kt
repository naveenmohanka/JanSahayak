package com.kiit.jansahayak

import com.kiit.jansahayak.data.model.ApplicationLifecycle
import com.kiit.jansahayak.data.model.effectiveStatus
import com.kiit.jansahayak.data.model.canUseApplicationLink
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class ApplicationLifecycleTest {
    val today = LocalDate.of(2026, 2, 14)
    val window = ApplicationLifecycle("OPEN", "2026-01-01", "2026-01-15", "2026-01-10", asOf = "2026-01-12")

    @Test fun cachedDeadlineExpiresWithoutNetwork() {
        assertEquals("RECENTLY_CLOSED", window.effectiveStatus(today))
        assertEquals("ARCHIVED", window.effectiveStatus(today.plusDays(1)))
        assertFalse(window.canUseApplicationLink(today))
    }

    @Test fun oldOpenClaimBecomesUnverified() {
        val rolling = ApplicationLifecycle("ONGOING", verifiedOn = "2026-02-13", asOf = "2026-02-13")
        assertEquals("UNVERIFIED", rolling.effectiveStatus(today))
        assertEquals("ONGOING", rolling.effectiveStatus(today.minusDays(1)))
        assertEquals("UNVERIFIED", (null as ApplicationLifecycle?).effectiveStatus(today))
    }
}
