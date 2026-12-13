package com.example.model

enum class GameMode(val id: String) {
    FREE_DRIVE("free_drive"),
    CHALLENGE("challenge");

    companion object {
        fun fromId(id: String?): GameMode = entries.firstOrNull { it.id == id } ?: FREE_DRIVE
    }
}

enum class ControlStyle(val id: String) {
    BUTTONS("buttons"),
    WHEEL("wheel");

    companion object {
        fun fromId(id: String?): ControlStyle = entries.firstOrNull { it.id == id } ?: BUTTONS
    }
}

enum class GraphicsQuality(val id: String, val label: String) {
    CLASSIC("classic", "Classic"),
    HIGH("high", "High 3D");

    fun toggled(): GraphicsQuality = if (this == HIGH) CLASSIC else HIGH

    companion object {
        fun fromId(id: String?): GraphicsQuality = entries.firstOrNull { it.id == id } ?: HIGH
    }
}

enum class CameraView(val label: String) {
    CHASE("CHASE"),
    FAR_CHASE("FAR"),
    COCKPIT("COCKPIT");

    fun next(): CameraView = entries[(ordinal + 1) % entries.size]
}

enum class PacenoteSeverity {
    EASY,
    MEDIUM,
    SHARP,
    HAZARD
}

data class PacenoteCallout(
    val direction: Int, // -1 left, 0 straight/hazard, +1 right
    val headline: String,
    val detail: String,
    val severity: PacenoteSeverity
)

enum class AppScreen {
    HOME,
    DRIVE
}

enum class RunEndReason {
    OUT_OF_FUEL,
    VEHICLE_DAMAGED
}

data class AppPreferences(
    val selectedRoute: RouteId = RouteId.MUNNAR_HAIRPINS,
    val selectedVehicle: VehicleType = VehicleType.JEEP_4X4,
    val gameMode: GameMode = GameMode.FREE_DRIVE,
    val controlStyle: ControlStyle = ControlStyle.BUTTONS,
    val graphicsQuality: GraphicsQuality = GraphicsQuality.HIGH,
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val bestDistancesMeters: Map<RouteId, Int> = emptyMap()
)

data class ControlInput(
    val steerLeft: Boolean = false,
    val steerRight: Boolean = false,
    val wheelSteerAxis: Float = 0f,
    val gasPressed: Boolean = false,
    val brakePressed: Boolean = false,
    val handbrakePressed: Boolean = false
)

data class HudState(
    val speedKmh: Int = 0,
    val gearLabel: String = "1",
    val distanceMeters: Int = 0,
    val score: Int = 0,
    val cleanPasses: Int = 0,
    val fuel: Float = 1f,
    val health: Float = 1f,
    val surface: SurfaceType = SurfaceType.ASPHALT,
    val cameraView: CameraView = CameraView.CHASE,
    val is4x4Engaged: Boolean = false,
    val headlightsOn: Boolean = false,
    val isDrifting: Boolean = false,
    val isPaused: Boolean = false,
    val runEndReason: RunEndReason? = null,
    val activeCheckpointBanner: String? = null,
    val activeToast: String? = null,
    val pacenote: PacenoteCallout? = null,
    val peakSpeedKmh: Int = 0,
    val isOffRoadShoulder: Boolean = false
)
