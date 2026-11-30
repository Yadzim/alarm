package uz.tong.alarm

import kotlinx.coroutines.flow.MutableStateFlow
import uz.tong.alarm.data.Alarm

/** Small process-wide signals shared between activities, receivers and the UI. */
object AppState {
    /** Incremented every time MainActivity resumes; UI re-checks permissions on change. */
    val resumeTick = MutableStateFlow(0)

    /** One-shot navigation request coming from an Intent (notification tap, voice assistant). */
    val launch = MutableStateFlow<LaunchRequest?>(null)

    /** True while MainActivity is in the foreground. */
    @Volatile var mainVisible: Boolean = false
}

sealed interface LaunchRequest {
    data class ShowTab(val tab: Int) : LaunchRequest
    data class EditAlarm(val alarm: Alarm) : LaunchRequest
}
