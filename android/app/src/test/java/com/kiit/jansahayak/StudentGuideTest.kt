package com.kiit.jansahayak

import com.kiit.jansahayak.features.mitra.*
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class StudentGuideTest {
    @Test fun localRoutingDoesNotRequirePersonalAnswers() {
        listOf("Main Bihar ka student hoon college fees ke liye help chahiye",
            "मुझे बिहार में कॉलेज की फीस भरनी है", "Bihar student loan").forEach {
            assertEquals(listOf("BR-BSCC-001"), studentTopics(it))
        }
        assertTrue(studentTopics("Gujarat college fees").isEmpty())
        assertTrue(studentTopics("Bihar housing support").isEmpty())
        assertEquals(listOf("BR-MATRIC-001", "BR-KYP-001"), studentTopics("matric", "Bihar"))
        assertEquals(listOf("BR-KANYA12-001", "BR-MEDHA-001"), studentTopics("बिहार 12वीं"))
    }

    @Test fun bundledGuidesAreCompleteEvenBeforeFirstSync() {
        val entries = File("src/main/assets/bihar_students.json").bufferedReader().use(::readStudentEntries)
        assertEquals(5, entries.map { it.id }.distinct().size)
        entries.forEach {
            assertTrue(it.note.contains("unknown", true))
            assertTrue(it.questions.isNotEmpty() && it.docs.isNotEmpty())
            assertTrue(it.source.contains(".bihar.gov.in/"))
            assertTrue(it.checked.isNotBlank())
        }
        assertTrue(entries.first { it.id == "BR-MEDHA-001" }.note.contains("2025"))
    }
}
