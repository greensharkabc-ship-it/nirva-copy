package com.nirva.app.help

import com.nirva.app.BuildConfig
import com.nirva.app.data.Cloud
import com.nirva.app.data.call
import org.json.JSONArray
import org.json.JSONObject

data class Step(
    val type: String,
    val target: Int?,
    val say: String,
    val task: String?,
    val step: Int,
    val total: Int,
)

/**
 * Talks to Nirva's help function on Supabase (or the local dev server). The app never holds Sarvam or Bedrock keys.
 * Only masked screen text and the user's words are sent (see ScreenReader).
 */
class NirvaApi(private val cloud: Cloud, private val base: String = BuildConfig.NIRVA_SERVER) {

    private fun post(path: String, contentType: String, body: ByteArray): ByteArray {
        val send = { fresh: Boolean -> call("POST", "$base$path", body, cloud.headers(fresh) + ("Content-Type" to contentType)) }
        return try {
            send(false)
        } catch (e: Cloud.HttpError) {
            if (e.code != 401) throw e
            send(true) // token expired early or was revoked: refresh once and retry
        }
    }

    fun stt(wav: ByteArray): String =
        JSONObject(String(post("/stt", "audio/wav", wav))).optString("transcript", "")

    /** Wake the help function (cold start) while the user is still speaking. */
    fun wake() { call("GET", "$base/health", null, cloud.headers()) }

    fun planStep(session: String, transcript: String, lang: String, screen: Screen, history: List<String>): Step {
        val elements = JSONArray()
        for (e in screen.elements) {
            elements.put(JSONObject().apply {
                put("i", e.i); put("cls", e.cls); put("clickable", e.clickable); put("where", e.where)
                e.text?.let { put("text", it) }; e.desc?.let { put("desc", it) }
            })
        }
        val body = JSONObject()
            .put("session", session)
            .put("transcript", transcript)
            .put("lang", lang)
            .put("app", screen.app)
            .put("screen", elements)
            .put("history", JSONArray(history))
        val r = JSONObject(String(post("/plan-step", "application/json", body.toString().toByteArray())))
        return Step(
            type = r.optString("type", "unsupported"),
            target = if (r.isNull("target")) null else r.optInt("target"),
            say = r.optString("say", ""),
            task = r.optString("task").takeIf { it.isNotBlank() },
            step = r.optInt("step", 1),
            total = r.optInt("total", 1).coerceAtLeast(1),
        )
    }
}
