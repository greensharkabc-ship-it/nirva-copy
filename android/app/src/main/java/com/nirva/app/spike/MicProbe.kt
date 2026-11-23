package com.nirva.app.spike

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.SystemClock
import kotlin.math.abs

data class MicResult(val ok: Boolean, val detail: String)

/**
 * Records [ms] of audio and reports whether real sound arrived.
 * Android hands background apps silent buffers (all zeros) instead of an error, so peak == 0 means "blocked".
 */
object MicProbe {
    @SuppressLint("MissingPermission")
    fun record(ms: Int): MicResult {
        val rate = 16_000
        val minBuf = AudioRecord.getMinBufferSize(rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        if (minBuf <= 0) return MicResult(false, "minBuffer=$minBuf")
        val rec = try {
            AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION, rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, minBuf * 4)
        } catch (e: Exception) {
            return MicResult(false, "create ${e.javaClass.simpleName}: ${e.message}")
        }
        if (rec.state != AudioRecord.STATE_INITIALIZED) {
            rec.release()
            return MicResult(false, "not initialized")
        }
        return try {
            rec.startRecording()
            val buf = ShortArray(minBuf)
            var peak = 0
            var samples = 0L
            val end = SystemClock.elapsedRealtime() + ms
            while (SystemClock.elapsedRealtime() < end) {
                val n = rec.read(buf, 0, buf.size)
                if (n < 0) return MicResult(false, "read error $n")
                for (i in 0 until n) {
                    val a = abs(buf[i].toInt())
                    if (a > peak) peak = a
                }
                samples += n
            }
            if (peak == 0) MicResult(false, "silent: OS gave zeros ($samples samples)")
            else MicResult(true, "peak=$peak")
        } catch (e: Exception) {
            MicResult(false, "${e.javaClass.simpleName}: ${e.message}")
        } finally {
            try { rec.stop() } catch (_: Exception) { }
            rec.release()
        }
    }
}
