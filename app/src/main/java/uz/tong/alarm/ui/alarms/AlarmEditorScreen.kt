package uz.tong.alarm.ui.alarms

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.IntentCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import uz.tong.alarm.R
import uz.tong.alarm.data.Alarm
import uz.tong.alarm.data.AlarmStore
import uz.tong.alarm.data.DAYS_ALL
import uz.tong.alarm.data.DAYS_NONE
import uz.tong.alarm.data.DAYS_WEEKDAYS
import uz.tong.alarm.data.DAYS_WEEKEND
import uz.tong.alarm.data.Prefs
import uz.tong.alarm.ui.components.ChipRow
import uz.tong.alarm.ui.components.PillChip
import uz.tong.alarm.ui.components.RowDivider
import uz.tong.alarm.ui.components.SectionCard
import uz.tong.alarm.ui.components.SettingRow
import uz.tong.alarm.ui.components.TimeWheel
import uz.tong.alarm.ui.components.TongSwitch
import uz.tong.alarm.ui.components.TopBarButton
import uz.tong.alarm.ui.components.pressScale
import uz.tong.alarm.ui.components.rememberNowMillis
import uz.tong.alarm.util.Fmt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmEditorScreen(
    initial: Alarm,
    isNew: Boolean,
    onClose: () -> Unit,
    onSaved: (Alarm) -> Unit,
    onDeleted: () -> Unit,
) {
    val ctx = LocalContext.current
    var draft by remember(initial.id) { mutableStateOf(initial) }
    val is24h = Fmt.is24h(ctx)
    val now by rememberNowMillis(30_000L)
    val preview = remember(draft.hour, draft.minute, draft.days, now) {
        draft.copy(enabled = true, snoozedUntil = 0L, skipNext = 0L).nextTrigger()
    }
    val previewText = preview?.let {
        stringResource(R.string.rings_on, Fmt.dayLabel(ctx, it), Fmt.untilText(ctx, it.toInstant().toEpochMilli(), now))
    } ?: ""
    var showSoundSheet by remember { mutableStateOf(false) }
    val soundPickerTitle = stringResource(R.string.sound)
    val soundName by produceState(initialValue = "", draft.soundUri) {
        value = withContext(Dispatchers.IO) { soundTitle(ctx, draft.soundUri) }
    }

    val ringtonePicker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val uri = res.data?.let { IntentCompat.getParcelableExtra(it, RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java) }
            draft = draft.copy(soundUri = uri?.toString())
        }
    }
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching { ctx.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            draft = draft.copy(soundUri = uri.toString())
        }
    }
    val notifPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    fun save() {
        if (Build.VERSION.SDK_INT >= 33 &&
            ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED &&
            !Prefs.notifAsked.value
        ) {
            Prefs.setNotifAsked(true)
            notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        val a = draft.copy(enabled = true, snoozedUntil = 0L, skipNext = 0L, label = draft.label.trim())
        AlarmStore.save(a)
        onSaved(a)
    }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().systemBarsPadding().imePadding()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TopBarButton(R.drawable.ic_close, stringResource(R.string.cancel), onClose)
                Text(
                    stringResource(if (isNew) R.string.new_alarm else R.string.edit_alarm),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                )
                SaveButton(onClick = ::save)
            }

            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            ) {
                SectionCard {
                    TimeWheel(
                        hour = draft.hour,
                        minute = draft.minute,
                        is24h = is24h,
                        onChange = { h, m -> draft = draft.copy(hour = h, minute = m) },
                        modifier = Modifier.padding(top = 12.dp),
                    )
                    AnimatedContent(
                        targetState = previewText,
                        transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(120)) },
                        label = "preview",
                    ) {
                        Text(
                            it,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.fillMaxWidth().padding(bottom = 18.dp, top = 4.dp),
                            textAlign = TextAlign.Center,
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))
                SectionCard {
                    Column(Modifier.padding(horizontal = 16.dp, vertical = 18.dp)) {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(stringResource(R.string.repeat), style = MaterialTheme.typography.titleMedium)
                            Text(Fmt.repeatSummary(ctx, draft.days), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                        }
                        Spacer(Modifier.height(14.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Fmt.weekOrder().forEach { d ->
                                DayToggle(Fmt.dayShort(d), draft.hasDay(d)) { draft = draft.toggleDay(d) }
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                DAYS_ALL to R.string.repeat_every_day,
                                DAYS_WEEKDAYS to R.string.repeat_weekdays,
                                DAYS_WEEKEND to R.string.repeat_weekend,
                            ).forEach { (mask, res) ->
                                PillChip(
                                    text = stringResource(res),
                                    selected = draft.days == mask,
                                    onClick = { draft = draft.copy(days = if (draft.days == mask) DAYS_NONE else mask) },
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                SectionCard {
                    Row(Modifier.padding(horizontal = 20.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(painterResource(R.drawable.ic_flag), null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(16.dp))
                        BasicTextField(
                            value = draft.label,
                            onValueChange = { if (it.length <= 40) draft = draft.copy(label = it) },
                            modifier = Modifier.weight(1f),
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                            singleLine = true,
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                            decorationBox = { inner ->
                                Box {
                                    if (draft.label.isEmpty()) {
                                        Text(
                                            stringResource(R.string.label_hint),
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    inner()
                                }
                            },
                        )
                    }
                    RowDivider(startIndent = 58.dp)
                    SettingRow(
                        title = stringResource(R.string.sound),
                        subtitle = soundName,
                        icon = painterResource(R.drawable.ic_music),
                        onClick = { showSoundSheet = true },
                    ) {
                        Icon(painterResource(R.drawable.ic_chevron_right), null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    RowDivider(startIndent = 58.dp)
                    SettingRow(title = stringResource(R.string.vibration), icon = painterResource(R.drawable.ic_vibrate)) {
                        TongSwitch(draft.vibrate, { draft = draft.copy(vibrate = it) })
                    }
                    RowDivider(startIndent = 58.dp)
                    SettingRow(
                        title = stringResource(R.string.crescendo),
                        subtitle = stringResource(R.string.crescendo_desc),
                        icon = painterResource(R.drawable.ic_volume),
                    ) {
                        TongSwitch(draft.crescendo, { draft = draft.copy(crescendo = it) })
                    }
                }

                Spacer(Modifier.height(14.dp))
                SectionCard {
                    Column(Modifier.padding(vertical = 16.dp)) {
                        Text(stringResource(R.string.snooze), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(horizontal = 20.dp))
                        Spacer(Modifier.height(10.dp))
                        val snoozeOptions = listOf(0, 5, 10, 15, 20, 30)
                        ChipRow(
                            options = snoozeOptions.map { if (it == 0) stringResource(R.string.off) else stringResource(R.string.minutes_short, it) },
                            selected = snoozeOptions.indexOf(draft.snoozeMinutes).coerceAtLeast(0),
                            onSelect = { draft = draft.copy(snoozeMinutes = snoozeOptions[it]) },
                        )
                    }
                    RowDivider()
                    Column(Modifier.padding(vertical = 16.dp)) {
                        Text(stringResource(R.string.mission), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(horizontal = 20.dp))
                        Text(
                            stringResource(R.string.mission_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 2.dp),
                        )
                        Spacer(Modifier.height(10.dp))
                        ChipRow(
                            options = listOf(stringResource(R.string.mission_none), stringResource(R.string.mission_math), stringResource(R.string.mission_shake)),
                            selected = draft.mission,
                            onSelect = { draft = draft.copy(mission = it) },
                        )
                    }
                }

                if (!isNew) {
                    Spacer(Modifier.height(20.dp))
                    TextButton(
                        onClick = {
                            AlarmStore.delete(initial.id)
                            onDeleted()
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(painterResource(R.drawable.ic_trash), null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.delete_alarm), color = MaterialTheme.colorScheme.error)
                    }
                }
                Spacer(Modifier.height(40.dp))
            }
        }
    }

    if (showSoundSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSoundSheet = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Column(Modifier.padding(bottom = 32.dp)) {
                Text(
                    stringResource(R.string.sound),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                )
                SettingRow(
                    title = stringResource(R.string.default_sound),
                    icon = painterResource(R.drawable.ic_bell),
                    onClick = {
                        draft = draft.copy(soundUri = null)
                        showSoundSheet = false
                    },
                ) {
                    if (draft.soundUri == null) Icon(painterResource(R.drawable.ic_check), null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
                }
                SettingRow(
                    title = stringResource(R.string.system_sounds),
                    icon = painterResource(R.drawable.ic_music),
                    onClick = {
                        showSoundSheet = false
                        val existing = draft.soundUri?.let(Uri::parse) ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                        ringtonePicker.launch(
                            Intent(RingtoneManager.ACTION_RINGTONE_PICKER)
                                .putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                                .putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, soundPickerTitle)
                                .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                                .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                                .putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, existing),
                        )
                    },
                ) {
                    Icon(painterResource(R.drawable.ic_chevron_right), null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                SettingRow(
                    title = stringResource(R.string.pick_file),
                    icon = painterResource(R.drawable.ic_search),
                    onClick = {
                        showSoundSheet = false
                        filePicker.launch(arrayOf("audio/*"))
                    },
                ) {
                    Icon(painterResource(R.drawable.ic_chevron_right), null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun SaveButton(onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        modifier = Modifier.size(44.dp).pressScale(interaction, 0.88f),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primary,
        interactionSource = interaction,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(painterResource(R.drawable.ic_check), stringResource(R.string.save), Modifier.size(22.dp), tint = MaterialTheme.colorScheme.onPrimary)
        }
    }
}

@Composable
private fun DayToggle(text: String, on: Boolean, onClick: () -> Unit) {
    val bg by animateColorAsState(
        if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
        tween(180), label = "dayBg",
    )
    val fg by animateColorAsState(
        if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        tween(180), label = "dayFg",
    )
    val interaction = remember { MutableInteractionSource() }
    Box(
        Modifier
            .size(38.dp)
            .pressScale(interaction, 0.85f)
            .clip(CircleShape)
            .background(bg)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, color = fg)
    }
}

private fun soundTitle(ctx: Context, uri: String?): String {
    if (uri == null) return ctx.getString(R.string.default_sound)
    val u = runCatching { Uri.parse(uri) }.getOrNull() ?: return ctx.getString(R.string.custom_sound)
    runCatching {
        ctx.contentResolver.query(u, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val name = c.getString(0)
                if (!name.isNullOrBlank()) return name.substringBeforeLast('.')
            }
        }
    }
    return runCatching { RingtoneManager.getRingtone(ctx, u)?.getTitle(ctx) }.getOrNull()
        ?.takeIf { it.isNotBlank() } ?: ctx.getString(R.string.custom_sound)
}
