package arg.adegtiarev.heartratetraining.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import arg.adegtiarev.heartratetraining.sensor.SensorRepository
import arg.adegtiarev.heartratetraining.sensor.SensorState
import arg.adegtiarev.heartratetraining.sensor.Strap
import arg.adegtiarev.heartratetraining.settings.DisplaySettings
import arg.adegtiarev.heartratetraining.settings.SettingsState
import arg.adegtiarev.heartratetraining.settings.SettingsRepository
import arg.adegtiarev.heartratetraining.settings.TrainingSettings
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class HomeUiState(
    val sensor: SensorState = SensorState(),
    val settings: SettingsState = SettingsState.Loading,
    val keepScreenOn: Boolean = false,
) {
    val zone = (settings as? TrainingSettings)?.zones?.let { config ->
        sensor.sample?.let { config.zoneFor(it.bpm) }
    }
}

class HomeViewModel(
    private val sensors: SensorRepository,
    private val settings: SettingsRepository,
    private val displaySettings: DisplaySettings,
) : ViewModel() {
    val state = combine(sensors.state, settings.settings, displaySettings.keepScreenOn, ::HomeUiState)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000),
            HomeUiState(keepScreenOn = displaySettings.keepScreenOn.value))

    fun setKeepScreenOn(enabled: Boolean) = displaySettings.setKeepScreenOn(enabled)
    fun findStraps() = sensors.findStraps()
    fun select(strap: Strap) = sensors.select(strap)
    fun retry() = sensors.retry()
    fun disconnect() = sensors.disconnect()
    fun retrySettings() = settings.retry()
}
