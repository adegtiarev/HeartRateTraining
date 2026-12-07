package arg.adegtiarev.heartratetraining.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import arg.adegtiarev.heartratetraining.workout.RiderProfile
import arg.adegtiarev.heartratetraining.workout.Sex
import arg.adegtiarev.heartratetraining.zones.*
import java.io.IOException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.update

private val Context.zonePreferences by preferencesDataStore("heart_rate_zones")

class DataStoreTrainingSettings(private val store: DataStore<Preferences>) : SettingsRepository {
    constructor(context: Context) : this(context.applicationContext.zonePreferences)

    private val schema = intPreferencesKey("version")
    private val thresholds = (2..ZONE_COUNT).map { intPreferencesKey("zone_${it}_start") }
    private val colors = (1..ZONE_COUNT).map { intPreferencesKey("zone_${it}_rgb") }
    private val sex = stringPreferencesKey("rider_sex")
    private val age = intPreferencesKey("rider_age")
    private val weight = doublePreferencesKey("rider_weight_kg")
    private val attempt = MutableStateFlow(0)

    @OptIn(ExperimentalCoroutinesApi::class)
    override val settings = attempt.flatMapLatest {
        store.data.map(::decode).onStart { emit(SettingsState.Loading) }.catch { error ->
            if (error !is IOException) throw error
            emit(SettingsState.ReadError)
        }
    }

    override fun retry() = attempt.update { it + 1 }

    override suspend fun save(settings: TrainingSettings) {
        store.edit { prefs ->
            val zones = settings.zones
            if (zones == null) {
                (thresholds + colors + schema).forEach { prefs.remove(it) }
            } else {
                prefs[schema] = 1
                thresholds.forEachIndexed { index, key -> prefs[key] = zones.thresholds[index] }
                colors.forEachIndexed { index, key -> prefs[key] = zones.colors[index] }
            }
            val profile = settings.profile
            if (profile == null) {
                prefs.remove(sex)
                prefs.remove(age)
                prefs.remove(weight)
            } else {
                prefs[sex] = profile.sex.name
                prefs[age] = profile.ageYears
                prefs[weight] = profile.weightKg
            }
        }
    }

    private fun decode(prefs: Preferences): SettingsState {
        val values = prefs.asMap()
        val zones = if ((thresholds + colors + schema).any(values::containsKey)) {
            if (values[schema] != 1) return SettingsState.Invalid
            val starts = thresholds.map { values[it] as? Int ?: return SettingsState.Invalid }
            val palette = colors.map { values[it] as? Int ?: return SettingsState.Invalid }
            ZoneConfiguration.create(starts, palette) ?: return SettingsState.Invalid
        } else null
        val profile = if (sex in values || age in values || weight in values) {
            val savedSex = Sex.entries.find { it.name == values[sex] } ?: return SettingsState.Invalid
            val years = values[age] as? Int ?: return SettingsState.Invalid
            val kg = values[weight] as? Double ?: return SettingsState.Invalid
            if (years < 18 || !kg.isFinite() || kg <= 0) return SettingsState.Invalid
            RiderProfile(savedSex, years, kg)
        } else null
        return TrainingSettings(zones, profile)
    }
}
