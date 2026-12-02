package com.nirva.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.nirva.app.data.Lang
import com.nirva.app.data.Prefs
import com.nirva.app.i18n.Intro
import com.nirva.app.i18n.copyFor
import com.nirva.app.ui.settings.SettingsScreen
import com.nirva.app.ui.settings.SettingsState
import com.nirva.app.ui.setup.ConsentScreen
import com.nirva.app.ui.setup.KeepOnScreen
import com.nirva.app.ui.setup.LanguageScreen
import com.nirva.app.ui.setup.PermissionsScreen
import com.nirva.app.ui.setup.ReadyScreen
import com.nirva.app.ui.setup.WelcomeScreen
import com.nirva.app.ui.theme.NirvaTheme
import com.nirva.app.voice.Voice

enum class Route { WELCOME, LANGUAGE, CONSENT, PERMISSIONS, KEEP_ON, READY, SETTINGS, SETTINGS_LANGUAGE }

/** What the app needs from Android, passed in so screens stay testable. */
class SystemActions(
    val requestMic: () -> Unit,
    val openAccessibility: () -> Unit,
    val openBatterySettings: () -> Unit,
    val tryNow: () -> Unit,
    val openPrivacyPolicy: () -> Unit,
    val emailContact: () -> Unit,
    /** Deletes this phone's data on the server and here; calls back on the main thread with success. */
    val deleteData: (onDone: (Boolean) -> Unit) -> Unit,
)

@Composable
fun NirvaApp(prefs: Prefs, voice: Voice, micGranted: Boolean, screenOn: Boolean, brand: String, system: SystemActions) {
    var lang by remember { mutableStateOf(prefs.lang) }
    var textSize by remember { mutableStateOf(prefs.textSize) }
    var speed by remember { mutableStateOf(prefs.speechSpeed) }
    var dotSize by remember { mutableStateOf(prefs.dotSize) }
    var dotOn by remember { mutableStateOf(prefs.dotOn) }
    var notice by remember { mutableStateOf<String?>(null) }
    var route by rememberSaveable {
        mutableStateOf(
            when {
                // Nothing works until the privacy notice is agreed to (also for people who set up an older version).
                !prefs.consented && (prefs.setupDone || prefs.setupStep != null) -> Route.CONSENT
                prefs.setupDone -> Route.SETTINGS
                else -> prefs.setupStep?.let { s -> Route.entries.firstOrNull { it.name == s } } ?: Route.WELCOME
            }
        )
    }
    val copy = copyFor(lang)

    fun go(r: Route) {
        route = r
        if (!prefs.setupDone && r in setOf(Route.LANGUAGE, Route.CONSENT, Route.PERMISSIONS, Route.KEEP_ON, Route.READY)) prefs.setupStep = r.name
    }
    fun say(text: String, inLang: Lang = lang) = voice.say(text, inLang)

    // Save the setup screens' spoken lines on the phone so "Sunaiye" plays instantly (only after consent: it uses the server).
    LaunchedEffect(lang, speed, route) {
        if (!prefs.consented) return@LaunchedEffect
        voice.warm(listOf(Intro.LINE_HI), Lang.HINDI)
        Lang.entries.forEach { voice.warm(listOf(Intro.sample(it)), it) }
        voice.warm(listOf(copy.screenHint, copy.readyBody), lang)
    }

    val back: Route? = when (route) {
        Route.LANGUAGE -> Route.WELCOME
        Route.CONSENT -> if (prefs.setupDone) null else Route.LANGUAGE
        Route.PERMISSIONS -> Route.CONSENT
        Route.KEEP_ON -> Route.PERMISSIONS
        Route.READY -> Route.KEEP_ON
        Route.SETTINGS_LANGUAGE -> Route.SETTINGS
        else -> null
    }
    BackHandler(enabled = back != null) { back?.let(::go) }

    NirvaTheme(lang = lang, scale = textSize.scale) {
        when (route) {
            Route.WELCOME -> WelcomeScreen(
                onListen = { say(Intro.LINE_HI, Lang.HINDI) },
                onStart = { go(Route.LANGUAGE) },
            )
            Route.LANGUAGE, Route.SETTINGS_LANGUAGE -> LanguageScreen(
                selected = lang,
                onSelect = { lang = it; prefs.lang = it },
                onListen = { say(Intro.sample(it), it) },
                onNext = { go(if (route == Route.LANGUAGE) Route.CONSENT else Route.SETTINGS) },
                showSteps = route == Route.LANGUAGE,
            )
            Route.CONSENT -> ConsentScreen(
                copy = copy,
                notice = notice,
                onPolicy = system.openPrivacyPolicy,
                onAgree = {
                    notice = null
                    prefs.consentVersion = Prefs.CONSENT_VERSION
                    go(if (prefs.setupDone) Route.SETTINGS else Route.PERMISSIONS)
                },
                onDecline = { notice = copy.consentDeclined },
            )
            Route.PERMISSIONS -> PermissionsScreen(
                copy = copy,
                micGranted = micGranted,
                screenOn = screenOn,
                onAllowMic = system.requestMic,
                onAllowScreen = { say(copy.screenHint); system.openAccessibility() },
                onNext = { go(Route.KEEP_ON) },
            )
            Route.KEEP_ON -> KeepOnScreen(
                copy = copy,
                brand = brand,
                onOpen = { system.openBatterySettings(); go(Route.READY) },
                onLater = { go(Route.READY) },
            )
            Route.READY -> ReadyScreen(copy = copy, onTry = {
                prefs.setupDone = true
                go(Route.SETTINGS)
                system.tryNow()
            })
            Route.SETTINGS -> SettingsScreen(
                copy = copy,
                state = SettingsState(lang, speed, textSize, dotSize, dotOn, screenOn),
                notice = notice,
                onLanguage = { go(Route.SETTINGS_LANGUAGE) },
                onSpeed = { speed = it; prefs.speechSpeed = it; say(copy.readyBody) },
                onTextSize = { textSize = it; prefs.textSize = it },
                onDotSize = { dotSize = it; prefs.dotSize = it },
                onDotOn = { dotOn = it; prefs.dotOn = it },
                onFixScreen = system.openAccessibility,
                onPolicy = system.openPrivacyPolicy,
                onContact = system.emailContact,
                onDelete = {
                    system.deleteData { ok ->
                        if (ok) {
                            voice.stop()
                            notice = copy.deleteDone
                            route = Route.CONSENT
                        } else {
                            notice = copy.deleteFailed
                        }
                    }
                },
            )
        }
    }
}
