package com.nirva.app.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.View
import com.nirva.app.ui.Parchi
import com.nirva.app.ui.dpf

/** The floating dot (DESIGN.md: parchi circle, ink mic, white ring, ink edge). */
@SuppressLint("ViewConstructor")
class DotView(context: Context) : View(context) {

    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFFFFF.toInt()
        setShadowLayer(context.dpf(6f), 0f, context.dpf(3f), 0x59000000)
    }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Parchi.PARCHI }
    private val edge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Parchi.INK; style = Paint.Style.STROKE; strokeWidth = context.dpf(2.5f)
    }
    private val glyph = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Parchi.INK; style = Paint.Style.STROKE; strokeWidth = context.dpf(2.6f); strokeCap = Paint.Cap.ROUND
    }

    init {
        setLayerType(LAYER_TYPE_SOFTWARE, null) // needed for the shadow layer
        contentDescription = "Nirva madad dot"
        isClickable = true
    }

    override fun onDraw(canvas: Canvas) {
        val cx = width / 2f
        val cy = height / 2f
        val r = minOf(width, height) / 2f - context.dpf(8f)
        canvas.drawCircle(cx, cy, r + context.dpf(3f), ring)
        canvas.drawCircle(cx, cy, r, fill)
        canvas.drawCircle(cx, cy, r, edge)
        // mic: capsule, cradle, stem
        val u = r / 32f
        canvas.drawRoundRect(RectF(cx - 6 * u, cy - 16 * u, cx + 6 * u, cy + 4 * u), 6 * u, 6 * u, glyph)
        canvas.drawArc(RectF(cx - 12 * u, cy - 10 * u, cx + 12 * u, cy + 12 * u), 0f, 180f, false, glyph)
        canvas.drawLine(cx, cy + 12 * u, cx, cy + 18 * u, glyph)
    }
}
