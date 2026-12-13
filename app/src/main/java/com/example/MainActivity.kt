package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.AppScreen
import com.example.ui.screens.DriveScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.theme.ForestDeep
import com.example.ui.theme.KeralaDriveTheme
import com.example.viewmodel.GameViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            KeralaDriveTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = ForestDeep
                ) {
                    KeralaDriveApp()
                }
            }
        }
    }
}

@Composable
fun KeralaDriveApp(
    viewModel: GameViewModel = viewModel()
) {
    val screen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val hudState by viewModel.hudState.collectAsStateWithLifecycle()
    val worldState by viewModel.worldState.collectAsStateWithLifecycle()

    when (screen) {
        AppScreen.HOME -> {
            HomeScreen(
                preferences = preferences,
                onSelectRoute = viewModel::selectRoute,
                onSelectVehicle = viewModel::selectVehicle,
                onSelectMode = viewModel::selectMode,
                onSelectControlStyle = viewModel::selectControlStyle,
                onSelectGraphicsQuality = viewModel::selectGraphicsQuality,
                onToggleSound = viewModel::toggleSound,
                onToggleHaptics = viewModel::toggleHaptics,
                onStartDrive = viewModel::startDrive
            )
        }
        AppScreen.DRIVE -> {
            val engine = viewModel.activeEngine
            val render = worldState
            if (engine != null && render != null) {
                DriveScreen(
                    engine = engine,
                    worldState = render,
                    hudState = hudState,
                    route = preferences.selectedRoute,
                    vehicle = preferences.selectedVehicle,
                    gameMode = preferences.gameMode,
                    controlStyle = preferences.controlStyle,
                    graphicsQuality = preferences.graphicsQuality,
                    bestMeters = preferences.bestDistancesMeters[preferences.selectedRoute] ?: 0,
                    onStepFrame = viewModel::stepFrame,
                    onTogglePause = viewModel::togglePause,
                    onCycleCamera = viewModel::cycleCameraView,
                    onToggleGraphicsQuality = {
                        viewModel.selectGraphicsQuality(preferences.graphicsQuality.toggled())
                    },
                    onToggle4x4 = viewModel::toggle4x4,
                    onToggleHeadlights = viewModel::toggleHeadlights,
                    onHonkHorn = viewModel::honkHorn,
                    onRestart = viewModel::restartDrive,
                    onExitToGarage = viewModel::exitToGarage
                )
            }
        }
    }
}
