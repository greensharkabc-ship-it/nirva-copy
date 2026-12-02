package com.nirva.app.voice

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaDataSource
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import com.nirva.app.BuildConfig
import com.nirva.app.data.Cloud
import com.nirva.app.data.Lang
import com.nirva.app.data.Prefs
import com.nirva.app.data.SpeechSpeed
import com.nirva.app.data.call
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.concurrent.Executors

/**
 * Nirva's one voice, everywhere: Sarvam through Supabase, streamed as MP3 so it starts in about half a second.
 * Every line is kept on the phone after it plays once, so repeats and "Dobara sunaiye" are instant.
 * The phone's built-in voice ([Speaker]) is only a backup for when there is no internet.
 * Call from the main thread.
 */
class Voice(context: Context, private val cloud: Cloud, private val prefs: Prefs) {

    companion object {
        const val TAG = "NirvaVoice"

        /**
         * Simran (Hindi+English companion), picked by ear on 23 Nov 2026 from server/voice-samples.mjs.
         * Hindi, Hinglish and English share her voice so Nirva always sounds like the same person.
         */
        const val MAIN_VOICE = "simran_enhi_companion"

        fun speakerFor(lang: Lang) = when (lang) {
            Lang.MARATHI -> "ishita_mr_conversational"
            Lang.BANGLA -> "roopa_bn_conversational"
            else -> MAIN_VOICE
        }

        private const val MAX_SAVED = 400
    }

    private val app = context.applicationContext
    private val main = Handler(Looper.getMainLooper())
    private val io = Executors.newSingleThreadExecutor()
    private val backup = Speaker(app)
    private val dir = File(app.cacheDir, "voice").apply { mkdirs() }
    private var player: MediaPlayer? = null
    private var last: Pair<String, Lang>? = null
    private var turn = 0 // a newer line cancels an older one still loading

    private fun pace() = if (prefs.speechSpeed == SpeechSpeed.SLOW) 0.9f else 1.0f

    private fun saved(text: String, lang: Lang): File {
        val key = "${speakerFor(lang)}|${lang.code}|${pace()}|$text"
        val hash = MessageDigest.getInstance("SHA-1").digest(key.toByteArray()).joinToString("") { "%02x".format(it) }
        return File(dir, "$hash.mp3")
    }

    private fun url(text: String, lang: Lang) = "${BuildConfig.NIRVA_SERVER}/say?" +
        "text=${URLEncoder.encode(text, "UTF-8")}&lang=${lang.code}&pace=${pace()}&voice=${speakerFor(lang)}"

    fun say(text: String, lang: Lang = prefs.lang) {
        if (text.isBlank()) return
        val id = ++turn
        release()
        backup.stop()
        last = text to lang
        val file = saved(text, lang)
        if (file.length() > 0) {
            file.setLastModified(System.currentTimeMillis()) // keep often-used lines
            play(id, FileSource(file), "saved", text, lang)
            return
        }
        // Before the privacy notice is agreed to, nothing goes to the server: the phone's own voice speaks.
        if (!prefs.consented) { useBackup(text, lang, "no consent yet"); return }
        io.execute {
            val headers = runCatching { cloud.headers() }.getOrNull()
            main.post {
                if (id != turn) return@post
                if (headers == null) { useBackup(text, lang, "not signed in / offline"); return@post }
                val stream = StreamSource(url(text, lang), headers) { bytes -> keep(file, bytes) }
                stream.start()
                play(id, stream, "stream", text, lang)
            }
        }
    }

    /** "Dobara sunaiye": plays the last line again (from the phone once it has fully arrived). */
    fun replay() {
        last?.let { say(it.first, it.second) }
    }

    fun stop() {
        turn++
        release()
        backup.stop()
    }

    /** No internet: a line saved earlier still plays in Nirva's voice; otherwise the phone's own voice. */
    fun sayOffline(text: String, lang: Lang = prefs.lang) {
        stop()
        val file = saved(text, lang)
        if (file.length() > 0) play(++turn, FileSource(file), "saved", text, lang) else useBackup(text, lang, "offline")
    }

    /** Download fixed lines once, in the background, so they play instantly later. */
    fun warm(lines: Collection<String>, lang: Lang = prefs.lang) {
        if (!prefs.consented) return
        val todo = lines.filter { it.isNotBlank() }.map { it to saved(it, lang) }
        io.execute {
            var fetched = 0
            for ((text, file) in todo) {
                if (file.length() > 0) continue
                runCatching {
                    keep(file, call("GET", url(text, lang), null, cloud.headers()))
                    fetched++
                }.onFailure { Log.w(TAG, "warm failed: ${it.message}"); return@execute }
            }
            if (fetched > 0) Log.i(TAG, "saved $fetched lines for ${lang.code}")
        }
    }

    private fun keep(file: File, mp3: ByteArray) {
        if (mp3.size < 512) return
        val tmp = File(dir, "${file.name}.part")
        tmp.writeBytes(mp3)
        tmp.renameTo(file)
        val all = dir.listFiles { f -> f.name.endsWith(".mp3") } ?: return
        if (all.size > MAX_SAVED) all.sortedBy { it.lastModified() }.take(all.size - MAX_SAVED).forEach { it.delete() }
    }

    private fun play(id: Int, source: MediaDataSource, kind: String, text: String, lang: Lang) {
        val started = SystemClock.elapsedRealtime()
        var prepared = false
        val mp = MediaPlayer()
        player = mp
        mp.setAudioAttributes(
            AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANT).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build()
        )
        mp.setOnPreparedListener {
            prepared = true
            if (id != turn || player !== it) { it.release(); return@setOnPreparedListener }
            Log.i(TAG, "first audio ${SystemClock.elapsedRealtime() - started} ms ($kind)")
            it.start()
        }
        mp.setOnErrorListener { p, what, extra ->
            if (player === p) { player = null; p.release() }
            if (id == turn) useBackup(text, lang, "player error $what/$extra")
            true
        }
        try {
            mp.setDataSource(source)
            mp.prepareAsync()
        } catch (e: Exception) {
            if (player === mp) { player = null; mp.release() }
            useBackup(text, lang, e.message)
            return
        }
        // No sound after 5 s (very weak network): say it with the phone's own voice instead.
        main.postDelayed({
            if (!prepared && id == turn && player === mp) {
                player = null
                mp.release()
                useBackup(text, lang, "too slow")
            }
        }, 5_000)
    }

    private fun useBackup(text: String, lang: Lang, why: String?) {
        Log.w(TAG, "backup voice: $why")
        backup.say(text, lang.ttsTag, prefs.speechSpeed.rate)
    }

    private fun release() {
        player?.let { try { it.stop() } catch (_: Exception) { }; it.release() }
        player = null
    }

    /** "Delete my data": forget the saved voice lines too. */
    fun clearSaved() {
        stop()
        dir.listFiles()?.forEach { it.delete() }
    }

    fun shutdown() {
        stop()
        backup.shutdown()
        io.shutdownNow()
    }
}

/** A saved line. */
private class FileSource(file: File) : MediaDataSource() {
    private val data = file.readBytes()
    override fun readAt(position: Long, buffer: ByteArray, offset: Int, size: Int): Int {
        if (position >= data.size) return -1
        val n = minOf(size.toLong(), data.size - position).toInt()
        System.arraycopy(data, position.toInt(), buffer, offset, n)
        return n
    }
    override fun getSize() = data.size.toLong()
    override fun close() {}
}

/**
 * Feeds the player from our own HTTPS download as bytes arrive. It reuses the app's already-open
 * connection to Supabase (the player's own downloader opens a new one every time) and hands the
 * finished audio to [onComplete] so the line can be saved.
 */
private class StreamSource(
    private val url: String,
    private val headers: Map<String, String>,
    private val onComplete: (ByteArray) -> Unit,
) : MediaDataSource() {
    private val lock = Object()
    private var data = ByteArray(32 * 1024)
    private var size = 0
    private var done = false
    @Volatile private var conn: HttpURLConnection? = null

    fun start() = Thread {
        var ok = false
        try {
            val c = URL(url).openConnection() as HttpURLConnection
            conn = c
            c.connectTimeout = 8_000
            c.readTimeout = 10_000
            headers.forEach { (k, v) -> c.setRequestProperty(k, v) }
            if (c.responseCode !in 200..299) throw IOException("HTTP ${c.responseCode}")
            c.inputStream.use { input ->
                val buf = ByteArray(4096)
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    synchronized(lock) {
                        if (size + n > data.size) data = data.copyOf(maxOf(data.size * 2, size + n))
                        System.arraycopy(buf, 0, data, size, n)
                        size += n
                        lock.notifyAll()
                    }
                }
            }
            ok = true
        } catch (e: Exception) {
            Log.w(Voice.TAG, "stream: ${e.message}")
        } finally {
            val bytes = synchronized(lock) { done = true; lock.notifyAll(); if (ok) data.copyOf(size) else null }
            if (bytes != null) runCatching { onComplete(bytes) }
        }
    }.apply { name = "nirva-voice"; start() }

    override fun readAt(position: Long, buffer: ByteArray, offset: Int, length: Int): Int = synchronized(lock) {
        val deadline = SystemClock.elapsedRealtime() + 8_000
        while (position >= size && !done) {
            val left = deadline - SystemClock.elapsedRealtime()
            if (left <= 0) return -1
            lock.wait(left)
        }
        if (position >= size) return -1
        val n = minOf(length.toLong(), size - position).toInt()
        System.arraycopy(data, position.toInt(), buffer, offset, n)
        n
    }

    override fun getSize(): Long = synchronized(lock) { if (done) size.toLong() else -1L }

    /** Stop a download still in progress; a finished one has already returned its connection for reuse. */
    override fun close() {
        if (synchronized(lock) { !done }) conn?.disconnect()
    }
}
