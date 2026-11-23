package com.nirva.app.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.nirva.app.R
import com.nirva.app.data.Lang

/** Colour tokens from DESIGN.md (Parchi). */
object NirvaColors {
    val Parchi = Color(0xFFFFE680)
    val Fold = Color(0xFFF2CC4A)
    val Ink = Color(0xFF1F1A17)
    val Pencil = Color(0xFF5C534C)
    val Rani = Color(0xFFD1106F)
    val Paper = Color(0xFFFFFCF5)
    val Rule = Color(0xFFE6E1D8)
    val White = Color(0xFFFFFCF5)
}

@OptIn(ExperimentalTextApi::class)
private fun anek(res: Int): FontFamily {
    fun f(weight: Int, width: Float) = Font(
        res, FontWeight(weight),
        variationSettings = FontVariation.Settings(FontVariation.weight(weight), FontVariation.width(width))
    )
    return FontFamily(f(500, 104f), f(600, 104f), f(700, 108f), f(800, 112f))
}

/** Each Anek script face also carries Latin, so one family per language covers everything on screen. */
private val Devanagari by lazy { anek(R.font.anek_devanagari) }
private val Bangla by lazy { anek(R.font.anek_bangla) }

fun familyFor(lang: Lang): FontFamily = when (lang) {
    Lang.BANGLA -> Bangla
    else -> Devanagari
}

@Immutable
data class NirvaType(
    val display: TextStyle,
    val instruction: TextStyle,
    val card: TextStyle,
    val title: TextStyle,
    val body: TextStyle,
    val button: TextStyle,
    val label: TextStyle,
)

private fun style(family: FontFamily, size: Float, line: Float, weight: Int, scale: Float, color: Color = NirvaColors.Ink) =
    TextStyle(
        fontFamily = family,
        fontWeight = FontWeight(weight),
        fontSize = (size * scale).sp,
        lineHeight = (line * scale).sp,
        color = color,
    )

/** DESIGN.md type roles, multiplied by the in-app text size (1.0 / 1.15 / 1.3). */
fun nirvaType(lang: Lang, scale: Float): NirvaType {
    val fam = familyFor(lang)
    return NirvaType(
        display = style(fam, 40f, 44f, 800, scale),
        instruction = style(fam, 28f, 34f, 700, scale),
        card = style(fam, 24f, 30f, 700, scale),
        title = style(fam, 22f, 29f, 700, scale),
        body = style(fam, 18f, 27f, 500, scale),
        button = style(fam, 20f, 24f, 700, scale),
        label = style(fam, 16f, 22f, 600, scale, NirvaColors.Pencil),
    )
}

val LocalNirvaType = staticCompositionLocalOf { nirvaType(Lang.HINGLISH, 1f) }
val LocalTextScale = staticCompositionLocalOf { 1f }

@Composable
fun NirvaTheme(lang: Lang, scale: Float, content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalNirvaType provides nirvaType(lang, scale),
        LocalTextScale provides scale,
        content = content,
    )
}
