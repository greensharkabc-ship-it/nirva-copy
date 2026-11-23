package com.nirva.app.help

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.MediaRecorder
import android.media.ToneGenerator
import android.util.Log
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.sqrt

data class Recording(val wav: ByteArray?, val heardSpeech: Boolean, val reason: String)

/**
 * Records the user's question. A short "ting" says "speak now"; recording stops by itself after a pause,
 * or when the user taps the dot again ("bas, bol diya").
 *
 * Forgiving on purpose: older users often start talking the moment they tap, and phone mics differ a lot.
 * So the room-noise level is the quietest stretch heard so far (not the first instant), and anything
 * that isn't plain silence is sent to speech-to-text, which makes the final call.
 */
object Recorder {
    private const val TAG = "NirvaHelp"
    private const val RATE = 16_000
    private const val FRAME = 320 // 20 ms

    @SuppressLint("MissingPermission")
    fun record(cancelled: () -> Boolean = { false }, finishNow: () -> Boolean = { false }): Recording {
        ting()
        val minBuf = AudioRecord.getMinBufferSize(RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        val rec = try {
            AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION, RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, maxOf(minBuf, FRAME * 2) * 4)
        } catch (e: Exception) {
            return Recording(null, false, "mic ${e.javaClass.simpleName}")
        }
        if (rec.state != AudioRecord.STATE_INITIALIZED) { rec.release(); return Recording(null, false, "mic not initialized") }

        val pcm = ByteArrayOutputStream()
        val frame = ShortArray(FRAME)
        val bytes = ByteBuffer.allocate(FRAME * 2).order(ByteOrder.LITTLE_ENDIAN)
        val recent = ArrayDeque<Double>() // last 100 ms of loudness, to judge the room's quiet level
        var floor = Double.MAX_VALUE
        var loudest = 0.0
        var speechFrames = 0
        var started = false
        var silenceMs = 0
        var totalMs = 0
        var why = "pause"
        try {
            rec.startRecording()
            while (true) {
                if (cancelled()) return Recording(null, false, "cancelled")
                if (finishNow()) { why = "dot tapped"; break }
                val n = rec.read(frame, 0, FRAME)
                if (n <= 0) return Recording(null, false, "read error $n")
                var sum = 0.0
                for (k in 0 until n) sum += frame[k] * frame[k].toDouble()
                val rms = sqrt(sum / n)
                bytes.clear(); for (k in 0 until n) bytes.putShort(frame[k]); pcm.write(bytes.array(), 0, n * 2)
                totalMs += 20
                loudest = maxOf(loudest, rms)

                recent.addLast(rms); if (recent.size > 5) recent.removeFirst()
                if (recent.size == 5) floor = minOf(floor, recent.average())
                if (floor == Double.MAX_VALUE) continue
                val threshold = maxOf(floor * 2.5, 120.0)

                if (!started) {
                    speechFrames = if (rms > threshold) speechFrames + 1 else 0
                    if (speechFrames >= 3) started = true
                    if (totalMs >= 7_000) { why = "no clear start"; break }
                } else {
                    silenceMs = if (rms < threshold * 0.6) silenceMs + 20 else 0
                    if (silenceMs >= 1_400) break
                }
                if (totalMs >= 12_000) { why = "12 s cap"; break }
            }
        } catch (e: Exception) {
            return Recording(null, false, "${e.javaClass.simpleName}")
        } finally {
            try { rec.stop() } catch (_: Exception) { }
            rec.release()
        }
        val stats = "floor=${floor.toInt()} loudest=${loudest.toInt()} ${totalMs} ms, stop: $why"
        // Plain silence (mic blocked, muted, or nobody spoke): nothing worth sending.
        if (loudest < 60 || (!started && loudest < floor * 2)) return Recording(null, false, "silence; $stats")
        if (totalMs < 400) return Recording(null, false, "too short; $stats")
        Log.i(TAG, "MIC $stats speech=$started")
        return Recording(wav(pcm.toByteArray()), true, stats)
    }

    /** A short, soft "ting": speak now. Recording starts just after it, so it isn't recorded. */
    private fun ting() {
        try {
            val tone = ToneGenerator(AudioManager.STREAM_MUSIC, 70)
            tone.startTone(ToneGenerator.TONE_PROP_BEEP, 120)
            Thread.sleep(170)
            tone.release()
        } catch (_: Exception) { }
    }

    private fun wav(pcm: ByteArray): ByteArray {
        val h = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
        h.put("RIFF".toByteArray()); h.putInt(36 + pcm.size); h.put("WAVE".toByteArray())
        h.put("fmt ".toByteArray()); h.putInt(16); h.putShort(1); h.putShort(1); h.putInt(RATE); h.putInt(RATE * 2); h.putShort(2); h.putShort(16)
        h.put("data".toByteArray()); h.putInt(pcm.size)
        return h.array() + pcm
    }
}
