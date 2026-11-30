package uz.tong.alarm.ui.clock

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.tong.alarm.R
import uz.tong.alarm.data.Cities
import uz.tong.alarm.data.City
import uz.tong.alarm.data.WorldClockStore
import uz.tong.alarm.ui.components.RowDivider
import uz.tong.alarm.ui.components.ScreenHeader
import uz.tong.alarm.ui.components.SectionTitle
import uz.tong.alarm.ui.components.SwipeToDelete
import uz.tong.alarm.ui.components.TopBarButton
import uz.tong.alarm.ui.components.rememberFrameMillis
import uz.tong.alarm.ui.components.rememberNowMillis
import uz.tong.alarm.util.Fmt
import java.time.Instant
import java.time.ZoneId
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ClockScreen(bottomPadding: Dp) {
    val ctx = LocalContext.current
    val cities by WorldClockStore.cities.collectAsState()
    val now by rememberNowMillis(1000L)
    val zdt = remember(now) { Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault()) }
    val is24h = Fmt.is24h(ctx)
    var showPicker by remember { mutableStateOf(false) }
    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = topInset + 8.dp, bottom = bottomPadding + 24.dp),
    ) {
        item(key = "header") { ScreenHeader(stringResource(R.string.clock)) }
        item(key = "clock") {
            Column(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                AnalogClock(Modifier.size(224.dp))
                Spacer(Modifier.height(24.dp))
                Row {
                    AnimatedContent(
                        targetState = Fmt.clock(zdt.hour, zdt.minute, is24h),
                        transitionSpec = {
                            (fadeIn(tween(300)) + slideInVertically { it / 3 }) togetherWith (fadeOut(tween(200)) + slideOutVertically { -it / 3 })
                        },
                        label = "digital",
                    ) {
                        Text(it, style = MaterialTheme.typography.displayLarge.copy(fontSize = 72.sp, lineHeight = 80.sp), modifier = Modifier.alignByBaseline())
                    }
                    Fmt.marker(zdt.hour, is24h)?.let {
                        Text(it, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.alignByBaseline().padding(start = 8.dp))
                    }
                }
                Text(Fmt.dateLine(zdt), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item(key = "world-header") {
            Row(Modifier.fillMaxWidth().padding(end = 16.dp), verticalAlignment = Alignment.Bottom) {
                SectionTitle(stringResource(R.string.world_clock), Modifier.weight(1f))
                TopBarButton(R.drawable.ic_plus, stringResource(R.string.add_city), { showPicker = true })
            }
        }
        if (cities.isEmpty()) {
            item(key = "empty") {
                Text(
                    stringResource(R.string.no_cities),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                )
            }
        }
        items(cities, key = { it.zoneId + "|" + it.name }) { city ->
            WorldClockRow(city, zdt, is24h, Modifier.animateItem()) { WorldClockStore.remove(city) }
        }
    }

    if (showPicker) {
        CityPicker(onDismiss = { showPicker = false }, onPick = {
            WorldClockStore.add(it)
            showPicker = false
        })
    }
}

/** Minimal analog face with a smoothly sweeping second hand. */
@Composable
private fun AnalogClock(modifier: Modifier) {
    val frame by rememberFrameMillis(active = true)
    val offsetMs = remember { ZoneId.systemDefault().rules.getOffset(Instant.now()).totalSeconds * 1000L }
    val face = MaterialTheme.colorScheme.surfaceContainer
    val tick = MaterialTheme.colorScheme.onSurfaceVariant
    val hand = MaterialTheme.colorScheme.onSurface
    val accent = MaterialTheme.colorScheme.primary

    Canvas(modifier) {
        val dayMs = (frame + offsetMs).mod(86_400_000L)
        val secOfDay = dayMs / 1000f
        val r = size.minDimension / 2f
        val c = center
        drawCircle(face, r)
        for (i in 0 until 60) {
            val major = i % 5 == 0
            val len = if (major) r * 0.10f else r * 0.04f
            val a = Math.toRadians(i * 6.0 - 90.0)
            val outer = r * 0.9f
            val p1 = Offset(c.x + (outer - len) * cos(a).toFloat(), c.y + (outer - len) * sin(a).toFloat())
            val p2 = Offset(c.x + outer * cos(a).toFloat(), c.y + outer * sin(a).toFloat())
            drawLine(tick.copy(alpha = if (major) 0.9f else 0.3f), p1, p2, strokeWidth = (if (major) 2.5.dp else 1.2.dp).toPx(), cap = StrokeCap.Round)
        }
        fun hand(length: Float, deg: Float, color: Color, width: Dp, tail: Float = 0f) {
            val a = Math.toRadians(deg - 90.0)
            val end = Offset(c.x + length * cos(a).toFloat(), c.y + length * sin(a).toFloat())
            val start = Offset(c.x - tail * cos(a).toFloat(), c.y - tail * sin(a).toFloat())
            drawLine(color, start, end, strokeWidth = width.toPx(), cap = StrokeCap.Round)
        }
        hand(r * 0.5f, (secOfDay / 3600f) * 30f, hand, 6.dp)
        hand(r * 0.72f, ((secOfDay / 60f) % 60f) * 6f, hand, 4.dp)
        hand(r * 0.8f, (secOfDay % 60f) * 6f, accent, 2.dp, tail = r * 0.14f)
        drawCircle(accent, 5.dp.toPx(), c)
        drawCircle(face, 2.dp.toPx(), c)
    }
}

@Composable
private fun WorldClockRow(city: City, now: java.time.ZonedDateTime, is24h: Boolean, modifier: Modifier, onDelete: () -> Unit) {
    val ctx = LocalContext.current
    val zone = remember(city.zoneId) { runCatching { ZoneId.of(city.zoneId) }.getOrDefault(ZoneId.systemDefault()) }
    val there = now.withZoneSameInstant(zone)
    SwipeToDelete(onDelete = onDelete, modifier = modifier.padding(horizontal = 20.dp, vertical = 5.dp), shape = MaterialTheme.shapes.medium) {
        Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.padding(horizontal = 20.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(city.name, style = MaterialTheme.typography.titleMedium)
                    Text(Fmt.zoneOffsetText(ctx, zone, now), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row {
                    Text(
                        Fmt.clock(there.hour, there.minute, is24h),
                        style = MaterialTheme.typography.displaySmall.copy(fontSize = 34.sp, lineHeight = 40.sp),
                        modifier = Modifier.alignByBaseline(),
                    )
                    Fmt.marker(there.hour, is24h)?.let {
                        Text(it, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.alignByBaseline().padding(start = 4.dp))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CityPicker(onDismiss: () -> Unit, onPick: (City) -> Unit) {
    val ctx = LocalContext.current
    var query by remember { mutableStateOf("") }
    val is24h = Fmt.is24h(ctx)
    val now = remember { java.time.ZonedDateTime.now() }
    val filtered = remember(query) {
        val q = query.trim()
        if (q.isEmpty()) Cities.all else Cities.all.filter { it.name.contains(q, ignoreCase = true) || it.zoneId.contains(q, ignoreCase = true) }
    }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surfaceContainer) {
        Column(Modifier.fillMaxHeight(0.9f)) {
            Text(stringResource(R.string.add_city), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp))
            Surface(
                Modifier.padding(horizontal = 20.dp, vertical = 12.dp).fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(painterResource(R.drawable.ic_search), null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(12.dp))
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        modifier = Modifier.weight(1f),
                        decorationBox = { inner ->
                            Box {
                                if (query.isEmpty()) Text(stringResource(R.string.search_city), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                inner()
                            }
                        },
                    )
                }
            }
            LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = 32.dp)) {
                items(filtered, key = { it.zoneId + "|" + it.name }) { city ->
                    val zone = runCatching { ZoneId.of(city.zoneId) }.getOrDefault(ZoneId.systemDefault())
                    val there = now.withZoneSameInstant(zone)
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(onClick = { onPick(city) }, color = Color.Transparent, modifier = Modifier.fillMaxWidth()) {
                            Row(Modifier.padding(horizontal = 20.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(city.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                                    Text(Fmt.zoneOffsetText(ctx, zone, now), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(Fmt.clock(there.hour, there.minute, is24h) + (Fmt.marker(there.hour, is24h)?.let { " $it" } ?: ""), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    RowDivider()
                }
            }
        }
    }
}

@Suppress("unused")
private val arrangementKeep = Arrangement.Center
