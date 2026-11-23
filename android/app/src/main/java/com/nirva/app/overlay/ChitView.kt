package com.nirva.app.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.widget.LinearLayout
import android.widget.TextView
import com.nirva.app.ui.Parchi
import com.nirva.app.ui.button
import com.nirva.app.ui.dp
import com.nirva.app.ui.dpf
import com.nirva.app.ui.text

/** The yellow note (parchi): one instruction, a detail line, and a close button. */
@SuppressLint("ViewConstructor")
class ChitView(context: Context, onClose: () -> Unit) : LinearLayout(context) {

    private val title: TextView = context.text("", 24f, Parchi.INK, bold = true)
    private val body: TextView = context.text("", 15f, Parchi.PENCIL)

    init {
        orientation = VERTICAL
        setPadding(context.dp(16), context.dp(16), context.dp(16), context.dp(16))
        background = GradientDrawable().apply {
            cornerRadii = floatArrayOf(
                context.dpf(18f), context.dpf(18f), context.dpf(4f), context.dpf(4f),
                context.dpf(18f), context.dpf(18f), context.dpf(18f), context.dpf(18f)
            )
            setColor(Parchi.PARCHI)
            setStroke(context.dp(2), Parchi.INK)
        }
        elevation = context.dpf(8f)
        addView(title)
        addView(body, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply { topMargin = context.dp(6) })
        addView(context.button("Band karein", primary = false, onClick = onClose),
            LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply { topMargin = context.dp(12) })
    }

    fun show(t: String, b: String) {
        title.text = t
        body.text = b
    }
}
