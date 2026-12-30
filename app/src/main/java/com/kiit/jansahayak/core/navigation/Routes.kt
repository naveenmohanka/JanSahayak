
package com.kiit.jansahayak.core.navigation

object Routes {
    const val SPLASH = "splash"
    const val LANGUAGE_SELECTION = "language_selection"
    // Retain the old route identifier for restored navigation state.
    const val GUEST_ONBOARDING = "phone_verification"
    const val HOME = "home"
    const val ELIGIBILITY = "eligibility"
    const val BIHAR_PRESCREEN = "bihar_prescreen"
    const val ELIGIBILITY_RESULTS = "eligibility_results"
    const val MITRA = "mitra"
    const val SCHEMES = "schemes"
    const val OFFICIAL_SCHEME_PORTAL = "official_scheme_portal"
    const val SCHEME_DETAIL = "scheme_detail/{schemeId}?origin={origin}"

    fun schemeDetail(schemeId: String, origin: String = "catalogue"): String {
        require(origin in setOf("catalogue", "assessment", "saved"))
        return "scheme_detail/${android.net.Uri.encode(schemeId)}?origin=$origin"
    }
    const val SAVED = "saved"
    const val PROFILE = "profile"

    val mitraButtonRoutes = setOf(
        HOME,
        ELIGIBILITY,
        ELIGIBILITY_RESULTS,
        SCHEMES,
        OFFICIAL_SCHEME_PORTAL,
        SCHEME_DETAIL,
        SAVED,
        PROFILE
    )

    const val HOUSEHOLD_PROFILE =
        "household?name={name}&location={location}&members={members}"

    fun householdProfile(
        name: String,
        location: String,
        members: Int
    ): String {
        val params = mutableListOf("members=$members")
        if (name.isNotBlank()) params.add("name=${android.net.Uri.encode(name)}")
        if (location.isNotBlank()) params.add("location=${android.net.Uri.encode(location)}")
        return "household?" + params.joinToString("&")
    }
}
