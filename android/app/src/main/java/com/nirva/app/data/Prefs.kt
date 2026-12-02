package com.nirva.app.data

import android.content.Context
import android.content.SharedPreferences

enum class Lang(val code: String, val ttsTag: String) {
    HINDI("hi", "hi-IN"),
    HINGLISH("hinglish", "hi-IN"),
    ENGLISH("en", "en-IN"),
    MARATHI("mr", "mr-IN"),
    BANGLA("bn", "bn-IN");

    companion object {
        fun from(code: String?) = entries.firstOrNull { it.code == code } ?: HINGLISH
    }
}

/** Text-size steps from DESIGN.md: Normal, Bade, Sabse bade. */
enum class TextSize(val scale: Float) { NORMAL(1f), LARGE(1.15f), LARGEST(1.3f) }

enum class SpeechSpeed(val rate: Float) { SLOW(0.8f), NORMAL(1f) }

enum class DotSize(val dp: Int) { SMALL(52), LARGE(64) }

/**
 * User settings. SharedPreferences (not a database) so the accessibility service can
 * read the same values and react to changes with a listener.
 */
class Prefs(context: Context) {
    val raw: SharedPreferences = context.getSharedPreferences("nirva", Context.MODE_PRIVATE)

    var lang: Lang
        get() = Lang.from(raw.getString("lang", null))
        set(v) = raw.edit().putString("lang", v.code).apply()

    var textSize: TextSize
        get() = TextSize.valueOf(raw.getString("textSize", TextSize.NORMAL.name)!!)
        set(v) = raw.edit().putString("textSize", v.name).apply()

    var speechSpeed: SpeechSpeed
        get() = SpeechSpeed.valueOf(raw.getString("speechSpeed", SpeechSpeed.SLOW.name)!!)
        set(v) = raw.edit().putString("speechSpeed", v.name).apply()

    var dotSize: DotSize
        get() = DotSize.valueOf(raw.getString("dotSize", DotSize.LARGE.name)!!)
        set(v) = raw.edit().putString("dotSize", v.name).apply()

    var askBeforeActing: Boolean
        get() = raw.getBoolean("askBeforeActing", true)
        set(v) = raw.edit().putBoolean("askBeforeActing", v).apply()

    var dotOn: Boolean
        get() = raw.getBoolean("dotOn", true)
        set(v) = raw.edit().putBoolean("dotOn", v).apply()

    var setupDone: Boolean
        get() = raw.getBoolean("setupDone", false)
        set(v) = raw.edit().putBoolean("setupDone", v).apply()

    /** Where the user left the dot: which side of the screen, and how far down (0 = top, 1 = bottom). */
    var dotLeft: Boolean
        get() = raw.getBoolean("dotLeft", false)
        set(v) = raw.edit().putBoolean("dotLeft", v).apply()

    var dotY: Float
        get() = raw.getFloat("dotY", 0.45f)
        set(v) = raw.edit().putFloat("dotY", v).apply()

    /**
     * Which privacy notice the user agreed to (0 = none). Nothing is read or sent until they agree;
     * raise [CONSENT_VERSION] when what Nirva collects changes, so everyone is asked again.
     */
    var consentVersion: Int
        get() = raw.getInt("consent", 0)
        set(v) = raw.edit().putInt("consent", v).apply()

    val consented get() = consentVersion >= CONSENT_VERSION

    companion object {
        const val CONSENT_VERSION = 1
        const val PRIVACY_URL = "https://greensharkabc-ship-it.github.io/nirva-privacy/"
        const val CONTACT_EMAIL = "aastha.fy.76@gmail.com"
    }

    /** Last setup screen reached, so a user sent to phone Settings (and an app restart) resumes there. */
    var setupStep: String?
        get() = raw.getString("setupStep", null)
        set(v) = raw.edit().putString("setupStep", v).apply()
}
