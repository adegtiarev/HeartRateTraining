package arg.adegtiarev.heartratetraining.ui

import android.content.res.Resources
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.keepScreenOn
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import arg.adegtiarev.heartratetraining.R
import arg.adegtiarev.heartratetraining.sensor.*
import arg.adegtiarev.heartratetraining.settings.SettingsState
import arg.adegtiarev.heartratetraining.ui.theme.PlexMono
import arg.adegtiarev.heartratetraining.ui.theme.Rubik
import arg.adegtiarev.heartratetraining.workout.OverlayPhase
import arg.adegtiarev.heartratetraining.workout.WorkoutPhase
import arg.adegtiarev.heartratetraining.zones.HeartRateZone

@Composable
fun HomeScreen(
    home: HomeUiState,
    legacyLocation: Boolean,
    openPermissionSettings: Boolean,
    onPermission: () -> Unit,
    onEnableBluetooth: () -> Unit,
    onEnableLocation: () -> Unit,
    onFind: () -> Unit,
    onRetry: () -> Unit,
    onDisconnect: () -> Unit,
    onSelect: (Strap) -> Unit,
    onSettings: () -> Unit,
    onRetrySettings: () -> Unit,
    onWorkoutAction: () -> Unit,
    onHistory: () -> Unit,
    onKeepScreenOnChange: (Boolean) -> Unit,
    zone: HeartRateZone? = home.zone,
    workoutPhase: WorkoutPhase? = null,
    activeMs: Long = 0L,
    overlay: OverlayPhase? = null,
    onFinish: () -> Unit = {},
    onShowOverlay: () -> Unit = {},
    onHideOverlay: () -> Unit = {},
    onOverlaySettings: () -> Unit = {},
    startEnabled: Boolean = true,
    workoutError: Int? = null,
    onRetryWorkout: () -> Unit = {},
    explainNotifications: Boolean = false,
) {
    val state = home.sensor
    val onRide = workoutPhase == WorkoutPhase.Recording || workoutPhase == WorkoutPhase.Paused
    val background = zone?.let { opaqueRgb(it.rgb) } ?: MaterialTheme.colorScheme.background
    val ink = contrastingText(background)
    val panel = if (zone == null) ink.copy(alpha = .08f).compositeOver(background)
        else (if (ink == Color.White) Color.Black else Color.White).copy(alpha = .28f).compositeOver(background)
    val picker = state.access == SensorAccess.Ready &&
        (state.phase == SensorPhase.Scanning || state.phase == SensorPhase.ScanFinished)
    BackHandler(enabled = picker, onBack = onDisconnect)

    val sensorPanel: @Composable () -> Unit = {
        HomeSensorPanel(state, panel, picker, legacyLocation, openPermissionSettings,
            onPermission, onEnableBluetooth, onEnableLocation, onFind, onRetry, onDisconnect, onSelect)
    }
    val settingsError = !onRide && (home.settings == SettingsState.Invalid || home.settings == SettingsState.ReadError)
    val workoutControls: @Composable () -> Unit = {
        if (!picker || workoutPhase != null || workoutError != null || settingsError) Column(
            Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (workoutError != null) {
                Text(stringResource(workoutError))
                if (workoutError == R.string.workout_storage_error) RetryButton(onRetryWorkout)
            }
            if (settingsError) {
                Text(stringResource(R.string.zone_read_error))
                RetryButton(onRetrySettings)
            }
            if (!picker || workoutPhase != null) {
                HomeWorkoutActions(workoutPhase, startEnabled, ink, background, panel, overlay,
                    onWorkoutAction, onFinish, onShowOverlay, onHideOverlay)
                if (explainNotifications) Text(stringResource(R.string.workout_notification_permission),
                    style = MaterialTheme.typography.bodySmall, fontFamily = Rubik)
            }
        }
    }
    val navigation: @Composable () -> Unit = {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            HomeNavButton(R.string.workout_history, R.drawable.ride_history, panel, onHistory, Modifier.weight(1f))
            HomeNavButton(R.string.settings_title, R.drawable.ride_settings, panel, onSettings, Modifier.weight(1f))
        }
    }
    val screenOption: @Composable () -> Unit = {
        Row(
            Modifier.fillMaxWidth()
                .toggleable(value = home.keepScreenOn, role = Role.Checkbox, onValueChange = onKeepScreenOnChange)
                .heightIn(min = 48.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(checked = home.keepScreenOn, onCheckedChange = null,
                colors = CheckboxDefaults.colors(checkedColor = ink, uncheckedColor = ink, checkmarkColor = background))
            Text(stringResource(R.string.keep_screen_on), fontFamily = Rubik)
        }
    }

    val screenTitle = stringResource(R.string.heart_rate)
    val screenModifier = if (home.keepScreenOn) Modifier.keepScreenOn() else Modifier
    Scaffold(modifier = screenModifier.semantics { paneTitle = screenTitle }, containerColor = background, contentColor = ink) { insets ->
        BoxWithConstraints(Modifier.fillMaxSize().padding(insets)) {
            val contentHeight = maxHeight
            if (maxWidth > maxHeight) {
                val diameter = minOf(272.dp, maxWidth / 2 - 24.dp, maxHeight - 24.dp).coerceAtLeast(1.dp)
                Row(Modifier.fillMaxSize()) {
                    Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                        HomePulseDial(state.sample?.bpm, zone, diameter, background, panel, workoutPhase, activeMs)
                    }
                    Column(
                        Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState())
                            .heightIn(min = contentHeight).padding(horizontal = 16.dp)
                            .testTag("home-landscape-controls"),
                        verticalArrangement = Arrangement.SpaceAround,
                    ) {
                        sensorPanel()
                        workoutControls()
                        navigation()
                        screenOption()
                    }
                }
            } else {
                val diameter = minOf(272.dp, maxWidth - 40.dp).coerceAtLeast(1.dp)
                Column(
                    Modifier.align(Alignment.Center).widthIn(max = 600.dp).fillMaxWidth()
                        .verticalScroll(rememberScrollState()).heightIn(min = maxHeight).padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    sensorPanel()
                    Box(Modifier.padding(vertical = 16.dp)) {
                        HomePulseDial(state.sample?.bpm, zone, diameter, background, panel, workoutPhase, activeMs)
                    }
                    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        workoutControls()
                        navigation()
                        screenOption()
                    }
                }
            }
        }
    }
    if (onRide && overlay == OverlayPhase.ExplainAccess) {
        AlertDialog(onDismissRequest = onHideOverlay,
            title = { Text(stringResource(R.string.overlay_title)) },
            text = { Text(stringResource(R.string.overlay_explanation, stringResource(R.string.app_name))) },
            confirmButton = { TextButton(onOverlaySettings) { Text(stringResource(R.string.overlay_settings)) } },
            dismissButton = { TextButton(onHideOverlay) { Text(stringResource(R.string.cancel)) } })
    }
}

@Composable
private fun RetryButton(onClick: () -> Unit) {
    TextButton(onClick, colors = ButtonDefaults.textButtonColors(contentColor = LocalContentColor.current)) {
        Text(stringResource(R.string.retry), fontFamily = Rubik)
    }
}

@Composable
internal fun HomeNavButton(@StringRes label: Int, @DrawableRes icon: Int, panel: Color, onClick: () -> Unit,
    modifier: Modifier = Modifier, enabled: Boolean = true) {
    val ink = contrastingText(panel)
    OutlinedButton(onClick, modifier.heightIn(min = 52.dp), enabled = enabled, shape = CircleShape,
        border = BorderStroke(1.dp, ink.copy(alpha = .25f)),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = panel, contentColor = ink),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)) {
        Icon(painterResource(icon), null, Modifier.size(20.dp))
        Spacer(Modifier.width(6.dp))
        Text(stringResource(label), fontFamily = Rubik, fontWeight = FontWeight.SemiBold,
            fontSize = 16.sp, lineHeight = 20.sp, textAlign = TextAlign.Center)
    }
}

@Composable
private fun HomePulseDial(bpm: Int?, zone: HeartRateZone?, diameter: Dp, background: Color, panel: Color,
    phase: WorkoutPhase?, activeMs: Long) {
    val resources = LocalResources.current
    val reading = resources.pulseNumber(bpm)
    val description = resources.pulseDescription(bpm, zone)
    val face = panel.copy(alpha = .3f).compositeOver(background)
    val ink = contrastingText(face)
    val edge = ink.copy(alpha = .25f)
    val density = LocalDensity.current
    // Keep even a five-digit BLE reading inside the circular face.
    val digitSize = with(density) { minOf(96.sp.toDp(), diameter * minOf(.36f, 1.32f / reading.length)).toSp() }
    val zoneSize = with(density) { minOf(16.sp.toDp(), diameter * .085f).toSp() }
    val unitSize = with(density) { minOf(18.sp.toDp(), diameter * .10f).toSp() }
    Box(Modifier.size(diameter).background(face, CircleShape).border(6.dp, edge, CircleShape)) {
        Column(
            Modifier.fillMaxSize().clearAndSetSemantics { contentDescription = description },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
        ) {
            if (zone != null) {
                Surface(shape = CircleShape, color = panel, contentColor = contrastingText(panel),
                    border = BorderStroke(1.dp, edge)) {
                    Text(stringResource(R.string.zone_number, zone.number), Modifier.padding(horizontal = 16.dp, vertical = 3.dp),
                        fontFamily = Rubik, fontWeight = FontWeight.Bold, fontSize = zoneSize, lineHeight = zoneSize * 1.15f)
                }
            }
            Text(reading, color = ink, fontFamily = PlexMono, fontWeight = FontWeight.Bold,
                fontSize = digitSize, lineHeight = digitSize, letterSpacing = (-2).sp, maxLines = 1, softWrap = false)
            Text(stringResource(R.string.bpm_unit), color = ink, fontFamily = Rubik, fontWeight = FontWeight.Medium,
                fontSize = unitSize, lineHeight = unitSize * 1.15f)
        }
        if (phase == WorkoutPhase.Recording || phase == WorkoutPhase.Paused) {
            val paused = phase == WorkoutPhase.Paused
            val duration = durationText(activeMs)
            val timeDescription = stringResource(R.string.workout_duration_label, duration)
            val status = stringResource(if (paused) R.string.workout_paused else R.string.workout_recording)
            val timerSize = with(density) { minOf(14.sp.toDp(), diameter * .055f).toSp() }
            Row(Modifier.align(Alignment.BottomCenter).padding(bottom = diameter * .075f)
                .clearAndSetSemantics { contentDescription = timeDescription; stateDescription = status },
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(stringResource(if (paused) R.string.workout_paused_short else R.string.workout_recording_short),
                    color = ink, fontFamily = Rubik, fontSize = timerSize, lineHeight = timerSize * 1.15f)
                Text(duration, color = ink, fontFamily = PlexMono, fontWeight = FontWeight.Bold,
                    fontSize = timerSize, lineHeight = timerSize * 1.15f)
            }
        }
    }
}

internal fun Resources.pulseNumber(bpm: Int?): String =
    if (bpm == null) getString(R.string.no_reading) else getString(R.string.number, bpm)

internal fun Resources.pulseDescription(bpm: Int?, zone: HeartRateZone?): String {
    if (bpm == null) return getString(R.string.no_reading_description)
    val pulse = getQuantityString(R.plurals.pulse_description, bpm, bpm)
    return if (zone == null) pulse else getString(R.string.zone_reading, pulse, getString(R.string.zone_number, zone.number))
}

internal fun opaqueRgb(rgb: Int) = Color(rgb or 0xFF000000.toInt())

internal fun contrastingText(background: Color): Color {
    val luminance = background.luminance()
    return if ((luminance + 0.05f) / 0.05f >= 1.05f / (luminance + 0.05f)) Color.Black else Color.White
}

@StringRes
internal fun statusText(state: SensorState, legacyLocation: Boolean): Int = when (state.access) {
    SensorAccess.Checking -> R.string.checking
    SensorAccess.Unavailable -> R.string.ble_unavailable
    SensorAccess.PermissionNeeded -> if (legacyLocation) R.string.permission_location else R.string.permission_nearby
    SensorAccess.BluetoothOff -> R.string.bluetooth_off
    SensorAccess.LocationOff -> R.string.location_off
    SensorAccess.Ready -> when (state.phase) {
        SensorPhase.Idle -> R.string.disconnected
        SensorPhase.Scanning -> R.string.scanning
        SensorPhase.ScanFinished -> if (state.nearby.isEmpty()) R.string.empty_scan else R.string.pick_sensor
        SensorPhase.Searching -> R.string.searching
        SensorPhase.Connecting -> R.string.connecting
        SensorPhase.Waiting -> R.string.waiting
        SensorPhase.Live -> R.string.live
        SensorPhase.ContactLost -> R.string.contact_lost
        SensorPhase.Stale -> R.string.stale
        SensorPhase.Absent -> R.string.absent
        SensorPhase.ScanFailed -> R.string.scan_failed
        SensorPhase.ConnectionFailed -> R.string.connection_failed
        SensorPhase.Unsupported -> R.string.unsupported
        SensorPhase.SubscriptionFailed -> R.string.subscription_failed
    }
}
