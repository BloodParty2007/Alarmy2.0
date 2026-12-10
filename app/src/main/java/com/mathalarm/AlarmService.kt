package com.mathalarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator

class AlarmService : Service() {
    companion object {
        /** Safety cap so a forgotten alarm can't drain the battery all day. */
        const val MAX_RING_MS = 15 * 60_000L
    }

    private var player: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private var wake: PowerManager.WakeLock? = null
    private val handler = Handler(Looper.getMainLooper())
    private val giveUp = Runnable { notifyMissed(); stopSelf() }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val id = intent?.getIntExtra("id", -1) ?: -1
        val snoozed = intent?.getBooleanExtra("snoozed", false) ?: false

        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel("alarm", "Alarm", NotificationManager.IMPORTANCE_HIGH)
                .apply { setSound(null, null) }
        )

        val ring = Intent(this, RingActivity::class.java)
            .putExtra("id", id).putExtra("snoozed", snoozed)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val pi = PendingIntent.getActivity(
            this, id, ring, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val note = Notification.Builder(this, "alarm")
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("Alarm")
            .setContentText("Tap to solve the problems and stop it")
            .setCategory(Notification.CATEGORY_ALARM)
            .setOngoing(true)
            .setFullScreenIntent(pi, true)
            .setContentIntent(pi)
            .build()

        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(1, note, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        } else {
            startForeground(1, note)
        }

        if (player == null) {
            val tone = TONES.getOrElse(Store.get(this, id)?.tone ?: 0) { TONES[0] }
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            player = MediaPlayer.create(this, tone.res, attrs, AudioManager.AUDIO_SESSION_ID_GENERATE)
                ?.apply { isLooping = true; start() }

            // Bounded wake lock: released on stop, or after the ring cap at the latest.
            wake = getSystemService(PowerManager::class.java)
                .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "alarmy:ring")
                .apply { acquire(MAX_RING_MS + 60_000L) }

            // Light vibration duty cycle: 0.5 s on, 1.5 s off.
            vibrator = getSystemService(Vibrator::class.java)
            vibrator?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 500, 1500), 0))

            handler.postDelayed(giveUp, MAX_RING_MS)
            runCatching { startActivity(ring) }
        }
        return START_NOT_STICKY
    }

    private fun notifyMissed() {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel("missed", "Missed alarms", NotificationManager.IMPORTANCE_DEFAULT)
        )
        nm.notify(
            2,
            Notification.Builder(this, "missed")
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle("Missed alarm")
                .setContentText("It rang for 15 minutes, then stopped to save battery.")
                .setAutoCancel(true)
                .build()
        )
    }

    override fun onDestroy() {
        handler.removeCallbacks(giveUp)
        player?.runCatching { stop(); release() }
        player = null
        vibrator?.cancel()
        wake?.let { if (it.isHeld) it.release() }
        wake = null
        super.onDestroy()
    }
}
