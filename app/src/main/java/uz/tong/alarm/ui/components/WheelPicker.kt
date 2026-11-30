package uz.tong.alarm.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import uz.tong.alarm.util.Fmt
import java.util.Locale
import kotlin.math.abs

/**
 * iOS-style drum picker. Items fade, shrink and tilt as they move away from the center;
 * the list snaps to the nearest row and ticks with haptics.
 */
@Composable
fun WheelPicker(
    count: Int,
    selected: Int,
    onSelectedChange: (Int) -> Unit,
    label: (Int) -> String,
    modifier: Modifier = Modifier,
    infinite: Boolean = true,
    visibleRows: Int = 5,
    rowHeight: Dp = 56.dp,
    textStyle: TextStyle = MaterialTheme.typography.displaySmall,
    textColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    val half = visibleRows / 2
    val total = if (infinite) count * 1000 else count
    val startIndex = if (infinite) (total / 2 / count) * count + selected else selected
    val state = rememberLazyListState(initialFirstVisibleItemIndex = startIndex)
    val fling = rememberSnapFlingBehavior(lazyListState = state)
    val view = LocalView.current

    // Index of the row closest to the viewport center.
    val centerIndex by remember {
        derivedStateOf {
            val info = state.layoutInfo
            val center = (info.viewportStartOffset + info.viewportEndOffset) / 2
            info.visibleItemsInfo.minByOrNull { abs(it.offset + it.size / 2 - center) }?.index ?: startIndex
        }
    }

    LaunchedEffect(Unit) {
        snapshotFlow { centerIndex }
            .distinctUntilChanged()
            .drop(1)
            .collect { idx ->
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                onSelectedChange(idx % count)
            }
    }

    // Follow external changes of [selected] (e.g. preset buttons).
    LaunchedEffect(selected) {
        if (centerIndex % count != selected && !state.isScrollInProgress) {
            val base = centerIndex - centerIndex % count
            state.scrollToItem((base + selected).coerceIn(0, total - 1))
        }
    }

    Box(modifier.height(rowHeight * visibleRows)) {
        LazyColumn(
            state = state,
            flingBehavior = fling,
            contentPadding = PaddingValues(vertical = rowHeight * half),
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            items(count = total) { index ->
                Box(
                    Modifier
                        .height(rowHeight)
                        .fillMaxWidth()
                        .graphicsLayer {
                            val info = state.layoutInfo
                            val center = (info.viewportStartOffset + info.viewportEndOffset) / 2f
                            val item = info.visibleItemsInfo.firstOrNull { it.index == index }
                            val dist = if (item == null) 1f
                            else ((item.offset + item.size / 2f) - center) / (rowHeight.toPx() * half)
                            val d = dist.coerceIn(-1f, 1f)
                            val a = abs(d)
                            alpha = 1f - 0.7f * a
                            val s = 1f - 0.2f * a
                            scaleX = s
                            scaleY = s
                            rotationX = -d * 40f
                            cameraDistance = 14f * density
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        label(index % count),
                        style = textStyle,
                        color = textColor,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/** Hour : minute (and AM/PM) wheels with a highlight band behind the selected row. */
@Composable
fun TimeWheel(
    hour: Int,
    minute: Int,
    is24h: Boolean,
    onChange: (hour: Int, minute: Int) -> Unit,
    modifier: Modifier = Modifier,
    rowHeight: Dp = 60.dp,
) {
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .fillMaxWidth(0.92f)
                .height(rowHeight)
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (is24h) {
                WheelPicker(
                    count = 24,
                    selected = hour,
                    onSelectedChange = { onChange(it, minute) },
                    label = { String.format(Locale.ROOT, "%02d", it) },
                    modifier = Modifier.width(104.dp),
                    rowHeight = rowHeight,
                )
            } else {
                WheelPicker(
                    count = 12,
                    selected = hour % 12,
                    onSelectedChange = { h -> onChange(h + if (hour >= 12) 12 else 0, minute) },
                    label = { if (it == 0) "12" else it.toString() },
                    modifier = Modifier.width(104.dp),
                    rowHeight = rowHeight,
                )
            }
            Text(
                ":",
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(bottom = 6.dp),
            )
            WheelPicker(
                count = 60,
                selected = minute,
                onSelectedChange = { onChange(hour, it) },
                label = { String.format(Locale.ROOT, "%02d", it) },
                modifier = Modifier.width(104.dp),
                rowHeight = rowHeight,
            )
            if (!is24h) {
                Spacer(Modifier.width(8.dp))
                WheelPicker(
                    count = 2,
                    selected = if (hour >= 12) 1 else 0,
                    onSelectedChange = { pm -> onChange(hour % 12 + if (pm == 1) 12 else 0, minute) },
                    label = { Fmt.marker(if (it == 0) 0 else 12, false) ?: "" },
                    modifier = Modifier.width(72.dp),
                    infinite = false,
                    rowHeight = rowHeight,
                    textStyle = MaterialTheme.typography.titleLarge,
                )
            }
        }
    }
}

/** Hours / minutes / seconds wheels for the timer. */
@Composable
fun DurationWheel(
    hours: Int,
    minutes: Int,
    seconds: Int,
    onChange: (Int, Int, Int) -> Unit,
    labels: Triple<String, String, String>,
    modifier: Modifier = Modifier,
    rowHeight: Dp = 56.dp,
) {
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .fillMaxWidth(0.92f)
                .height(rowHeight)
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            DurationColumn(24, hours, { onChange(it, minutes, seconds) }, labels.first, rowHeight)
            DurationColumn(60, minutes, { onChange(hours, it, seconds) }, labels.second, rowHeight)
            DurationColumn(60, seconds, { onChange(hours, minutes, it) }, labels.third, rowHeight)
        }
    }
}

@Composable
private fun DurationColumn(count: Int, value: Int, onChange: (Int) -> Unit, unit: String, rowHeight: Dp) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        WheelPicker(
            count = count,
            selected = value,
            onSelectedChange = onChange,
            label = { String.format(Locale.ROOT, "%02d", it) },
            modifier = Modifier.width(72.dp),
            rowHeight = rowHeight,
            textStyle = MaterialTheme.typography.displaySmall,
        )
        Text(
            unit,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(end = 10.dp, top = 10.dp),
        )
    }
}
