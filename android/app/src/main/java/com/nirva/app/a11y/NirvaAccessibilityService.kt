package com.nirva.app.a11y

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo
import android.widget.TextView
import com.nirva.app.overlay.ChitView
import com.nirva.app.overlay.DotView
import com.nirva.app.overlay.LoopView
import com.nirva.app.spike.ListeningActivity
import com.nirva.app.spike.MicForegroundService
import com.nirva.app.spike.MicProbe
import com.nirva.app.spike.MicResult
import com.nirva.app.ui.Parchi
import com.nirva.app.ui.dp
import com.nirva.app.ui.dpf
import com.nirva.app.ui.text

/**
 * Phase 0 spike. Proves on a real phone that Nirva can:
 *  1. keep a dot over every app (accessibility overlay window),
 *  2. start the microphone from a tap on that dot (direct, then fallbacks),
 *  3. read the current app's screen and find WhatsApp's attach button,
 *  4. draw the pink loop around it while the user's tap still passes through.
 * Every result is logged under the tag "NirvaSpike" (adb logcat -s NirvaSpike).
 */
class NirvaAccessibilityService : AccessibilityService() {

    companion object { const val TAG = "NirvaSpike" }

    private lateinit var wm: WindowManager
    private val main = Handler(Looper.getMainLooper())
    private var dot: View? = null
    private var chit: ChitView? = null
    private var loop: View? = null
    private var tag: View? = null
    private var targetId: String? = null
    private var targetRect: Rect? = null

    override fun onServiceConnected() {
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        Log.i(TAG, "SERVICE_CONNECTED device=${Build.MANUFACTURER} ${Build.MODEL} android=${Build.VERSION.RELEASE} sdk=${Build.VERSION.SDK_INT}")
        showDot()
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        removeAll()
        dot?.let { safeRemove(it) }
        super.onDestroy()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (event.eventType != AccessibilityEvent.TYPE_VIEW_CLICKED || loop == null) return
        val src = event.source
        val id = src?.viewIdResourceName
        val r = Rect().also { src?.getBoundsInScreen(it) }
        val hit = (targetId != null && id == targetId) ||
            (targetId == null && targetRect?.let { Rect.intersects(it, r) } == true)
        Log.i(TAG, "CLICK pkg=${event.packageName} id=$id desc=${src?.contentDescription} bounds=$r hit=$hit")
        if (hit) {
            Log.i(TAG, "RESULT touch_pass_through=OK (tap reached the button under the loop)")
            removeLoop()
            chit?.show("Ho gaya. Sahi button dabaya.", "Pink loop ke neeche se tap button tak pahuncha.")
            main.postDelayed({ removeChit() }, 4000)
        }
    }

    // ---------- windows ----------

    private fun params(w: Int, h: Int, touchable: Boolean) = WindowManager.LayoutParams(
        w, h,
        WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
            (if (touchable) WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL else WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE),
        PixelFormat.TRANSLUCENT
    ).apply {
        gravity = Gravity.TOP or Gravity.START
        layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
    }

    private fun screen(): Rect =
        if (Build.VERSION.SDK_INT >= 30) wm.currentWindowMetrics.bounds
        else Rect(0, 0, resources.displayMetrics.widthPixels, resources.displayMetrics.heightPixels)

    private fun statusBar(): Int {
        val id = resources.getIdentifier("status_bar_height", "dimen", "android")
        return if (id > 0) resources.getDimensionPixelSize(id) else dp(24)
    }

    private fun safeRemove(v: View) = try { wm.removeView(v) } catch (_: Exception) { }

    private fun showDot() {
        val size = dp(80) // 64dp dot + room for the white ring and shadow
        val s = screen()
        val v = DotView(this).apply { setOnClickListener { onDotTapped() } }
        wm.addView(v, params(size, size, touchable = true).apply {
            x = s.width() - size - dp(4)
            y = (s.height() * 0.45f).toInt()
        })
        dot = v
        Log.i(TAG, "DOT_SHOWN")
    }

    private fun showChit(title: String, body: String) {
        val c = chit ?: ChitView(this) { removeLoop(); removeChit() }.also { v ->
            val s = screen()
            wm.addView(v, params(s.width() - dp(20), WindowManager.LayoutParams.WRAP_CONTENT, touchable = true).apply {
                x = dp(10)
                y = statusBar() + dp(10)
            })
            chit = v
        }
        c.show(title, body)
    }

    private fun showLoop(r: Rect) {
        removeLoop()
        val size = maxOf(r.width(), r.height()) + dp(36)
        val lx = r.centerX() - size / 2
        val ly = r.centerY() - size / 2
        val lv = LoopView(this)
        wm.addView(lv, params(size, size, touchable = false).apply { x = lx; y = ly })
        val reduceMotion = Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        lv.startDraw(reduceMotion)
        loop = lv

        val t: TextView = text("Yahan dabaiye", 17f, 0xFFFFFFFF.toInt(), bold = true).apply {
            setPadding(dp(12), dp(6), dp(12), dp(6))
            background = GradientDrawable().apply {
                cornerRadius = dpf(12f); setColor(Parchi.RANI); setStroke(dp(2), Parchi.INK)
            }
        }
        wm.addView(t, params(WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT, touchable = false).apply {
            x = maxOf(dp(8), lx)
            y = ly - dp(46)
        })
        tag = t
    }

    private fun removeLoop() {
        loop?.let { safeRemove(it) }; loop = null
        tag?.let { safeRemove(it) }; tag = null
    }

    private fun removeChit() { chit?.let { safeRemove(it) }; chit = null }

    private fun removeAll() { removeLoop(); removeChit() }

    // ---------- the test flow ----------

    private fun onDotTapped() {
        Log.i(TAG, "DOT_TAP app=${rootInActiveWindow?.packageName}")
        removeLoop()
        showChit("Boliye, hum sun rahe hain", "Mic test: 2 second kuch boliye...")
        Thread {
            val r = MicProbe.record(2000)
            main.post { onMic("direct", r) }
        }.start()
    }

    private fun onMic(path: String, r: MicResult) {
        Log.i(TAG, "MIC path=$path ok=${r.ok} detail=${r.detail}")
        if (!r.ok && path == "direct") {
            showChit("Boliye, hum sun rahe hain", "Mic test (B): dobara 2 second boliye...")
            MicForegroundService.start(this) { r2 -> main.post { onMic("foreground_service", r2) } }
            return
        }
        if (!r.ok && path == "foreground_service") {
            showChit("Boliye, hum sun rahe hain", "Mic test (C): dobara 2 second boliye...")
            ListeningActivity.callback = { r3 -> main.post { onMic("activity", r3) } }
            try {
                startActivity(Intent(this, ListeningActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            } catch (e: Exception) {
                ListeningActivity.deliver(MicResult(false, "startActivity ${e.javaClass.simpleName}"))
            }
            main.postDelayed({ ListeningActivity.deliver(MicResult(false, "activity never started (blocked)")) }, 6000)
            return
        }
        val micLine = "Mic: ${if (r.ok) "OK" else "FAIL"} via $path (${r.detail})"
        Log.i(TAG, "RESULT mic=${if (r.ok) "OK" else "FAIL"} path=$path")
        findAndPoint(micLine)
    }

    private fun findAndPoint(micLine: String) {
        val node = findAttachButton()
        if (node == null) {
            Log.i(TAG, "RESULT attach_button=NOT_FOUND")
            showChit("Clip button nahi mila", "$micLine\nWhatsApp mein kisi chat ko kholiye, phir dot dabaiye.")
            dumpTree()
            return
        }
        val r = Rect().also { node.getBoundsInScreen(it) }
        targetId = node.viewIdResourceName
        targetRect = r
        Log.i(TAG, "RESULT attach_button=FOUND id=$targetId desc=${node.contentDescription} bounds=$r")
        showChit("Neeche baayein taraf, gol clip wala button dabaiye.", micLine)
        showLoop(r)
    }

    private fun findAttachButton(): AccessibilityNodeInfo? {
        val roots = windows.filter { it.type == AccessibilityWindowInfo.TYPE_APPLICATION }.mapNotNull { it.root } +
            listOfNotNull(rootInActiveWindow)
        for (root in roots) {
            val queue = ArrayDeque<AccessibilityNodeInfo>().apply { add(root) }
            var seen = 0
            while (queue.isNotEmpty() && seen < 3000) {
                val n = queue.removeFirst(); seen++
                val id = n.viewIdResourceName.orEmpty()
                val desc = n.contentDescription?.toString()?.lowercase().orEmpty()
                if (id.endsWith(":id/input_attach_button") || "attach" in desc || "अटैच" in desc || "संलग्न" in desc) return n
                for (i in 0 until n.childCount) n.getChild(i)?.let(queue::add)
            }
        }
        return null
    }

    /** Structure only: class, id, description, clickable, bounds. Never the text content (privacy). */
    private fun dumpTree() {
        val root = rootInActiveWindow ?: return
        var lines = 0
        fun walk(n: AccessibilityNodeInfo, depth: Int) {
            if (lines++ > 300) return
            val r = Rect().also { n.getBoundsInScreen(it) }
            Log.d(TAG, "TREE ${"  ".repeat(depth)}${n.className?.toString()?.substringAfterLast('.')} id=${n.viewIdResourceName} desc=${n.contentDescription?.take(40)} textLen=${n.text?.length ?: 0} click=${n.isClickable} $r")
            for (i in 0 until n.childCount) n.getChild(i)?.let { walk(it, depth + 1) }
        }
        walk(root, 0)
    }
}
