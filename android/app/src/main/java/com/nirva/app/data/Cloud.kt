package com.nirva.app.data

import android.content.Context
import android.os.Build
import android.util.Log
import com.nirva.app.BuildConfig
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant

/**
 * Nirva's Supabase connection (Mumbai). Each phone signs in anonymously once, with no login screen;
 * the token stays in app-private storage and is refreshed before it expires.
 * Every method may use the network: call from a background thread.
 */
class Cloud(context: Context) {

    companion object { const val TAG = "NirvaCloud" }

    class HttpError(val code: Int, message: String) : IOException(message)

    // One login per Supabase project (dev and prod builds must never share tokens).
    private val store = context.getSharedPreferences(
        "nirva_cloud_" + BuildConfig.SUPABASE_URL.substringAfter("//").substringBefore("."), Context.MODE_PRIVATE
    )
    private val lock = Any()

    /** Headers for Nirva's help function and database. */
    fun headers(forceRefresh: Boolean = false): Map<String, String> = if (BuildConfig.LOCAL_SERVER) emptyMap() else mapOf(
        "apikey" to BuildConfig.SUPABASE_KEY,
        "Authorization" to "Bearer ${token(forceRefresh)}",
        "x-region" to "ap-south-1", // run the function in Mumbai, next to the database and the AI
    )

    private fun token(forceRefresh: Boolean): String = synchronized(lock) {
        val access = store.getString("access", null)
        val refresh = store.getString("refresh", null)
        val now = System.currentTimeMillis() / 1000
        if (!forceRefresh && access != null && store.getLong("expiresAt", 0) - now > 60) return access
        if (refresh != null) {
            try {
                return save(auth("token?grant_type=refresh_token", JSONObject().put("refresh_token", refresh)))
            } catch (e: HttpError) {
                // The refresh token was rejected (not a network problem): start a new anonymous account.
                Log.w(TAG, "refresh rejected (${e.code}); signing in again")
            }
        }
        save(auth("signup", JSONObject()))
    }

    private fun auth(path: String, body: JSONObject): JSONObject {
        val bytes = call("POST", "${BuildConfig.SUPABASE_URL}/auth/v1/$path", body.toString().toByteArray(),
            mapOf("apikey" to BuildConfig.SUPABASE_KEY, "Content-Type" to "application/json"))
        return JSONObject(String(bytes))
    }

    private fun save(j: JSONObject): String {
        val access = j.getString("access_token")
        val now = System.currentTimeMillis() / 1000
        store.edit()
            .putString("access", access)
            .putString("refresh", j.getString("refresh_token"))
            .putLong("expiresAt", j.optLong("expires_at", now + j.optLong("expires_in", 3600)))
            .putString("userId", j.optJSONObject("user")?.optString("id"))
            .apply()
        Log.i(TAG, "signed in")
        return access
    }

    /** Save this phone's settings and model, so the pilot can see who uses what. */
    fun registerDevice(prefs: Prefs) {
        if (BuildConfig.LOCAL_SERVER) return
        val h = headers()
        val id = store.getString("userId", null) ?: return
        val row = JSONObject()
            .put("id", id)
            .put("last_seen", Instant.now().toString())
            .put("phone_model", "${Build.MANUFACTURER} ${Build.MODEL}")
            .put("android_version", Build.VERSION.RELEASE)
            .put("app_version", BuildConfig.VERSION_NAME)
            .put("lang", prefs.lang.code)
            .put("text_size", prefs.textSize.scale.toDouble())
            .put("speech_speed", prefs.speechSpeed.name.lowercase())
            .put("dot_size", prefs.dotSize.dp)
        call("POST", "${BuildConfig.SUPABASE_URL}/rest/v1/devices", row.toString().toByteArray(),
            h + mapOf("Content-Type" to "application/json", "Prefer" to "resolution=merge-duplicates,return=minimal"))
        Log.i(TAG, "device saved")
    }
}

/** One HTTP request. Throws [Cloud.HttpError] for non-2xx replies and IOException when offline. */
fun call(method: String, url: String, body: ByteArray?, headers: Map<String, String>): ByteArray {
    val c = URL(url).openConnection() as HttpURLConnection
    try {
        c.requestMethod = method
        c.connectTimeout = 8_000
        c.readTimeout = 20_000
        headers.forEach { (k, v) -> c.setRequestProperty(k, v) }
        if (body != null) {
            c.doOutput = true
            c.outputStream.use { it.write(body) }
        }
        val code = c.responseCode
        val bytes = (if (code in 200..299) c.inputStream else c.errorStream)?.use { it.readBytes() } ?: ByteArray(0)
        if (code !in 200..299) throw Cloud.HttpError(code, "HTTP $code ${String(bytes).take(120)}")
        return bytes
    } finally {
        c.disconnect()
    }
}
