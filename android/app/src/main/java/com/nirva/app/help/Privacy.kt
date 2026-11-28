package com.nirva.app.help

/**
 * What may leave the phone, decided on the phone. Plain Kotlin (no Android types) so it is unit-tested.
 * Everything Nirva reads from a screen, from the screen tree or from text recognition, passes through here.
 */
object Privacy {
    /** 4+ digits, even when split by spaces, dashes or dots: OTPs, phone, card, account and Aadhaar numbers. */
    private val LONG_NUMBER = Regex("""\+?\d(?:[\s\-.]?\d){3,}""")
    /** Text recognition blacks out every number: it can't tell an OTP in a picture from a price. */
    private val ANY_NUMBER = Regex("""\+?\d(?:[\s\-.,/:]?\d)*""")
    /** Email addresses and UPI ids (name@bank). */
    private val HANDLE = Regex("""[\w.+-]+@[\w-]+(?:\.[\w-]+)*""")

    /** Labels that mean the screen asks for a secret: Nirva stops here (PRD F6.5). Checked on short labels only. */
    private val SECRET = Regex(
        """\bOTP\b|one[\s-]?time\s+pass|\bCVV\b|\bUPI\s*PIN\b|\bM-?PIN\b|\bT-?PIN\b|card\s+number|""" +
            """ओटीपी|यूपीआई\s*पिन|कार्ड\s+नंबर""",
        RegexOption.IGNORE_CASE,
    )

    /**
     * Buttons Nirva never points at, whatever the planner says: moving money, and switches that hand the
     * phone to someone else. Screen text can carry instructions (a scam message, a web page), so this is
     * checked on the phone, not trusted to the AI.
     */
    private val DANGEROUS = Regex(
        """\bpay\b|\bpayment|send\s+money|\btransfer\b|\bUPI\b|₹|\bbuy\s+now\b|place\s+order|""" +
            """install\s+unknown|unknown\s+apps|allow\s+from\s+this\s+source|remote\s+access|screen\s+shar|""" +
            """भुगतान|पैसे\s+भेज|ट्रांसफर""",
        RegexOption.IGNORE_CASE,
    )

    /** Screen-tree text: long numbers and handles hidden; long non-button text (chat messages) dropped. */
    fun maskTree(s: String?, isButton: Boolean): String? {
        if (s == null) return null
        val masked = s.replace(HANDLE, "<id>").replace(LONG_NUMBER, "#")
        return if (!isButton && masked.length > 40) "<message>" else masked.take(60)
    }

    /** Text read from a screenshot: every number blacked out, handles hidden, kept short. */
    fun maskOcr(s: String): String =
        s.replace(HANDLE, "<id>").replace(ANY_NUMBER, "#").replace(Regex("""\s+"""), " ").trim().take(60)

    /** True when this short label asks for an OTP, PIN, CVV or card number. */
    fun asksForSecret(label: String?): Boolean = label != null && label.length <= 80 && SECRET.containsMatchIn(label)

    /** True when pointing at this button could move money or give the phone away. */
    fun isDangerous(label: String?): Boolean = label != null && DANGEROUS.containsMatchIn(label)
}
