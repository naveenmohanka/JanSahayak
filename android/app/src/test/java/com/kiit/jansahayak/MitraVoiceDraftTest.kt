package com.kiit.jansahayak

import com.kiit.jansahayak.features.mitra.MitraMessage
import com.kiit.jansahayak.features.mitra.MitraUiState
import com.kiit.jansahayak.features.mitra.VoiceStatus
import com.kiit.jansahayak.features.mitra.withVoiceTranscript
import org.junit.Assert.*
import org.junit.Test

class MitraVoiceDraftTest {
    @Test
    fun recognitionPreservesTextAndConversationWithoutSubmitting() {
        val original = MitraUiState(
            messages = listOf(MitraMessage("assistant", "How can I help?")),
            messageInput = "Please",
            voiceStatus = VoiceStatus.LISTENING
        )
        val draft = original.withVoiceTranscript("tell me more")
        assertEquals("Please tell me more", draft.messageInput)
        assertEquals(original.messages, draft.messages)
        assertEquals(VoiceStatus.IDLE, draft.voiceStatus)
        assertFalse(draft.isLoading)
    }

    @Test
    fun lateRecognitionDuringRequestDoesNotReplaceDraft() {
        val original = MitraUiState(messageInput = "keep this", isLoading = true)
        assertEquals("keep this", original.withVoiceTranscript("late").messageInput)
        assertTrue(original.withVoiceTranscript("late").isLoading)
    }
}
