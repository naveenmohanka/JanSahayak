
package com.kiit.jansahayak.core.navigation

object Routes {
    const val SPLASH = "splash"
    const val WELCOME = "welcome"
    const val LANGUAGE_SELECTION = "language_selection"
    const val PHONE_VERIFICATION = "phone_verification"
    const val USER_INFORMATION = "user_information"

    const val DASHBOARD = "dashboard"
    const val HOUSEHOLD_PROFILE =
        "household/{name}/{location}/{members}"
    const val ADD_FAMILY_MEMBER = "add_family_member"

    fun householdProfile(
        name: String,
        location: String,
        members: Int
    ): String {
        return "household/${android.net.Uri.encode(name)}/" +
                "${android.net.Uri.encode(location)}/$members"
    }
}
