package com.kiit.jansahayak

import com.kiit.jansahayak.features.mitra.AssistantDraft
import com.kiit.jansahayak.features.mitra.AssistantVoiceMode
import com.kiit.jansahayak.features.mitra.canContinueHandsFree
import org.junit.Assert.*
import org.junit.Test

class MitraHandsFreePolicyTest {
    private val draft = AssistantDraft(issue = "agriculture")
    private val ready = draft.copy(state = "Bihar", district = "Patna")

    @Test fun onlyExplicitHandsFreeCanContinue() {
        assertTrue(canContinueHandsFree(AssistantVoiceMode.HANDS_FREE, draft, false, "", true))
        for (mode in listOf(AssistantVoiceMode.OFF, AssistantVoiceMode.MANUAL, AssistantVoiceMode.PAUSED)) {
            assertFalse(canContinueHandsFree(mode, draft, false, "", true))
        }
    }

    @Test fun neverReopensMicAtReviewOrInBackground() {
        assertFalse(canContinueHandsFree(AssistantVoiceMode.HANDS_FREE, ready, false, "", true))
        assertFalse(canContinueHandsFree(AssistantVoiceMode.HANDS_FREE, draft, false, "", false))
    }

    @Test fun busyOrTypedDraftPreventsAutoListen() {
        assertFalse(canContinueHandsFree(AssistantVoiceMode.HANDS_FREE, draft, true, "", true))
        assertFalse(canContinueHandsFree(AssistantVoiceMode.HANDS_FREE, draft, false, "typed", true))
    }
}
