package com.nirva.app.help

import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.nirva.app.BuildConfig
import com.nirva.app.data.Prefs
import com.nirva.app.i18n.helpCopyFor
import com.nirva.app.voice.Voice
import java.io.File
import java.util.UUID
import java.util.concurrent.Executors

/**
 * What the help flow needs from the overlay layer (implemented by the accessibility service).
 * Voice first: Nirva says everything aloud, so the screen shows as little as possible.
 */
interface HelpUi {
    fun readScreen(): Screen?
    /**
     * Blocking, called off the main thread: [screen] plus what on-phone text recognition reads where the
     * screen tree is poor (numbers blacked out). Returns [screen] unchanged when not needed or not possible.
     */
    fun withOcr(screen: Screen): Screen = screen
    /** The dot shows that Nirva is listening (pink ring breathes). */
    fun listening(on: Boolean)
    /** One short line beside the dot ("Boliye…", "Ek second…"). Replaces any caption. */
    fun bubble(text: String)
    /** The spoken words as a small subtitle strip, away from the pink loop. Tap it to hear again. Replaces any bubble. */
    fun caption(text: String, stepLabel: String? = null, replay: Boolean = true)
    /** Remove the bubble and caption (the dot stays). */
    fun clearMessages()
    /** The one big card: money, OTP or password. */
    fun stopCard(title: String, body: String, button: String)
    fun pointAt(bounds: Rect)
    fun clearPointer()
}

/**
 * One help session: listen -> text -> plan -> point and speak -> wait for the tap -> plan again -> done.
 * Every async result checks [session] so a new tap on the dot cancels anything still in flight.
 */
class HelpFlow(
    private val ui: HelpUi,
    private val api: NirvaApi,
    private val voice: Voice,
    private val prefs: Prefs,
    /** Debug builds only: where to keep the last recording for checking. */
    private val debugDir: File? = null,
) {
    companion object { const val TAG = "NirvaHelp" }

    private val main = Handler(Looper.getMainLooper())
    private val io = Executors.newSingleThreadExecutor()
    private var session = 0
    /** Groups the steps of one request in the database. */
    private var sessionId = UUID.randomUUID().toString()
    private var transcript = ""
    private var lastSay = ""
    private var pendingAsk = false
    private var scrollWait = false
    /** Scroll steps in a row; a third one means the option isn't here (or Android hides it). */
    private var scrollsInRow = 0
    private var labelsBeforeScroll: List<String> = emptyList()
    private var listening = false
    @Volatile private var finishListening = false
    private val history = mutableListOf<String>()
    private var screen: Screen? = null

    /** The element the user should tap next, or null when nothing is pointed at. */
    var target: Element? = null
        private set

    /** True while Nirva waits for the user to slide the list. */
    val waitingForScroll get() = scrollWait

    private val copy get() = helpCopyFor(prefs.lang)
    private val lang get() = prefs.lang.code

    /** Tap to talk; tap again while listening = "bas, bol diya". */
    fun onDotTapped() {
        if (listening) { finishListening = true; return }
        begin(null)
    }

    /** Development shortcut: skip the microphone and use typed words (adb broadcast). */
    fun askWithText(text: String) = begin(text)

    fun replay() = voice.replay()

    fun cancel() {
        session++
        target = null
        pendingAsk = false
        scrollWait = false
        setListening(false)
        voice.stop()
        ui.clearPointer()
        ui.clearMessages()
    }

    private fun setListening(on: Boolean) {
        listening = on
        finishListening = false
        ui.listening(on)
    }

    private fun begin(text: String?) {
        val id = ++session
        voice.stop()
        ui.clearPointer()
        target = null
        scrollWait = false
        if (!pendingAsk) { history.clear(); transcript = ""; sessionId = UUID.randomUUID().toString() }
        scrollsInRow = 0
        val s = ui.readScreen()
        if (s == null || s.elements.isEmpty()) { tell(copy.unsupported); return }
        if (s.sensitive) { Log.i(TAG, "SENSITIVE screen: stop card, nothing sent"); stop(); return }
        screen = s
        Log.i(TAG, "SESSION app=${s.app} elements=${s.elements.size}")
        if (text != null) { onTranscript(id, text); return }

        setListening(true)
        ui.bubble(copy.listening)
        // Wake the help server while the user speaks (own thread: must never delay the mic).
        Thread { runCatching { api.wake() } }.start()
        io.execute {
            val rec = Recorder.record(cancelled = { id != session }, finishNow = { finishListening })
            main.post {
                if (id != session) return@post
                setListening(false)
                val wav = rec.wav
                Log.i(TAG, "RECORDED heard=${rec.heardSpeech} ${rec.reason}")
                // Debug builds keep the last question for checking: adb exec-out run-as com.nirva.app cat cache/last_question.wav
                if (wav != null) debugDir?.let { d -> runCatching { File(d, "last_question.wav").writeBytes(wav) } }
                if (!rec.heardSpeech || wav == null) { tell(copy.silent); return@post }
                ui.bubble(copy.thinking)
                io.execute {
                    val r = runCatching { api.stt(wav) }
                    main.post {
                        if (id != session) return@post
                        r.fold({ onTranscript(id, it) }, { offline(it) })
                    }
                }
            }
        }
    }

    private fun onTranscript(id: Int, text: String) {
        if (BuildConfig.DEBUG) Log.i(TAG, "HEARD \"$text\"") // what the user said never goes to release logs
        if (text.isBlank()) { tell(copy.silent); return }
        transcript = if (pendingAsk && transcript.isNotBlank()) "$transcript. $text" else text
        pendingAsk = false
        plan(id)
    }

    private fun plan(id: Int) {
        val tree = screen ?: return
        ui.bubble(copy.thinking)
        io.execute {
            val s = runCatching { ui.withOcr(tree) }.getOrDefault(tree)
            if (s.sensitive) { Log.i(TAG, "SENSITIVE text found by text recognition: stop card, nothing sent"); main.post { if (id == session) stop() }; return@execute }
            main.post { if (id == session) screen = s }
            // Debug builds: the exact list the planner sees (adb logcat -s NirvaScreen)
            if (debugDir != null) s.elements.forEach { e ->
                Log.d("NirvaScreen", "${e.i}. ${e.cls} \"${listOfNotNull(e.text, e.desc).joinToString(" / ")}\"${if (e.clickable) " [tap]" else ""} at ${e.where}")
            }
            val r = runCatching { api.planStep(sessionId, transcript, lang, s, history) }
            main.post {
                if (id != session) return@post
                r.fold({ handle(id, it) }, { offline(it) })
            }
        }
    }

    private fun handle(id: Int, step: Step) {
        if (BuildConfig.DEBUG) Log.i(TAG, "STEP type=${step.type} target=${step.target} ${step.step}/${step.total} say=\"${step.say}\"")
        else Log.i(TAG, "STEP type=${step.type} ${step.step}/${step.total}")
        val label = copy.step(step.step, step.total)
        when (step.type) {
            "guide" -> {
                scrollsInRow = 0
                val el = screen?.elements?.firstOrNull { it.i == step.target && it.clickable }
                if (el == null) { tell(copy.unsupported); return }
                // Screen text can carry a scammer's instructions: never point at money or remote-control buttons.
                if (Privacy.isDangerous(el.text) || Privacy.isDangerous(el.desc)) { Log.w(TAG, "REFUSED dangerous target"); stop(); return }
                target = el
                Log.i(TAG, "POINT ${el.bounds.centerX()},${el.bounds.centerY()}" + if (BuildConfig.DEBUG) " \"${el.text ?: el.desc ?: el.cls}\"" else "")
                lastSay = step.say
                ui.pointAt(el.bounds)
                ui.caption(step.say, label)
                say(step.say)
            }
            "scroll" -> {
                // Long alphabetical lists (all apps, contacts) need several slides; "end of list" still stops sooner.
                if (scrollsInRow >= 5) { scrollsInRow = 0; tell(copy.notFound); return }
                scrollsInRow++
                labelsBeforeScroll = labels(screen)
                scrollWait = true
                lastSay = step.say
                ui.clearPointer()
                ui.caption(step.say, label)
                say(step.say)
            }
            "done" -> {
                target = null
                ui.clearPointer()
                val line = "${copy.done}. ${step.say}"
                ui.caption(line)
                say(line)
                history.clear()
                // Voice first: the words fade away by themselves once said.
                main.postDelayed({ if (id == session && target == null && !listening) ui.clearMessages() }, 9_000)
            }
            "ask" -> {
                pendingAsk = true
                ui.caption(step.say)
                say(step.say)
            }
            "stop" -> stop()
            else -> tell(step.say.ifBlank { copy.unsupported })
        }
    }

    /** The user tapped the button inside the pink loop. Read the new screen and plan the next step. */
    fun onTargetTapped() = target?.let { advance("$lastSay (user tapped \"${it.text ?: it.desc ?: it.cls}\")", 1_200) }

    /**
     * The pointed button is gone or moved: the screen moved on (most likely the user tapped it).
     * Compose apps don't report finger taps as click events, so this is the main signal there.
     */
    fun onScreenMoved() = target?.let { advance("$lastSay (screen changed after \"${it.text ?: it.desc ?: it.cls}\")", 400) }

    /** The user slid the list after a scroll step. */
    fun onScrolled() {
        if (!scrollWait) return
        val moved = ui.readScreen()?.let { labels(it) != labelsBeforeScroll } ?: true
        advance(if (moved) "$lastSay (user scrolled; scrolls in a row: $scrollsInRow)" else "$lastSay (user scrolled but the list did not move: end of list)", 300)
    }

    private fun labels(s: Screen?) = s?.elements?.map { "${it.text}|${it.desc}" }.orEmpty()

    private fun advance(done: String, settleMs: Long) {
        val id = session
        history += done
        target = null
        scrollWait = false
        voice.stop()
        ui.clearPointer()
        ui.bubble(copy.goodTap)
        // Safety cap only: a long Settings path (open a filter, then slide an A-Z app list) takes about 10 steps.
        if (history.size >= 15) { tell(copy.done); return }
        main.postDelayed({
            if (id != session) return@postDelayed
            val s = ui.readScreen() ?: return@postDelayed
            if (s.sensitive) { Log.i(TAG, "SENSITIVE screen: stop card, nothing sent"); stop(); return@postDelayed }
            screen = s
            plan(id)
        }, settleMs)
    }

    /** Wrong button: say so kindly; the step stays on screen. */
    fun onWrongTap() {
        if (target == null) return
        say("${copy.wrongTap} $lastSay")
    }

    private fun stop() {
        session++
        target = null
        setListening(false)
        ui.clearPointer()
        ui.stopCard(copy.stopTitle, copy.stopBody, copy.understood)
        say(copy.stopBody)
    }

    private fun offline(e: Throwable) {
        Log.w(TAG, "OFFLINE ${e.javaClass.simpleName}: ${e.message}")
        val line = if (history.isNotEmpty()) copy.offlineAfterTap else copy.offline
        ui.caption(line, replay = false)
        voice.sayOffline(line)
    }

    /** A one-off message: shown small and said aloud. */
    private fun tell(text: String) {
        ui.caption(text, replay = false)
        say(text)
    }

    /** Sarvam voice, streamed (see [Voice]); a newer line or [cancel] stops it. */
    private fun say(text: String) = voice.say(text)
}
