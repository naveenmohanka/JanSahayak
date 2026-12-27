package com.kiit.jansahayak.features.mitra

import com.kiit.jansahayak.data.model.Scheme
import com.kiit.jansahayak.data.model.effectiveStatus

data class GuideRequest(
    val draft: AssistantDraft,
    val language: String,
    val action: String,
    val message: String,
    val ids: List<String>,
    val focus: List<String>,
    val selected: List<String>
)

data class GuideAnswer(
    val action: String,
    val reply: String,
    val items: List<GuideItem>
)

data class GuideItem(
    val id: String,
    val name: String,
    val lines: List<String>,
    val source: String,
    val verified: String?,
    val application: String?
)

internal fun orderMatches(matches: List<Scheme>): List<Scheme> =
    matches.sortedWith(compareBy<Scheme>(
        { it.eligibilityStatus == "NOT_MET" || it.assessmentDetails?.availabilityStatus == "UNAVAILABLE" },
        { it.applicationLifecycle.effectiveStatus() !in setOf("OPEN", "ONGOING", "CLOSING_SOON") },
        { it.eligibilityStatus != "MET" },
        { it.name },
        { it.id }
    ))

internal fun AssistantState.guideRequest(
    hi: Boolean, action: String, message: String, selected: List<String>
): GuideRequest? {
    val confirmed = draft.request() ?: return null
    val ids = results.orEmpty().map { it.id }
    if (busy || ids.isEmpty() || selected.any { it !in ids }) return null
    val allowed = ids.take(100)
    if (selected.any { it !in allowed }) return null
    return GuideRequest(
        draft.copy(issue = confirmed.issue), if (hi) "hi" else "en", action,
        message.trim().take(2000), allowed, focus.filter { it in allowed }, selected
    )
}

internal fun GuideAnswer.validFor(request: GuideRequest): Boolean =
    reply.isNotBlank() && items.size <= 3 && items.map { it.id }.distinct().size == items.size &&
        items.all { it.id in request.ids && (request.selected.isEmpty() || it.id in request.selected) }
