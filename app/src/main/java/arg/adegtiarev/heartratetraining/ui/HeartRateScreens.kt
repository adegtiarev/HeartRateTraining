package arg.adegtiarev.heartratetraining.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import arg.adegtiarev.heartratetraining.R
import arg.adegtiarev.heartratetraining.data.WorkoutLibrary
import arg.adegtiarev.heartratetraining.sensor.SensorAccess
import arg.adegtiarev.heartratetraining.workout.WorkoutError
import arg.adegtiarev.heartratetraining.workout.WorkoutPhase
import arg.adegtiarev.heartratetraining.workout.reading
import arg.adegtiarev.heartratetraining.zones.ZoneConfiguration
import arg.adegtiarev.heartratetraining.zones.ZoneSettings
import arg.adegtiarev.heartratetraining.zones.ZoneSettingsRepository
import kotlinx.serialization.Serializable

@Serializable
private data object HomeRoute : NavKey

@Serializable
private data object ZoneSettingsRoute : NavKey

// Older versions saved this key in the Android back stack while a workout was open.
@Serializable private data object WorkoutRoute : NavKey
@Serializable private data object HistoryRoute : NavKey
@Serializable private data class ResultsRoute(val id: String, val pending: Boolean) : NavKey

@Composable
fun HeartRateScreens(
    home: HomeViewModel,
    zones: ZoneSettingsRepository,
    legacyLocation: Boolean,
    openPermissionSettings: Boolean,
    onPermission: () -> Unit,
    onEnableBluetooth: () -> Unit,
    onEnableLocation: () -> Unit,
    onBackgroundChanged: (Color) -> Unit,
    workouts: WorkoutViewModel,
    library: WorkoutLibrary,
    onStartWorkout: (ZoneConfiguration?) -> Unit,
    onShowOverlay: (String) -> Unit,
    onOverlaySettings: (String) -> Unit,
    notificationVisit: Int = 0,
    explainNotifications: Boolean = false,
) {
    val state by home.state.collectAsStateWithLifecycle()
    val session by workouts.session.collectAsStateWithLifecycle()
    val ride = session.ride
    val backStack = rememberNavBackStack(HomeRoute)
    remember(backStack) { backStack.remove(WorkoutRoute) }
    fun back() { if (backStack.size > 1) backStack.removeLastOrNull() }
    fun returnHome() {
        while (backStack.size > 1) backStack.removeLastOrNull()
    }
    val review = ride?.phase == WorkoutPhase.Review
    LaunchedEffect(notificationVisit) {
        if (notificationVisit > 0) {
            returnHome()
            if (ride?.phase == WorkoutPhase.Review) backStack.add(ResultsRoute(ride.id, true))
        }
    }
    LaunchedEffect(session.loading, ride?.id, review) {
        if (session.loading) return@LaunchedEffect
        val top = backStack.lastOrNull()
        if (ride?.phase == WorkoutPhase.Review && top == HomeRoute) {
            backStack.add(ResultsRoute(ride.id, true))
        } else if (ride == null && top is ResultsRoute && top.pending) {
            back()
            if (top.id == session.savedId) backStack.add(HistoryRoute)
        }
    }
    val activeRide = ride?.takeIf { it.phase == WorkoutPhase.Recording || it.phase == WorkoutPhase.Paused }
    val homeZone = if (activeRide == null) state.zone else activeRide.reading(state.sensor.sample).zone
    val background = homeZone?.takeIf { backStack.lastOrNull() == HomeRoute }?.let { opaqueRgb(it.rgb) }
        ?: MaterialTheme.colorScheme.background
    LaunchedEffect(background) { onBackgroundChanged(background) }
    NavDisplay(
        backStack = backStack,
        onBack = { if (backStack.size > 1) backStack.removeLastOrNull() },
        entryDecorators = listOf(rememberSaveableStateHolderNavEntryDecorator(), rememberViewModelStoreNavEntryDecorator()),
        entryProvider = entryProvider {
            entry<HomeRoute> {
                val overlay by workouts.overlayState.collectAsStateWithLifecycle()
                val activeMs = if (activeRide?.phase == WorkoutPhase.Recording) {
                    workouts.activeTimeMs.collectAsStateWithLifecycle(initialValue = activeRide.activeMs).value
                } else activeRide?.activeMs ?: 0L
                HomeScreen(
                    home = state, legacyLocation = legacyLocation, openPermissionSettings = openPermissionSettings,
                    onPermission = onPermission, onEnableBluetooth = onEnableBluetooth, onEnableLocation = onEnableLocation,
                    onFind = home::findStraps, onRetry = home::retry, onDisconnect = home::disconnect, onSelect = home::select,
                    onZoneSettings = { if (backStack.last() == HomeRoute) backStack.add(ZoneSettingsRoute) },
                    onRetryZones = home::retryZones,
                    onKeepScreenOnChange = home::setKeepScreenOn,
                    onHistory = { if (backStack.lastOrNull() == HomeRoute) backStack.add(HistoryRoute) },
                    onWorkoutAction = {
                        when (ride?.phase) {
                            WorkoutPhase.Recording -> workouts.pause(ride.id)
                            WorkoutPhase.Paused -> workouts.resume(ride.id)
                            WorkoutPhase.Review -> if (backStack.last() == HomeRoute) backStack.add(ResultsRoute(ride.id, true))
                            null -> when (state.sensor.access) {
                                SensorAccess.PermissionNeeded -> onPermission()
                                SensorAccess.BluetoothOff -> onEnableBluetooth()
                                SensorAccess.LocationOff -> onEnableLocation()
                                SensorAccess.Ready -> onStartWorkout((state.settings as? ZoneSettings.Saved)?.configuration)
                                else -> Unit
                            }
                            else -> Unit
                        }
                    },
                    zone = homeZone, workoutPhase = ride?.phase, activeMs = activeMs,
                    onFinish = { activeRide?.let { workouts.finish(it.id) } },
                    overlay = overlay?.takeIf { it.rideId == activeRide?.id }?.phase,
                    onShowOverlay = { activeRide?.let { onShowOverlay(it.id) } },
                    onHideOverlay = { activeRide?.let { workouts.hideOverlay(it.id) } },
                    onOverlaySettings = { activeRide?.let { onOverlaySettings(it.id) } },
                    startEnabled = ride != null || (!session.loading && !session.starting &&
                        session.error != WorkoutError.Storage && (state.settings is ZoneSettings.Saved ||
                        state.settings == ZoneSettings.Unconfigured) && state.sensor.access !in
                        setOf(SensorAccess.Unavailable, SensorAccess.Checking)),
                    workoutError = when (session.error) {
                        WorkoutError.Service -> R.string.workout_service_error
                        WorkoutError.Storage -> R.string.workout_storage_error
                        null -> null
                    },
                    onRetryWorkout = workouts::retry,
                    explainNotifications = explainNotifications && ride == null,
                )
            }
            entry<HistoryRoute> {
                val model = viewModel { HistoryViewModel(library) }
                val history by model.state.collectAsStateWithLifecycle()
                HistoryScreen(history, { id ->
                    if (backStack.lastOrNull() == HistoryRoute) backStack.add(ResultsRoute(id, false))
                }, ::back, model::retry)
            }
            entry<ResultsRoute> { route ->
                val model = viewModel { WorkoutResultsViewModel(route.id, library) }
                val result by model.state.collectAsStateWithLifecycle()
                WorkoutResultsScreen(result, route.pending, ::back, model::retry,
                    { workouts.decide(route.id, true) }, { workouts.decide(route.id, false) },
                    session.error == WorkoutError.Storage)
            }
            entry<ZoneSettingsRoute> {
                val model = viewModel { ZoneSettingsViewModel(zones) }
                val editor by model.state.collectAsStateWithLifecycle()
                LaunchedEffect(editor == ZoneEditorState.Finished) {
                    if (editor == ZoneEditorState.Finished && backStack.lastOrNull() == ZoneSettingsRoute) {
                        backStack.removeLastOrNull()
                    }
                }
                ZoneSettingsScreen(editor, model)
            }
        },
    )
}
