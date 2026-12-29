package com.kiit.jansahayak

import com.kiit.jansahayak.data.model.governmentSchemeUrl
import com.kiit.jansahayak.data.model.officialSchemeUrl
import org.junit.Assert.*
import org.junit.Test

class OfficialSchemeUrlsTest {
    @Test fun prefersSchemePortalAndAcceptsLegacyGovernmentLinks() {
        val portal = "https://www.myscheme.gov.in/schemes/example"
        assertEquals(portal, officialSchemeUrl("https://dept.bihar.gov.in/example",
            listOf("scheme_portal" to portal)))
        assertEquals("http://www.wcd.nic.in/schemes/example",
            governmentSchemeUrl("http://www.wcd.nic.in/schemes/example"))
    }

    @Test fun rejectsUntrustedAndMissingLinks() {
        listOf(null, "", "javascript:alert(1)", "https://gov.in.evil.test/",
            "https://gov.in@evil.test/", "https://evil.test/", "https://x.gov.in:9999/")
            .forEach { assertNull(governmentSchemeUrl(it)) }
        assertNull(officialSchemeUrl(null, listOf("discovery_index" to "https://example.gov.in/")))
    }

    @Test fun fallsBackToSchemeSpecificSource() {
        val url = "https://dept.bihar.gov.in/scheme"
        assertEquals(url, officialSchemeUrl(null, listOf("scheme_detail" to url)))
    }
}
