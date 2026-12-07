package arg.adegtiarev.heartratetraining

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.test.platform.app.InstrumentationRegistry
import arg.adegtiarev.heartratetraining.settings.DataStoreTrainingSettings
import arg.adegtiarev.heartratetraining.settings.SettingsState
import arg.adegtiarev.heartratetraining.settings.TrainingSettings
import arg.adegtiarev.heartratetraining.workout.RiderProfile
import arg.adegtiarev.heartratetraining.workout.Sex
import arg.adegtiarev.heartratetraining.zones.ZoneConfiguration
import java.io.File
import java.io.IOException
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ZoneDataStoreTest {
    @get:Rule val folder = TemporaryFolder(InstrumentationRegistry.getInstrumentation().targetContext.cacheDir)
    private val file get() = File(folder.root, "zones.preferences_pb")
    private val a = ZoneConfiguration.create(listOf(100, 120, 140, 160), listOf(0, 1, 2, 0xFFFFFF, 1))!!
    private val b = ZoneConfiguration.create(listOf(100, 125, 140, 160), listOf(0, 0x183D6C, 2, 0xFFFFFF, 1))!!

    private suspend fun withStore(path: File = file, block: suspend (DataStore<Preferences>) -> Unit) {
        val owner = SupervisorJob()
        try {
            block(PreferenceDataStoreFactory.create(scope = CoroutineScope(Dispatchers.IO + owner)) { path })
        } finally {
            owner.cancelAndJoin()
        }
    }

    private suspend fun DataStoreTrainingSettings.loaded() = settings.first { it != SettingsState.Loading }

    @Test fun twoEditsAndTwoReopensPreserveEveryField() = runBlocking {
        withStore {
            val repo = DataStoreTrainingSettings(it)
            assertEquals(TrainingSettings(), repo.loaded())
            repo.save(TrainingSettings(a))
        }
        withStore {
            val repo = DataStoreTrainingSettings(it)
            assertEquals(TrainingSettings(a), repo.loaded())
            repo.save(TrainingSettings(b))
        }
        repeat(2) { withStore { assertEquals(TrainingSettings(b), DataStoreTrainingSettings(it).loaded()) } }
    }

    @Test fun profilePersistsIndependentlyOfTheZoneConfiguration() = runBlocking {
        val profile = RiderProfile(Sex.Female, 34, 63.5)
        withStore { DataStoreTrainingSettings(it).save(TrainingSettings(profile = profile)) }
        withStore {
            val repo = DataStoreTrainingSettings(it)
            assertEquals(TrainingSettings(profile = profile), repo.loaded())
            repo.save(TrainingSettings(a, profile))
        }
        withStore {
            val repo = DataStoreTrainingSettings(it)
            assertEquals(TrainingSettings(a, profile), repo.loaded())
            repo.save(TrainingSettings(a))
        }
        withStore { assertEquals(TrainingSettings(a), DataStoreTrainingSettings(it).loaded()) }
    }

    @Test fun incompleteWrongTypeAndOutOfOrderValuesStayInvalidUntilExplicitSave() = runBlocking {
        withStore { store ->
            val repo = DataStoreTrainingSettings(store)
            store.edit { it[intPreferencesKey("version")] = 1 }
            assertEquals(SettingsState.Invalid, repo.loaded())
            repo.save(TrainingSettings(a))
            store.edit { it[stringPreferencesKey("zone_2_start")] = "broken" }
            assertEquals(SettingsState.Invalid, repo.loaded())
            repo.save(TrainingSettings(a))
            store.edit { it[intPreferencesKey("zone_3_start")] = 99 }
            assertEquals(SettingsState.Invalid, repo.loaded())
            repo.save(TrainingSettings(b))
            assertEquals(TrainingSettings(b), repo.loaded())
        }
    }

    @Test fun unreadableFileIsReportedAndCanBeRetried() = runBlocking {
        file.writeBytes(byteArrayOf(0xFF.toByte(), 0xFF.toByte()))
        withStore {
            val repo = DataStoreTrainingSettings(it)
            assertEquals(SettingsState.ReadError, repo.loaded())
            // Simulate the unreadable file becoming available again in this isolated store.
            file.delete()
            repo.retry()
            assertEquals(TrainingSettings(), repo.loaded())
        }
    }

    @Test fun aFailedDiskWriteCanBeRetriedWithTheCompleteConfiguration() = runBlocking {
        val parent = folder.newFile("unavailable-directory")
        withStore(File(parent, "zones.preferences_pb")) {
            val repo = DataStoreTrainingSettings(it)
            try {
                repo.save(TrainingSettings(b))
                fail("Writing below a regular file must fail")
            } catch (_: IOException) {
                check(parent.delete() && parent.mkdir())
            }
            repo.save(TrainingSettings(b))
            assertEquals(TrainingSettings(b), repo.loaded())
        }
    }
}
