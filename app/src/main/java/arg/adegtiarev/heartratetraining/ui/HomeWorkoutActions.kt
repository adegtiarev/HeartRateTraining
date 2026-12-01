package arg.adegtiarev.heartratetraining.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import arg.adegtiarev.heartratetraining.R
import arg.adegtiarev.heartratetraining.ui.theme.Rubik
import arg.adegtiarev.heartratetraining.workout.OverlayPhase
import arg.adegtiarev.heartratetraining.workout.WorkoutPhase

@Composable
internal fun HomeWorkoutActions(
    phase: WorkoutPhase?, enabled: Boolean, ink: Color, background: Color, panel: Color, overlay: OverlayPhase?,
    onPrimary: () -> Unit, onFinish: () -> Unit, onShowOverlay: () -> Unit, onHideOverlay: () -> Unit,
) {
    val recording = phase == WorkoutPhase.Recording
    val paused = phase == WorkoutPhase.Paused
    val label = when (phase) {
        WorkoutPhase.Recording -> R.string.workout_pause
        WorkoutPhase.Paused -> R.string.workout_resume
        WorkoutPhase.Review -> R.string.workout_results
        else -> R.string.workout_start
    }
    val primary: @Composable (Modifier, Boolean) -> Unit = { modifier, showIcon ->
        Button(onPrimary, modifier.heightIn(min = 64.dp), enabled = enabled, shape = CircleShape,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 3.dp),
            colors = ButtonDefaults.buttonColors(containerColor = ink, contentColor = background)) {
            if (showIcon) {
                Icon(painterResource(if (recording) R.drawable.ride_pause else R.drawable.ride_play), null, Modifier.size(24.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(stringResource(label), fontFamily = Rubik, fontWeight = FontWeight.Bold,
                fontSize = 20.sp, lineHeight = 24.sp, textAlign = TextAlign.Center)
        }
    }
    if (!recording && !paused) {
        primary(Modifier.fillMaxWidth(), true)
        return
    }
    val visible = overlay == OverlayPhase.Visible
    val overlayLabel = if (visible) R.string.overlay_hide else R.string.overlay_show
    val toggleOverlay = if (visible) onHideOverlay else onShowOverlay
    val overlayEnabled = overlay != OverlayPhase.Attaching && overlay != OverlayPhase.InSettings
    val overlayButton: @Composable (Modifier) -> Unit = { modifier ->
        HomeNavButton(overlayLabel, R.drawable.ride_overlay, panel, toggleOverlay, modifier, enabled = overlayEnabled)
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val textWidth = maxWidth / LocalDensity.current.fontScale
        val compactOverlay = paused && textWidth < 520.dp
        val primaryIconFits = !paused || textWidth >= 410.dp
        if (textWidth < (if (paused) 355.dp else 310.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                primary(Modifier.fillMaxWidth(), true)
                if (paused) HomeNavButton(R.string.workout_finish, R.drawable.ride_stop, panel, onFinish, Modifier.fillMaxWidth())
                overlayButton(Modifier.fillMaxWidth())
            }
        } else {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                primary(Modifier.weight(1.15f), primaryIconFits)
                if (paused) HomeNavButton(R.string.workout_finish, R.drawable.ride_stop, panel, onFinish, Modifier.weight(1f))
                if (compactOverlay) {
                    val panelInk = contrastingText(panel)
                    OutlinedIconButton(toggleOverlay, Modifier.size(52.dp), enabled = overlayEnabled,
                        border = BorderStroke(1.dp, panelInk.copy(alpha = .25f)),
                        colors = IconButtonDefaults.outlinedIconButtonColors(containerColor = panel, contentColor = panelInk)) {
                        Icon(painterResource(R.drawable.ride_overlay), stringResource(overlayLabel), Modifier.size(24.dp))
                    }
                } else overlayButton(Modifier.weight(1f))
            }
        }
    }
    val hint = when (overlay) {
        OverlayPhase.Visible -> R.string.overlay_gestures
        OverlayPhase.AccessDenied -> R.string.overlay_access_off
        OverlayPhase.WindowFailed -> R.string.overlay_error
        else -> null
    }
    if (hint != null) Text(stringResource(hint), style = MaterialTheme.typography.bodySmall, fontFamily = Rubik)
}
