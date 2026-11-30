package uz.tong.alarm.ring

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import uz.tong.alarm.alarm.Notifications
import uz.tong.alarm.data.Alarm
import uz.tong.alarm.data.AlarmStore
import uz.tong.alarm.data.MISSION_NONE
import uz.tong.alarm.data.Prefs
import kotlin.math.roundToInt

/**
 * Foreground service that plays the alarm/timer sound, vibrates and owns the
 * "ringing" state observed by [RingActivity].
 */
class RingService : Service() {

    companion object {
        const val ACTION_RING = "uz.tong.alarm.RING"
        const val EXTRA_ID = "alarm_id"
        const val TIMER_ID = -1

        private val _state = MutableStateFlow<RingState?>(null)
        val state: StateFlow<RingState?> = _state.asStateFlow()

        @Volatile
        var instance: RingService? = null
            private set

        private val autoSnoozes = HashMap<Int, Int>()

        fun start(ctx: Context, id: Int) {
            val i = Intent(ctx, RingService::class.java).setAction(ACTION_RING).putExtra(EXTRA_ID, id)
            ContextCompat.startForegroundService(ctx, i)
        }
    }

    data class RingState(val alarm: Alarm?, val isTimer: Boolean, val startedAt: Long) {
        val canSnooze: Boolean get() = alarm != null && alarm.snoozeMinutes > 0
        val mission: Int get() = alarm?.mission ?: MISSION_NONE
    }

    private var player: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private val handler = Handler(Looper.getMainLooper())
    private var savedVolume = -1
    private var crescendoStart = 0L

    override fun onCreate() {
        super.onCreate()
        instance = this
    }

    override fun onDestroy() {
        instance = null
        handler.removeCallbacksAndMessages(null)
        stopOutputs()
        _state.value = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_RING) {
            ring(intent.getIntExtra(EXTRA_ID, TIMER_ID))
        } else if (_state.value == null) {
            stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun ring(id: Int) {
        val isTimer = id == TIMER_ID
        val alarm = if (isTimer) null else AlarmStore.get(id)
        if (!isTimer && alarm == null) {
            finish()
            return
        }
        handler.removeCallbacksAndMessages(null)
        stopOutputs()

        _state.value = RingState(alarm, isTimer, System.currentTimeMillis())
        val notification = Notifications.ring(this, alarm, isTimer)
        val type = if (Build.VERSION.SDK_INT >= 29) ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK else 0
        ServiceCompat.startForeground(this, Notifications.ID_RING, notification, type)

        val silenceMs = Prefs.silenceAfter.value.coerceAtLeast(1) * 60_000L
        wakeLock = getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "tong:ring")
            .also { it.acquire(silenceMs + 30_000L) }

        applyVolume()
        startSound(alarm)
        if (alarm?.vibrate != false) startVibration()
        handler.postDelayed({ onTimeout() }, silenceMs)

        // Shows the ring screen immediately when the app is visible; otherwise the
        // full-screen intent of the notification takes care of it.
        try {
            startActivity(RingActivity.intent(this))
        } catch (_: Exception) {
        }
    }

    fun snooze() {
        val st = _state.value ?: return
        val alarm = st.alarm
        if (alarm == null || alarm.snoozeMinutes <= 0) {
            dismiss()
            return
        }
        val until = System.currentTimeMillis() + alarm.snoozeMinutes * 60_000L
        AlarmStore.update(alarm.id) { it.copy(snoozedUntil = until) }
        Notifications.showSnoozed(this, alarm, until)
        finish()
    }

    fun dismiss() {
        _state.value?.alarm?.let { autoSnoozes.remove(it.id) }
        finish()
    }

    private fun onTimeout() {
        val st = _state.value ?: return
        val alarm = st.alarm
        if (alarm != null && alarm.snoozeMinutes > 0) {
            val n = autoSnoozes[alarm.id] ?: 0
            if (n < Prefs.maxAutoSnooze.value) {
                autoSnoozes[alarm.id] = n + 1
                snooze()
                return
            }
            autoSnoozes.remove(alarm.id)
        }
        if (alarm != null) Notifications.showMissed(this, alarm)
        finish()
    }

    private fun finish() {
        handler.removeCallbacksAndMessages(null)
        stopOutputs()
        _state.value = null
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun stopOutputs() {
        player?.let { mp ->
            runCatching { mp.stop() }
            mp.release()
        }
        player = null
        vibrator?.cancel()
        vibrator = null
        restoreVolume()
        wakeLock?.let { if (it.isHeld) it.release() }
        wakeLock = null
    }

    // ---- sound ----

    private fun startSound(alarm: Alarm?) {
        val candidates = ArrayList<Uri>()
        alarm?.soundUri?.let { s -> runCatching { Uri.parse(s) }.getOrNull()?.let(candidates::add) }
        RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)?.let(candidates::add)
        candidates.add(Settings.System.DEFAULT_ALARM_ALERT_URI)
        RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)?.let(candidates::add)
        RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)?.let(candidates::add)

        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val crescendo = alarm?.crescendo == true
        for (uri in candidates) {
            val mp = MediaPlayer()
            try {
                mp.setAudioAttributes(attrs)
                mp.setDataSource(this, uri)
                mp.isLooping = true
                mp.prepare()
                val v = if (crescendo) 0.05f else 1f
                mp.setVolume(v, v)
                mp.start()
                player = mp
                if (crescendo) {
                    crescendoStart = System.currentTimeMillis()
                    handler.postDelayed(crescendoStep, 1000L)
                }
                return
            } catch (_: Exception) {
                mp.release()
            }
        }
    }

    private val crescendoStep = object : Runnable {
        override fun run() {
            val mp = player ?: return
            val t = (System.currentTimeMillis() - crescendoStart) / 60_000f // full volume after 60 s
            val v = (0.05f + 0.95f * t).coerceIn(0.05f, 1f)
            runCatching { mp.setVolume(v, v) }
            if (v < 1f) handler.postDelayed(this, 1000L)
        }
    }

    private fun applyVolume() {
        val pct = Prefs.alarmVolume.value
        if (pct <= 0) return
        val am = getSystemService(AudioManager::class.java)
        try {
            savedVolume = am.getStreamVolume(AudioManager.STREAM_ALARM)
            val max = am.getStreamMaxVolume(AudioManager.STREAM_ALARM)
            am.setStreamVolume(AudioManager.STREAM_ALARM, (max * pct / 100f).roundToInt().coerceIn(1, max), 0)
        } catch (_: Exception) {
            savedVolume = -1
        }
    }

    private fun restoreVolume() {
        if (savedVolume < 0) return
        runCatching { getSystemService(AudioManager::class.java).setStreamVolume(AudioManager.STREAM_ALARM, savedVolume, 0) }
        savedVolume = -1
    }

    // ---- vibration ----

    private fun startVibration() {
        val v: Vibrator = if (Build.VERSION.SDK_INT >= 31) {
            getSystemService(VibratorManager::class.java).defaultVibrator
        } else {
            getSystemService(Vibrator::class.java)
        }
        if (!v.hasVibrator()) return
        val effect = VibrationEffect.createWaveform(longArrayOf(0, 700, 400, 700, 1400), 0)
        if (Build.VERSION.SDK_INT >= 33) {
            v.vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_ALARM))
        } else {
            @Suppress("DEPRECATION")
            v.vibrate(effect, AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build())
        }
        vibrator = v
    }
}
