package com.nirva.app.help

import android.accessibilityservice.AccessibilityService
import android.graphics.Bitmap
import android.os.Build
import android.util.Log
import android.view.Display
import androidx.annotation.RequiresApi
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.devanagari.DevanagariTextRecognizerOptions
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * Text recognition on the phone, for screens whose tree says little (web views, games, unlabelled buttons).
 * The screenshot stays in memory on the phone and is dropped right after reading; only the masked text
 * ([Privacy.maskOcr], every number blacked out) can reach the planner. The model is bundled in the app,
 * so it works offline and sends nothing to Google. Android 11+ only (screenshots by an accessibility service).
 * Secure screens (FLAG_SECURE, e.g. bank apps) can't be captured; Nirva then uses the tree alone.
 */
@RequiresApi(Build.VERSION_CODES.R)
class ScreenOcr(private val service: AccessibilityService) {
    companion object { const val TAG = "NirvaOcr" }

    // Devanagari model: reads Hindi, Marathi and Latin (English) text.
    private val recognizer = TextRecognition.getClient(DevanagariTextRecognizerOptions.Builder().build())
    private val exec = Executors.newSingleThreadExecutor()

    init {
        // Loading the model takes seconds the first time: do it now, not while the user waits.
        exec.execute {
            val tiny = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
            runCatching { Tasks.await(recognizer.process(InputImage.fromBitmap(tiny, 0)), 20, TimeUnit.SECONDS) }
            tiny.recycle()
        }
    }

    /** Blocking (call off the main thread). Null when the screen can't be captured or read in time. */
    fun read(): List<OcrLine>? {
        val started = System.currentTimeMillis()
        val done = CountDownLatch(1)
        var shot: Bitmap? = null
        service.takeScreenshot(Display.DEFAULT_DISPLAY, exec, object : AccessibilityService.TakeScreenshotCallback {
            override fun onSuccess(result: AccessibilityService.ScreenshotResult) {
                result.hardwareBuffer.use { hb ->
                    // Software copy for the recogniser; the hardware bitmap goes with the buffer.
                    shot = Bitmap.wrapHardwareBuffer(hb, result.colorSpace)?.let { hw ->
                        hw.copy(Bitmap.Config.ARGB_8888, false).also { hw.recycle() }
                    }
                }
                done.countDown()
            }
            override fun onFailure(errorCode: Int) {
                Log.i(TAG, "no screenshot (code $errorCode)") // 4 = secure window, 3 = too soon after the last one
                done.countDown()
            }
        })
        if (!done.await(2, TimeUnit.SECONDS)) return null
        val bmp = shot ?: return null
        return try {
            val text = Tasks.await(recognizer.process(InputImage.fromBitmap(bmp, 0)), 8, TimeUnit.SECONDS)
            val lines = text.textBlocks.flatMap { it.lines }.mapNotNull { l -> l.boundingBox?.let { OcrLine(l.text, it) } }
            Log.i(TAG, "read ${lines.size} lines in ${System.currentTimeMillis() - started} ms")
            lines
        } catch (e: Exception) {
            Log.w(TAG, "text recognition failed: ${e.javaClass.simpleName}")
            null
        } finally {
            bmp.recycle()
        }
    }

    fun close() {
        recognizer.close()
        exec.shutdownNow()
    }
}
