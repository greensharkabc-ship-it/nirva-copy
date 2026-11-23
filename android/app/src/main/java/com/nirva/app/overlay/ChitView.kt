package com.nirva.app.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import com.nirva.app.ui.Parchi
import com.nirva.app.ui.button
import com.nirva.app.ui.dp
import com.nirva.app.ui.dpf
import com.nirva.app.ui.text

/**
 * The yellow note (parchi) drawn over other apps: step label, one instruction, a detail line,
 * then "Dobara sunaiye" and a close button. [hazard] turns it into the black stop card.
 */
@SuppressLint("ViewConstructor")
class ChitView(
    context: Context,
    private val hazard: Boolean,
    replayLabel: String,
    closeLabel: String,
    onReplay: () -> Unit,
    onClose: () -> Unit,
) : LinearLayout(context) {

    private val fg = if (hazard) Parchi.PARCHI else Parchi.INK
    private val stepLabel: TextView = context.text("", 15f, if (hazard) Parchi.PARCHI else Parchi.PENCIL, bold = true)
    private val title: TextView = context.text("", 24f, fg, bold = true)
    private val body: TextView = context.text("", 16f, if (hazard) 0xFFFFF3C2.toInt() else Parchi.PENCIL)
    private val replayButton: Button = context.button(replayLabel, primary = false, onClick = onReplay)
    private val closeButton: Button = context.button(closeLabel, primary = hazard, onClick = onClose)

    init {
        orientation = VERTICAL
        setPadding(context.dp(16), context.dp(14), context.dp(16), context.dp(16))
        background = GradientDrawable().apply {
            cornerRadii = floatArrayOf(
                context.dpf(18f), context.dpf(18f), context.dpf(4f), context.dpf(4f),
                context.dpf(18f), context.dpf(18f), context.dpf(18f), context.dpf(18f)
            )
            setColor(if (hazard) Parchi.INK else Parchi.PARCHI)
            setStroke(context.dp(2), Parchi.INK)
        }
        elevation = context.dpf(8f)
        if (hazard) {
            closeButton.setTextColor(Parchi.INK)
            (closeButton.background as GradientDrawable).apply { setColor(Parchi.PARCHI); setStroke(context.dp(2), Parchi.PARCHI) }
        }
        val full = { top: Int -> LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply { topMargin = context.dp(top) } }
        addView(stepLabel)
        addView(title, full(4))
        addView(body, full(6))
        addView(replayButton, full(12))
        addView(closeButton, full(8))
    }

    fun show(t: String, b: String?, step: String?, replay: Boolean) {
        title.text = t
        body.text = b.orEmpty()
        body.visibility = if (b.isNullOrBlank()) View.GONE else View.VISIBLE
        stepLabel.text = step.orEmpty()
        stepLabel.visibility = if (step.isNullOrBlank()) View.GONE else View.VISIBLE
        replayButton.visibility = if (replay && !hazard) View.VISIBLE else View.GONE
    }
}
