package arg.adegtiarev.heartratetraining.settings

import arg.adegtiarev.heartratetraining.workout.RiderProfile
import arg.adegtiarev.heartratetraining.zones.ZoneConfiguration
import kotlinx.coroutines.flow.Flow

sealed interface SettingsState {
    data object Loading : SettingsState
    data object Invalid : SettingsState
    data object ReadError : SettingsState
}

data class TrainingSettings(
    val zones: ZoneConfiguration? = null,
    val profile: RiderProfile? = null,
) : SettingsState

interface SettingsRepository {
    val settings: Flow<SettingsState>
    fun retry()
    suspend fun save(settings: TrainingSettings)
}
