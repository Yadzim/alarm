package uz.tong.alarm.ring

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import uz.tong.alarm.R
import uz.tong.alarm.data.MISSION_MATH
import uz.tong.alarm.data.MISSION_NONE
import uz.tong.alarm.data.MISSION_SHAKE
import uz.tong.alarm.ui.components.pressScale
import uz.tong.alarm.ui.components.rememberNowMillis
import uz.tong.alarm.util.Fmt
import java.time.Instant
import java.time.ZoneId
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

private val Night = Color(0xFF0A0B10)
private val Peach = Color(0xFFFFC98A)

@Composable
fun RingScreen(state: RingService.RingState, onSnooze: () -> Unit, onDismiss: () -> Unit) {
    BackHandler { /* the alarm cannot be dismissed with Back */ }
    val ctx = LocalContext.current
    var missionActive by remember(state.startedAt) { mutableStateOf(false) }
    val now by rememberNowMillis(1000L)
    val zdt = remember(now) { Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault()) }
    val is24h = Fmt.is24h(ctx)
    val label = when {
        state.isTimer -> stringResource(R.string.timer_finished)
        !state.alarm?.label.isNullOrBlank() -> state.alarm!!.label
        else -> stringResource(R.string.alarm)
    }

    Box(Modifier.fillMaxSize().background(Night)) {
        AuroraBackground(Modifier.fillMaxSize())
        Column(
            Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(32.dp))
            Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.12f)) {
                Row(
                    Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        painterResource(if (state.isTimer) R.drawable.ic_hourglass else R.drawable.ic_alarm),
                        null, Modifier.size(18.dp), tint = Color.White,
                    )
                    Text(label, color = Color.White, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                }
            }
            Spacer(Modifier.height(16.dp))
            Row {
                Text(
                    Fmt.clock(zdt.hour, zdt.minute, is24h),
                    style = MaterialTheme.typography.displayLarge,
                    color = Color.White,
                    modifier = Modifier.alignByBaseline(),
                )
                Fmt.marker(zdt.hour, is24h)?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White.copy(alpha = 0.8f),
                        modifier = Modifier.alignByBaseline().padding(start = 8.dp),
                    )
                }
            }
            Text(Fmt.dateLine(zdt), style = MaterialTheme.typography.bodyLarge, color = Color.White.copy(alpha = 0.7f))

            Spacer(Modifier.weight(1f))
            AnimatedContent(
                targetState = missionActive,
                transitionSpec = { (fadeIn(tween(260)) + scaleIn(initialScale = 0.92f)) togetherWith fadeOut(tween(180)) },
                label = "mission",
            ) { active ->
                if (!active) {
                    PulsingRings(Modifier.size(280.dp), if (state.isTimer) R.drawable.ic_hourglass else R.drawable.ic_bell)
                } else {
                    when (state.mission) {
                        MISSION_MATH -> MathMission(onDone = onDismiss)
                        MISSION_SHAKE -> ShakeMission(onDone = onDismiss)
                        else -> LaunchedEffect(Unit) { onDismiss() }
                    }
                }
            }
            Spacer(Modifier.weight(1f))

            if (state.canSnooze) {
                SnoozePill(minutes = state.alarm?.snoozeMinutes ?: 0, onClick = onSnooze)
                Spacer(Modifier.height(16.dp))
            }
            if (missionActive) {
                TextButton(onClick = { missionActive = false }) {
                    Text(stringResource(R.string.back), color = Color.White.copy(alpha = 0.85f))
                }
            } else {
                SlideToStop(
                    text = stringResource(if (state.mission == MISSION_NONE) R.string.slide_to_stop else R.string.slide_to_mission),
                    onComplete = { if (state.mission == MISSION_NONE) onDismiss() else missionActive = true },
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

/** Slowly drifting colour blobs; cheap radial gradients, no blur. */
@Composable
private fun AuroraBackground(modifier: Modifier) {
    val t = rememberInfiniteTransition(label = "aurora")
    val p by t.animateFloat(0f, 1f, infiniteRepeatable(tween(16000, easing = LinearEasing)), label = "p")
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val a = p * 2f * PI.toFloat()
        val c1 = Offset(w * (0.3f + 0.15f * sin(a)), h * (0.25f + 0.08f * cos(a * 0.7f)))
        drawCircle(
            Brush.radialGradient(listOf(Color(0xFF4F5BFF).copy(alpha = 0.55f), Color.Transparent), center = c1, radius = w * 0.75f),
            radius = w * 0.75f, center = c1,
        )
        val c2 = Offset(w * (0.75f + 0.12f * cos(a * 0.9f)), h * (0.55f + 0.1f * sin(a * 1.1f)))
        drawCircle(
            Brush.radialGradient(listOf(Color(0xFFB06CFF).copy(alpha = 0.32f), Color.Transparent), center = c2, radius = w * 0.65f),
            radius = w * 0.65f, center = c2,
        )
        val c3 = Offset(w * (0.4f + 0.1f * sin(a * 0.6f + 1f)), h * 0.98f)
        drawCircle(
            Brush.radialGradient(listOf(Color(0xFFFF8E6B).copy(alpha = 0.38f), Color.Transparent), center = c3, radius = w * 0.85f),
            radius = w * 0.85f, center = c3,
        )
    }
}

@Composable
private fun PulsingRings(modifier: Modifier, iconRes: Int) {
    val t = rememberInfiniteTransition(label = "pulse")
    val phase by t.animateFloat(0f, 1f, infiniteRepeatable(tween(2600, easing = LinearEasing)), label = "phase")
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val maxR = size.minDimension / 2f
            for (i in 0 until 3) {
                val p = (phase + i / 3f) % 1f
                drawCircle(
                    Color.White,
                    radius = maxR * (0.36f + 0.64f * p),
                    alpha = (1f - p) * 0.35f,
                    style = Stroke(width = 2.dp.toPx()),
                )
            }
            drawCircle(Color.White.copy(alpha = 0.10f), radius = maxR * 0.36f)
        }
        Icon(painterResource(iconRes), null, Modifier.size(56.dp), tint = Color.White)
    }
}

@Composable
private fun SnoozePill(minutes: Int, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = Color.White.copy(alpha = 0.14f),
        modifier = Modifier.pressScale(interaction),
        interactionSource = interaction,
    ) {
        Row(
            Modifier.padding(horizontal = 28.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(painterResource(R.drawable.ic_snooze), null, Modifier.size(20.dp), tint = Color.White)
            Text(stringResource(R.string.snooze_minutes, minutes), color = Color.White, style = MaterialTheme.typography.titleMedium)
        }
    }
}

/** iOS-like "slide to stop" track; the thumb springs back unless dragged most of the way. */
@Composable
private fun SlideToStop(text: String, onComplete: () -> Unit) {
    val thumb = 64.dp
    val pad = 6.dp
    val view = LocalView.current
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .height(thumb + pad * 2)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.12f)),
    ) {
        val maxPx = with(LocalDensity.current) { (maxWidth - thumb - pad * 2).toPx() }
        var x by remember { mutableFloatStateOf(0f) }
        val progress = if (maxPx > 0f) (x / maxPx).coerceIn(0f, 1f) else 0f

        Text(
            text,
            Modifier
                .align(Alignment.Center)
                .padding(start = thumb)
                .alpha((1f - progress * 2f).coerceIn(0f, 1f)),
            color = Color.White.copy(alpha = 0.85f),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        Box(
            Modifier
                .offset { IntOffset(x.roundToInt(), 0) }
                .padding(pad)
                .size(thumb)
                .clip(CircleShape)
                .background(Color.White)
                .draggable(
                    orientation = Orientation.Horizontal,
                    state = rememberDraggableState { delta -> x = (x + delta).coerceIn(0f, maxPx) },
                    onDragStopped = {
                        if (maxPx > 0f && x >= maxPx * 0.7f) {
                            x = maxPx
                            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                            onComplete()
                            // Reset in case the screen stays (e.g. a mission starts).
                            kotlinx.coroutines.delay(600)
                            x = 0f
                        } else {
                            animate(x, 0f, animationSpec = spring(dampingRatio = 0.65f, stiffness = 500f)) { v, _ -> x = v }
                        }
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(R.drawable.ic_close), null, Modifier.size(26.dp), tint = Night)
        }
    }
}

// ---------------- Missions ----------------

private data class Problem(val text: String, val answer: Int)

private fun randomProblem(): Problem {
    val r = Random.Default
    return when (r.nextInt(3)) {
        0 -> {
            val a = r.nextInt(12, 60)
            val b = r.nextInt(12, 60)
            Problem("$a + $b", a + b)
        }
        1 -> {
            val a = r.nextInt(30, 99)
            val b = r.nextInt(10, a)
            Problem("$a − $b", a - b)
        }
        else -> {
            val a = r.nextInt(3, 13)
            val b = r.nextInt(3, 13)
            Problem("$a × $b", a * b)
        }
    }
}

private suspend fun shake(a: Animatable<Float, AnimationVector1D>) {
    a.animateTo(
        0f,
        keyframes {
            durationMillis = 420
            0f at 0
            -18f at 60
            16f at 130
            -10f at 200
            6f at 270
            -3f at 340
            0f at 420
        },
    )
}

@Composable
private fun MathMission(onDone: () -> Unit) {
    val problems = remember { List(3) { randomProblem() } }
    var index by remember { mutableIntStateOf(0) }
    var input by remember { mutableStateOf("") }
    val shakeX = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val view = LocalView.current
    val problem = problems[index.coerceIn(0, 2)]

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(3) { i ->
                Box(
                    Modifier.size(8.dp).clip(CircleShape)
                        .background(if (i < index) Peach else Color.White.copy(alpha = 0.3f)),
                )
            }
        }
        Spacer(Modifier.height(18.dp))
        Text(problem.text, style = MaterialTheme.typography.displaySmall, color = Color.White)
        Spacer(Modifier.height(4.dp))
        Text(
            input.ifEmpty { "?" },
            style = MaterialTheme.typography.headlineLarge,
            color = Peach,
            modifier = Modifier.offset { IntOffset(shakeX.value.roundToInt(), 0) },
        )
        Spacer(Modifier.height(20.dp))
        Keypad { key ->
            view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            when (key) {
                "⌫" -> input = input.dropLast(1)
                "✓" -> {
                    if (input.toIntOrNull() == problem.answer) {
                        input = ""
                        if (index + 1 >= 3) onDone() else index++
                    } else {
                        input = ""
                        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                        scope.launch { shake(shakeX) }
                    }
                }
                else -> if (input.length < 4) input += key
            }
        }
    }
}

@Composable
private fun Keypad(onKey: (String) -> Unit) {
    val rows = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("⌫", "0", "✓"))
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { key ->
                    val interaction = remember { MutableInteractionSource() }
                    val accent = key == "✓"
                    Surface(
                        onClick = { onKey(key) },
                        modifier = Modifier.size(68.dp).pressScale(interaction, 0.9f),
                        shape = CircleShape,
                        color = if (accent) Peach else Color.White.copy(alpha = 0.12f),
                        interactionSource = interaction,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (key == "⌫") {
                                Icon(painterResource(R.drawable.ic_backspace), null, Modifier.size(22.dp), tint = Color.White)
                            } else if (key == "✓") {
                                Icon(painterResource(R.drawable.ic_check), null, Modifier.size(24.dp), tint = Night)
                            } else {
                                Text(key, style = MaterialTheme.typography.headlineSmall, color = Color.White, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShakeMission(target: Int = 20, onDone: () -> Unit) {
    val ctx = LocalContext.current
    var count by remember { mutableIntStateOf(0) }
    var sensorMissing by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val sm = ctx.getSystemService(SensorManager::class.java)
        val sensor = sm?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (sm == null || sensor == null) {
            sensorMissing = true
            onDispose { }
        } else {
            var last = 0L
            val listener = object : SensorEventListener {
                override fun onSensorChanged(e: SensorEvent) {
                    val g = sqrt(e.values[0] * e.values[0] + e.values[1] * e.values[1] + e.values[2] * e.values[2]) - SensorManager.GRAVITY_EARTH
                    val now = System.currentTimeMillis()
                    if (g > 10f && now - last > 220) {
                        last = now
                        count++
                    }
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }
            sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
            onDispose { sm.unregisterListener(listener) }
        }
    }
    LaunchedEffect(count, sensorMissing) { if (count >= target || sensorMissing) onDone() }

    val progress by animateFloatAsState(count / target.toFloat(), spring(stiffness = 300f), label = "shakeProgress")
    val wobble by animateFloatAsState(if (count % 2 == 0) -8f else 8f, spring(dampingRatio = 0.4f), label = "wobble")

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(220.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val stroke = 10.dp.toPx()
                drawCircle(Color.White.copy(alpha = 0.15f), style = Stroke(stroke))
                drawArc(
                    Peach, startAngle = -90f, sweepAngle = 360f * progress, useCenter = false,
                    style = Stroke(stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round),
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    painterResource(R.drawable.ic_vibrate), null,
                    Modifier.size(44.dp).graphicsLayer { rotationZ = wobble },
                    tint = Color.White,
                )
                Spacer(Modifier.height(8.dp))
                Text("$count / $target", style = MaterialTheme.typography.headlineMedium, color = Color.White)
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.shake_hint), color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.bodyLarge)
    }
}
