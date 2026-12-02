package com.nirva.app.a11y

import android.accessibilityservice.AccessibilityService
import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.Log
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityWindowInfo
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.nirva.app.BuildConfig
import com.nirva.app.data.Cloud
import com.nirva.app.data.Prefs
import com.nirva.app.help.HelpFlow
import com.nirva.app.help.HelpUi
import com.nirva.app.help.NirvaApi
import com.nirva.app.help.Screen
import com.nirva.app.help.ScreenOcr
import com.nirva.app.help.ScreenReader
import com.nirva.app.i18n.helpCopyFor
import com.nirva.app.overlay.CaptionView
import com.nirva.app.overlay.ChitView
import com.nirva.app.overlay.DotView
import com.nirva.app.overlay.LoopView
import com.nirva.app.ui.Parchi
import com.nirva.app.ui.dp
import com.nirva.app.ui.dpf
import com.nirva.app.ui.text
import com.nirva.app.voice.Voice
import kotlin.math.abs
import kotlin.math.hypot

/**
 * Nirva's overlay layer, voice first: the dot, a small bubble beside it, a subtitle strip for steps,
 * the pink loop, and one big card only for money/OTP/password.
 * The help logic lives in [HelpFlow]; this class draws what it asks for and reports the user's taps.
 * Logs: adb logcat -s Nirva NirvaHelp NirvaVoice
 */
class NirvaAccessibilityService : AccessibilityService(), HelpUi {

    companion object {
        const val TAG = "Nirva"
        /** Debug builds only: `adb shell "am broadcast -a com.nirva.app.DEBUG_ASK --es text 'Mujhe photo bhejni hai'"` */
        const val DEBUG_ASK = "com.nirva.app.DEBUG_ASK"
        /** Idle time before the dot tucks half out of sight. */
        const val TUCK_AFTER_MS = 6_000L
    }

    private lateinit var wm: WindowManager
    private lateinit var prefs: Prefs
    private lateinit var flow: HelpFlow
    private lateinit var voice: Voice
    private val main = Handler(Looper.getMainLooper())
    private var dot: DotView? = null
    private var dotParams: WindowManager.LayoutParams? = null
    private var tucked = false
    private var bubbleView: TextView? = null
    private var captionView: CaptionView? = null
    private var captionAtBottom = true
    private var chit: ChitView? = null
    private var loop: View? = null
    private var tag: View? = null
    /** On-phone text recognition (a ScreenOcr on Android 11+; typed Any so older phones never load the class). */
    private var ocr: Any? = null

    private val prefsListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == "dotOn" || key == "dotSize" || key == "consent") main.post { refreshDot() }
        if (key == "lang" || key == "speechSpeed") main.post { warmVoice() }
    }

    private val debugReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val text = intent.getStringExtra("text") ?: return
            if (text == "dump") ScreenReader.dump(this@NirvaAccessibilityService) else flow.askWithText(text)
        }
    }

    override fun onServiceConnected() {
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        prefs = Prefs(this)
        val cloud = Cloud(this)
        voice = Voice(this, cloud, prefs)
        flow = HelpFlow(this, NirvaApi(cloud), voice, prefs, debugDir = if (BuildConfig.DEBUG) cacheDir else null)
        warmVoice()
        prefs.raw.registerOnSharedPreferenceChangeListener(prefsListener)
        if (BuildConfig.DEBUG) {
            // Exported so `adb shell am broadcast` can reach it; debug builds only. The sender must hold DUMP,
            // which adb's shell has and ordinary apps can't get: no other app on the phone can drive Nirva.
            ContextCompat.registerReceiver(this, debugReceiver, IntentFilter(DEBUG_ASK), android.Manifest.permission.DUMP, null, ContextCompat.RECEIVER_EXPORTED)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) ocr = ScreenOcr(this)
        Log.i(TAG, "SERVICE_CONNECTED device=${Build.MANUFACTURER} ${Build.MODEL} android=${Build.VERSION.RELEASE} server=${BuildConfig.NIRVA_SERVER}")
        refreshDot()
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        if (::prefs.isInitialized) prefs.raw.unregisterOnSharedPreferenceChangeListener(prefsListener)
        if (BuildConfig.DEBUG && ::flow.isInitialized) try { unregisterReceiver(debugReceiver) } catch (_: Exception) { }
        main.removeCallbacksAndMessages(null)
        if (::flow.isInitialized) flow.cancel()
        if (::voice.isInitialized) voice.shutdown()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) (ocr as? ScreenOcr)?.close()
        removeAll()
        dot?.let { safeRemove(it) }
        super.onDestroy()
    }

    /** Save Nirva's fixed lines on the phone so they play instantly (and the offline line works offline). */
    private fun warmVoice() {
        val c = helpCopyFor(prefs.lang)
        voice.warm(listOf(c.silent, c.unsupported, c.stopBody, c.offline, c.offlineAfterTap, c.notFound))
    }

    // ---------- events from other apps ----------

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        when (event.eventType) {
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED, AccessibilityEvent.TYPE_WINDOWS_CHANGED -> {
                updateDotVisibility()
                if (event.packageName != packageName) {
                    // A spot found by text recognition isn't in the tree: a new screen is the sign it was tapped.
                    if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED && flow.target?.fromOcr == true) {
                        Log.i(TAG, "SCREEN_MOVED new window after text-recognition target")
                        flow.onScreenMoved()
                    } else watchTarget()
                }
            }
            AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED -> if (event.packageName != packageName) watchTarget()
            AccessibilityEvent.TYPE_VIEW_CLICKED -> onClick(event)
            AccessibilityEvent.TYPE_VIEW_SCROLLED -> if (event.packageName != packageName && flow.waitingForScroll) {
                // wait until the list stops moving, then look again
                main.removeCallbacks(scrolled)
                main.postDelayed(scrolled, 700)
            }
        }
    }

    private val scrolled = Runnable { Log.i(TAG, "SCROLLED"); flow.onScrolled() }

    private val checkTarget = Runnable {
        val t = flow.target ?: return@Runnable
        if (t.fromOcr) return@Runnable // not in the tree, so "gone from the tree" means nothing
        val s = ScreenReader.read(this) ?: return@Runnable
        val stillThere = s.elements.any { it.bounds == t.bounds && it.text == t.text && it.desc == t.desc }
        if (!stillThere) {
            Log.i(TAG, "SCREEN_MOVED target gone")
            flow.onScreenMoved()
        }
    }

    /** After the screen settles, check whether the pointed button is still where we drew the loop. */
    private fun watchTarget() {
        if (flow.target == null) return
        main.removeCallbacks(checkTarget)
        main.postDelayed(checkTarget, 600)
    }

    /** Did the user tap the button inside the pink loop? */
    private fun onClick(event: AccessibilityEvent) {
        val t = flow.target ?: return
        if (event.packageName == packageName) return // taps on Nirva's own views
        val src = event.source ?: return
        val r = Rect().also { src.getBoundsInScreen(it) }
        val area = { b: Rect -> (b.width() * b.height()).coerceAtLeast(1) }
        val sameId = t.viewId != null && src.viewIdResourceName == t.viewId
        val sameSpot = Rect.intersects(t.bounds, r) && abs(area(r) - area(t.bounds)) < area(t.bounds)
        // Text-recognition spots sit inside one big unlabelled view (a web page, a game): a tap on that view at the spot counts.
        val onOcrSpot = t.fromOcr && r.contains(t.bounds.centerX(), t.bounds.centerY())
        val hit = sameId || sameSpot || onOcrSpot
        Log.i(TAG, "CLICK id=${src.viewIdResourceName} bounds=$r hit=$hit")
        if (hit) flow.onTargetTapped() else flow.onWrongTap()
    }

    // ---------- HelpUi ----------

    override fun readScreen(): Screen? = ScreenReader.read(this)

    override fun withOcr(screen: Screen): Screen {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R || !ScreenReader.needsOcr(screen)) return screen
        val reader = ocr as? ScreenOcr ?: return screen
        val lines = reader.read() ?: return screen
        // Nirva's own dot, bubble and words are in the screenshot too; leave them out.
        val own = java.util.concurrent.CountDownLatch(1)
        var ignore = emptyList<Rect>()
        main.post { ignore = overlayRects(); own.countDown() }
        own.await(1, java.util.concurrent.TimeUnit.SECONDS)
        val out = ScreenReader.withOcr(screen, lines, ignore)
        Log.i(TAG, "OCR ${lines.size} lines -> ${out.elements.count { it.fromOcr }} new spots, sensitive=${out.sensitive}")
        return out
    }

    private fun overlayRects(): List<Rect> = listOfNotNull(dot, bubbleView, captionView, chit, loop, tag).filter { it.isAttachedToWindow }.map { v ->
        val xy = IntArray(2).also { v.getLocationOnScreen(it) }
        Rect(xy[0], xy[1], xy[0] + v.width, xy[1] + v.height)
    }

    override fun listening(on: Boolean) {
        if (on) untuck()
        dot?.setListening(on)
    }

    override fun bubble(text: String) {
        removeCaption()
        removeChit()
        untuck()
        val b = bubbleView ?: text("", 17f * prefs.textSize.scale, Parchi.INK, bold = true).apply {
            setPadding(dp(14), dp(8), dp(14), dp(8))
            maxWidth = (screen().width() * 0.62f).toInt()
            background = GradientDrawable().apply { cornerRadius = dpf(16f); setColor(Parchi.PARCHI); setStroke(dp(2), Parchi.INK) }
            elevation = dpf(6f)
        }.also { bubbleView = it; wm.addView(it, params(WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT, touchable = false)) }
        b.text = text
        placeBubble()
    }

    /** Beside the dot, on the side facing the middle of the screen. */
    private fun placeBubble() {
        val b = bubbleView ?: return
        val p = dotParams ?: return
        val size = p.width
        b.measure(View.MeasureSpec.makeMeasureSpec(b.maxWidth, View.MeasureSpec.AT_MOST), View.MeasureSpec.UNSPECIFIED)
        val lp = b.layoutParams as? WindowManager.LayoutParams ?: return
        lp.x = if (prefs.dotLeft) edgeX() + size + dp(4) else edgeX() - b.measuredWidth - dp(4)
        lp.y = p.y + (size - b.measuredHeight) / 2
        try { wm.updateViewLayout(b, lp) } catch (_: Exception) { }
    }

    override fun caption(text: String, stepLabel: String?, replay: Boolean) {
        removeBubble()
        removeChit()
        val copy = helpCopyFor(prefs.lang)
        val c = captionView ?: CaptionView(
            this, prefs.textSize.scale, copy.close,
            onReplay = { flow.replay() },
            onClose = { flow.cancel() },
        ).also { captionView = it; wm.addView(it, captionParams(captionAtBottom)) }
        c.show(text, stepLabel, replay)
    }

    override fun clearMessages() {
        removeBubble()
        removeCaption()
        removeChit()
        scheduleTuck()
    }

    override fun stopCard(title: String, body: String, button: String) {
        removeBubble()
        removeCaption()
        removeChit()
        val copy = helpCopyFor(prefs.lang)
        val v = ChitView(this, hazard = true, replayLabel = copy.replay, closeLabel = button,
            onReplay = {}, onClose = { flow.cancel() })
        wm.addView(v, params(screen().width() - dp(20), WindowManager.LayoutParams.WRAP_CONTENT, touchable = true).apply {
            x = dp(10); y = statusBar() + dp(10)
        })
        v.show(title, body, null, false)
        chit = v
    }

    override fun pointAt(bounds: Rect) {
        removeLoop()
        // Hug the button: an oval a little wider and taller than it, never wider than the screen.
        val lw = minOf(bounds.width() + dp(40), screen().width() - dp(4))
        val lh = (bounds.height() * 1.35f).toInt() + dp(28)
        val lx = (bounds.centerX() - lw / 2).coerceIn(dp(2), screen().width() - lw - dp(2))
        val ly = bounds.centerY() - lh / 2
        val lv = LoopView(this)
        wm.addView(lv, params(lw, lh, touchable = false).apply { x = lx; y = ly })
        val reduceMotion = Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        lv.startDraw(reduceMotion)
        loop = lv

        val tv: TextView = text(helpCopyFor(prefs.lang).tapHere, 17f, Parchi.PAPER, bold = true).apply {
            setPadding(dp(12), dp(6), dp(12), dp(6))
            background = GradientDrawable().apply { cornerRadius = dpf(12f); setColor(Parchi.RANI); setStroke(dp(2), Parchi.INK) }
        }
        val above = ly - dp(46) > statusBar() + dp(8)
        wm.addView(tv, params(WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT, touchable = false).apply {
            x = maxOf(dp(8), minOf(lx, screen().width() - dp(170)))
            y = if (above) ly - dp(46) else ly + lh + dp(6)
        })
        tag = tv

        // The words dock away from the button they point at.
        dockCaption(atBottom = bounds.centerY() < screen().height() / 2)
    }

    override fun clearPointer() = removeLoop()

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

    private fun captionParams(atBottom: Boolean) =
        params(screen().width() - dp(20), WindowManager.LayoutParams.WRAP_CONTENT, touchable = true).apply {
            x = dp(10)
            if (atBottom) {
                gravity = Gravity.BOTTOM or Gravity.START
                y = dp(40) // clear of the gesture bar
            } else {
                y = statusBar() + dp(8)
            }
        }

    private fun dockCaption(atBottom: Boolean) {
        if (atBottom == captionAtBottom) return
        captionAtBottom = atBottom
        captionView?.let { try { wm.updateViewLayout(it, captionParams(atBottom)) } catch (_: Exception) { } }
    }

    private fun removeLoop() {
        loop?.let { safeRemove(it) }; loop = null
        tag?.let { safeRemove(it) }; tag = null
    }

    private fun removeBubble() { bubbleView?.let { safeRemove(it) }; bubbleView = null }

    private fun removeCaption() { captionView?.let { safeRemove(it) }; captionView = null }

    private fun removeChit() { chit?.let { safeRemove(it) }; chit = null }

    private fun removeAll() { removeLoop(); removeBubble(); removeCaption(); removeChit() }

    // ---------- the dot: tap to talk, drag to move, tucks away when idle ----------

    private fun refreshDot() {
        dot?.let { safeRemove(it) }
        dot = null
        dotParams = null
        // No dot (so nothing is read or sent) until the user has agreed to the privacy notice in the app.
        if (prefs.dotOn && prefs.consented) showDot() else { flow.cancel(); removeAll() }
    }

    /** The dot never covers Nirva's own screens; it is for other apps. */
    private fun updateDotVisibility() {
        val d = dot ?: return
        val active = windows.firstOrNull { it.type == AccessibilityWindowInfo.TYPE_APPLICATION && it.isActive }
            ?.root?.packageName?.toString()
        d.visibility = if (active == packageName) View.GONE else View.VISIBLE
    }

    private fun dotSize() = dp(prefs.dotSize.dp + 16) // dot + room for the white ring, shadow and listening ring

    private fun edgeX() = if (prefs.dotLeft) dp(4) else screen().width() - dotSize() - dp(4)

    /** Tucked: about 40% hidden past the edge, see-through, still one tap to talk. */
    private fun tuckedX() = if (prefs.dotLeft) -(dotSize() * 0.4f).toInt() else screen().width() - (dotSize() * 0.6f).toInt()

    private fun clampY(y: Int) = y.coerceIn(statusBar() + dp(8), screen().height() - dotSize() - dp(56))

    private fun showDot() {
        val size = dotSize()
        val v = DotView(this)
        val p = params(size, size, touchable = true).apply {
            x = edgeX()
            y = clampY((screen().height() * prefs.dotY).toInt())
        }
        v.setOnClickListener { flow.onDotTapped() } // TalkBack and keyboard path; finger touches go through DotTouch
        v.setOnTouchListener(DotTouch())
        wm.addView(v, p)
        dot = v
        dotParams = p
        tucked = false
        scheduleTuck()
        Log.i(TAG, "DOT_SHOWN")
    }

    private val tuckNow = Runnable { tuck() }

    private fun scheduleTuck() {
        main.removeCallbacks(tuckNow)
        main.postDelayed(tuckNow, TUCK_AFTER_MS)
    }

    private fun busy() = bubbleView != null || captionView != null || chit != null || loop != null ||
        flow.target != null || flow.waitingForScroll

    private fun tuck() {
        if (busy()) { scheduleTuck(); return }
        if (tucked || dot == null) return
        tucked = true
        moveDot(tuckedX(), 0.55f, animate = true)
    }

    private fun untuck() {
        main.removeCallbacks(tuckNow)
        if (!tucked) return
        tucked = false
        moveDot(edgeX(), 1f, animate = false)
    }

    private fun moveDot(toX: Int, alpha: Float, animate: Boolean) {
        val d = dot ?: return
        val p = dotParams ?: return
        if (!animate || !ValueAnimator.areAnimatorsEnabled()) {
            p.x = toX; d.alpha = alpha
            try { wm.updateViewLayout(d, p) } catch (_: Exception) { }
            return
        }
        val fromX = p.x
        val fromA = d.alpha
        ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 250
            addUpdateListener {
                val f = it.animatedValue as Float
                p.x = (fromX + (toX - fromX) * f).toInt()
                d.alpha = fromA + (alpha - fromA) * f
                try { wm.updateViewLayout(d, p) } catch (_: Exception) { }
            }
            start()
        }
    }

    /**
     * Tap = talk. Drag = move the dot (optional; never needed). On release it snaps to the nearer
     * side and remembers the spot. A generous slop so a shaky tap is still a tap.
     */
    private inner class DotTouch : View.OnTouchListener {
        private val slop = ViewConfiguration.get(this@NirvaAccessibilityService).scaledTouchSlop * 2f
        private var downX = 0f
        private var downY = 0f
        private var startX = 0
        private var startY = 0
        private var dragging = false

        @SuppressLint("ClickableViewAccessibility")
        override fun onTouch(v: View, e: MotionEvent): Boolean {
            val p = dotParams ?: return false
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    untuck()
                    downX = e.rawX; downY = e.rawY
                    startX = p.x; startY = p.y
                    dragging = false
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = e.rawX - downX
                    val dy = e.rawY - downY
                    if (!dragging && hypot(dx, dy) > slop) { dragging = true; removeBubble() }
                    if (dragging) {
                        p.x = (startX + dx).toInt()
                        p.y = clampY((startY + dy).toInt())
                        try { wm.updateViewLayout(v, p) } catch (_: Exception) { }
                    }
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    if (dragging) snap(p)
                    else if (e.actionMasked == MotionEvent.ACTION_UP) v.performClick()
                    scheduleTuck()
                }
            }
            return true
        }

        private fun snap(p: WindowManager.LayoutParams) {
            prefs.dotLeft = p.x + p.width / 2 < screen().width() / 2
            prefs.dotY = p.y / screen().height().toFloat()
            moveDot(edgeX(), 1f, animate = true)
            Log.i(TAG, "DOT_MOVED left=${prefs.dotLeft} y=${"%.2f".format(prefs.dotY)}")
        }
    }
}
