package com.nirva.app.spike

import android.app.Activity
import android.os.Bundle

/** Fallback C: listen from a translucent Nirva screen opened on top of the current app. */
class ListeningActivity : Activity() {

    companion object {
        @Volatile var callback: ((MicResult) -> Unit)? = null

        fun deliver(r: MicResult) {
            val cb = callback
            callback = null
            cb?.invoke(r)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Thread {
            val r = MicProbe.record(2000)
            runOnUiThread {
                deliver(r)
                finish()
            }
        }.start()
    }
}
