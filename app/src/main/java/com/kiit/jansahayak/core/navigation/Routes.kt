
package com.kiit.jansahayak.core.navigation

object Routes {
    const val DASHBOARD = "dashboard"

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
