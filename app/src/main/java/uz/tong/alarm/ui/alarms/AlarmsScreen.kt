package uz.tong.alarm.ui.alarms

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.launch
import uz.tong.alarm.AppState
import uz.tong.alarm.R
import uz.tong.alarm.alarm.AlarmScheduler
import uz.tong.alarm.data.Alarm
import uz.tong.alarm.data.AlarmStore
import uz.tong.alarm.data.Prefs
import uz.tong.alarm.ui.components.EmptyState
import uz.tong.alarm.ui.components.PillChip
import uz.tong.alarm.ui.components.SwipeToDelete
import uz.tong.alarm.ui.components.TongSwitch
import uz.tong.alarm.ui.components.TopBarButton
import uz.tong.alarm.ui.components.rememberNowMillis
import uz.tong.alarm.util.Fmt
import java.time.ZonedDateTime

@Composable
fun AlarmsScreen(
    onEdit: (Alarm) -> Unit,
    onOpenSettings: () -> Unit,
    snackbar: SnackbarHostState,
    bottomPadding: Dp,
) {
    val ctx = LocalContext.current
    val res = LocalResources.current
    val alarms by AlarmStore.alarms.collectAsState()
    val now by rememberNowMillis(30_000L)
    val scope = rememberCoroutineScope()
    val nextAt = remember(alarms, now) { AlarmStore.nextTriggerMillis() }
    val subtitle = when {
        alarms.isEmpty() -> stringResource(R.string.no_alarms_subtitle)
        nextAt == null -> stringResource(R.string.all_alarms_off)
        else -> stringResource(R.string.next_alarm_in, Fmt.untilText(ctx, nextAt, now))
    }
    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    fun announce(alarm: Alarm) {
        val at = alarm.nextTriggerMillis() ?: return
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            snackbar.showSnackbar(res.getString(R.string.rings_in, Fmt.untilText(ctx, at)), duration = SnackbarDuration.Short)
        }
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = topInset + 8.dp, bottom = bottomPadding + 96.dp),
    ) {
        item(key = "header") {
            Row(
                Modifier.fillMaxWidth().padding(start = 24.dp, end = 16.dp, top = 12.dp, bottom = 8.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.alarms), style = MaterialTheme.typography.headlineLarge)
                    AnimatedContent(
                        targetState = subtitle,
                        transitionSpec = {
                            (fadeIn(tween(250)) + slideInVertically { it / 2 }) togetherWith (fadeOut(tween(150)) + slideOutVertically { -it / 2 })
                        },
                        label = "subtitle",
                    ) {
                        Text(
                            it,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
                TopBarButton(R.drawable.ic_tune, stringResource(R.string.settings), onOpenSettings)
            }
        }
        item(key = "permissions") { PermissionBanner() }
        item(key = "quick") {
            QuickAlarmRow { minutes ->
                val t = ZonedDateTime.now().plusMinutes(minutes.toLong())
                val alarm = Alarm(
                    id = AlarmStore.nextId(),
                    hour = t.hour,
                    minute = t.minute,
                    label = res.getString(R.string.quick_alarm),
                    snoozeMinutes = Prefs.defaultSnooze.value,
                )
                AlarmStore.save(alarm)
                announce(alarm)
            }
        }
        if (alarms.isEmpty()) {
            item(key = "empty") {
                EmptyState(R.drawable.ic_alarm, stringResource(R.string.no_alarms_title), stringResource(R.string.no_alarms_text))
            }
        }
        items(alarms, key = { it.id }) { alarm ->
            AlarmCard(
                alarm = alarm,
                now = now,
                modifier = Modifier.animateItem(),
                onClick = { onEdit(alarm) },
                onToggle = { on ->
                    AlarmStore.update(alarm.id) { a ->
                        if (on) a.copy(enabled = true, skipNext = 0L) else a.copy(enabled = false, snoozedUntil = 0L)
                    }
                    if (on) AlarmStore.get(alarm.id)?.let(::announce)
                },
                onDelete = {
                    AlarmStore.delete(alarm.id)
                    scope.launch {
                        val r = snackbar.showSnackbar(
                            message = res.getString(R.string.alarm_deleted),
                            actionLabel = res.getString(R.string.undo),
                            duration = SnackbarDuration.Short,
                        )
                        if (r == SnackbarResult.ActionPerformed) AlarmStore.save(alarm)
                    }
                },
            )
        }
    }
}

@Composable
private fun QuickAlarmRow(onCreate: (Int) -> Unit) {
    val options = listOf(5, 10, 15, 30, 60)
    LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(options) { m ->
            val label = if (m == 60) stringResource(R.string.quick_hour) else stringResource(R.string.quick_minutes, m)
            PillChip(text = label, selected = false, onClick = { onCreate(m) }, leading = painterResource(R.drawable.ic_plus))
        }
    }
}

@Composable
private fun AlarmCard(
    alarm: Alarm,
    now: Long,
    modifier: Modifier,
    onClick: () -> Unit,
    onToggle: (Boolean) -> Unit,
    onDelete: () -> Unit,
) {
    val ctx = LocalContext.current
    val is24h = Fmt.is24h(ctx)
    val snoozed = alarm.isSnoozed(now)
    val active = alarm.enabled || snoozed
    val timeColor by animateColorAsState(
        if (active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
        tween(250), label = "timeColor",
    )
    val subtitle = when {
        snoozed -> stringResource(R.string.snoozed_until, Fmt.time(ctx, alarm.snoozedUntil))
        alarm.isRepeating -> alarm.label.ifBlank { Fmt.repeatSummary(ctx, alarm.days) }
        else -> {
            val next = if (alarm.enabled) alarm.nextTrigger()?.let { Fmt.dayLabel(ctx, it) } else Fmt.repeatSummary(ctx, alarm.days)
            listOfNotNull(alarm.label.takeIf { it.isNotBlank() }, next).joinToString(" · ")
        }
    }

    SwipeToDelete(onDelete = onDelete, modifier = modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
        Surface(
            onClick = onClick,
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                Modifier.padding(start = 24.dp, end = 16.dp, top = 18.dp, bottom = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Row {
                        Text(
                            Fmt.clock(alarm.hour, alarm.minute, is24h),
                            style = MaterialTheme.typography.displayMedium.copy(fontSize = 48.sp, lineHeight = 54.sp),
                            color = timeColor,
                            modifier = Modifier.alignByBaseline(),
                        )
                        Fmt.marker(alarm.hour, is24h)?.let {
                            Text(
                                it,
                                style = MaterialTheme.typography.titleMedium,
                                color = timeColor,
                                modifier = Modifier.alignByBaseline().padding(start = 6.dp),
                            )
                        }
                    }
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (snoozed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                    if (alarm.isRepeating) {
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Fmt.weekOrder().forEach { d ->
                                val on = alarm.hasDay(d)
                                Text(
                                    Fmt.dayShort(d),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (on) FontWeight.Bold else FontWeight.Normal,
                                    color = when {
                                        on && active -> MaterialTheme.colorScheme.primary
                                        on -> MaterialTheme.colorScheme.onSurfaceVariant
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                    },
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.width(12.dp))
                TongSwitch(checked = active, onCheckedChange = onToggle)
            }
        }
    }
}

// ---- permissions ----

private const val ISSUE_NONE = 0
private const val ISSUE_NOTIFICATIONS = 1
private const val ISSUE_EXACT = 2
private const val ISSUE_FULL_SCREEN = 3
private const val ISSUE_XIAOMI = 4

private fun isXiaomi(): Boolean =
    Build.MANUFACTURER.lowercase().let { it.contains("xiaomi") || it.contains("redmi") || it.contains("poco") }

private fun permissionIssue(ctx: Context): Int {
    if (Build.VERSION.SDK_INT >= 33 &&
        ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
    ) return ISSUE_NOTIFICATIONS
    if (!NotificationManagerCompat.from(ctx).areNotificationsEnabled()) return ISSUE_NOTIFICATIONS
    if (!AlarmScheduler.canScheduleExact(ctx)) return ISSUE_EXACT
    if (Build.VERSION.SDK_INT >= 34 && !ctx.getSystemService(NotificationManager::class.java).canUseFullScreenIntent()) return ISSUE_FULL_SCREEN
    if (isXiaomi() && !Prefs.xiaomiTipDone.value) return ISSUE_XIAOMI
    return ISSUE_NONE
}

@Composable
private fun PermissionBanner() {
    val ctx = LocalContext.current
    val tick by AppState.resumeTick.collectAsState()
    var refresh by remember { mutableIntStateOf(0) }
    val issue = remember(tick, refresh) { permissionIssue(ctx) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { refresh++ }
    var askedHere by remember { mutableIntStateOf(0) }

    AnimatedVisibility(visible = issue != ISSUE_NONE) {
        Surface(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.tertiaryContainer,
        ) {
            Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(painterResource(R.drawable.ic_warning), null, Modifier.size(24.dp), tint = MaterialTheme.colorScheme.onTertiaryContainer)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(
                            when (issue) {
                                ISSUE_EXACT -> R.string.perm_exact_title
                                ISSUE_FULL_SCREEN -> R.string.perm_fsi_title
                                ISSUE_XIAOMI -> R.string.perm_xiaomi_title
                                else -> R.string.perm_notif_title
                            },
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                    )
                    Text(
                        stringResource(if (issue == ISSUE_XIAOMI) R.string.perm_xiaomi_text else R.string.perm_text),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.8f),
                    )
                }
                Spacer(Modifier.width(10.dp))
                Button(
                    onClick = {
                        val pkg = Uri.parse("package:${ctx.packageName}")
                        when (issue) {
                            ISSUE_NOTIFICATIONS -> {
                                if (Build.VERSION.SDK_INT >= 33 && askedHere == 0 && !Prefs.notifAsked.value) {
                                    askedHere++
                                    Prefs.setNotifAsked(true)
                                    launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    ctx.startActivity(
                                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                            .putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName)
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                    )
                                }
                            }
                            ISSUE_EXACT -> if (Build.VERSION.SDK_INT >= 31) {
                                ctx.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, pkg).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                            }
                            ISSUE_FULL_SCREEN -> if (Build.VERSION.SDK_INT >= 34) {
                                ctx.startActivity(Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, pkg).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                            }
                            ISSUE_XIAOMI -> {
                                Prefs.setXiaomiTipDone(true)
                                refresh++
                                val miui = Intent("miui.intent.action.APP_PERM_EDITOR")
                                    .setClassName("com.miui.securitycenter", "com.miui.permcenter.permissions.PermissionsEditorActivity")
                                    .putExtra("extra_pkgname", ctx.packageName)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                try {
                                    ctx.startActivity(miui)
                                } catch (_: Exception) {
                                    ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkg).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                }
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.tertiaryContainer,
                    ),
                ) { Text(stringResource(R.string.allow)) }
            }
        }
    }
}
