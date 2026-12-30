package com.kiit.jansahayak.data.model

import java.net.URI
import java.util.Locale

/** Validate a user-opened government link without guessing a scheme URL. */
internal fun governmentSchemeUrl(raw: String?): String? {
    if (raw.isNullOrBlank()) return null
    return runCatching {
        val uri = URI(raw.trim())
        val scheme = uri.scheme?.lowercase(Locale.ROOT)
        val host = uri.host?.lowercase(Locale.ROOT) ?: return null
        val government = host == "gov.in" || host.endsWith(".gov.in") ||
            host == "nic.in" || host.endsWith(".nic.in")
        val portAllowed = uri.port == -1 || (scheme == "https" && uri.port == 443) ||
            (scheme == "http" && uri.port == 80)
        if (scheme in setOf("https", "http") && government && portAllowed &&
            uri.userInfo == null && uri.rawAuthority?.contains('%') == false) raw.trim() else null
    }.getOrNull()
}

internal fun officialSchemeUrl(
    information: String?, references: List<Pair<String?, String?>> = emptyList()
): String? {
    val portal = references.asSequence().filter { it.first == "scheme_portal" }
        .mapNotNull { governmentSchemeUrl(it.second) }.firstOrNull()
    return portal ?: governmentSchemeUrl(information) ?: references.asSequence()
        .filter { it.first in setOf("scheme_detail", "official_information") }
        .mapNotNull { governmentSchemeUrl(it.second) }.firstOrNull()
}
