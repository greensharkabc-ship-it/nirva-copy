package com.nirva.app

import android.Manifest
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.nirva.app.data.Prefs
import com.nirva.app.ui.NirvaApp
import com.nirva.app.ui.SystemActions
import com.nirva.app.data.Cloud
import com.nirva.app.voice.Voice

class MainActivity : ComponentActivity() {

    private lateinit var prefs: Prefs
    private lateinit var voice: Voice
    private var micGranted by mutableStateOf(false)
    private var screenOn by mutableStateOf(false)

    private val micRequest = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        refresh()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        prefs = Prefs(this)
        val cloud = Cloud(this)
        voice = Voice(this, cloud, prefs)
        refresh()
        val brand = Build.MANUFACTURER.replaceFirstChar { it.uppercase() }
        val system = SystemActions(
            // Only the microphone: every extra English system popup is a chance to quit.
            requestMic = { micRequest.launch(arrayOf(Manifest.permission.RECORD_AUDIO)) },
            openAccessibility = { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) },
            openBatterySettings = { openBatterySettings() },
            tryNow = { openWhatsAppOrHome() },
            openPrivacyPolicy = { open(Intent(Intent.ACTION_VIEW, Uri.parse(Prefs.PRIVACY_URL))) },
            emailContact = {
                open(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${Prefs.CONTACT_EMAIL}")).putExtra(Intent.EXTRA_SUBJECT, "Nirva"))
            },
            deleteData = { done ->
                Thread {
                    val ok = runCatching { cloud.deleteMe() }.isSuccess
                    if (ok) {
                        prefs.consentVersion = 0 // the dot goes away and nothing is sent until the user agrees again
                        voice.clearSaved()
                    }
                    runOnUiThread { done(ok) }
                }.start()
            },
        )
        setContent {
            NirvaApp(prefs, voice, micGranted, screenOn, brand, system)
        }
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    override fun onDestroy() {
        voice.shutdown()
        super.onDestroy()
    }

    private fun refresh() {
        micGranted = checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        screenOn = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
            ?.contains("$packageName/") == true
    }

    /** Each phone maker hides "keep running" in a different place; try the maker's page first. */
    private fun openBatterySettings() {
        val maker = Build.MANUFACTURER.lowercase()
        val candidates = buildList {
            if (maker in listOf("xiaomi", "redmi", "poco")) add(Intent().setComponent(ComponentName("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity")))
            if (maker == "vivo") add(Intent().setComponent(ComponentName("com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.BgStartUpManagerActivity")))
            if (maker in listOf("oppo", "realme", "oneplus")) add(Intent().setComponent(ComponentName("com.coloros.safecenter", "com.coloros.safecenter.permission.startup.StartupAppListActivity")))
            add(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            add(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)))
        }
        for (intent in candidates) {
            try {
                startActivity(intent)
                return
            } catch (_: Exception) {
                // not on this phone; try the next page
            }
        }
    }

    private fun open(intent: Intent) {
        try { startActivity(intent) } catch (_: Exception) { } // no browser / mail app: nothing to open
    }

    private fun openWhatsAppOrHome() {
        val wa = packageManager.getLaunchIntentForPackage("com.whatsapp")
            ?: packageManager.getLaunchIntentForPackage("com.whatsapp.w4b")
        startActivity(wa ?: Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME))
    }
}
