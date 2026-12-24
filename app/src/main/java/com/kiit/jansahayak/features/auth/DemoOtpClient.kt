package com.kiit.jansahayak.features.auth

import android.content.Context
import com.kiit.jansahayak.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

/** Demo-only session; server sessions are ephemeral and expire on restart. */
object DemoOtpClient {
    private val http = OkHttpClient.Builder().followRedirects(false).followSslRedirects(false).build()
    private const val prefsName = "demo_otp_session"
    private const val tokenKey = "access_token"
    val isAvailable: Boolean
        get() = BuildConfig.DEBUG &&
            BuildConfig.API_BASE_URL == "https://jansahayak-backend-bxv9.onrender.com/"
    private val base get() = BuildConfig.API_BASE_URL + "demo-auth/"

    private suspend fun post(endpoint: String, payload: JSONObject): JSONObject =
        withContext(Dispatchers.IO) {
            check(isAvailable) { "Demo login is unavailable" }
            val request = Request.Builder().url(base + endpoint)
                .post(payload.toString().toRequestBody("application/json".toMediaType()))
                .build()
            http.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val detail = runCatching { JSONObject(body).optString("detail") }.getOrNull()
                    error(detail?.takeIf { it.isNotBlank() } ?: "HTTP ${response.code}")
                }
                JSONObject(body)
            }
        }

    suspend fun request(phone: String) {
        post("request", JSONObject().put("phone", phone))
    }

    suspend fun verify(context: Context, phone: String, code: String) {
        val response = post("verify", JSONObject().put("phone", phone).put("code", code))
        val token = response.getString("access_token")
        withContext(Dispatchers.IO) {
            check(context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
                .edit().putString(tokenKey, token).commit()) { "Could not save session" }
        }
    }

    suspend fun hasValidSession(context: Context): Boolean = withContext(Dispatchers.IO) {
        if (!isAvailable) return@withContext false
        val prefs = context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        val token = prefs.getString(tokenKey, null) ?: return@withContext false
        val request = Request.Builder().url(base + "me")
            .header("Authorization", "Bearer $token").get().build()
        runCatching {
            http.newCall(request).execute().use { it.isSuccessful }
        }.getOrDefault(false)
    }

    fun clear(context: Context) {
        context.getSharedPreferences(prefsName, Context.MODE_PRIVATE).edit().clear().apply()
    }
}
