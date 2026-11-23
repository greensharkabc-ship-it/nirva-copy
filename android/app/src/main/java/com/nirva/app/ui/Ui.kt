package com.nirva.app.ui

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.widget.Button
import android.widget.TextView
import androidx.core.content.res.ResourcesCompat
import com.nirva.app.R
import kotlin.math.roundToInt

/** Parchi tokens from DESIGN.md, for code-built overlay views. */
object Parchi {
    const val PARCHI = 0xFFFFE680.toInt()
    const val FOLD = 0xFFF2CC4A.toInt()
    const val INK = 0xFF1F1A17.toInt()
    const val PENCIL = 0xFF5C534C.toInt()
    const val RANI = 0xFFD1106F.toInt()
    const val PAPER = 0xFFFFFCF5.toInt()
}

fun Context.dp(v: Int): Int = (v * resources.displayMetrics.density).roundToInt()
fun Context.dpf(v: Float): Float = v * resources.displayMetrics.density

/** Anek Devanagari (also covers Latin) at a given weight, so overlays match the app. */
fun Context.anek(weight: Int): Typeface {
    val base = ResourcesCompat.getFont(this, R.font.anek_devanagari) ?: Typeface.DEFAULT
    return Typeface.create(base, weight, false)
}

fun Context.text(value: String, sizeSp: Float, color: Int, bold: Boolean = false): TextView =
    TextView(this).apply {
        text = value
        setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp)
        setTextColor(color)
        typeface = anek(if (bold) 700 else 500)
        // Anek's built-in line gap is tall (room for Devanagari marks); set the distance between lines ourselves.
        lineHeight = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, sizeSp * 1.3f, resources.displayMetrics).roundToInt()
    }

/** Primary: ink fill, parchi words. Secondary: white fill, ink edge. Always words, 56-60dp tall. */
fun Context.button(label: String, primary: Boolean, onClick: () -> Unit): Button =
    Button(this).apply {
        text = label
        isAllCaps = false
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
        typeface = anek(700)
        gravity = Gravity.CENTER
        minHeight = dp(if (primary) 60 else 56)
        stateListAnimator = null
        setTextColor(if (primary) Parchi.PARCHI else Parchi.INK)
        background = GradientDrawable().apply {
            cornerRadius = dpf(14f)
            setColor(if (primary) Parchi.INK else Parchi.PAPER)
            setStroke(dp(2), Parchi.INK)
        }
        setOnClickListener { onClick() }
    }
