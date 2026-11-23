package com.nirva.app.overlay

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PathMeasure
import android.view.View
import android.view.animation.DecelerateInterpolator
import androidx.core.graphics.PathParser
import com.nirva.app.ui.Parchi

/**
 * The hand-drawn rani-pink loop with white inner and ink outer halos.
 * Draws itself once in 600 ms after a 400 ms pause, then holds still (DESIGN.md motion rule).
 */
@SuppressLint("ViewConstructor")
class LoopView(context: Context) : View(context) {

    private val source: Path = PathParser.createPathFromPathData(
        "M74,20C95,33 94,70 63,83C35,94 8,76 10,49C12,24 38,8 63,15C73,18 80,24 84,31"
    )
    private val path = Path()
    private var length = 0f
    private var progress = 0f

    private fun stroke(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color; style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
    }
    private val inkHalo = stroke(Parchi.INK)
    private val whiteHalo = stroke(0xFFFFFFFF.toInt())
    private val pink = stroke(Parchi.RANI)

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        // Same stroke on a small icon or a wide bar: thickness follows the short side, within 3.5-6dp.
        val d = resources.displayMetrics.density
        val base = (minOf(w, h) * 0.055f).coerceIn(3.5f * d, 6f * d)
        pink.strokeWidth = base
        whiteHalo.strokeWidth = base * 1.6f
        inkHalo.strokeWidth = base * 1.9f
        // The path spans about 8..95 of its 100-unit box; stretch that span to the view, keeping the halo inside.
        val pad = inkHalo.strokeWidth / 2 + 1
        val sx = (w - 2 * pad) / 87f
        val sy = (h - 2 * pad) / 87f
        val m = Matrix().apply {
            setScale(sx, sy)
            postTranslate(pad - 8 * sx, pad - 8 * sy)
        }
        path.reset()
        source.transform(m, path)
        length = PathMeasure(path, false).length
    }

    fun startDraw(reduceMotion: Boolean) {
        if (reduceMotion) { progress = 1f; invalidate(); return }
        ValueAnimator.ofFloat(0f, 1f).apply {
            startDelay = 400
            duration = 600
            interpolator = DecelerateInterpolator()
            addUpdateListener { progress = it.animatedValue as Float; invalidate() }
            start()
        }
    }

    override fun onDraw(canvas: Canvas) {
        if (length == 0f) return
        val effect = DashPathEffect(floatArrayOf(length, length), length * (1 - progress))
        for (p in listOf(inkHalo, whiteHalo, pink)) {
            p.pathEffect = effect
            canvas.drawPath(path, p)
        }
    }
}
