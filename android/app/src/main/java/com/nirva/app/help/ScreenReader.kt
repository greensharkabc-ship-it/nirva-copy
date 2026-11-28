package com.nirva.app.help

import android.accessibilityservice.AccessibilityService
import android.graphics.Rect
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo

/** One thing on screen the planner can talk about. [i] is the number the planner refers to. */
data class Element(
    val i: Int,
    val cls: String,
    val text: String?,
    val desc: String?,
    val viewId: String?,
    val clickable: Boolean,
    val bounds: Rect,
    val where: String,
) {
    /** Found by on-phone text recognition, not in the screen tree. */
    val fromOcr get() = cls == ScreenReader.OCR_CLASS
}

/** [frame] is the app window on screen, used to describe where things are. */
data class Screen(val app: String, val elements: List<Element>, val sensitive: Boolean, val frame: Rect = Rect())

/** One line of text recognised in a screenshot, as the recogniser read it (masked before use). */
data class OcrLine(val text: String, val bounds: Rect)

/**
 * Reads the active app's screen into a short, masked list for the planner.
 * Privacy (see [Privacy]): long non-button text (chat messages) is replaced by "<message>", long numbers by "#",
 * and password fields, OTP/PIN/CVV labels and payment apps mark the whole screen sensitive (the planner is never called then).
 */
object ScreenReader {
    private const val MAX_ELEMENTS = 120
    const val OCR_CLASS = "OcrText"

    /** Payment, UPI and banking apps: Nirva never reads or guides here (PRD F6.5). */
    val BLOCKED_PACKAGES = setOf(
        "com.google.android.apps.nbu.paisa.user", // Google Pay
        "com.phonepe.app",
        "net.one97.paytm",
        "in.org.npci.upiapp", // BHIM
        "in.amazon.mShop.android.shopping.upi",
        "com.sbi.lotusintouch", "com.sbi.SBIFreedomPlus",
        "com.csam.icici.bank.imobile",
        "com.snapwork.hdfc",
        "com.axis.mobile",
        "com.msf.kbank.mobile", // Kotak
        "com.bankofbaroda.mconnect",
        "com.infrasoft.uboi", // Union Bank
        "com.mobikwik_new",
    )

    fun where(r: Rect, frame: Rect): String {
        val w = frame.width().coerceAtLeast(1)
        val h = frame.height().coerceAtLeast(1)
        val v = when (((r.centerY() - frame.top) * 3 / h).coerceIn(0, 2)) { 0 -> "top"; 1 -> "middle"; else -> "bottom" }
        val hz = when (((r.centerX() - frame.left) * 3 / w).coerceIn(0, 2)) { 0 -> "left"; 1 -> "center"; else -> "right" }
        return "$v-$hz"
    }

    fun read(service: AccessibilityService): Screen? {
        val window = service.windows.firstOrNull { it.type == AccessibilityWindowInfo.TYPE_APPLICATION && it.isActive }
        val root = window?.root ?: service.rootInActiveWindow ?: return null
        val app = root.packageName?.toString() ?: "unknown"
        val frame = Rect().also { window?.getBoundsInScreen(it) ?: root.getBoundsInScreen(it) }
        val out = mutableListOf<Element>()
        var sensitive = app in BLOCKED_PACKAGES

        fun labelOf(n: AccessibilityNodeInfo): Pair<String?, String?> {
            val ownText = n.text?.toString()?.takeIf { it.isNotBlank() }
            val ownDesc = n.contentDescription?.toString()?.takeIf { it.isNotBlank() }
            if (ownText != null || ownDesc != null) return ownText to ownDesc
            val queue = ArrayDeque<AccessibilityNodeInfo>()
            for (c in 0 until n.childCount) n.getChild(c)?.let(queue::add)
            var seen = 0
            while (queue.isNotEmpty() && seen++ < 20) {
                val c = queue.removeFirst()
                val t = c.text?.toString()?.takeIf { it.isNotBlank() }
                val d = c.contentDescription?.toString()?.takeIf { it.isNotBlank() }
                if (t != null || d != null) return t to d
                for (k in 0 until c.childCount) c.getChild(k)?.let(queue::add)
            }
            return null to null
        }

        fun cls(n: AccessibilityNodeInfo) = n.className?.toString()?.substringAfterLast('.') ?: "View"

        fun note(vararg raw: String?) {
            if (raw.any { Privacy.asksForSecret(it) }) sensitive = true
        }

        fun walk(n: AccessibilityNodeInfo, insideClickable: Boolean) {
            if (out.size >= MAX_ELEMENTS) return
            if (n.isPassword) sensitive = true
            // Field hints ("Enter OTP") are labels too, even on empty fields.
            note(n.hintText?.toString())
            if (!n.isVisibleToUser) return
            val r = Rect().also { n.getBoundsInScreen(it) }
            if (n.isClickable) {
                val (t, d) = labelOf(n)
                note(t, d)
                out += Element(out.size + 1, cls(n), Privacy.maskTree(t, true), Privacy.maskTree(d, true), n.viewIdResourceName, true, r, where(r, frame))
                for (c in 0 until n.childCount) n.getChild(c)?.let { walk(it, true) }
            } else {
                val t = n.text?.toString()?.takeIf { it.isNotBlank() }
                val d = n.contentDescription?.toString()?.takeIf { it.isNotBlank() }
                note(t, d)
                if (!insideClickable && (t != null || d != null)) {
                    out += Element(out.size + 1, cls(n), Privacy.maskTree(t, false), Privacy.maskTree(d, false), n.viewIdResourceName, false, r, where(r, frame))
                }
                for (c in 0 until n.childCount) n.getChild(c)?.let { walk(it, insideClickable) }
            }
        }
        walk(root, false)
        return Screen(app, out, sensitive, frame)
    }

    private fun Element.labelled() = text != null || desc != null

    /**
     * The screen tree is poor (web views, games, apps drawn without labels): text recognition on the phone
     * can fill in what the tree leaves out.
     */
    fun needsOcr(s: Screen): Boolean {
        if (s.elements.count { it.labelled() } < 4 || s.elements.any { it.clickable && !it.labelled() }) return true
        // Labels only in a toolbar, nothing in the page below (a drawn page, a game): look at the pixels.
        val f = s.frame
        if (f.height() <= 0) return false
        val bands = BooleanArray(10)
        for (e in s.elements) {
            if (!e.labelled()) continue
            val from = ((e.bounds.top - f.top) * 10 / f.height()).coerceIn(0, 9)
            val to = ((e.bounds.bottom - 1 - f.top) * 10 / f.height()).coerceIn(0, 9)
            for (b in from..to) bands[b] = true
        }
        return bands.count { it } < 5
    }

    /**
     * Adds what on-phone text recognition read to [s]. Every number is blacked out first ([Privacy.maskOcr]).
     * Unlabelled buttons get the text drawn inside them; text the tree doesn't know at all is added as its own
     * tappable spot. Lines over Nirva's own overlays ([ignore]) are skipped.
     */
    fun withOcr(s: Screen, lines: List<OcrLine>, ignore: List<Rect>): Screen {
        val inFrame = lines.filter { l ->
            l.text.isNotBlank() && Rect.intersects(l.bounds, s.frame) &&
                ignore.none { Rect.intersects(it, l.bounds) }
        }
        if (inFrame.isEmpty()) return s
        val sensitive = s.sensitive || inFrame.any { Privacy.asksForSecret(it.text) }
        val used = mutableSetOf<OcrLine>()
        val filled = s.elements.map { e ->
            if (!e.clickable || e.labelled()) return@map e
            val inside = inFrame.filter { e.bounds.contains(it.bounds.centerX(), it.bounds.centerY()) }
            if (inside.isEmpty()) return@map e
            used += inside
            e.copy(text = Privacy.maskOcr(inside.sortedBy { it.bounds.top }.joinToString(" ") { it.text }))
        }
        val out = filled.toMutableList()
        for (l in inFrame) {
            if (out.size >= MAX_ELEMENTS) break
            if (l in used) continue
            // Already in the tree: text inside a labelled element.
            if (filled.any { it.labelled() && it.bounds.contains(l.bounds.centerX(), l.bounds.centerY()) }) continue
            val text = Privacy.maskOcr(l.text)
            if (text.isBlank() || text == "#") continue
            out += Element(out.size + 1, OCR_CLASS, text, null, null, true, Rect(l.bounds), where(l.bounds, s.frame))
        }
        return s.copy(elements = out, sensitive = sensitive)
    }

    /** Debug: log the whole tree as this service sees it (adb logcat -s NirvaTree). Numbers are masked here too. */
    fun dump(service: AccessibilityService) {
        val window = service.windows.firstOrNull { it.type == AccessibilityWindowInfo.TYPE_APPLICATION && it.isActive }
        val root = window?.root ?: service.rootInActiveWindow ?: return
        fun go(n: AccessibilityNodeInfo, depth: Int) {
            val r = Rect().also { n.getBoundsInScreen(it) }
            val nulls = (0 until n.childCount).count { n.getChild(it) == null }
            val t = if (n.isPassword) "<password>" else Privacy.maskTree(n.text?.toString(), true) ?: ""
            android.util.Log.d("NirvaTree", "${"  ".repeat(depth)}${n.className?.toString()?.substringAfterLast('.')} \"$t\" click=${n.isClickable} vis=${n.isVisibleToUser} kids=${n.childCount} nullKids=$nulls $r")
            for (c in 0 until n.childCount) n.getChild(c)?.let { go(it, depth + 1) }
        }
        go(root, 0)
    }
}
