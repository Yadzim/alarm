package uz.tong.alarm.ui.stopwatch

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.tong.alarm.R
import uz.tong.alarm.data.StopwatchStore
import uz.tong.alarm.ui.components.RoundIconButton
import uz.tong.alarm.ui.components.RowDivider
import uz.tong.alarm.ui.components.ScreenHeader
import uz.tong.alarm.ui.components.rememberFrameMillis
import uz.tong.alarm.ui.theme.TABULAR_DIGITS
import uz.tong.alarm.util.Fmt

@Composable
fun StopwatchScreen(bottomPadding: Dp) {
    val startAt by StopwatchStore.startAt.collectAsState()
    val pausedElapsed by StopwatchStore.pausedElapsed.collectAsState()
    val laps by StopwatchStore.laps.collectAsState()
    val running = startAt != 0L
    val frame by rememberFrameMillis(active = running)
    val elapsed = if (running) (frame - startAt).coerceAtLeast(0L) else pausedElapsed
    val hasTime = elapsed > 0L || laps.isNotEmpty()
    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    val lapDurations = laps.mapIndexed { i, t -> t - (if (i == 0) 0L else laps[i - 1]) }
    val best = if (lapDurations.size >= 2) lapDurations.minOrNull() else null
    val worst = if (lapDurations.size >= 2) lapDurations.maxOrNull() else null

    Column(Modifier.fillMaxSize().padding(top = topInset + 8.dp)) {
        ScreenHeader(stringResource(R.string.stopwatch))
        Spacer(Modifier.height(if (laps.isEmpty()) 64.dp else 24.dp))
        Text(
            Fmt.elapsed(elapsed),
            style = MaterialTheme.typography.displayLarge.copy(fontSize = 72.sp, lineHeight = 80.sp, fontFeatureSettings = TABULAR_DIGITS),
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
        )
        AnimatedVisibility(visible = laps.isNotEmpty()) {
            Text(
                stringResource(R.string.lap_n, laps.size + 1) + "  ·  " + Fmt.elapsed(elapsed - (laps.lastOrNull() ?: 0L)),
                style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = TABULAR_DIGITS),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
        }
        Spacer(Modifier.height(if (laps.isEmpty()) 56.dp else 28.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(28.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RoundIconButton(
                icon = painterResource(if (running) R.drawable.ic_flag else R.drawable.ic_reset),
                contentDescription = stringResource(if (running) R.string.lap else R.string.reset),
                onClick = { if (running) StopwatchStore.lap() else StopwatchStore.reset() },
                size = 68.dp,
                enabled = hasTime,
            )
            RoundIconButton(
                icon = painterResource(if (running) R.drawable.ic_pause else R.drawable.ic_play),
                contentDescription = stringResource(if (running) R.string.pause else R.string.start),
                onClick = { if (running) StopwatchStore.pause() else StopwatchStore.start() },
                size = 88.dp,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            )
        }
        Spacer(Modifier.height(24.dp))
        if (laps.isNotEmpty()) {
            Surface(
                Modifier.fillMaxWidth().weight(1f).padding(horizontal = 20.dp),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainer,
            ) {
                LazyColumn(contentPadding = PaddingValues(vertical = 8.dp, horizontal = 4.dp)) {
                    itemsIndexed(laps.asReversed(), key = { i, _ -> laps.size - i }) { i, total ->
                        val index = laps.size - 1 - i
                        val lap = lapDurations[index]
                        val color = when {
                            best != null && lap == best -> MaterialTheme.colorScheme.primary
                            worst != null && lap == worst -> MaterialTheme.colorScheme.error
                            else -> MaterialTheme.colorScheme.onSurface
                        }
                        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                stringResource(R.string.lap_n, index + 1),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                Fmt.elapsed(lap),
                                style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = TABULAR_DIGITS),
                                fontWeight = FontWeight.Medium,
                                color = color,
                                modifier = Modifier.weight(1f),
                                textAlign = TextAlign.End,
                            )
                            Text(
                                Fmt.elapsed(total),
                                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = TABULAR_DIGITS),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                                textAlign = TextAlign.End,
                            )
                        }
                        if (i < laps.size - 1) RowDivider()
                    }
                }
            }
            Spacer(Modifier.height(bottomPadding + 8.dp))
        } else {
            Spacer(Modifier.weight(1f))
        }
    }
}
