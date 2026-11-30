package uz.tong.alarm.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import uz.tong.alarm.AppState
import uz.tong.alarm.LaunchRequest
import uz.tong.alarm.R
import uz.tong.alarm.data.Alarm
import uz.tong.alarm.data.AlarmStore
import uz.tong.alarm.data.Prefs
import uz.tong.alarm.ui.alarms.AlarmEditorScreen
import uz.tong.alarm.ui.alarms.AlarmsScreen
import uz.tong.alarm.ui.clock.ClockScreen
import uz.tong.alarm.ui.components.pressScale
import uz.tong.alarm.ui.settings.SettingsScreen
import uz.tong.alarm.ui.stopwatch.StopwatchScreen
import uz.tong.alarm.ui.timer.TimerScreen
import uz.tong.alarm.util.Fmt
import java.time.ZonedDateTime

enum class Tab(val labelRes: Int, val iconRes: Int) {
    Alarms(R.string.alarms, R.drawable.ic_alarm),
    Clock(R.string.clock, R.drawable.ic_globe),
    Timer(R.string.timer, R.drawable.ic_hourglass),
    Stopwatch(R.string.stopwatch, R.drawable.ic_stopwatch),
}

private class EditorState(val alarm: Alarm, val isNew: Boolean)

private fun newAlarm(): Alarm {
    val t = ZonedDateTime.now().plusMinutes(5)
    return Alarm(
        id = AlarmStore.nextId(),
        hour = t.hour,
        minute = (t.minute / 5) * 5,
        snoozeMinutes = Prefs.defaultSnooze.value,
    )
}

@Composable
fun MainScreen() {
    val ctx = LocalContext.current
    val res = LocalResources.current
    val scope = rememberCoroutineScope()
    var tabIndex by rememberSaveable { mutableIntStateOf(0) }
    var editor by remember { mutableStateOf<EditorState?>(null) }
    var editorVisible by remember { mutableStateOf(false) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val tab = Tab.entries[tabIndex]

    val launch by AppState.launch.collectAsState()
    LaunchedEffect(launch) {
        when (val l = launch) {
            is LaunchRequest.ShowTab -> tabIndex = l.tab.coerceIn(0, Tab.entries.size - 1)
            is LaunchRequest.EditAlarm -> {
                tabIndex = 0
                editor = EditorState(l.alarm, true)
                editorVisible = true
            }
            null -> Unit
        }
        if (launch != null) AppState.launch.value = null
    }

    BackHandler(enabled = editorVisible || showSettings) {
        if (editorVisible) editorVisible = false else showSettings = false
    }

    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val navBarHeight = 72.dp
    val bottomPadding = navBarHeight + 16.dp + bottomInset

    fun announce(alarm: Alarm) {
        val at = alarm.nextTriggerMillis() ?: return
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            snackbar.showSnackbar(res.getString(R.string.rings_in, Fmt.untilText(ctx, at)))
        }
    }

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AnimatedContent(
            targetState = tab,
            transitionSpec = {
                val dir = if (targetState.ordinal > initialState.ordinal) 1 else -1
                (fadeIn(tween(240)) + slideInHorizontally { dir * it / 14 }) togetherWith
                    (fadeOut(tween(160)) + slideOutHorizontally { -dir * it / 14 })
            },
            label = "tabs",
        ) { t ->
            when (t) {
                Tab.Alarms -> AlarmsScreen(
                    onEdit = {
                        editor = EditorState(it, false)
                        editorVisible = true
                    },
                    onOpenSettings = { showSettings = true },
                    snackbar = snackbar,
                    bottomPadding = bottomPadding,
                )
                Tab.Clock -> ClockScreen(bottomPadding)
                Tab.Timer -> TimerScreen(bottomPadding)
                Tab.Stopwatch -> StopwatchScreen(bottomPadding)
            }
        }

        AnimatedVisibility(
            visible = tab == Tab.Alarms && !editorVisible,
            enter = scaleIn() + fadeIn(),
            exit = scaleOut() + fadeOut(),
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 24.dp, bottom = bottomPadding + 8.dp),
        ) {
            AddFab {
                editor = EditorState(newAlarm(), true)
                editorVisible = true
            }
        }

        SnackbarHost(
            snackbar,
            Modifier.align(Alignment.BottomCenter).padding(bottom = bottomPadding),
        ) { data ->
            Snackbar(
                data,
                shape = MaterialTheme.shapes.medium,
                containerColor = MaterialTheme.colorScheme.inverseSurface,
                contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                actionColor = MaterialTheme.colorScheme.inversePrimary,
            )
        }

        TongNavBar(
            selected = tab,
            onSelect = { tabIndex = it.ordinal },
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = bottomInset + 12.dp),
        )

        AnimatedVisibility(
            visible = editorVisible,
            enter = slideInVertically(tween(300)) { it / 5 } + fadeIn(tween(220)),
            exit = slideOutVertically(tween(240)) { it / 5 } + fadeOut(tween(180)),
        ) {
            editor?.let { e ->
                AlarmEditorScreen(
                    initial = e.alarm,
                    isNew = e.isNew,
                    onClose = { editorVisible = false },
                    onSaved = {
                        editorVisible = false
                        announce(it)
                    },
                    onDeleted = { editorVisible = false },
                )
            }
        }

        AnimatedVisibility(
            visible = showSettings,
            enter = slideInHorizontally(tween(280)) { it / 3 } + fadeIn(tween(200)),
            exit = slideOutHorizontally(tween(220)) { it / 3 } + fadeOut(tween(160)),
        ) {
            SettingsScreen(onBack = { showSettings = false })
        }
    }
}

@Composable
private fun AddFab(onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        modifier = Modifier.size(64.dp).pressScale(interaction, 0.9f),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.primary,
        shadowElevation = 8.dp,
        interactionSource = interaction,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(painterResource(R.drawable.ic_plus), stringResource(R.string.new_alarm), Modifier.size(28.dp), tint = MaterialTheme.colorScheme.onPrimary)
        }
    }
}

/** Floating pill navigation bar. */
@Composable
private fun TongNavBar(selected: Tab, onSelect: (Tab) -> Unit, modifier: Modifier) {
    Surface(
        modifier.padding(horizontal = 20.dp).fillMaxWidth().height(72.dp),
        shape = RoundedCornerShape(36.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shadowElevation = 10.dp,
    ) {
        Row(Modifier.padding(6.dp)) {
            Tab.entries.forEach { t ->
                val sel = t == selected
                val bg by animateColorAsState(
                    if (sel) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else Color.Transparent,
                    tween(220), label = "navBg",
                )
                val fg by animateColorAsState(
                    if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    tween(220), label = "navFg",
                )
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(30.dp))
                        .background(bg)
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onSelect(t) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(painterResource(t.iconRes), null, Modifier.size(24.dp), tint = fg)
                    Spacer(Modifier.height(3.dp))
                    Text(stringResource(t.labelRes), style = MaterialTheme.typography.labelSmall, color = fg, maxLines = 1)
                }
            }
        }
    }
}
