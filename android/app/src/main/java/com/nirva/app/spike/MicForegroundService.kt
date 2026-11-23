package com.nirva.app.spike

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import com.nirva.app.R

/** Fallback B: listen from a microphone foreground service (shows a "Nirva sun raha hai" notification). */
class MicForegroundService : Service() {

    companion object {
        @Volatile private var callback: ((MicResult) -> Unit)? = null

        fun start(ctx: Context, cb: (MicResult) -> Unit) {
            callback = cb
            try {
                ctx.startForegroundService(Intent(ctx, MicForegroundService::class.java))
            } catch (e: Exception) {
                callback = null
                cb(MicResult(false, "startService ${e.javaClass.simpleName}: ${e.message}"))
            }
        }

        private fun deliver(r: MicResult) {
            val cb = callback
            callback = null
            cb?.invoke(r)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val channel = "nirva_listening"
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(channel, "Nirva sun raha hai", NotificationManager.IMPORTANCE_LOW))
        val note = Notification.Builder(this, channel)
            .setContentTitle("Nirva sun raha hai")
            .setSmallIcon(R.drawable.ic_stat_nirva)
            .build()
        try {
            if (Build.VERSION.SDK_INT >= 29) startForeground(1, note, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
            else startForeground(1, note)
        } catch (e: Exception) {
            deliver(MicResult(false, "startForeground ${e.javaClass.simpleName}: ${e.message}"))
            stopSelf()
            return START_NOT_STICKY
        }
        Thread {
            val r = MicProbe.record(2000)
            deliver(r)
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }.start()
        return START_NOT_STICKY
    }
}
