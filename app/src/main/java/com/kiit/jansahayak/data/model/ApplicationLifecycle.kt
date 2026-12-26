package com.kiit.jansahayak.data.model

import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

data class ApplicationLifecycle(
    val status: String? = null,
    val opensOn: String? = null,
    val closesOn: String? = null,
    val verifiedOn: String? = null,
    val sourceUrl: String? = null,
    val asOf: String? = null
)

fun indiaToday(): LocalDate = LocalDate.now(ZoneId.of("Asia/Kolkata"))

/** Cached positive claims are only valid for the server's calculation day. */
fun ApplicationLifecycle?.effectiveStatus(today: LocalDate = indiaToday()): String {
    if (this == null) return "UNVERIFIED"
    val end = runCatching { LocalDate.parse(closesOn) }.getOrNull()
    val verified = runCatching { LocalDate.parse(verifiedOn) }.getOrNull()
    if (end != null && verified != null && !verified.isAfter(today) && end.isBefore(today)) {
        return if (ChronoUnit.DAYS.between(end, today) <= 30) "RECENTLY_CLOSED" else "ARCHIVED"
    }
    if (asOf != today.toString()) return "UNVERIFIED"
    return status?.takeIf { it in setOf("OPEN", "ONGOING", "CLOSING_SOON", "UPCOMING", "RECENTLY_CLOSED", "ARCHIVED") }
        ?: "UNVERIFIED"
}

fun ApplicationLifecycle?.canUseApplicationLink(today: LocalDate = indiaToday()): Boolean =
    effectiveStatus(today) !in setOf("RECENTLY_CLOSED", "ARCHIVED", "UPCOMING")
