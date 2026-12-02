package com.nirva.app.ui.setup

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.nirva.app.data.Lang
import com.nirva.app.i18n.Copy
import com.nirva.app.i18n.Intro
import com.nirva.app.ui.components.Chit
import com.nirva.app.ui.components.DotPreview
import com.nirva.app.ui.components.MarkIcon
import com.nirva.app.ui.components.NirvaIcons
import com.nirva.app.ui.components.OptionRow
import com.nirva.app.ui.components.PermRow
import com.nirva.app.ui.components.PermState
import com.nirva.app.ui.components.PrimaryButton
import com.nirva.app.ui.components.QuietButton
import com.nirva.app.ui.components.SecondaryButton
import com.nirva.app.ui.components.StepBar
import com.nirva.app.ui.theme.LocalNirvaType
import com.nirva.app.ui.theme.LocalTextScale
import com.nirva.app.ui.theme.NirvaColors
import com.nirva.app.ui.theme.familyFor

/**
 * Screen frame: content on top (scrolls only as a last resort), actions pinned at the bottom.
 * DESIGN.md: every screen should fit 360 x 780 dp at all three text sizes without scrolling.
 */
@Composable
fun SetupFrame(content: @Composable ColumnScope.() -> Unit, actions: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .background(NirvaColors.Paper)
            .systemBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 22.dp)
    ) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), content = content)
        Spacer(Modifier.height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp), content = actions)
    }
}

@Composable
fun Wordmark() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        MarkIcon(34.dp)
        Spacer(Modifier.width(8.dp))
        Text("nirva", style = LocalNirvaType.current.title.copy(fontWeight = FontWeight.ExtraBold))
    }
}

// ---------- 01 Welcome ----------

@Composable
fun WelcomeScreen(onListen: () -> Unit, onStart: () -> Unit) {
    val type = LocalNirvaType.current
    SetupFrame(
        content = {
            Wordmark()
            Spacer(Modifier.height(48.dp))
            Chit(rotation = -1.5f) {
                Text(Intro.HELLO, style = type.display)
                Spacer(Modifier.height(8.dp))
                Text(Intro.LINE_HI, style = type.title)
                Spacer(Modifier.height(8.dp))
                Text(Intro.LINE_ROMAN, style = type.body.copy(color = NirvaColors.Pencil))
            }
            Spacer(Modifier.height(18.dp))
            SecondaryButton(Intro.LISTEN, onListen, icon = NirvaIcons.Speaker, fill = false)
        },
        actions = {
            PrimaryButton(Intro.START, onStart)
            Text(Intro.FREE, style = type.label, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        },
    )
}

// ---------- 02 Language ----------

@Composable
fun LanguageScreen(selected: Lang, onSelect: (Lang) -> Unit, onListen: (Lang) -> Unit, onNext: () -> Unit, showSteps: Boolean = true) {
    val type = LocalNirvaType.current
    val scale = LocalTextScale.current
    var showAll by rememberSaveable { mutableStateOf(false) }
    val compact = scale >= 1.15f && !showAll
    val hideSubs = scale >= 1.3f
    data class Opt(val lang: Lang, val title: String, val sub: String, val listen: String)
    val all = listOf(
        Opt(Lang.HINDI, "हिंदी", "पूरी बात हिंदी में", "सुनिए"),
        Opt(Lang.HINGLISH, "Hinglish", "Hindi aur English mila kar", "Suniye"),
        Opt(Lang.ENGLISH, "English", "Simple, easy words", "Listen"),
        Opt(Lang.MARATHI, "मराठी", "Marathi", "Aika"),
        Opt(Lang.BANGLA, "বাংলা", "Bangla", "Shunun"),
    )
    val shown = if (compact) all.take(3) else all
    SetupFrame(
        content = {
            if (showSteps) StepBar(1, 3, "Step 1 / 3")
            Spacer(Modifier.height(6.dp))
            Text(Intro.LANG_TITLE, style = type.instruction)
            Text(Intro.LANG_SUB, style = type.body.copy(color = NirvaColors.Pencil))
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (o in shown) {
                    OptionRow(
                        selected = o.lang == selected,
                        title = o.title,
                        sub = if (hideSubs) null else o.sub,
                        listenLabel = o.listen,
                        onSelect = { onSelect(o.lang) },
                        onListen = { onListen(o.lang) },
                        titleFamily = familyFor(o.lang),
                    )
                }
                if (compact) SecondaryButton(Intro.LANG_MORE, { showAll = true })
            }
        },
        actions = { PrimaryButton(Intro.LANG_NEXT, onNext) },
    )
}

// ---------- 02b Privacy notice and consent (before any permission is asked) ----------

@Composable
fun ConsentScreen(copy: Copy, notice: String?, onPolicy: () -> Unit, onAgree: () -> Unit, onDecline: () -> Unit) {
    val type = LocalNirvaType.current
    SetupFrame(
        content = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(NirvaIcons.Lock, contentDescription = null, tint = NirvaColors.Ink, modifier = Modifier.size(26.dp))
                Spacer(Modifier.width(8.dp))
                Text(copy.consentTitle, style = type.title)
            }
            Spacer(Modifier.height(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                copy.consentPoints.forEach { p ->
                    Row {
                        Text("•", style = type.body.copy(fontWeight = FontWeight.Bold))
                        Spacer(Modifier.width(8.dp))
                        Text(p, style = type.body)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            QuietButton(copy.consentPolicy, onPolicy)
            if (notice != null) {
                Spacer(Modifier.height(6.dp))
                Text(notice, style = type.label.copy(color = NirvaColors.Ink, fontWeight = FontWeight.Bold))
            }
        },
        actions = {
            PrimaryButton(copy.consentAgree, onAgree)
            SecondaryButton(copy.consentDecline, onDecline)
        },
    )
}

// ---------- 03 Permissions (2: microphone + accessibility; the dot is an accessibility overlay) ----------

@Composable
fun PermissionsScreen(copy: Copy, micGranted: Boolean, screenOn: Boolean, onAllowMic: () -> Unit, onAllowScreen: () -> Unit, onNext: () -> Unit) {
    val type = LocalNirvaType.current
    val compact = LocalTextScale.current >= 1.15f
    val micState = if (micGranted) PermState.DONE else PermState.NOW
    val screenState = when {
        screenOn -> PermState.DONE
        micGranted -> PermState.NOW
        else -> PermState.LATER
    }
    fun label(s: PermState) = when (s) {
        PermState.DONE -> copy.stateDone
        PermState.NOW -> copy.stateNow
        PermState.LATER -> copy.stateLater
    }
    SetupFrame(
        content = {
            StepBar(2, 3, copy.step(2, 3))
            Spacer(Modifier.height(10.dp))
            Text(copy.permTitle, style = type.instruction)
            Spacer(Modifier.height(16.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val showMic = !compact || micState == PermState.NOW || screenState == PermState.DONE
                val showScreen = !compact || screenState == PermState.NOW || micState == PermState.DONE && screenState == PermState.DONE
                if (compact && micGranted && !screenOn) Text(copy.oneDone, style = type.label)
                if (showMic) PermRow(micState, NirvaIcons.Mic, copy.permMicTitle, copy.permMicSub, label(micState))
                if (showScreen) PermRow(screenState, NirvaIcons.Eye, copy.permScreenTitle, copy.permScreenSub, label(screenState))
            }
            Spacer(Modifier.height(14.dp))
            Row {
                Icon(NirvaIcons.Lock, contentDescription = null, tint = NirvaColors.Pencil, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Text(copy.privacy, style = type.label)
            }
            if (micGranted && !screenOn) {
                Spacer(Modifier.height(10.dp))
                Text(copy.screenHint, style = type.label.copy(color = NirvaColors.Ink))
            }
        },
        actions = {
            when {
                !micGranted -> PrimaryButton(copy.allowMic, onAllowMic, icon = NirvaIcons.Mic)
                !screenOn -> PrimaryButton(copy.allowScreen, onAllowScreen, icon = NirvaIcons.Eye)
                else -> PrimaryButton(copy.next, onNext)
            }
        },
    )
}

// ---------- 04 Keep Nirva on (per phone maker) ----------

@Composable
fun KeepOnScreen(copy: Copy, brand: String, onOpen: () -> Unit, onLater: () -> Unit) {
    val type = LocalNirvaType.current
    SetupFrame(
        content = {
            StepBar(2, 3, copy.step(2, 3))
            Spacer(Modifier.height(10.dp))
            Text(copy.keepTitle, style = type.instruction)
            Spacer(Modifier.height(18.dp))
            Chit {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(NirvaIcons.Battery, contentDescription = null, tint = NirvaColors.Ink, modifier = Modifier.size(32.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(copy.keepPhone(brand), style = type.title)
                }
                Spacer(Modifier.height(8.dp))
                Text(copy.keepBody, style = type.body)
                Spacer(Modifier.height(8.dp))
                Text("1. Autostart: ON", style = type.body.copy(fontWeight = FontWeight.Bold))
                Text("2. Battery saver: “No restrictions”", style = type.body.copy(fontWeight = FontWeight.Bold))
            }
        },
        actions = {
            PrimaryButton(copy.keepOpen, onOpen)
            QuietButton(copy.later, onLater)
        },
    )
}

// ---------- 05 Ready ----------

@Composable
fun ReadyScreen(copy: Copy, onTry: () -> Unit) {
    val type = LocalNirvaType.current
    SetupFrame(
        content = {
            StepBar(3, 3, copy.step(3, 3))
            Spacer(Modifier.height(10.dp))
            Text(copy.readyTitle, style = type.display)
            Spacer(Modifier.height(18.dp))
            Chit {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    DotPreview(56.dp)
                    Spacer(Modifier.width(12.dp))
                    Text(copy.readyBody, style = type.body.copy(fontWeight = FontWeight.SemiBold), modifier = Modifier.weight(1f))
                }
            }
            Spacer(Modifier.height(20.dp))
            Text(copy.readyAsk, style = type.label)
            Spacer(Modifier.height(6.dp))
            Text(copy.readyEx1, style = type.title)
            Spacer(Modifier.height(8.dp))
            Text(copy.readyEx2, style = type.title)
        },
        actions = { PrimaryButton(copy.readyTry, onTry) },
    )
}
