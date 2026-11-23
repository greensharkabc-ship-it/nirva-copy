package com.nirva.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import com.nirva.app.ui.Parchi
import com.nirva.app.ui.button
import com.nirva.app.ui.dp
import com.nirva.app.ui.text

/**
 * Spike home screen: switch on the two permissions, then open WhatsApp and tap the yellow dot.
 */
class MainActivity : ComponentActivity() {

    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(28), dp(20), dp(28))
        }
        col.addView(text("nirva", 34f, Parchi.INK, bold = true))
        col.addView(text("Test build: dot, screen reading, pink loop, mic", 18f, Parchi.PENCIL))
        status = text("", 18f, Parchi.INK).apply { setPadding(0, dp(20), 0, dp(20)) }
        col.addView(status)

        fun addButton(label: String, primary: Boolean, action: () -> Unit) {
            val b = button(label, primary, action)
            col.addView(b, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(12)
            })
        }
        addButton("1. Mic ki ijazat dein", primary = true) { requestPerms() }
        addButton("2. Accessibility mein Nirva ON karein", primary = true) {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
        addButton("3. WhatsApp kholein", primary = false) { openWhatsApp() }
        col.addView(text("WhatsApp mein kisi chat ko kholiye, phir screen ke kinare peela dot dabaiye aur 2 second kuch boliye.", 16f, Parchi.PENCIL).apply {
            setPadding(0, dp(20), 0, 0)
        })

        setContentView(ScrollView(this).apply { addView(col) })
    }

    override fun onResume() {
        super.onResume()
        updateStatus()
    }

    private fun updateStatus() {
        val a11yOn = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
            ?.contains("$packageName/") == true
        val micOk = checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        status.text = buildString {
            appendLine("Accessibility: ${if (a11yOn) "ON" else "OFF"}")
            appendLine("Mic: ${if (micOk) "ijazat hai" else "ijazat nahi"}")
            append("Phone: ${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})")
        }
    }

    private fun requestPerms() {
        val perms = mutableListOf(Manifest.permission.RECORD_AUDIO)
        if (Build.VERSION.SDK_INT >= 33) perms += Manifest.permission.POST_NOTIFICATIONS
        requestPermissions(perms.toTypedArray(), 1)
    }

    private fun openWhatsApp() {
        val intent = packageManager.getLaunchIntentForPackage("com.whatsapp")
            ?: packageManager.getLaunchIntentForPackage("com.whatsapp.w4b")
        if (intent != null) startActivity(intent) else Toast.makeText(this, "WhatsApp nahi mila", Toast.LENGTH_LONG).show()
    }
}
