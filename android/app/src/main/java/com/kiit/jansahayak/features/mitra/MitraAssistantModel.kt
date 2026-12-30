package com.kiit.jansahayak.features.mitra

import com.google.gson.annotations.SerializedName
import com.kiit.jansahayak.data.remote.dto.DiscoverSchemesRequestDto
import com.kiit.jansahayak.data.model.Scheme
import com.kiit.jansahayak.features.eligibility.canonicalIssueCategory

data class AssistantDraft(
    val state: String? = null,
    val district: String? = null,
    val issue: String? = null,
    val panchayat: String? = null,
    val income: Double? = null,
    val occupation: String? = null
) {
    fun nextField(): String = when {
        issue.isNullOrBlank() -> "issue"
        state.isNullOrBlank() -> "state"
        district.isNullOrBlank() -> "district"
        else -> "review"
    }

    fun request(): DiscoverSchemesRequestDto? {
        if (nextField() != "review") return null
        if (listOf(state, district, issue, panchayat, occupation).any { (it?.length ?: 0) > 100 }) return null
        if (income != null && (!income.isFinite() || income < 0 || income > 1e15)) return null
        return DiscoverSchemesRequestDto(
            state = state!!.trim(), district = district!!.trim(),
            issue = canonicalIssueCategory(issue!!), panchayat = panchayat?.trim()?.takeIf { it.isNotEmpty() },
            income = income, occupation = occupation?.trim()?.takeIf { it.isNotEmpty() }
        )
    }
}

data class AssistantTurn(val message: String, val draft: AssistantDraft, val language: String,
    val history: List<MitraMessage>)
data class AssistantAnswer(val draft: AssistantDraft, @SerializedName("next_field") val nextField: String, val reply: String)

data class AssistantState(
    val draft: AssistantDraft = AssistantDraft(),
    val input: String = "",
    val messages: List<MitraMessage> = emptyList(),
    val busy: Boolean = false,
    val guided: Boolean = false,
    val retryIntake: Boolean = false,
    val results: List<Scheme>? = null,
    val guide: GuideAnswer? = null,
    val focus: List<String> = emptyList(),
    val error: String? = null
)

internal fun assistantQuestion(draft: AssistantDraft, hi: Boolean): String = when (draft.nextField()) {
    "issue" -> if (hi) "आपको किस तरह की सहायता चाहिए? जैसे कृषि, शिक्षा या आवास।" else "What kind of support do you need? For example, agriculture, education or housing."
    "state" -> if (hi) "आप किस राज्य में रहते हैं?" else "Which state do you live in?"
    "district" -> if (hi) "आपका जिला कौन सा है?" else "Which district do you live in?"
    else -> if (hi) "कृपया जानकारी जाँचें और खोज की पुष्टि करें।" else "Please review these details and confirm your search."
}

/** Offline intake is explicit and never guesses location or personal eligibility. */
internal fun guidedIntake(draft: AssistantDraft, text: String): AssistantDraft {
    val value = text.trim()
    if (value.isBlank() || value.length > 100) return draft
    return when (draft.nextField()) {
        "issue" -> draft.copy(issue = canonicalIssueCategory(value))
        "state" -> draft.copy(state = value)
        "district" -> draft.copy(district = value)
        else -> draft
    }
}
