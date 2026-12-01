package arg.adegtiarev.heartratetraining.ui

import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import arg.adegtiarev.heartratetraining.R
import arg.adegtiarev.heartratetraining.ui.theme.PlexMono
import arg.adegtiarev.heartratetraining.ui.theme.Rubik
import arg.adegtiarev.heartratetraining.workout.HistoryRide
import kotlin.math.roundToInt

@Composable
fun HistoryScreen(load: WorkoutLoad<List<HistoryRide>>, onOpen: (String) -> Unit, onBack: () -> Unit, onRetry: () -> Unit) {
    val dark = isSystemInDarkTheme()
    val canvas = if (dark) Color(0xFF14161A) else Color(0xFFF4F5F7)
    val card = if (dark) Color(0xFF23262D) else Color.White
    val chip = if (dark) Color(0xFF31353F) else Color(0xFFEEF1F6)
    val ink = if (dark) Color(0xFFF4F5F7) else Color(0xFF181A1F)
    val muted = if (dark) Color(0xFFBFC5D1) else Color(0xFF5E6472)
    Scaffold(containerColor = canvas, contentColor = ink) { insets ->
        BoxWithConstraints(Modifier.fillMaxSize().padding(insets), contentAlignment = Alignment.TopCenter) {
            val wide = maxWidth > maxHeight
            Column(Modifier.widthIn(max = if (wide) 1040.dp else 680.dp).fillMaxSize()) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = if (wide) 6.dp else 12.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(onClick = onBack, modifier = Modifier.size(48.dp), shape = CircleShape,
                        color = card, contentColor = ink, shadowElevation = 1.dp) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(painterResource(R.drawable.ride_back), stringResource(R.string.workout_back))
                        }
                    }
                    Text(stringResource(R.string.workout_history), fontFamily = Rubik, fontWeight = FontWeight.Bold,
                        fontSize = 24.sp, lineHeight = 30.sp)
                }
                WorkoutContent(load, onRetry) { rides ->
                    if (rides.isEmpty()) {
                        Text(stringResource(R.string.workout_history_empty), Modifier.padding(20.dp), color = muted, fontFamily = Rubik)
                    } else {
                        LazyColumn(contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(rides, key = { it.id }) { ride ->
                                HistoryCard(ride, wide, card, chip, muted) { onOpen(ride.id) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryCard(ride: HistoryRide, wide: Boolean, card: Color, chip: Color, muted: Color, onOpen: () -> Unit) {
    val duration = durationText(ride.activeMs)
    val bpm = bpmText(ride.averageBpm?.roundToInt())
    Surface(onClick = onOpen, modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp), color = card, contentColor = LocalContentColor.current, shadowElevation = 1.dp) {
        val date: @Composable (Modifier) -> Unit = { modifier ->
            Text(dateText(ride.startedAt), modifier, fontFamily = Rubik,
                fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 23.sp)
        }
        val metrics: @Composable RowScope.() -> Unit = {
            HistoryMetric(stringResource(R.string.workout_active_time), duration,
                stringResource(R.string.workout_duration_label, duration), chip, muted, Modifier.weight(1f))
            HistoryMetric(stringResource(R.string.workout_average), bpm,
                stringResource(R.string.workout_avg_short, bpm), chip, muted, Modifier.weight(1f))
        }
        if (wide) {
            Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                date(Modifier.weight(1.15f))
                metrics()
                Icon(painterResource(R.drawable.ride_forward), null, tint = muted)
            }
        } else {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    date(Modifier.weight(1f))
                    Icon(painterResource(R.drawable.ride_forward), null, tint = muted)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) { metrics() }
            }
        }
    }
}

@Composable
private fun HistoryMetric(label: String, value: String, description: String, chip: Color, muted: Color, modifier: Modifier) {
    Surface(modifier.clearAndSetSemantics { contentDescription = description }, shape = RoundedCornerShape(16.dp),
        color = chip, contentColor = LocalContentColor.current) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, fontFamily = Rubik, fontWeight = FontWeight.Medium, color = muted, fontSize = 12.sp, lineHeight = 16.sp)
            Text(value, fontFamily = PlexMono, fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 23.sp)
        }
    }
}
