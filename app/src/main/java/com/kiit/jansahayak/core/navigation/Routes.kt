
package com.kiit.jansahayak.core.navigation

object Routes {
    const val SPLASH = "splash"
    const val PHONE_AUTH = "phone_auth"
    const val LANGUAGE_SELECTION = "language_selection"
    // Retain the old route identifier for restored navigation state.
    const val GUEST_ONBOARDING = "phone_verification"
    const val HOME = "home"
    const val ELIGIBILITY = "eligibility"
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
        SCHEME_DETAIL,
        SAVED,
        PROFILE
    )

    const val HOUSEHOLD_PROFILE =
        "household/{name}/{location}/{members}"

    fun householdProfile(
        name: String,
        location: String,
        members: Int
    ): String {
        return "household/${android.net.Uri.encode(name)}/${android.net.Uri.encode(location)}/$members"
    }
}
