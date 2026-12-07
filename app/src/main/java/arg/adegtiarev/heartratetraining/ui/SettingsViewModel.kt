package arg.adegtiarev.heartratetraining.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import arg.adegtiarev.heartratetraining.settings.SettingsRepository
import arg.adegtiarev.heartratetraining.settings.SettingsState
import arg.adegtiarev.heartratetraining.settings.TrainingSettings
import arg.adegtiarev.heartratetraining.workout.RiderProfile
import arg.adegtiarev.heartratetraining.workout.Sex
import arg.adegtiarev.heartratetraining.zones.*
import java.io.IOException
import java.util.Locale
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

val zoneSwatches = listOf(0x757575, 0x2E7D32, 0x1565C0, 0xEF6C00, 0xC62828, 0x000000, 0xFFFFFF)

fun rgbText(rgb: Int): String = "%06X".format(Locale.ROOT, rgb)

fun parseRgb(text: String): Int? {
    val digits = text.removePrefix("#")
    if (digits.length != 6 || !digits.all { it in '0'..'9' || it.lowercaseChar() in 'a'..'f' }) return null
    return digits.toInt(16)
}

data class ZoneDraft(val thresholds: List<String>, val colors: List<String>) {
    val starts = thresholds.map(::positiveInteger)
    val errors = thresholdErrors(starts)
    val palette = colors.map(::parseRgb)

    fun configuration(): ZoneConfiguration? =
        ZoneConfiguration.create(starts.filterNotNull(), palette.filterNotNull())

    fun range(index: Int): Pair<Int, Int?>? {
        val first = if (index == 0) 0 else validStart(index - 1) ?: return null
        val last = if (index == ZONE_COUNT - 1) null else upperBound(index) ?: return null
        return first to last
    }

    private fun validStart(index: Int) = starts.getOrNull(index)?.takeIf { errors[index] == null }

    fun upperBound(index: Int): Int? = validStart(index)?.minus(1)

    companion object {
        fun from(config: ZoneConfiguration?) = ZoneDraft(
            config?.thresholds?.map(Int::toString) ?: List(ZONE_COUNT - 1) { "" },
            (config?.colors ?: zoneSwatches.take(ZONE_COUNT)).map(::rgbText),
        )
    }
}

data class ProfileDraft(val sex: Sex? = null, val age: String = "", val weight: String = "") {
    val empty get() = sex == null && age.isBlank() && weight.isBlank()
    val years = positiveInteger(age.trim())?.takeIf { it >= 18 }
    val kg = weight.trim().replace(',', '.').takeIf { text -> text.all { it.isDigit() || it == '.' } }
        ?.toBigDecimalOrNull()?.toDouble()?.takeIf { it.isFinite() && it > 0 }

    fun profile(): RiderProfile? =
        if (sex != null && years != null && kg != null) RiderProfile(sex, years, kg) else null

    companion object {
        fun from(profile: RiderProfile?): ProfileDraft {
            if (profile == null) return ProfileDraft()
            return ProfileDraft(profile.sex, profile.ageYears.toString(),
                profile.weightKg.toBigDecimal().stripTrailingZeros().toPlainString())
        }
    }
}

sealed interface SettingsEditorState {
    data object Finished : SettingsEditorState
    data object Loading : SettingsEditorState
    data class LoadFailed(val canReplace: Boolean) : SettingsEditorState
    data class Editing(
        val initial: ZoneDraft,
        val initialProfile: ProfileDraft = ProfileDraft(),
        val draft: ZoneDraft = initial,
        val profile: ProfileDraft = initialProfile,
        val source: MaximumSource = MaximumSource.Known,
        val input: String = "",
        val calculationError: Boolean = false,
        val invalidSaveAttempts: Int = 0,
        val saving: Boolean = false,
        val saveFailed: Boolean = false,
        val confirmDiscard: Boolean = false,
    ) : SettingsEditorState {
        val showErrors get() = invalidSaveAttempts > 0
        val zonesRequired get() = draft != initial || initial.thresholds.any(String::isNotEmpty)
        val zonesInvalid get() = zonesRequired && draft.configuration() == null
        val profileInvalid get() = !profile.empty && profile.profile() == null
    }
}

class SettingsViewModel(private val repository: SettingsRepository) : ViewModel() {
    private val current = MutableStateFlow<SettingsEditorState>(SettingsEditorState.Loading)
    val state = current.asStateFlow()
    private var read: Job? = null

    init { load() }

    private fun load() {
        read?.cancel()
        current.value = SettingsEditorState.Loading
        read = viewModelScope.launch {
            current.value = when (val settings = repository.settings.first { it != SettingsState.Loading }) {
                is TrainingSettings -> SettingsEditorState.Editing(ZoneDraft.from(settings.zones),
                    ProfileDraft.from(settings.profile))
                else -> SettingsEditorState.LoadFailed(canReplace = settings == SettingsState.Invalid)
            }
        }
    }

    fun retryRead() {
        repository.retry()
        load()
    }

    fun replaceInvalid() {
        if (current.value == SettingsEditorState.LoadFailed(canReplace = true)) {
            current.value = SettingsEditorState.Editing(ZoneDraft.from(null))
        }
    }

    private fun edit(change: (SettingsEditorState.Editing) -> SettingsEditorState.Editing) {
        val editing = current.value as? SettingsEditorState.Editing ?: return
        if (!editing.saving) current.value = change(editing)
    }

    fun setThreshold(index: Int, value: String) = edit {
        it.copy(draft = it.draft.copy(thresholds = it.draft.thresholds.replacing(index, value)), saveFailed = false)
    }

    fun setColor(index: Int, value: String) = edit {
        it.copy(draft = it.draft.copy(colors = it.draft.colors.replacing(index, value)), saveFailed = false)
    }

    fun setSource(source: MaximumSource) = edit {
        if (source == it.source) it else it.copy(source = source, input = "", calculationError = false)
    }

    fun setInput(input: String) = edit { it.copy(input = input, calculationError = false) }

    private fun editProfile(change: (ProfileDraft) -> ProfileDraft) = edit {
        it.copy(profile = change(it.profile), saveFailed = false)
    }

    fun setSex(sex: Sex) = editProfile { it.copy(sex = sex) }
    fun setAge(age: String) = editProfile { it.copy(age = age) }
    fun setWeight(weight: String) = editProfile { it.copy(weight = weight) }
    fun clearProfile() = editProfile { ProfileDraft() }

    fun calculate() = edit {
        val suggestion = suggestZones(it.source, it.input)
        if (suggestion == null) it.copy(calculationError = true)
        else it.copy(draft = it.draft.copy(thresholds = suggestion.thresholds.map(Int::toString)),
            calculationError = false, saveFailed = false)
    }

    fun save() {
        val editing = current.value as? SettingsEditorState.Editing ?: return
        if (editing.saving) return
        if (editing.zonesInvalid || editing.profileInvalid) {
            current.value = editing.copy(invalidSaveAttempts = editing.invalidSaveAttempts + 1)
            return
        }
        current.value = editing.copy(saving = true, saveFailed = false)
        viewModelScope.launch {
            try {
                repository.save(TrainingSettings(editing.draft.configuration(), editing.profile.profile()))
                current.value = SettingsEditorState.Finished
            } catch (_: IOException) {
                current.value = editing.copy(saveFailed = true)
            }
        }
    }

    fun back() {
        val editing = current.value as? SettingsEditorState.Editing
        if (editing != null && (editing.draft != editing.initial || editing.profile != editing.initialProfile || editing.input.isNotEmpty())) {
            edit { it.copy(confirmDiscard = true) }
        } else cancel()
    }

    fun keepEditing() = edit { it.copy(confirmDiscard = false) }

    fun cancel() {
        if ((current.value as? SettingsEditorState.Editing)?.saving == true) return
        read?.cancel()
        current.value = SettingsEditorState.Finished
    }
}

private fun List<String>.replacing(index: Int, value: String) =
    mapIndexed { position, previous -> if (position == index) value else previous }
