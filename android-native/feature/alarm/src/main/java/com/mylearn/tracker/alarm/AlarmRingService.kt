package com.mylearn.tracker.alarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat

/**
 * The ringing itself: a foreground service that plays the system alarm tone on the alarm stream
 * (so silent / vibrate mode does not mute it), vibrates, keeps the CPU awake and shows an ongoing
 * full-screen notification without Stop or Snooze actions. The only way to quiet it is the app's
 * "Start reading" (stop()). Left alone it rings for the configured time, then books the next ring.
 */
class AlarmRingService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private var player: MediaPlayer? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var focus: AudioFocusRequest? = null
    private var startedAt = 0L
    private var paused = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            quiet()
            stopSelf()
            return START_NOT_STICKY
        }
        ensureChannels(this)
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
        if (player == null) begin()
        // the full-screen intent only opens the app when the screen is off or locked; launching here as
        // well covers the rest (allowed: a foreground service started by an exact alarm)
        try {
            startActivity(AlarmScheduler.openAppIntent(this))
        } catch (_: Exception) {}
        return START_NOT_STICKY
    }

    private fun begin() {
        val p = AlarmStore.prefs(this)
        startedAt = System.currentTimeMillis()
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "tomo:wake-alarm").apply {
            setReferenceCounted(false)
            acquire(p.getLong(AlarmStore.RING_MS, DEFAULT_RING_MS) + 60_000)
        }
        raiseMutedAlarmVolume()
        requestFocus()
        play()
        if (p.getBoolean(AlarmStore.VIBRATE, true)) vibrate()
        handler.postDelayed(::timeout, p.getLong(AlarmStore.RING_MS, DEFAULT_RING_MS))
        handler.post(ramp)
    }

    /** An alarm turned all the way down would be no alarm: lift it to half for the ring, then restore it. */
    private fun raiseMutedAlarmVolume() {
        val am = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val current = am.getStreamVolume(AudioManager.STREAM_ALARM)
        if (current == 0) {
            AlarmStore.prefs(this).edit().putInt(AlarmStore.SAVED_VOLUME, 0).apply()
            try {
                am.setStreamVolume(AudioManager.STREAM_ALARM, (am.getStreamMaxVolume(AudioManager.STREAM_ALARM) + 1) / 2, 0)
            } catch (
                _: Exception
            ) {}
        }
    }

    private fun restoreVolume() {
        val p = AlarmStore.prefs(this)
        val saved = p.getInt(AlarmStore.SAVED_VOLUME, -1)
        if (saved < 0) return
        val am = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        try {
            am.setStreamVolume(AudioManager.STREAM_ALARM, saved, 0)
        } catch (_: Exception) {}
        p.edit().putInt(AlarmStore.SAVED_VOLUME, -1).apply()
    }

    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ALARM)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()

    private fun play() {
        val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            ?: return
        try {
            player = MediaPlayer().apply {
                setAudioAttributes(attributes)
                setDataSource(this@AlarmRingService, uri)
                isLooping = true
                prepare()
                setVolume(startVolume(), startVolume())
                start()
            }
        } catch (_: Exception) {
            player?.release()
            player = null
        }
    }

    private fun startVolume(): Float = if (AlarmStore.prefs(this).getLong(AlarmStore.RAMP_MS, 120_000) > 0) 0.02f else 1f

    /** Gently louder over the ramp time (the stream volume stays the ceiling). */
    private val ramp = object : Runnable {
        override fun run() {
            val total = AlarmStore.prefs(this@AlarmRingService).getLong(AlarmStore.RAMP_MS, 120_000)
            val elapsed = System.currentTimeMillis() - startedAt
            val v = com.mylearn.tracker.domain.WakeAlarm.rampVolume(elapsed, total)
            try {
                player?.setVolume(v, v)
            } catch (_: Exception) {}
            if (v < 1f) handler.postDelayed(this, 1_000)
        }
    }

    private fun vibrate() {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
        val pattern = longArrayOf(0, 800, 600)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createWaveform(pattern, 0), attributes)
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(pattern, 0)
            }
        } catch (_: Exception) {}
    }

    private fun stopVibrating() {
        try {
            if (Build.VERSION.SDK_INT >=
                Build.VERSION_CODES.S
            ) {
                (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator.cancel()
            } else {
                @Suppress("DEPRECATION")
                (getSystemService(Context.VIBRATOR_SERVICE) as Vibrator).cancel()
            }
        } catch (_: Exception) {}
    }

    /** A phone call (or anything taking audio focus) pauses the ring; it resumes afterwards. */
    private val focusListener = AudioManager.OnAudioFocusChangeListener { change ->
        when (change) {
            AudioManager.AUDIOFOCUS_LOSS, AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                paused = true
                try {
                    player?.pause()
                } catch (_: Exception) {}
                stopVibrating()
            }

            AudioManager.AUDIOFOCUS_GAIN -> if (paused) {
                paused = false
                try {
                    player?.start()
                } catch (_: Exception) {}
                if (AlarmStore.prefs(this).getBoolean(AlarmStore.VIBRATE, true)) vibrate()
            }
        }
    }

    private fun requestFocus() {
        val am = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                .setAudioAttributes(attributes)
                .setOnAudioFocusChangeListener(focusListener, handler)
                .build()
            am.requestAudioFocus(focus!!)
        } else {
            @Suppress("DEPRECATION")
            am.requestAudioFocus(focusListener, AudioManager.STREAM_ALARM, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
        }
    }

    /** Rang the whole time untouched: stop for now and come back after the recheck delay. */
    private fun timeout() {
        val p = AlarmStore.prefs(this)
        if (p.getBoolean(AlarmStore.SESSION_ACTIVE, false)) {
            AlarmScheduler.scheduleRering(this, System.currentTimeMillis() + p.getLong(AlarmStore.RECHECK_MS, 5 * 60_000L))
        }
        quiet()
        stopSelf()
    }

    private fun quiet() {
        handler.removeCallbacksAndMessages(null)
        try {
            player?.stop()
        } catch (_: Exception) {}
        player?.release()
        player = null
        stopVibrating()
        val am = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            focus?.let { am.abandonAudioFocusRequest(it) }
        } else {
            @Suppress("DEPRECATION")
            am.abandonAudioFocus(focusListener)
        }
        restoreVolume()
        try {
            wakeLock?.release()
        } catch (_: Exception) {}
        wakeLock = null
        AlarmStore.prefs(this).edit().putBoolean(AlarmStore.RINGING, false).apply()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
        WakeAlarmNative.notifyChanged()
    }

    override fun onDestroy() {
        if (player != null) quiet()
        super.onDestroy()
    }

    private fun buildNotification(): Notification {
        val p = AlarmStore.prefs(this)
        val minutes = p.getLong(AlarmStore.RECHECK_MS, 5 * 60_000L) / 60_000
        val open = AlarmScheduler.openAppPending(this)
        return NotificationCompat.Builder(this, RING_CHANNEL)
            .setSmallIcon(applicationInfo.icon)
            .setContentTitle("Good morning: time to study")
            .setContentText("Open Tomo and read to stop the alarm. If you doze off, it rings again after $minutes min.")
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(open)
            .setFullScreenIntent(open, true)
            .setColor(ContextCompat.getColor(this, android.R.color.holo_green_dark))
            .build()
            .apply { flags = flags or Notification.FLAG_INSISTENT or Notification.FLAG_NO_CLEAR }
    }

    companion object {
        const val RING_CHANNEL = "tomo-wake-alarm"
        const val QUIET_CHANNEL = "tomo-wake-alarm-info"
        private const val NOTIFICATION_ID = 5101
        private const val ACTION_STOP = "com.mylearn.tracker.alarm.STOP"
        private const val DEFAULT_RING_MS = 5 * 60_000L

        fun ensureChannels(context: Context) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(
                NotificationChannel(RING_CHANNEL, "Wake-up alarm", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "The morning study alarm. Its sound comes from the alarm itself, not the notification."
                    setSound(null, null)
                    enableVibration(false)
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                }
            )
            nm.createNotificationChannel(
                NotificationChannel(QUIET_CHANNEL, "Wake-up alarm updates", NotificationManager.IMPORTANCE_DEFAULT)
            )
        }

        fun start(context: Context) {
            ContextCompat.startForegroundService(context, Intent(context, AlarmRingService::class.java))
        }

        fun stop(context: Context) {
            // called from the app while it is on screen, so startService is allowed; it reaches the running
            // service, which quiets itself and stops
            if (!AlarmStore.prefs(context).getBoolean(AlarmStore.RINGING, false)) return
            try {
                context.startService(Intent(context, AlarmRingService::class.java).setAction(ACTION_STOP))
            } catch (_: Exception) {
                context.stopService(Intent(context, AlarmRingService::class.java))
            }
        }
    }
}
