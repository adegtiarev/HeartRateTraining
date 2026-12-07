package arg.adegtiarev.heartratetraining

import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import arg.adegtiarev.heartratetraining.sensor.*
import arg.adegtiarev.heartratetraining.settings.TrainingSettings
import arg.adegtiarev.heartratetraining.ui.*
import arg.adegtiarev.heartratetraining.ui.theme.HeartRateTrainingTheme
import arg.adegtiarev.heartratetraining.workout.HistoryRide
import arg.adegtiarev.heartratetraining.zones.ZoneConfiguration
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class HomeHistoryLayoutTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun portraitDialAndStackedHistory() = checkLayout(false)
    @Test fun landscapeDialAndHistoryColumns() = checkLayout(true)

    private fun checkLayout(wide: Boolean) {
        compose.activityRule.scenario.onActivity {
            it.requestedOrientation = if (wide) ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE else ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
        val orientation = if (wide) Configuration.ORIENTATION_LANDSCAPE else Configuration.ORIENTATION_PORTRAIT
        compose.waitUntil(10_000) { compose.activity.resources.configuration.orientation == orientation }
        val config = ZoneConfiguration.create(listOf(108, 126, 144, 162), listOf(0x757575, 0x2e7d32, 0x1565c0, 0xef6c00, 0xc62828))!!
        val sensor = SensorState(access = SensorAccess.Ready, phase = SensorPhase.Live,
            active = Strap("fixture", "Coospo H9Z"), sample = PulseSample(132, 1000), batteryPercent = 78)
        fun ride(day: Int, hour: Int, minute: Int, seconds: Long, bpm: Double) = HistoryRide(
            day.toString(), LocalDateTime.of(2026, 11, day, hour, minute).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),
            seconds * 1000L, bpm)
        val rides = listOf(ride(27, 8, 15, 2778, 136.0), ride(25, 18, 40, 4325, 142.0), ride(22, 9, 5, 1967, 128.0))
        var opened: String? = null
        lateinit var host: View
        compose.setContent {
            host = LocalView.current
            var history by remember { mutableStateOf(false) }
            var keepScreenOn by remember { mutableStateOf(false) }
            HeartRateTrainingTheme {
                if (history) HistoryScreen(WorkoutLoad.Ready(rides), { opened = it }, { history = false }, {})
                else HomeScreen(HomeUiState(sensor, TrainingSettings(config), keepScreenOn), false, false,
                    onPermission = {}, onEnableBluetooth = {}, onEnableLocation = {}, onFind = {}, onRetry = {},
                    onDisconnect = {}, onSelect = {}, onSettings = {}, onRetrySettings = {}, onWorkoutAction = {},
                    onHistory = { history = true }, onKeepScreenOnChange = { keepScreenOn = it })
            }
        }
        val res = compose.activity.resources
        val pulse = res.getQuantityString(R.plurals.pulse_description, 132, 132)
        val reading = res.getString(R.string.zone_reading, pulse, res.getString(R.string.zone_number, 3))
        val dial = compose.onNodeWithContentDescription(reading).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val root = compose.onRoot().fetchSemanticsNode().boundsInRoot
        val actionIds = listOf(R.string.workout_start, R.string.workout_history, R.string.settings_title, R.string.disconnect)
        val actions = actionIds.map { compose.onNodeWithText(res.getString(it)).assertIsDisplayed().fetchSemanticsNode().boundsInRoot }
        val strap = compose.onNodeWithText("Coospo H9Z").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val checkbox = compose.onNodeWithText(res.getString(R.string.keep_screen_on)).assertIsDisplayed().assertIsOff()
        assertEquals(dial.width, dial.height, 1f)
        if (wide) {
            assertEquals(root.width / 4, dial.center.x, root.width * .035f)
            assertEquals(root.height / 2, dial.center.y, root.height * .075f)
            assertTrue((actions + strap).all { it.left >= root.center.x })
            val pane = compose.onNodeWithTag("home-landscape-controls").fetchSemanticsNode().boundsInRoot
            val sensorPanel = compose.onNodeWithTag("home-sensor-panel").fetchSemanticsNode().boundsInRoot
            val (start, history, settings) = actions
            val gap = start.top - sensorPanel.bottom
            assertEquals(gap, minOf(history.top, settings.top) - start.bottom, 2f)
            assertEquals(gap / 2, sensorPanel.top - pane.top, 2f)
            val option = checkbox.fetchSemanticsNode().boundsInRoot
            assertTrue(option.left >= root.center.x)
            assertEquals(gap, option.top - maxOf(history.bottom, settings.bottom), 2f)
            assertEquals(gap / 2, pane.bottom - option.bottom, 2f)
        } else {
            assertTrue(strap.bottom <= dial.top && dial.bottom <= actions.first().top)
        }
        val suffix = if (wide) "landscape" else "portrait"
        compose.onRoot().captureScreen("home-$suffix")
        compose.runOnIdle { assertFalse(host.keepScreenOn) }
        checkbox.performClick().assertIsOn()
        compose.runOnIdle { assertTrue(host.keepScreenOn) }
        compose.onNodeWithText(res.getString(R.string.workout_history)).performClick()
        compose.runOnIdle { assertFalse(host.keepScreenOn) }
        val duration = res.getString(R.string.workout_duration_label, durationText(rides.first().activeMs, res.configuration.locales[0]))
        val avg = res.getString(R.string.workout_avg_short, res.getString(R.string.workout_bpm, 136))
        val firstMetric = compose.onNodeWithContentDescription(duration, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val secondMetric = compose.onNodeWithContentDescription(avg, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val date = java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.MEDIUM, java.text.DateFormat.SHORT,
            res.configuration.locales[0]).format(java.util.Date(rides.first().startedAt))
        val title = compose.onNodeWithText(date, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assertTrue(firstMetric.right <= secondMetric.left)
        assertTrue(if (wide) title.right <= firstMetric.left else title.bottom <= firstMetric.top)
        compose.onRoot().captureScreen("history-$suffix")
        compose.onNodeWithContentDescription(avg).performClick()
        compose.runOnIdle { assertEquals(rides.first().id, opened) }
    }
}
