package arg.adegtiarev.heartratetraining.zones

import arg.adegtiarev.heartratetraining.settings.SettingsRepository
import arg.adegtiarev.heartratetraining.settings.SettingsState
import arg.adegtiarev.heartratetraining.settings.TrainingSettings
import arg.adegtiarev.heartratetraining.ui.SettingsEditorState
import arg.adegtiarev.heartratetraining.ui.SettingsViewModel
import arg.adegtiarev.heartratetraining.workout.RiderProfile
import arg.adegtiarev.heartratetraining.workout.Sex
import java.io.IOException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ZoneSettingsViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val saved = ZoneConfiguration.create(listOf(100, 120, 145, 170), listOf(1, 2, 0, 0xFFFFFF, 2))!!
    private var fail = false
    private var writes = 0
    private val gate = CompletableDeferred<Unit>()
    private val repository = object : SettingsRepository {
        override val settings = MutableStateFlow<SettingsState>(TrainingSettings(saved))
        override fun retry() = Unit
        override suspend fun save(settings: TrainingSettings) {
            writes++
            gate.await()
            if (fail) throw IOException("fixture")
            this.settings.value = settings
        }
    }
    private lateinit var model: SettingsViewModel
    private val editor get() = model.state.value as SettingsEditorState.Editing

    @Before fun start() { Dispatchers.setMain(dispatcher) }
    @After fun stop() { Dispatchers.resetMain() }

    @Test fun recalculationAndFailedSavePreserveColorsAndRetryCommitsOnce() = runTest {
        model = SettingsViewModel(repository)
        runCurrent()
        model.setColor(2, "1234ab")
        model.setSource(MaximumSource.AdultAge)
        model.setInput("35")
        assertEquals(saved.thresholds, editor.draft.starts)
        model.calculate()
        assertEquals(listOf(110, 128, 147, 165), editor.draft.starts)
        val expected = editor.draft.configuration()!!
        assertEquals(listOf(1, 2, 0x1234AB, 0xFFFFFF, 2), expected.colors)
        fail = true
        model.save()
        model.save()
        model.cancel()
        runCurrent()
        assertTrue(editor.saving)
        gate.complete(Unit)
        runCurrent()
        assertEquals(1, writes)
        assertTrue(editor.saveFailed)
        assertEquals(expected, editor.draft.configuration())
        assertEquals(TrainingSettings(saved), repository.settings.value)
        fail = false
        model.save()
        runCurrent()
        assertEquals(SettingsEditorState.Finished, model.state.value)
        assertEquals(TrainingSettings(expected), repository.settings.value)
    }

    @Test fun invalidOrCancelledEditsNeverWriteAndReopeningStartsFromDisk() = runTest {
        model = SettingsViewModel(repository)
        runCurrent()
        model.setThreshold(0, "")
        model.save()
        assertTrue(editor.showErrors)
        model.back()
        assertTrue(editor.confirmDiscard)
        model.keepEditing()
        assertEquals("", editor.draft.thresholds[0])
        model.cancel()
        model = SettingsViewModel(repository)
        runCurrent()
        assertEquals(saved, editor.draft.configuration())
        assertEquals(0, writes)
    }

    @Test fun failedReadsStayDistinctFromFirstUseAndRetryCanRecover() = runTest {
        repository.settings.value = SettingsState.ReadError
        model = SettingsViewModel(repository)
        runCurrent()
        assertEquals(SettingsEditorState.LoadFailed(false), model.state.value)
        repository.settings.value = SettingsState.Invalid
        model.retryRead()
        runCurrent()
        assertEquals(SettingsEditorState.LoadFailed(true), model.state.value)
        model.replaceInvalid()
        assertNull(editor.draft.configuration())
        assertEquals(0, writes)
        model.cancel()
        repository.settings.value = TrainingSettings()
        model = SettingsViewModel(repository)
        runCurrent()
        assertTrue(editor.draft.thresholds.all(String::isEmpty))
        assertEquals(5, editor.draft.palette.size)
    }

    @Test fun optionalProfileValidatesWithoutZonesAndCanBeRemoved() = runTest {
        repository.settings.value = TrainingSettings()
        model = SettingsViewModel(repository)
        runCurrent()
        model.setWeight("75,5")
        model.save()
        assertTrue(editor.profileInvalid)
        assertFalse(editor.zonesInvalid)
        model.setSex(Sex.Male)
        model.setAge("17")
        model.save()
        assertTrue(editor.profileInvalid)
        model.setAge("35")
        model.setWeight("-1")
        model.save()
        assertTrue(editor.profileInvalid)
        assertEquals(0, writes)
        model.setWeight("75,5")
        model.back()
        assertTrue(editor.confirmDiscard)
        model.keepEditing()
        gate.complete(Unit)
        model.save()
        runCurrent()
        val profile = RiderProfile(Sex.Male, 35, 75.5)
        assertEquals(TrainingSettings(profile = profile), repository.settings.value)
        model = SettingsViewModel(repository)
        runCurrent()
        assertEquals(profile, editor.profile.profile())
        model.clearProfile()
        model.save()
        runCurrent()
        assertEquals(TrainingSettings(), repository.settings.value)
    }
}
