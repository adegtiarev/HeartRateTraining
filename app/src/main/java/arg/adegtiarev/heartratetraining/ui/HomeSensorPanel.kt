package arg.adegtiarev.heartratetraining.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import arg.adegtiarev.heartratetraining.R
import arg.adegtiarev.heartratetraining.sensor.*
import arg.adegtiarev.heartratetraining.ui.theme.Rubik

@Composable
internal fun HomeSensorPanel(
    state: SensorState, panel: Color, picker: Boolean, legacyLocation: Boolean, openPermissionSettings: Boolean,
    onPermission: () -> Unit, onEnableBluetooth: () -> Unit, onEnableLocation: () -> Unit, onFind: () -> Unit,
    onRetry: () -> Unit, onDisconnect: () -> Unit, onSelect: (Strap) -> Unit,
) {
    val ink = contrastingText(panel)
    val strap = if (picker) null else state.active ?: state.remembered
    val canDisconnect = state.access == SensorAccess.Ready && when (state.phase) {
        SensorPhase.Searching, SensorPhase.Connecting, SensorPhase.Waiting,
        SensorPhase.Live, SensorPhase.ContactLost, SensorPhase.Stale -> true
        else -> false
    }
    Surface(Modifier.fillMaxWidth().testTag("home-sensor-panel"), shape = RoundedCornerShape(24.dp),
        color = panel, contentColor = ink) {
        BoxWithConstraints(Modifier.padding(12.dp)) {
            val inlineDisconnect = canDisconnect && maxWidth >= 296.dp && LocalDensity.current.fontScale <= 1.3f
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(Modifier.size(40.dp), shape = CircleShape, color = ink.copy(alpha = .16f), contentColor = ink) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(painterResource(R.drawable.ride_bluetooth), null, Modifier.size(22.dp))
                        }
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        if (strap != null) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.Center) {
                                Text(strap.name ?: stringResource(R.string.unnamed_sensor), Modifier.align(Alignment.CenterVertically),
                                    fontFamily = Rubik, fontWeight = FontWeight.Bold, fontSize = 16.sp, lineHeight = 20.sp)
                                if (state.batteryPercent != null) {
                                    Surface(Modifier.align(Alignment.CenterVertically), shape = CircleShape,
                                        color = ink.copy(alpha = .16f), contentColor = ink) {
                                        Box(Modifier.padding(horizontal = 8.dp, vertical = 2.dp)) {
                                            StrapBattery(state)
                                        }
                                    }
                                }
                            }
                        }
                        Text(stringResource(statusText(state, legacyLocation)), fontFamily = Rubik,
                            fontSize = if (strap == null) 14.sp else 12.sp, lineHeight = 17.sp)
                    }
                    if (inlineDisconnect) SensorButton(R.string.disconnect, onDisconnect)
                }
                if (canDisconnect) {
                    if (!inlineDisconnect) SensorButton(R.string.disconnect, onDisconnect)
                } else {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        when (state.access) {
                            SensorAccess.PermissionNeeded -> SensorButton(
                                if (openPermissionSettings) R.string.open_settings else R.string.grant_permission, onPermission)
                            SensorAccess.BluetoothOff -> SensorButton(R.string.enable_bluetooth, onEnableBluetooth)
                            SensorAccess.LocationOff -> SensorButton(R.string.enable_location, onEnableLocation)
                            SensorAccess.Ready -> when (state.phase) {
                                SensorPhase.Scanning -> SensorButton(R.string.cancel, onDisconnect)
                                SensorPhase.ScanFinished -> {
                                    SensorButton(R.string.scan_again, onFind)
                                    SensorButton(R.string.cancel, onDisconnect)
                                }
                                SensorPhase.Idle -> if (state.remembered == null) {
                                    SensorButton(R.string.find_strap, onFind)
                                } else {
                                    SensorButton(R.string.connect, onRetry)
                                    SensorButton(R.string.choose_strap, onFind)
                                }
                                else -> {
                                    SensorButton(R.string.retry, onRetry)
                                    if (strap != null) SensorButton(R.string.choose_strap, onFind)
                                }
                            }
                            SensorAccess.Checking, SensorAccess.Unavailable -> Unit
                        }
                    }
                }
                if (state.storageError) Text(stringResource(R.string.storage_error), fontFamily = Rubik)
                if (picker && state.nearby.isNotEmpty()) {
                    LazyColumn(Modifier.fillMaxWidth().heightIn(max = 216.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        items(state.nearby, key = { it.strap.id }) { device ->
                            OutlinedButton({ onSelect(device.strap) }, Modifier.fillMaxWidth(),
                                border = BorderStroke(1.dp, ink.copy(alpha = .45f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = ink)) {
                                Column(Modifier.fillMaxWidth()) {
                                    Text(device.strap.name ?: stringResource(R.string.unnamed_sensor), fontFamily = Rubik)
                                    Text(stringResource(if (device.advertisesHeartRate) R.string.heart_sensor_id
                                        else R.string.device_id, device.strap.id.takeLast(5)), style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SensorButton(@StringRes label: Int, onClick: () -> Unit) {
    val ink = LocalContentColor.current
    Button(onClick, Modifier.heightIn(min = 48.dp), shape = CircleShape,
        colors = ButtonDefaults.buttonColors(containerColor = ink.copy(alpha = .16f), contentColor = ink),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)) {
        Text(stringResource(label), fontFamily = Rubik, fontWeight = FontWeight.SemiBold)
    }
}
