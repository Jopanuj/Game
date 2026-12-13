package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppPreferences
import com.example.model.ControlStyle
import com.example.model.GameMode
import com.example.model.GraphicsQuality
import com.example.model.RouteId
import com.example.model.VehicleType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.keralaDataStore by preferencesDataStore(name = "kerala_drive_prefs")

class PreferencesRepository(private val context: Context) {

    private val keyRoute = stringPreferencesKey("selected_route")
    private val keyVehicle = stringPreferencesKey("selected_vehicle")
    private val keyMode = stringPreferencesKey("game_mode")
    private val keyControlStyle = stringPreferencesKey("control_style")
    private val keyGraphics = stringPreferencesKey("graphics_quality")
    private val keySound = booleanPreferencesKey("sound_enabled")
    private val keyHaptics = booleanPreferencesKey("haptics_enabled")

    private fun bestKey(routeId: RouteId) = intPreferencesKey("best_dist_${routeId.id}")

    val preferencesFlow: Flow<AppPreferences> = context.keralaDataStore.data.map { prefs ->
        val bestMap = RouteId.entries.associateWith { route ->
            prefs[bestKey(route)] ?: 0
        }
        AppPreferences(
            selectedRoute = RouteId.fromId(prefs[keyRoute]),
            selectedVehicle = VehicleType.fromId(prefs[keyVehicle]),
            gameMode = GameMode.fromId(prefs[keyMode]),
            controlStyle = ControlStyle.fromId(prefs[keyControlStyle]),
            graphicsQuality = GraphicsQuality.fromId(prefs[keyGraphics]),
            soundEnabled = prefs[keySound] ?: true,
            hapticsEnabled = prefs[keyHaptics] ?: true,
            bestDistancesMeters = bestMap
        )
    }

    suspend fun setSelectedRoute(routeId: RouteId) {
        context.keralaDataStore.edit { it[keyRoute] = routeId.id }
    }

    suspend fun setSelectedVehicle(vehicle: VehicleType) {
        context.keralaDataStore.edit { it[keyVehicle] = vehicle.id }
    }

    suspend fun setGameMode(mode: GameMode) {
        context.keralaDataStore.edit { it[keyMode] = mode.id }
    }

    suspend fun setControlStyle(style: ControlStyle) {
        context.keralaDataStore.edit { it[keyControlStyle] = style.id }
    }

    suspend fun setGraphicsQuality(quality: GraphicsQuality) {
        context.keralaDataStore.edit { it[keyGraphics] = quality.id }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.keralaDataStore.edit { it[keySound] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.keralaDataStore.edit { it[keyHaptics] = enabled }
    }

    suspend fun updateBestDistanceIfHigher(routeId: RouteId, meters: Int) {
        context.keralaDataStore.edit { prefs ->
            val key = bestKey(routeId)
            val current = prefs[key] ?: 0
            if (meters > current) {
                prefs[key] = meters
            }
        }
    }
}
