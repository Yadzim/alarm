package uz.tong.alarm.ui.settings

import android.os.Build
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import uz.tong.alarm.R
import uz.tong.alarm.data.Prefs
import uz.tong.alarm.ui.components.ChipRow
import uz.tong.alarm.ui.components.RowDivider
import uz.tong.alarm.ui.components.SectionCard
import uz.tong.alarm.ui.components.SectionTitle
import uz.tong.alarm.ui.components.SegmentedControl
import uz.tong.alarm.ui.components.SettingRow
import uz.tong.alarm.ui.components.TongSwitch
import uz.tong.alarm.ui.components.TopBarButton

@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val theme by Prefs.theme.collectAsState()
    val dynamic by Prefs.dynamicColor.collectAsState()
    val timeFormat by Prefs.timeFormat.collectAsState()
    val silence by Prefs.silenceAfter.collectAsState()
    val snooze by Prefs.defaultSnooze.collectAsState()
    val autoSnooze by Prefs.maxAutoSnooze.collectAsState()
    val volumeKeys by Prefs.volumeKeys.collectAsState()
    val volume by Prefs.alarmVolume.collectAsState()

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                TopBarButton(R.drawable.ic_arrow_back, stringResource(R.string.back), onBack)
                Text(
                    stringResource(R.string.settings),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.size(44.dp))
            }
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
                SectionTitle(stringResource(R.string.appearance), Modifier.padding(start = 4.dp))
                SectionCard {
                    Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
                        Text(stringResource(R.string.theme), style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(12.dp))
                        SegmentedControl(
                            options = listOf(stringResource(R.string.theme_system), stringResource(R.string.theme_light), stringResource(R.string.theme_dark)),
                            selected = theme,
                            onSelect = Prefs::setTheme,
                        )
                    }
                    if (Build.VERSION.SDK_INT >= 31) {
                        RowDivider()
                        SettingRow(title = stringResource(R.string.dynamic_color), subtitle = stringResource(R.string.dynamic_color_desc)) {
                            TongSwitch(dynamic, Prefs::setDynamicColor)
                        }
                    }
                }

                SectionTitle(stringResource(R.string.time_format), Modifier.padding(start = 4.dp))
                SectionCard {
                    Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
                        SegmentedControl(
                            options = listOf(stringResource(R.string.format_system), stringResource(R.string.format_12), stringResource(R.string.format_24)),
                            selected = timeFormat,
                            onSelect = Prefs::setTimeFormat,
                        )
                    }
                }

                SectionTitle(stringResource(R.string.alarm_settings), Modifier.padding(start = 4.dp))
                SectionCard {
                    val silenceOptions = listOf(1, 5, 10, 15, 30)
                    OptionGroup(
                        title = stringResource(R.string.silence_after),
                        options = silenceOptions.map { stringResource(R.string.minutes_short, it) },
                        selected = silenceOptions.indexOf(silence),
                        onSelect = { Prefs.setSilenceAfter(silenceOptions[it]) },
                    )
                    RowDivider()
                    val snoozeOptions = listOf(5, 10, 15, 20, 30)
                    OptionGroup(
                        title = stringResource(R.string.default_snooze),
                        options = snoozeOptions.map { stringResource(R.string.minutes_short, it) },
                        selected = snoozeOptions.indexOf(snooze),
                        onSelect = { Prefs.setDefaultSnooze(snoozeOptions[it]) },
                    )
                    RowDivider()
                    val autoOptions = listOf(0, 1, 3, 5)
                    OptionGroup(
                        title = stringResource(R.string.auto_snooze_max),
                        subtitle = stringResource(R.string.auto_snooze_desc),
                        options = autoOptions.map { if (it == 0) stringResource(R.string.off) else stringResource(R.string.times_short, it) },
                        selected = autoOptions.indexOf(autoSnooze),
                        onSelect = { Prefs.setMaxAutoSnooze(autoOptions[it]) },
                    )
                    RowDivider()
                    Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
                        Text(stringResource(R.string.volume_keys), style = MaterialTheme.typography.titleMedium)
                        Text(
                            stringResource(R.string.volume_keys_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 2.dp, bottom = 12.dp),
                        )
                        SegmentedControl(
                            options = listOf(stringResource(R.string.volume_none), stringResource(R.string.snooze), stringResource(R.string.stop)),
                            selected = volumeKeys,
                            onSelect = Prefs::setVolumeKeys,
                        )
                    }
                    RowDivider()
                    val volumeOptions = listOf(0, 50, 75, 100)
                    OptionGroup(
                        title = stringResource(R.string.alarm_volume),
                        subtitle = stringResource(R.string.alarm_volume_desc),
                        options = volumeOptions.map { if (it == 0) stringResource(R.string.volume_system) else stringResource(R.string.percent, it) },
                        selected = volumeOptions.indexOf(volume),
                        onSelect = { Prefs.setAlarmVolume(volumeOptions[it]) },
                    )
                }

                SectionTitle(stringResource(R.string.about), Modifier.padding(start = 4.dp))
                SectionCard {
                    SettingRow(title = stringResource(R.string.app_name), subtitle = stringResource(R.string.version, "1.0.2"))
                    RowDivider()
                    SettingRow(title = stringResource(R.string.about_title), subtitle = stringResource(R.string.about_text))
                }
                Spacer(Modifier.height(40.dp))
            }
        }
    }
}

@Composable
private fun OptionGroup(title: String, options: List<String>, selected: Int, onSelect: (Int) -> Unit, subtitle: String? = null) {
    Column(Modifier.padding(vertical = 16.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(horizontal = 20.dp))
        if (subtitle != null) {
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 2.dp),
            )
        }
        Spacer(Modifier.height(10.dp))
        ChipRow(options = options, selected = selected, onSelect = onSelect)
    }
}
