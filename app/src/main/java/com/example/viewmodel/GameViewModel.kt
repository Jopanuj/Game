package com.example.viewmodel

import android.app.Application
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.PreferencesRepository
import com.example.engine.DrivingEngine
import com.example.engine.DrivingEvent
import com.example.engine.KeralaSoundEngine
import com.example.engine.WorldRenderState
import com.example.model.AppPreferences
import com.example.model.AppScreen
import com.example.model.ControlInput
import com.example.model.ControlStyle
import com.example.model.GameMode
import com.example.model.HudState
import com.example.model.RouteId
import com.example.model.VehicleType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo = PreferencesRepository(application.applicationContext)
    val soundEngine = KeralaSoundEngine()

    val preferences: StateFlow<AppPreferences> = prefsRepo.preferencesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AppPreferences()
    )

    private val _currentScreen = MutableStateFlow(AppScreen.HOME)
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    private val _hudState = MutableStateFlow(HudState())
    val hudState: StateFlow<HudState> = _hudState.asStateFlow()

    private val _worldState = MutableStateFlow<WorldRenderState?>(null)
    val worldState: StateFlow<WorldRenderState?> = _worldState.asStateFlow()

    var activeEngine: DrivingEngine? = null
        private set

    private var activeRoute: RouteId = RouteId.MUNNAR_HAIRPINS
    private var activeVehicle: VehicleType = VehicleType.JEEP_4X4
    private var activeMode: GameMode = GameMode.FREE_DRIVE
    private var lastSavedMeters: Int = 0

    init {
        viewModelScope.launch {
            preferences.collect { prefs ->
                soundEngine.enabled = prefs.soundEnabled
            }
        }
    }

    fun selectRoute(route: RouteId) {
        viewModelScope.launch { prefsRepo.setSelectedRoute(route) }
    }

    fun selectVehicle(vehicle: VehicleType) {
        viewModelScope.launch { prefsRepo.setSelectedVehicle(vehicle) }
    }

    fun selectMode(mode: GameMode) {
        viewModelScope.launch { prefsRepo.setGameMode(mode) }
    }

    fun selectControlStyle(style: ControlStyle) {
        viewModelScope.launch { prefsRepo.setControlStyle(style) }
    }

    fun selectGraphicsQuality(quality: com.example.model.GraphicsQuality) {
        viewModelScope.launch { prefsRepo.setGraphicsQuality(quality) }
    }

    fun toggleSound() {
        val next = !preferences.value.soundEnabled
        soundEngine.enabled = next
        viewModelScope.launch { prefsRepo.setSoundEnabled(next) }
    }

    fun toggleHaptics() {
        val next = !preferences.value.hapticsEnabled
        viewModelScope.launch { prefsRepo.setHapticsEnabled(next) }
    }

    fun startDrive() {
        val prefs = preferences.value
        activeRoute = prefs.selectedRoute
        activeVehicle = prefs.selectedVehicle
        activeMode = prefs.gameMode
        lastSavedMeters = 0

        val engine = DrivingEngine(activeRoute, activeVehicle, activeMode)
        activeEngine = engine
        _worldState.value = engine.snapshotWorld(brakePressed = false)
        _hudState.value = engine.snapshotHud()
        _currentScreen.value = AppScreen.DRIVE
    }

    fun restartDrive() {
        startDrive()
    }

    fun exitToGarage() {
        persistBestDistanceNow()
        activeEngine = null
        _worldState.value = null
        _currentScreen.value = AppScreen.HOME
    }

    fun togglePause() {
        val engine = activeEngine ?: return
        val nextPaused = !_hudState.value.isPaused
        engine.setPaused(nextPaused)
        _hudState.value = engine.snapshotHud()
        if (nextPaused) persistBestDistanceNow()
    }

    fun setPaused(paused: Boolean) {
        val engine = activeEngine ?: return
        engine.setPaused(paused)
        _hudState.value = engine.snapshotHud()
        if (paused) persistBestDistanceNow()
    }

    fun cycleCameraView() {
        val engine = activeEngine ?: return
        engine.cycleCameraView()
        _hudState.value = engine.snapshotHud()
        vibratePulse(20L, 90)
    }

    fun toggle4x4() {
        val engine = activeEngine ?: return
        engine.toggle4x4()
        _hudState.value = engine.snapshotHud()
        vibratePulse(28L, 120)
    }

    fun toggleHeadlights() {
        val engine = activeEngine ?: return
        engine.toggleHeadlights()
        _hudState.value = engine.snapshotHud()
    }

    fun honkHorn() {
        val engine = activeEngine ?: return
        engine.triggerHorn()
        soundEngine.playHorn(activeVehicle)
        vibratePulse(35L, 140)
    }

    fun stepFrame(dtSeconds: Float, input: ControlInput) {
        val engine = activeEngine ?: return
        engine.step(dtSeconds, input) { event ->
            handleEvent(event)
        }
        val hud = engine.snapshotHud()
        _hudState.value = hud
        _worldState.value = engine.snapshotWorld(brakePressed = input.brakePressed)

        if (hud.distanceMeters - lastSavedMeters >= 100 || hud.runEndReason != null) {
            persistBestDistanceNow()
        }
    }

    private fun handleEvent(event: DrivingEvent) {
        when (event) {
            DrivingEvent.LightBump -> {
                soundEngine.playBump(heavy = false)
                vibratePulse(32L, 110)
            }
            DrivingEvent.HeavyImpact -> {
                soundEngine.playBump(heavy = true)
                vibratePulse(75L, 220)
            }
            DrivingEvent.PickupCollected -> {
                soundEngine.playPickupChime()
                vibratePulse(24L, 90)
            }
            is DrivingEvent.CheckpointReached -> {
                soundEngine.playPickupChime()
                vibratePulse(45L, 150)
            }
        }
    }

    private fun persistBestDistanceNow() {
        val dist = activeEngine?.worldZ?.toInt() ?: return
        if (dist > lastSavedMeters) {
            lastSavedMeters = dist
            viewModelScope.launch {
                prefsRepo.updateBestDistanceIfHigher(activeRoute, dist)
            }
        }
    }

    private fun vibratePulse(durationMs: Long, amplitude: Int) {
        if (!preferences.value.hapticsEnabled) return
        runCatching {
            val ctx = getApplication<Application>().applicationContext
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = ctx.getSystemService(VibratorManager::class.java)
                manager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                ctx.getSystemService(Vibrator::class.java)
            }
            if (vibrator != null && vibrator.hasVibrator()) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(durationMs)
                }
            }
        }
    }
}
