package uz.tong.alarm.ring

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import uz.tong.alarm.data.MISSION_NONE
import uz.tong.alarm.data.Prefs
import uz.tong.alarm.ui.theme.TongTheme

/** Full-screen alarm UI shown over the lock screen while [RingService] rings. */
class RingActivity : ComponentActivity() {

    companion object {
        fun intent(ctx: Context): Intent = Intent(ctx, RingActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NO_USER_ACTION)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON,
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            val state by RingService.state.collectAsState()
            LaunchedEffect(state) { if (state == null) finish() }
            TongTheme(forceDark = true) {
                state?.let { st ->
                    RingScreen(
                        state = st,
                        onSnooze = { RingService.instance?.snooze() ?: finish() },
                        onDismiss = {
                            RingService.instance?.dismiss() ?: run {
                                stopService(Intent(this, RingService::class.java))
                                finish()
                            }
                        },
                    )
                }
            }
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {
            val svc = RingService.instance
            val st = RingService.state.value
            when (Prefs.volumeKeys.value) {
                1 -> svc?.snooze()
                2 -> if (st?.mission == MISSION_NONE) svc?.dismiss() else svc?.snooze()
            }
            return true
        }
        return super.onKeyDown(keyCode, event)
    }
}
