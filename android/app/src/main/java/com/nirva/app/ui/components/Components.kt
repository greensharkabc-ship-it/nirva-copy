package com.nirva.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nirva.app.ui.theme.LocalNirvaType
import com.nirva.app.ui.theme.NirvaColors

// ---------- buttons: always words, 52-60dp tall ----------

@Composable
private fun BaseButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier,
    fill: Boolean,
    minHeight: Dp,
    bg: Color,
    fg: Color,
    border: Color?,
    icon: ImageVector?,
    underline: Boolean = false,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = modifier
            .then(if (fill) Modifier.fillMaxWidth() else Modifier.wrapContentWidth())
            .heightIn(min = minHeight)
            .offset(y = if (pressed) 2.dp else 0.dp)
            .clip(shape)
            .background(bg)
            .then(if (border != null) Modifier.border(2.5.dp, border, shape) else Modifier)
            .clickable(interactionSource = interaction, indication = ripple(), role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text,
            style = LocalNirvaType.current.button.copy(
                color = fg,
                textDecoration = if (underline) TextDecoration.Underline else null,
            ),
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null) =
    BaseButton(text, onClick, modifier, true, 60.dp, NirvaColors.Ink, NirvaColors.Parchi, null, icon)

@Composable
fun SecondaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null, fill: Boolean = true) =
    BaseButton(text, onClick, modifier, fill, 56.dp, NirvaColors.White, NirvaColors.Ink, NirvaColors.Ink, icon)

@Composable
fun QuietButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) =
    BaseButton(text, onClick, modifier, true, 52.dp, Color.Transparent, NirvaColors.Ink, null, null, underline = true)

// ---------- the parchi (yellow note with folded corner) ----------

@Composable
fun Chit(modifier: Modifier = Modifier, rotation: Float = 0f, behind: Color = NirvaColors.Paper, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(topStart = 18.dp, topEnd = 4.dp, bottomEnd = 18.dp, bottomStart = 18.dp)
    Box(
        modifier
            .rotate(rotation)
            .shadow(10.dp, shape)
            .clip(shape)
            .background(NirvaColors.Parchi)
            .border(2.dp, NirvaColors.Ink, shape)
            .drawWithContent {
                drawContent()
                val f = 30.dp.toPx()
                val w = size.width
                val corner = Path().apply { moveTo(w - f, 0f); lineTo(w, 0f); lineTo(w, f); close() }
                drawPath(corner, behind)
                val fold = Path().apply { moveTo(w - f, 0f); lineTo(w, f); lineTo(w - f, f); close() }
                drawPath(fold, NirvaColors.Fold)
                val s = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                drawPath(Path().apply { moveTo(w - f, 0f); lineTo(w - f, f); lineTo(w, f) }, NirvaColors.Ink, style = s)
                drawPath(Path().apply { moveTo(w - f, 0f); lineTo(w, f) }, NirvaColors.Ink, style = s)
            }
    ) {
        Column(Modifier.padding(16.dp), content = content)
    }
}

// ---------- progress ----------

@Composable
fun StepBar(step: Int, total: Int, label: String) {
    Column {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            repeat(total) { i ->
                Box(
                    Modifier
                        .weight(1f)
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (i < step) NirvaColors.Ink else NirvaColors.Rule)
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(label, style = LocalNirvaType.current.label)
    }
}

// ---------- brand mark and dot ----------

private const val LOOP = "M74 20C95 33 94 70 63 83C35 94 8 76 10 49C12 24 38 8 63 15C73 18 80 24 84 31"

@Composable
fun MarkIcon(size: Dp, modifier: Modifier = Modifier) {
    val path = remember { PathParser().parsePathString(LOOP).toPath() }
    Canvas(modifier.size(size)) {
        scale(this.size.width / 100f, pivot = Offset.Zero) {
            drawPath(path, NirvaColors.Rani, style = Stroke(width = 8f, cap = StrokeCap.Round))
            drawCircle(NirvaColors.Ink, radius = 14f, center = Offset(50f, 51f))
        }
    }
}

/** The real floating dot, drawn the same way the overlay draws it. */
@Composable
fun DotPreview(size: Dp = 64.dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size + 8.dp)) {
        val c = center
        val r = (size.toPx()) / 2f
        drawCircle(Color.White, r + 3.dp.toPx(), c)
        drawCircle(NirvaColors.Parchi, r, c)
        drawCircle(NirvaColors.Ink, r, c, style = Stroke(2.5.dp.toPx()))
        val u = r / 32f
        val s = Stroke(2.6.dp.toPx(), cap = StrokeCap.Round)
        drawRoundRect(NirvaColors.Ink, Offset(c.x - 6 * u, c.y - 16 * u), Size(12 * u, 20 * u), CornerRadius(6 * u), style = s)
        drawArc(NirvaColors.Ink, 0f, 180f, false, Offset(c.x - 12 * u, c.y - 10 * u), Size(24 * u, 22 * u), style = s)
        drawLine(NirvaColors.Ink, Offset(c.x, c.y + 12 * u), Offset(c.x, c.y + 18 * u), 2.6.dp.toPx(), StrokeCap.Round)
    }
}

// ---------- choices ----------

@Composable
fun Segmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit, styleFor: (Int, TextStyle) -> TextStyle = { _, s -> s }) {
    val shape = RoundedCornerShape(12.dp)
    val base = LocalNirvaType.current.title
    Row(
        Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(shape)
            .border(2.dp, NirvaColors.Ink, shape)
    ) {
        options.forEachIndexed { i, label ->
            if (i > 0) Box(Modifier.width(2.dp).fillMaxHeight().background(NirvaColors.Ink))
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .heightIn(min = 52.dp)
                    .background(if (i == selected) NirvaColors.Parchi else NirvaColors.White)
                    .clickable(role = Role.RadioButton) { onSelect(i) }
                    .semantics { stateDescription = if (i == selected) "selected" else "" }
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(label, style = styleFor(i, base), textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
fun YesNoToggle(checked: Boolean, yes: String, no: String, onChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .heightIn(min = 56.dp)
            .clickable(role = Role.Switch) { onChange(!checked) }
            .semantics { stateDescription = if (checked) yes else no },
    ) {
        Text(if (checked) yes else no, style = LocalNirvaType.current.label.copy(color = NirvaColors.Ink))
        Spacer(Modifier.width(8.dp))
        Box(
            Modifier
                .size(width = 64.dp, height = 38.dp)
                .clip(RoundedCornerShape(19.dp))
                .background(if (checked) NirvaColors.Ink else NirvaColors.Rule)
                .border(2.dp, NirvaColors.Ink, RoundedCornerShape(19.dp)),
            contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart,
        ) {
            Box(
                Modifier
                    .padding(horizontal = 3.dp)
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(if (checked) NirvaColors.Parchi else NirvaColors.White)
            )
        }
    }
}

@Composable
fun ListenButton(label: String, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .border(2.dp, NirvaColors.Ink, RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp),
    ) {
        Icon(NirvaIcons.Speaker, contentDescription = null, tint = NirvaColors.Ink, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, style = LocalNirvaType.current.label.copy(color = NirvaColors.Ink, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold))
    }
}

@Composable
fun OptionRow(
    selected: Boolean,
    title: String,
    sub: String?,
    listenLabel: String,
    onSelect: () -> Unit,
    onListen: () -> Unit,
    titleFamily: FontFamily? = null,
) {
    val shape = RoundedCornerShape(14.dp)
    val type = LocalNirvaType.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .clip(shape)
            .background(if (selected) NirvaColors.Parchi else NirvaColors.White)
            .border(2.dp, if (selected) NirvaColors.Ink else NirvaColors.Rule, shape)
            .clickable(role = Role.RadioButton, onClick = onSelect)
            .semantics { stateDescription = if (selected) "selected" else "" }
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Box(
            Modifier
                .size(28.dp)
                .border(2.5.dp, NirvaColors.Ink, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) Box(Modifier.size(14.dp).clip(CircleShape).background(NirvaColors.Ink))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = if (titleFamily != null) type.title.copy(fontFamily = titleFamily) else type.title)
            if (sub != null) Text(sub, style = type.label)
        }
        Spacer(Modifier.width(8.dp))
        ListenButton(listenLabel, onListen)
    }
}

enum class PermState { DONE, NOW, LATER }

@Composable
fun PermRow(state: PermState, icon: ImageVector, title: String, sub: String, stateText: String) {
    val shape = RoundedCornerShape(14.dp)
    val type = LocalNirvaType.current
    val now = state == PermState.NOW
    val muted = state == PermState.LATER
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (now) NirvaColors.Parchi else NirvaColors.White)
            .border(2.dp, if (now) NirvaColors.Ink else NirvaColors.Rule, shape)
            .padding(12.dp)
            .semantics { contentDescription = "$title. $sub. $stateText" },
    ) {
        Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = if (muted) NirvaColors.Pencil else NirvaColors.Ink, modifier = Modifier.size(28.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(title, style = type.title.copy(color = if (muted) NirvaColors.Pencil else NirvaColors.Ink))
            Text(sub, style = type.label)
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (state == PermState.DONE) {
                    Icon(NirvaIcons.Check, contentDescription = null, tint = NirvaColors.Ink, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    stateText,
                    style = type.label.copy(
                        color = if (muted) NirvaColors.Pencil else NirvaColors.Ink,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                    ),
                )
            }
        }
    }
}
