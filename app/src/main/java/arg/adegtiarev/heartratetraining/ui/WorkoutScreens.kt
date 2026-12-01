package arg.adegtiarev.heartratetraining.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import arg.adegtiarev.heartratetraining.R
import java.text.DateFormat
import java.util.Date
import java.util.Locale

internal fun durationText(ms: Long, locale: Locale): String {
    val seconds = ms.coerceAtLeast(0) / 1000
    return if (seconds >= 3600) String.format(locale, "%d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60)
    else String.format(locale, "%d:%02d", seconds / 60, seconds % 60)
}

@Composable
internal fun durationText(ms: Long) = durationText(ms, LocalConfiguration.current.locales[0])

@Composable
internal fun dateText(epoch: Long): String {
    val locale = LocalConfiguration.current.locales[0]
    return DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, locale).format(Date(epoch))
}

@Composable
internal fun bpmText(bpm: Int?) =
    if (bpm == null) stringResource(R.string.no_reading) else stringResource(R.string.workout_bpm, bpm)

@Composable
internal fun RideHeader(title: String, onBack: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        val back = stringResource(R.string.workout_back)
        IconButton(onClick = onBack, modifier = Modifier.semantics { contentDescription = back }) {
            val color = LocalContentColor.current
            androidx.compose.foundation.Canvas(Modifier.size(22.dp)) {
                val stroke = 2.dp.toPx()
                drawLine(color, center.copy(x = size.width * .18f), center.copy(x = size.width * .85f), stroke, StrokeCap.Round)
                drawLine(color, center.copy(x = size.width * .18f), center.copy(y = size.height * .18f), stroke, StrokeCap.Round)
                drawLine(color, center.copy(x = size.width * .18f), center.copy(y = size.height * .82f), stroke, StrokeCap.Round)
            }
        }
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
internal fun <T> WorkoutContent(load: WorkoutLoad<T>, retry: () -> Unit, content: @Composable (T) -> Unit) {
    when (load) {
        WorkoutLoad.Loading -> Text(stringResource(R.string.workout_loading), Modifier.padding(20.dp))
        WorkoutLoad.Failed -> Column(Modifier.padding(20.dp)) {
            Text(stringResource(R.string.workout_storage_error))
            TextButton(onClick = retry) { Text(stringResource(R.string.retry)) }
        }
        is WorkoutLoad.Ready -> content(load.value)
    }
}
