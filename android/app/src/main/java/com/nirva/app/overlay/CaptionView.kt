package com.nirva.app.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.graphics.PathParser
import com.nirva.app.ui.Parchi
import com.nirva.app.ui.button
import com.nirva.app.ui.dp
import com.nirva.app.ui.dpf
import com.nirva.app.ui.text

/**
 * Voice first: Nirva says each step aloud; this strip shows the same words like a subtitle,
 * small and docked away from the pink loop. Tap the words to hear them again; "Band karein" ends help.
 */
@SuppressLint("ViewConstructor")
class CaptionView(
    context: Context,
    textScale: Float,
    closeLabel: String,
    onReplay: () -> Unit,
    onClose: () -> Unit,
) : LinearLayout(context) {

    private val speaker = SpeakerIcon(context)
    private val step: TextView = context.text("", 13f * textScale, Parchi.PENCIL, bold = true).apply { gravity = Gravity.CENTER }
    private val words: TextView = context.text("", 19f * textScale, Parchi.INK, bold = true).apply {
        maxLines = 4
        ellipsize = TextUtils.TruncateAt.END
    }
    private val close: Button = context.button(closeLabel, primary = false, onClick = onClose).apply {
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
        minHeight = context.dp(56)
        minimumHeight = context.dp(56)
        setPadding(context.dp(12), 0, context.dp(12), 0)
    }
    private val replayArea = LinearLayout(context)
    private var canReplay = true

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(context.dp(12), context.dp(8), context.dp(8), context.dp(8))
        background = GradientDrawable().apply {
            cornerRadius = context.dpf(16f)
            setColor(Parchi.PARCHI)
            setStroke(context.dp(2), Parchi.INK)
        }
        elevation = context.dpf(8f)

        val left = LinearLayout(context).apply {
            orientation = VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            addView(speaker, LayoutParams(context.dp(26), context.dp(26)))
            addView(step, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply { topMargin = context.dp(2) })
        }
        replayArea.apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(left, LayoutParams(context.dp(36), LayoutParams.WRAP_CONTENT))
            addView(words, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = context.dp(8) })
            setOnClickListener { if (canReplay) onReplay() }
        }
        addView(replayArea, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
        addView(close, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply { marginStart = context.dp(8) })
    }

    fun show(text: String, stepLabel: String?, replay: Boolean) {
        words.text = text
        step.text = stepLabel?.substringAfter(' ')?.replace(" ", "").orEmpty() // "Step 2 / 4" -> "2/4"
        step.visibility = if (stepLabel.isNullOrBlank()) View.GONE else View.VISIBLE
        canReplay = replay
        speaker.visibility = if (replay) View.VISIBLE else View.INVISIBLE
        replayArea.contentDescription = if (replay) "$text. Dobara sunne ke liye dabaiye." else text
    }
}

/** The speaker mark from the app's icon set: "tap to hear again". */
private class SpeakerIcon(context: Context) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Parchi.INK; style = Paint.Style.STROKE; strokeWidth = context.dpf(2.2f)
        strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
    }
    private val source: Path = Path().apply {
        listOf("M4 9.5h3.5L13 5v14l-5.5-4.5H4z", "M16.5 9a4.5 4.5 0 0 1 0 6", "M19 6.5a8 8 0 0 1 0 11")
            .forEach { addPath(PathParser.createPathFromPathData(it)) }
    }
    private val path = Path()

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        path.reset()
        source.transform(Matrix().apply { setScale(w / 24f, h / 24f) }, path)
    }

    override fun onDraw(canvas: Canvas) = canvas.drawPath(path, paint)
}
