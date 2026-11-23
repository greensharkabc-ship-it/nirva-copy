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
)

data class Screen(val app: String, val elements: List<Element>, val sensitive: Boolean)

/**
 * Reads the active app's screen into a short, masked list for the planner.
 * Privacy: long non-button text (chat messages) is replaced by "<message>", digit runs by "#",
 * and password fields mark the whole screen sensitive (the planner is never called then).
 */
object ScreenReader {
    private const val MAX_ELEMENTS = 120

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

    fun read(service: AccessibilityService): Screen? {
        val window = service.windows.firstOrNull { it.type == AccessibilityWindowInfo.TYPE_APPLICATION && it.isActive }
        val root = window?.root ?: service.rootInActiveWindow ?: return null
        val app = root.packageName?.toString() ?: "unknown"
        val screenBounds = Rect().also { window?.getBoundsInScreen(it) ?: root.getBoundsInScreen(it) }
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

        fun where(r: Rect): String {
            val w = screenBounds.width().coerceAtLeast(1)
            val h = screenBounds.height().coerceAtLeast(1)
            val v = when ((r.centerY() - screenBounds.top) * 3 / h) { 0 -> "top"; 1 -> "middle"; else -> "bottom" }
            val hz = when ((r.centerX() - screenBounds.left) * 3 / w) { 0 -> "left"; 1 -> "center"; else -> "right" }
            return "$v-$hz"
        }

        fun mask(s: String?, isButton: Boolean): String? {
            if (s == null) return null
            val digits = s.replace(Regex("\\d{4,}"), "#")
            return if (!isButton && digits.length > 40) "<message>" else digits.take(60)
        }

        fun cls(n: AccessibilityNodeInfo) = n.className?.toString()?.substringAfterLast('.') ?: "View"

        fun walk(n: AccessibilityNodeInfo, insideClickable: Boolean) {
            if (out.size >= MAX_ELEMENTS) return
            if (n.isPassword) sensitive = true
            if (!n.isVisibleToUser) return
            val r = Rect().also { n.getBoundsInScreen(it) }
            if (n.isClickable) {
                val (t, d) = labelOf(n)
                out += Element(out.size + 1, cls(n), mask(t, true), mask(d, true), n.viewIdResourceName, true, r, where(r))
                for (c in 0 until n.childCount) n.getChild(c)?.let { walk(it, true) }
            } else {
                val t = n.text?.toString()?.takeIf { it.isNotBlank() }
                val d = n.contentDescription?.toString()?.takeIf { it.isNotBlank() }
                if (!insideClickable && (t != null || d != null)) {
                    out += Element(out.size + 1, cls(n), mask(t, false), mask(d, false), n.viewIdResourceName, false, r, where(r))
                }
                for (c in 0 until n.childCount) n.getChild(c)?.let { walk(it, insideClickable) }
            }
        }
        walk(root, false)
        return Screen(app, out, sensitive)
    }

    /** Debug: log the whole tree as this service sees it (adb logcat -s NirvaTree). */
    fun dump(service: AccessibilityService) {
        val window = service.windows.firstOrNull { it.type == AccessibilityWindowInfo.TYPE_APPLICATION && it.isActive }
        val root = window?.root ?: service.rootInActiveWindow ?: return
        fun go(n: AccessibilityNodeInfo, depth: Int) {
            val r = Rect().also { n.getBoundsInScreen(it) }
            val nulls = (0 until n.childCount).count { n.getChild(it) == null }
            android.util.Log.d("NirvaTree", "${"  ".repeat(depth)}${n.className?.toString()?.substringAfterLast('.')} \"${n.text ?: ""}\" click=${n.isClickable} vis=${n.isVisibleToUser} kids=${n.childCount} nullKids=$nulls $r")
            for (c in 0 until n.childCount) n.getChild(c)?.let { go(it, depth + 1) }
        }
        go(root, 0)
    }
}
