package com.kiit.jansahayak

import com.kiit.jansahayak.features.documents.*
import org.junit.Assert.*
import org.junit.Test

class DocumentMatchTest {
    private val needs = listOf(DocumentNeed("Applicant Aadhaar"),
        DocumentNeed("Bank Passbook / Bank Account Details"),
        DocumentNeed("Land Ownership / Land Possession Records", null, "If applicable"))

    private fun scan(vararg text: String) = matchDocument(text.toList(), needs)

    @Test fun bothScriptsMapToExistingChecklistRows() {
        assertEquals(0, scan("भारतीय विशिष्ट पहचान प्राधिकरण").position)
        assertEquals(1, scan("Savings Bank\nPassbook", "पासबुक").position)
        assertEquals(2, scan("LAND POSSESSION CERTIFICATE").position)
        assertEquals(2, scan("जमाबंदी").position)
    }

    @Test fun noGuessesFromIdentifiersOrUnsupportedDocuments() {
        assertEquals(ScanState.UNCLEAR, scan("0000 0000 0000").state)
        assertEquals(ScanState.UNCLEAR, scan("name address").state)
        assertEquals(ScanState.UNCLEAR, scan("").state)
        assertEquals(ScanState.UNLISTED, scan("Income certificate").state)
        assertEquals(ScanState.UNLISTED, scan("राशन कार्ड").state)
        assertEquals(ScanState.UNCLEAR, scan("unrelated bypassbook").state)
    }

    @Test fun conflictingOrDuplicateSuggestionsNeedManualReview() {
        assertEquals(ScanState.AMBIGUOUS, scan("Aadhaar card", "bank pass book").state)
        assertEquals(ScanState.AMBIGUOUS, matchDocument(listOf("passbook"),
            needs + DocumentNeed("Bank account details")).state)
        assertNull(scan("Aadhaar card and passbook").position)
    }

    @Test fun accountDetailsDoNotBecomeIdentityEvidence() {
        val bank = listOf(DocumentNeed("Aadhaar-seeded bank or post office account details"))
        assertEquals(ScanState.UNLISTED, matchDocument(listOf("Aadhaar card"), bank).state)
        assertEquals(0, matchDocument(listOf("Passbook"), bank).position)
    }
}
