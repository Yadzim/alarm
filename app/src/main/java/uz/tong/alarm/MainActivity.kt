package uz.tong.alarm

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.provider.AlarmClock
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import uz.tong.alarm.alarm.Notifications
import uz.tong.alarm.data.Alarm
import uz.tong.alarm.data.AlarmStore
import uz.tong.alarm.data.Prefs
import uz.tong.alarm.data.TimerStore
import uz.tong.alarm.ui.MainScreen
import uz.tong.alarm.ui.theme.TongTheme
import uz.tong.alarm.ui.theme.isDarkTheme
import java.util.Calendar

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIntent(intent)
        setContent {
            TongTheme {
                val dark = isDarkTheme()
                LaunchedEffect(dark) {
                    val style = if (dark) SystemBarStyle.dark(Color.TRANSPARENT)
                    else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                }
                MainScreen()
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        AppState.mainVisible = true
        AppState.resumeTick.value++
    }

    override fun onPause() {
        AppState.mainVisible = false
        super.onPause()
    }

    /** Handles notification taps and the public AlarmClock intents (voice assistants etc.). */
    private fun handleIntent(intent: Intent?) {
        intent ?: return
        when (intent.action) {
            AlarmClock.ACTION_SET_ALARM -> {
                val hour = intent.getIntExtra(AlarmClock.EXTRA_HOUR, -1)
                val minute = intent.getIntExtra(AlarmClock.EXTRA_MINUTES, 0).coerceIn(0, 59)
                val label = intent.getStringExtra(AlarmClock.EXTRA_MESSAGE) ?: ""
                val days = intent.getIntegerArrayListExtra(AlarmClock.EXTRA_DAYS)
                    ?.fold(0) { acc, d -> acc or (1 shl (calendarDayToIso(d) - 1)) } ?: 0
                val skipUi = intent.getBooleanExtra(AlarmClock.EXTRA_SKIP_UI, false)
                val base = Alarm(
                    id = AlarmStore.nextId(),
                    hour = if (hour in 0..23) hour else 7,
                    minute = minute,
                    label = label,
                    days = days,
                    vibrate = intent.getBooleanExtra(AlarmClock.EXTRA_VIBRATE, true),
                    snoozeMinutes = Prefs.defaultSnooze.value,
                )
                if (hour in 0..23 && skipUi) {
                    AlarmStore.save(base)
                    AppState.launch.value = LaunchRequest.ShowTab(0)
                } else {
                    AppState.launch.value = LaunchRequest.EditAlarm(base)
                }
            }
            AlarmClock.ACTION_SET_TIMER -> {
                val seconds = intent.getIntExtra(AlarmClock.EXTRA_LENGTH, 0)
                if (seconds > 0 && intent.getBooleanExtra(AlarmClock.EXTRA_SKIP_UI, false)) TimerStore.start(seconds * 1000L)
                AppState.launch.value = LaunchRequest.ShowTab(2)
            }
            AlarmClock.ACTION_SHOW_ALARMS -> AppState.launch.value = LaunchRequest.ShowTab(0)
            AlarmClock.ACTION_SHOW_TIMERS -> AppState.launch.value = LaunchRequest.ShowTab(2)
            else -> {
                val tab = intent.getIntExtra(Notifications.EXTRA_TAB, -1)
                if (tab >= 0) AppState.launch.value = LaunchRequest.ShowTab(tab)
            }
        }
        // Consume so a recreated activity does not replay the request.
        intent.action = Intent.ACTION_MAIN
        intent.replaceExtras(Bundle())
    }

    private fun calendarDayToIso(d: Int): Int = if (d == Calendar.SUNDAY) 7 else (d - 1).coerceIn(1, 7)
}
