package com.nirva.app.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nirva.app.data.DotSize
import com.nirva.app.data.Lang
import com.nirva.app.data.SpeechSpeed
import com.nirva.app.data.TextSize
import com.nirva.app.i18n.Copy
import com.nirva.app.ui.components.Chit
import com.nirva.app.ui.components.MarkIcon
import com.nirva.app.ui.components.NirvaIcons
import com.nirva.app.ui.components.PrimaryButton
import com.nirva.app.ui.components.SecondaryButton
import com.nirva.app.ui.components.Segmented
import com.nirva.app.ui.theme.LocalNirvaType
import com.nirva.app.ui.theme.NirvaColors

data class SettingsState(
    val lang: Lang,
    val speed: SpeechSpeed,
    val textSize: TextSize,
    val dotSize: DotSize,
    val dotOn: Boolean,
    val screenOn: Boolean,
)

private fun langName(l: Lang) = when (l) {
    Lang.HINDI -> "हिंदी"
    Lang.HINGLISH -> "Hinglish"
    Lang.ENGLISH -> "English"
    Lang.MARATHI -> "मराठी"
    Lang.BANGLA -> "বাংলা"
}

@Composable
fun SettingsScreen(
    copy: Copy,
    state: SettingsState,
    notice: String?,
    onLanguage: () -> Unit,
    onSpeed: (SpeechSpeed) -> Unit,
    onTextSize: (TextSize) -> Unit,
    onDotSize: (DotSize) -> Unit,
    onDotOn: (Boolean) -> Unit,
    onFixScreen: () -> Unit,
    onPolicy: () -> Unit,
    onContact: () -> Unit,
    onDelete: () -> Unit,
) {
    val type = LocalNirvaType.current
    var confirmOff by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize().background(NirvaColors.Paper)) {
        Column(
            Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .verticalScroll(rememberScrollState())
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(16.dp)) {
                MarkIcon(36.dp)
                Spacer(Modifier.width(10.dp))
                Text(copy.settings, style = type.instruction)
            }
            // status: is the dot actually working?
            Box(Modifier.padding(horizontal = 16.dp)) {
                if (state.screenOn && state.dotOn) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(NirvaIcons.Check, contentDescription = null, tint = NirvaColors.Ink, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(copy.statusOn, style = type.label.copy(color = NirvaColors.Ink))
                    }
                } else if (!state.screenOn) {
                    Chit(Modifier.fillMaxWidth()) {
                        Text(copy.statusOff, style = type.body)
                        Spacer(Modifier.height(12.dp))
                        PrimaryButton(copy.statusFix, onFixScreen)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .clickable(role = Role.Button, onClick = onLanguage)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Text(copy.language, style = type.title, modifier = Modifier.weight(1f))
                Text(langName(state.lang), style = type.body.copy(fontWeight = FontWeight.Bold))
                Icon(NirvaIcons.Next, contentDescription = null, tint = NirvaColors.Ink, modifier = Modifier.size(22.dp))
            }
            HorizontalDivider(color = NirvaColors.Rule)
            SettingBlock(copy.speed) {
                Segmented(listOf(copy.slow, copy.normal), state.speed.ordinal, { onSpeed(SpeechSpeed.entries[it]) })
            }
            SettingBlock(copy.textSize) {
                Segmented(
                    listOf("Aa", "Aa", "Aa"), state.textSize.ordinal, { onTextSize(TextSize.entries[it]) },
                    styleFor = { i, s -> s.copy(fontSize = s.fontSize * (0.85f + 0.25f * i)) },
                )
            }
            SettingBlock(copy.dotSize) {
                Segmented(listOf(copy.small, copy.large), state.dotSize.ordinal, { onDotSize(DotSize.entries[it]) })
            }
            Box(Modifier.padding(16.dp)) {
                if (state.dotOn) SecondaryButton(copy.dotOff, { confirmOff = true })
                else PrimaryButton(copy.dotOn, { onDotOn(true) })
            }
            HorizontalDivider(color = NirvaColors.Rule)
            LinkRow(copy.privacyPolicy, onPolicy)
            LinkRow(copy.contact, onContact)
            Column(Modifier.padding(16.dp)) {
                if (notice != null) {
                    Text(notice, style = type.label.copy(color = NirvaColors.Ink, fontWeight = FontWeight.Bold))
                    Spacer(Modifier.height(10.dp))
                }
                SecondaryButton(copy.deleteData, { confirmDelete = true })
            }
        }

        if (confirmDelete) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(NirvaColors.Ink.copy(alpha = 0.5f))
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { confirmDelete = false }
            )
            Chit(
                Modifier
                    .align(Alignment.BottomCenter)
                    .systemBarsPadding()
                    .padding(10.dp)
                    .fillMaxWidth(),
                behind = Color(0xFF8F8B86),
            ) {
                Text(copy.deleteTitle, style = type.instruction)
                Spacer(Modifier.height(10.dp))
                Text(copy.deleteBody, style = type.body)
                Spacer(Modifier.height(18.dp))
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    PrimaryButton(copy.deleteYes, { confirmDelete = false; onDelete() })
                    SecondaryButton(copy.dotOffNo, { confirmDelete = false })
                }
            }
        }

        if (confirmOff) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(NirvaColors.Ink.copy(alpha = 0.5f))
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { confirmOff = false }
            )
            Chit(
                Modifier
                    .align(Alignment.BottomCenter)
                    .systemBarsPadding()
                    .padding(10.dp)
                    .fillMaxWidth(),
                behind = Color(0xFF8F8B86), // paper under the 50% ink dim, so the folded corner reads as a fold

            ) {
                Text(copy.dotOffTitle, style = type.instruction)
                Spacer(Modifier.height(10.dp))
                Text(copy.dotOffBody, style = type.body)
                Spacer(Modifier.height(18.dp))
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    PrimaryButton(copy.dotOffYes, { onDotOn(false); confirmOff = false })
                    SecondaryButton(copy.dotOffNo, { confirmOff = false })
                }
            }
        }
    }
}

@Composable
private fun LinkRow(title: String, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Text(title, style = LocalNirvaType.current.title, modifier = Modifier.weight(1f))
        Icon(NirvaIcons.Next, contentDescription = null, tint = NirvaColors.Ink, modifier = Modifier.size(22.dp))
    }
    HorizontalDivider(color = NirvaColors.Rule)
}

@Composable
private fun SettingBlock(title: String, content: @Composable () -> Unit) {
    Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
        Text(title, style = LocalNirvaType.current.title)
        Spacer(Modifier.height(10.dp))
        content()
    }
    HorizontalDivider(color = NirvaColors.Rule)
}
