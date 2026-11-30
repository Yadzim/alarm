package uz.tong.alarm.ui.timer

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.tong.alarm.R
import uz.tong.alarm.data.TimerStore
import uz.tong.alarm.ui.components.ChipRow
import uz.tong.alarm.ui.components.DurationWheel
import uz.tong.alarm.ui.components.RoundIconButton
import uz.tong.alarm.ui.components.ScreenHeader
import uz.tong.alarm.ui.components.rememberFrameMillis
import uz.tong.alarm.ui.theme.TABULAR_DIGITS
import uz.tong.alarm.util.Fmt

private val PRESETS = listOf(1, 3, 5, 10, 15, 30, 60) // minutes

@Composable
fun TimerScreen(bottomPadding: Dp) {
    val ctx = LocalContext.current
    val endAt by TimerStore.endAt.collectAsState()
    val paused by TimerStore.pausedRemaining.collectAsState()
    val total by TimerStore.total.collectAsState()
    val running = endAt > 0L
    val active = running || paused > 0L
    val frame by rememberFrameMillis(active = running)
    val remaining = if (running) (endAt - frame).coerceAtLeast(0L) else paused
    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    var h by rememberSaveable { mutableIntStateOf((total / 3_600_000L).toInt().coerceIn(0, 23)) }
    var m by rememberSaveable { mutableIntStateOf(((total / 60_000L) % 60).toInt()) }
    var s by rememberSaveable { mutableIntStateOf(((total / 1000L) % 60).toInt()) }
    val pickedMs = (h * 3600L + m * 60L + s) * 1000L

    Column(Modifier.fillMaxSize().padding(top = topInset + 8.dp, bottom = bottomPadding + 16.dp)) {
        ScreenHeader(stringResource(R.string.timer))
        AnimatedContent(
            targetState = active,
            transitionSpec = { (fadeIn(tween(260)) + scaleIn(initialScale = 0.94f)) togetherWith (fadeOut(tween(160)) + scaleOut(targetScale = 0.96f)) },
            label = "timerMode",
            modifier = Modifier.fillMaxSize(),
        ) { isActive ->
            if (!isActive) {
                Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Spacer(Modifier.weight(1f))
                    DurationWheel(
                        hours = h, minutes = m, seconds = s,
                        onChange = { hh, mm, ss ->
                            h = hh
                            m = mm
                            s = ss
                        },
                        labels = Triple(stringResource(R.string.unit_h), stringResource(R.string.unit_m), stringResource(R.string.unit_s)),
                    )
                    Spacer(Modifier.height(28.dp))
                    ChipRow(
                        options = PRESETS.map { if (it == 60) stringResource(R.string.hours_short, 1) else stringResource(R.string.minutes_short, it) },
                        selected = PRESETS.indexOfFirst { it * 60_000L == pickedMs },
                        onSelect = { i ->
                            val mins = PRESETS[i]
                            h = mins / 60
                            m = mins % 60
                            s = 0
                        },
                    )
                    Spacer(Modifier.weight(1f))
                    RoundIconButton(
                        icon = painterResource(R.drawable.ic_play),
                        contentDescription = stringResource(R.string.start),
                        onClick = { TimerStore.start(pickedMs) },
                        size = 88.dp,
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        enabled = pickedMs > 0L,
                    )
                    Spacer(Modifier.height(28.dp))
                }
            } else {
                Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Spacer(Modifier.weight(1f))
                    TimerRing(
                        progress = if (total > 0L) (remaining.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f,
                        remainingText = Fmt.countdown(remaining),
                        caption = if (running) stringResource(R.string.ends_at, Fmt.time(ctx, endAt)) else stringResource(R.string.paused),
                        modifier = Modifier.size(300.dp),
                    )
                    Spacer(Modifier.weight(1f))
                    Row(horizontalArrangement = Arrangement.spacedBy(24.dp), verticalAlignment = Alignment.CenterVertically) {
                        RoundIconButton(painterResource(R.drawable.ic_close), stringResource(R.string.cancel), { TimerStore.cancel() }, size = 64.dp)
                        RoundIconButton(
                            icon = painterResource(if (running) R.drawable.ic_pause else R.drawable.ic_play),
                            contentDescription = stringResource(if (running) R.string.pause else R.string.resume),
                            onClick = { if (running) TimerStore.pause() else TimerStore.resume() },
                            size = 88.dp,
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        )
                        RoundIconButton(painterResource(R.drawable.ic_timer_add), "+1:00", { TimerStore.addMinute() }, size = 64.dp)
                    }
                    Spacer(Modifier.height(28.dp))
                }
            }
        }
    }
}

@Composable
private fun TimerRing(progress: Float, remainingText: String, caption: String, modifier: Modifier) {
    val track = MaterialTheme.colorScheme.surfaceContainerHigh
    val start = MaterialTheme.colorScheme.primary
    val end = MaterialTheme.colorScheme.tertiary
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 16.dp.toPx()
            val inset = stroke / 2 + 4.dp.toPx()
            val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
            val topLeft = Offset(inset, inset)
            drawArc(track, 0f, 360f, false, topLeft, arcSize, style = Stroke(stroke))
            if (progress > 0f) {
                drawArc(
                    Brush.sweepGradient(listOf(start, end, start), center),
                    -90f, 360f * progress, false, topLeft, arcSize,
                    style = Stroke(stroke, cap = StrokeCap.Round),
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                remainingText,
                style = MaterialTheme.typography.displayLarge.copy(fontSize = 64.sp, lineHeight = 72.sp, fontFeatureSettings = TABULAR_DIGITS),
                textAlign = TextAlign.Center,
            )
            Text(caption, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Suppress("unused")
private val keepWidth = Modifier.fillMaxWidth()
