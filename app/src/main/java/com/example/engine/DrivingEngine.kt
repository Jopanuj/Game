package com.example.engine

import androidx.compose.ui.graphics.Color
import com.example.model.CameraView
import com.example.model.ControlInput
import com.example.model.GameMode
import com.example.model.HudState
import com.example.model.PacenoteCallout
import com.example.model.PacenoteSeverity
import com.example.model.RouteId
import com.example.model.RunEndReason
import com.example.model.SurfaceType
import com.example.model.VehicleType
import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sign
import kotlin.math.sin
import kotlin.random.Random

enum class TrafficKind(
    val widthM: Float,
    val lengthM: Float,
    val baseSpeedKmh: Float
) {
    KSRTC_BUS(2.45f, 7.6f, 44f),
    AUTO(1.45f, 2.65f, 36f),
    ESTATE_JEEP(1.9f, 3.85f, 48f),
    TOURIST_VAN(2.05f, 4.6f, 52f)
}

enum class HazardKind {
    MUD_PUDDLE,
    SPEED_BREAKER,
    ROCK_RUT,
    FALLEN_BRANCH
}

enum class PickupKind {
    FUEL_CAN,
    REPAIR_WRENCH
}

enum class PropKind {
    COCONUT_PALM,
    TEA_BUSH,
    EUCALYPTUS,
    CHAYAKADA_SHOP,
    BAMBOO_CLUSTER,
    HOUSEBOAT,
    CHEVRON_SIGN,
    MILESTONE
}

data class TrafficEntity(
    val id: Int,
    val kind: TrafficKind,
    var z: Float,
    var laneOffsetM: Float, // meters from road center
    val oncoming: Boolean,
    val speedKmh: Float,
    val bodyColor: Color,
    var yieldedOffsetM: Float = 0f,
    var passedByPlayer: Boolean = false
)

data class HazardEntity(
    val id: Int,
    val kind: HazardKind,
    val z: Float,
    val offsetM: Float,
    val widthM: Float,
    val lengthM: Float,
    var triggered: Boolean = false
)

data class PickupEntity(
    val id: Int,
    val kind: PickupKind,
    val z: Float,
    val offsetM: Float,
    var collected: Boolean = false
)

data class RoadsideProp(
    val id: Int,
    val kind: PropKind,
    val z: Float,
    val sideOffsetM: Float, // meters from road center (left negative, right positive)
    val scale: Float,
    val variant: Int
)

data class Particle3D(
    var x: Float,
    var y: Float,
    var z: Float,
    var vx: Float,
    var vy: Float,
    var vz: Float,
    var life: Float,
    val maxLife: Float,
    val sizeM: Float,
    val color: Color
)

data class RainDrop(
    var sx: Float,
    var sy: Float,
    val speed: Float,
    val length: Float
)

sealed interface DrivingEvent {
    data object LightBump : DrivingEvent
    data object HeavyImpact : DrivingEvent
    data object PickupCollected : DrivingEvent
    data class CheckpointReached(val name: String) : DrivingEvent
}

/**
 * Snapshot passed to the OpenGL ES 2.0 3D Renderer every frame.
 * All spatial positions are in real 3D world meters (+X right, +Y up, +Z forward).
 */
data class WorldRenderState(
    val route: RouteId,
    val vehicle: VehicleType,
    val cameraView: CameraView,
    val worldZ: Float,
    val playerX: Float,
    val playerY: Float,
    val playerYawRad: Float,       // road heading + drift slip
    val playerPitchRad: Float,     // road uphill/downhill pitch
    val playerRollRad: Float,      // cornering body roll
    val steerVisualAngle: Float,   // -1..1 for 3D front wheel turn
    val wheelSpinDeg: Float,       // cumulative 3D wheel spin
    val speedKmh: Float,
    val bounceOffsetY: Float,
    val shakeIntensity: Float,
    val headlightsOn: Boolean,
    val brakeLightsOn: Boolean,
    val is4x4Engaged: Boolean,
    val isDrifting: Boolean,
    val hornPulse: Float,
    val lightningAlpha: Float,
    val timeSeconds: Float,
    val surface: SurfaceType,
    val traffic: List<TrafficEntity>,
    val hazards: List<HazardEntity>,
    val pickups: List<PickupEntity>,
    val props: List<RoadsideProp>,
    val particles: List<Particle3D>,
    val rainDrops: List<RainDrop>
)

class DrivingEngine(
    private val route: RouteId,
    private val vehicle: VehicleType,
    private val gameMode: GameMode
) {
    private val rng = Random(System.currentTimeMillis())

    var worldZ: Float = 0f
        private set
    private var playerLateralOffsetM: Float = 1.6f // starts in right/left lane cleanly on road
    private var speedKmh: Float = 0f
    private var lateralVelMps: Float = 0f
    private var steerSmoothed: Float = 0f
    private var driftSlipRad: Float = 0f
    private var rollRad: Float = 0f
    private var wheelSpinDeg: Float = 0f
    private var bouncePhase: Float = 0f
    private var bounceIntensity: Float = 0f
    private var shakeTimer: Float = 0f
    private var shakeStrength: Float = 0f
    private var timeSeconds: Float = 0f

    private var fuel: Float = 1f
    private var health: Float = 1f
    private var score: Int = 0
    private var cleanPasses: Int = 0
    private var peakSpeedKmh: Int = 0
    private var cameraView: CameraView = CameraView.CHASE
    private var is4x4Engaged: Boolean = vehicle.has4x4LowRange && route == RouteId.MONSOON_OFFROAD
    private var headlightsOn: Boolean = route == RouteId.MUNNAR_HAIRPINS || route == RouteId.MONSOON_OFFROAD
    private var isDrifting: Boolean = false
    private var isPaused: Boolean = false
    private var runEndReason: RunEndReason? = null

    private var hornPulse: Float = 0f
    private var lightningAlpha: Float = 0f
    private var nextLightningAt: Float = 5f + rng.nextFloat() * 8f

    private var nextEntityId: Int = 1
    private var spawnedUpToZ: Float = 18f
    private var nextCheckpointIndex: Int = 0
    private var checkpointBannerText: String? = null
    private var checkpointBannerTimer: Float = 0f
    private var toastText: String? = null
    private var toastTimer: Float = 0f

    private val traffic = mutableListOf<TrafficEntity>()
    private val hazards = mutableListOf<HazardEntity>()
    private val pickups = mutableListOf<PickupEntity>()
    private val props = mutableListOf<RoadsideProp>()
    private val particles = mutableListOf<Particle3D>()
    private val rainDrops = mutableListOf<RainDrop>()

    // True 3D metric vehicle footprints
    val playerWidthM: Float
        get() = when (vehicle) {
            VehicleType.JEEP_4X4 -> 1.95f
            VehicleType.KSRTC_BUS -> 2.55f
            VehicleType.AUTORICKSHAW -> 1.45f
            VehicleType.HERITAGE_SEDAN -> 1.85f
        }

    val playerLengthM: Float
        get() = when (vehicle) {
            VehicleType.JEEP_4X4 -> 3.9f
            VehicleType.KSRTC_BUS -> 7.8f
            VehicleType.AUTORICKSHAW -> 2.65f
            VehicleType.HERITAGE_SEDAN -> 4.3f
        }

    init {
        initRain()
        spawnAheadIfNeeded()
    }

    private fun initRain() {
        val dropCount = (route.rainIntensity * 75).toInt()
        repeat(dropCount) {
            rainDrops += RainDrop(
                sx = rng.nextFloat(),
                sy = rng.nextFloat(),
                speed = 1.5f + rng.nextFloat() * 1.0f,
                length = 0.03f + rng.nextFloat() * 0.03f
            )
        }
    }

    /**
     * 3D Road horizontal centerline X (in meters) at distance Z (meters).
     */
    fun roadCenterAt(z: Float): Float {
        return when (route) {
            RouteId.MUNNAR_HAIRPINS -> {
                sin(z * 0.015f) * 24f +
                    sin(z * 0.034f + 0.9f) * 13.5f +
                    cos(z * 0.008f) * 9f
            }
            RouteId.VILLAGE_ROAD -> {
                sin(z * 0.011f) * 13f + cos(z * 0.024f) * 5.5f
            }
            RouteId.MONSOON_OFFROAD -> {
                sin(z * 0.018f) * 18f + cos(z * 0.039f + 0.5f) * 9f
            }
            RouteId.COASTAL_MIX -> {
                sin(z * 0.013f) * 15f + sin(z * 0.029f) * 6.5f
            }
        }
    }

    /**
     * 3D Road vertical elevation Y (in meters) at distance Z (meters).
     * Creates dramatic Munnar hills, blind crests, and Wayanad offroad undulations!
     */
    fun roadElevationAt(z: Float): Float {
        if (isTimberBridgeAt(z)) {
            val base = when (route) {
                RouteId.MONSOON_OFFROAD -> 1.8f
                else -> 1.2f
            }
            return base
        }
        return when (route) {
            RouteId.MUNNAR_HAIRPINS -> {
                sin(z * 0.018f) * 7.5f +
                    cos(z * 0.037f) * 3.2f +
                    sin(z * 0.007f) * 5.0f
            }
            RouteId.VILLAGE_ROAD -> {
                sin(z * 0.014f) * 2.1f + cos(z * 0.031f) * 0.8f
            }
            RouteId.MONSOON_OFFROAD -> {
                val bridgeBlend = timberBridgeBlend(z)
                val hill = 2.4f + sin(z * 0.021f) * 4.4f + cos(z * 0.048f) * 1.5f
                hill * (1f - bridgeBlend) + 1.8f * bridgeBlend
            }
            RouteId.COASTAL_MIX -> {
                if (isCoastalBackwaterSection(z)) {
                    1.1f + sin(z * 0.02f) * 0.25f
                } else {
                    1.8f + sin(z * 0.019f) * 2.8f
                }
            }
        }
    }

    private fun timberBridgeBlend(z: Float): Float {
        if (route != RouteId.MONSOON_OFFROAD && route != RouteId.COASTAL_MIX) return 0f
        val cycle = ((z % 260f) + 260f) % 260f
        if (z < 90f) return 0f
        return when {
            cycle in 180f..214f -> 1f
            cycle in 164f..180f -> (cycle - 164f) / 16f
            cycle in 214f..230f -> (230f - cycle) / 16f
            else -> 0f
        }
    }

    fun roadSlopeXAt(z: Float): Float {
        val dz = 1.0f
        return (roadCenterAt(z + dz) - roadCenterAt(z - dz)) / (2f * dz)
    }

    fun roadSlopeYAt(z: Float): Float {
        val dz = 1.0f
        return (roadElevationAt(z + dz) - roadElevationAt(z - dz)) / (2f * dz)
    }

    fun isTimberBridgeAt(z: Float): Boolean {
        if (route != RouteId.MONSOON_OFFROAD && route != RouteId.COASTAL_MIX) return false
        val cycle = ((z % 260f) + 260f) % 260f
        return z > 90f && cycle in 180f..214f
    }

    fun isCoastalOffroadSection(z: Float): Boolean {
        if (route != RouteId.COASTAL_MIX) return false
        val block = ((z / 210f).toInt()) % 3
        return block == 2
    }

    fun isCoastalBackwaterSection(z: Float): Boolean {
        if (route != RouteId.COASTAL_MIX) return false
        val block = ((z / 210f).toInt()) % 3
        return block == 0
    }

    fun roadHalfWidthAt(z: Float): Float {
        return when {
            isTimberBridgeAt(z) -> 3.4f
            route == RouteId.MONSOON_OFFROAD || isCoastalOffroadSection(z) -> 4.4f
            route == RouteId.MUNNAR_HAIRPINS -> 4.7f
            else -> 5.2f
        }
    }

    fun baseSurfaceAt(z: Float): SurfaceType {
        if (isTimberBridgeAt(z)) return SurfaceType.TIMBER_BRIDGE
        return when (route) {
            RouteId.MUNNAR_HAIRPINS -> SurfaceType.WET_GHAT
            RouteId.VILLAGE_ROAD -> SurfaceType.ASPHALT
            RouteId.MONSOON_OFFROAD -> SurfaceType.LATERITE_DIRT
            RouteId.COASTAL_MIX -> {
                if (isCoastalOffroadSection(z)) SurfaceType.LATERITE_DIRT else SurfaceType.ASPHALT
            }
        }
    }

    fun cycleCameraView() {
        cameraView = cameraView.next()
        showToast("Camera: ${cameraView.label}")
    }

    fun toggle4x4() {
        if (!vehicle.has4x4LowRange) {
            showToast("Only Malabar 4x4 Jeep has Low-Range gear")
            return
        }
        is4x4Engaged = !is4x4Engaged
        showToast(if (is4x4Engaged) "4x4 LOW ENGAGED • Max Mud Traction" else "2WD HIGH • Faster Top Speed")
    }

    fun toggleHeadlights() {
        headlightsOn = !headlightsOn
    }

    fun setPaused(paused: Boolean) {
        isPaused = paused
    }

    fun triggerHorn() {
        hornPulse = 1f
        for (car in traffic) {
            val dz = car.z - worldZ
            if (!car.oncoming && dz in 2f..48f) {
                car.yieldedOffsetM = if (car.laneOffsetM >= 0f) 1.5f else -1.5f
            }
        }
    }

    private fun showToast(text: String) {
        toastText = text
        toastTimer = 2.1f
    }

    fun step(dtRaw: Float, input: ControlInput, onEvent: (DrivingEvent) -> Unit) {
        val dt = dtRaw.coerceIn(0.001f, 0.05f)
        if (isPaused || runEndReason != null) return

        timeSeconds += dt
        if (hornPulse > 0f) hornPulse = max(0f, hornPulse - dt * 2.2f)
        if (checkpointBannerTimer > 0f) {
            checkpointBannerTimer -= dt
            if (checkpointBannerTimer <= 0f) checkpointBannerText = null
        }
        if (toastTimer > 0f) {
            toastTimer -= dt
            if (toastTimer <= 0f) toastText = null
        }
        if (shakeTimer > 0f) shakeTimer = max(0f, shakeTimer - dt)

        // Wayanad monsoon thunder lightning
        if (route == RouteId.MONSOON_OFFROAD) {
            if (timeSeconds >= nextLightningAt) {
                lightningAlpha = 0.65f
                nextLightningAt = timeSeconds + 6f + rng.nextFloat() * 11f
            } else if (lightningAlpha > 0f) {
                lightningAlpha = max(0f, lightningAlpha - dt * 2.5f)
            }
        }

        val halfWidth = roadHalfWidthAt(worldZ)
        val isOffShoulder = abs(playerLateralOffsetM) > (halfWidth - playerWidthM * 0.35f)
        val currentSurface = currentPlayerSurface()
        val inDeepMud = currentSurface == SurfaceType.DEEP_MUD

        // Uphill / Downhill gravity assist on Munnar & Wayanad slopes!
        val gradeY = roadSlopeYAt(worldZ)
        val hillForce = -gradeY * (if (is4x4Engaged) 7.5f else 18f)

        val lowRangeFactor = if (is4x4Engaged && vehicle.has4x4LowRange) 0.74f else 1.0f
        val effectiveMaxSpeed = vehicle.maxSpeedKmh * lowRangeFactor * when {
            inDeepMud -> {
                val gripBoost = if (is4x4Engaged) 0.96f else vehicle.offroadGrip
                0.40f + 0.56f * gripBoost
            }
            isOffShoulder -> 0.54f + 0.36f * vehicle.offroadGrip
            currentSurface == SurfaceType.LATERITE_DIRT -> 0.74f + 0.26f * vehicle.offroadGrip
            else -> 1.0f
        }

        val effectiveAccel = vehicle.acceleration *
            (if (is4x4Engaged) 1.32f else 1.0f) *
            (if (inDeepMud) (0.36f + 0.64f * if (is4x4Engaged) 0.98f else vehicle.offroadGrip) else 1f)

        val naturalDrag = (7.2f + speedKmh * 0.055f) * currentSurface.dragMultiplier *
            (if (isOffShoulder) 1.55f else 1f) *
            (if (inDeepMud && is4x4Engaged) 0.65f else 1f)

        when {
            input.gasPressed -> {
                val netAccel = effectiveAccel + hillForce
                if (speedKmh < effectiveMaxSpeed) {
                    speedKmh = min(effectiveMaxSpeed, max(0f, speedKmh + netAccel * dt))
                } else {
                    speedKmh = max(effectiveMaxSpeed, speedKmh - naturalDrag * 1.4f * dt)
                }
            }
            input.brakePressed -> {
                if (speedKmh > 2f) {
                    val brakeGrip = currentSurface.gripMultiplier * (0.75f + 0.25f * vehicle.offroadGrip)
                    speedKmh = max(0f, speedKmh - vehicle.braking * brakeGrip * dt)
                } else {
                    speedKmh = max(-20f, speedKmh - 18f * dt)
                }
            }
            else -> {
                if (speedKmh > 0f) {
                    speedKmh = max(0f, speedKmh - (naturalDrag - hillForce * 0.5f).coerceAtLeast(3f) * dt)
                } else if (speedKmh < 0f) {
                    speedKmh = min(0f, speedKmh + 16f * dt)
                }
            }
        }

        // Steering input (-1 left .. +1 right)
        val rawSteer = when {
            abs(input.wheelSteerAxis) > 0.04f -> input.wheelSteerAxis.coerceIn(-1f, 1f)
            input.steerLeft && !input.steerRight -> -1f
            input.steerRight && !input.steerLeft -> 1f
            else -> 0f
        }

        // Handbrake rally drift!
        val wantDrift = input.handbrakePressed && speedKmh > 26f && abs(rawSteer) > 0.1f
        isDrifting = wantDrift || (abs(driftSlipRad) > 0.14f && speedKmh > 30f)
        if (input.handbrakePressed && speedKmh > 12f) {
            speedKmh = max(12f, speedKmh - 14f * dt)
        }

        val steerResponse = 4.4f + vehicle.handling * 9.8f
        steerSmoothed += (rawSteer - steerSmoothed) * min(1f, steerResponse * dt)

        val moveFactor = (abs(speedKmh) / 14f).coerceIn(0f, 1f)
        val surfaceGrip = currentSurface.gripMultiplier *
            (0.65f + 0.35f * if (is4x4Engaged) 0.98f else vehicle.offroadGrip)

        // Centrifugal force pushes outward on sharp curves at high speed!
        val slopeNow = roadSlopeXAt(worldZ)
        val slopeAhead = roadSlopeXAt(worldZ + 6f)
        val curvature = (slopeAhead - slopeNow) / 6f
        val centrifugalMps = -curvature * (speedKmh / 40f) * (speedKmh / 40f) * 28f * (1.25f - vehicle.stability * 0.42f)

        val driftBoost = if (wantDrift) 1.38f else 1.0f
        val steerSpeedMps = (5.4f + vehicle.handling * 6.2f) * moveFactor * driftBoost *
            (if (speedKmh < 0f) -0.65f else 1f) * (0.72f + 0.28f * surfaceGrip)

        val targetLateralVel = steerSmoothed * steerSpeedMps + centrifugalMps * 0.45f
        val lateralDamping = (if (wantDrift) 2.2f else 5.2f) * (0.75f + 0.25f * vehicle.stability)
        lateralVelMps += (targetLateralVel - lateralVelMps) * min(1f, lateralDamping * dt)

        // Advance forward in meters
        val metersPerSec = speedKmh / 3.6f
        worldZ += metersPerSec * dt * 1.05f
        if (worldZ < 0f) {
            worldZ = 0f
            speedKmh = max(0f, speedKmh)
        }

        // Advance lateral offset relative to road center
        playerLateralOffsetM += lateralVelMps * dt

        // Soft embankment / cliff guardrail limits
        val maxOffset = roadHalfWidthAt(worldZ) + if (isTimberBridgeAt(worldZ)) 0.2f else 3.2f
        if (abs(playerLateralOffsetM) > maxOffset) {
            playerLateralOffsetM = sign(playerLateralOffsetM) * maxOffset
            lateralVelMps *= -0.25f
            if (speedKmh > 25f) {
                speedKmh *= 0.84f
                triggerShake(0.22f, 0.28f)
                if (gameMode == GameMode.CHALLENGE) {
                    health = max(0f, health - 0.04f)
                }
                onEvent(DrivingEvent.LightBump)
            }
        }

        // Drift tail slip angle + body roll + 3D wheel spin!
        val targetSlip = if (wantDrift) {
            steerSmoothed * 0.42f
        } else {
            steerSmoothed * 0.14f * moveFactor + (centrifugalMps * 0.015f).coerceIn(-0.18f, 0.18f)
        }
        driftSlipRad += (targetSlip - driftSlipRad) * min(1f, 7.5f * dt)

        val bodyRollFactor = when (vehicle) {
            VehicleType.KSRTC_BUS -> 0.13f
            VehicleType.AUTORICKSHAW -> 0.15f
            VehicleType.JEEP_4X4 -> 0.09f
            VehicleType.HERITAGE_SEDAN -> 0.07f
        }
        val targetRoll = -steerSmoothed * bodyRollFactor * moveFactor
        rollRad += (targetRoll - rollRad) * min(1f, 8f * dt)

        wheelSpinDeg = (wheelSpinDeg + metersPerSec * dt * 185f) % 360f

        // Suspension bounce
        val rumble = currentSurface.rumbleIntensity * (abs(speedKmh) / 65f) * (1.28f - vehicle.stability * 0.55f)
        bouncePhase += dt * (11f + speedKmh * 0.24f)
        bounceIntensity = max(rumble * 0.14f, bounceIntensity * (1f - dt * 5.2f))

        // Emit 3D dust / mud / spray particles behind tires
        emitParticles3D(currentSurface, inDeepMud, isOffShoulder, wantDrift)

        // Scoring, peak speed, fuel
        if (speedKmh > 3f) {
            val driftBonus = if (isDrifting) 1.6f else 1.0f
            score += (metersPerSec * dt * 2.4f * driftBonus).toInt()
            if (speedKmh.toInt() > peakSpeedKmh) peakSpeedKmh = speedKmh.toInt()
            if (gameMode == GameMode.CHALLENGE) {
                val fuelBurn = (0.0075f + (speedKmh / 145f) * 0.0055f) * (if (is4x4Engaged) 1.15f else 1f)
                fuel = max(0f, fuel - fuelBurn * dt)
            }
        }

        // Checkpoints every 500 meters
        val reachedIndex = (worldZ / 500f).toInt()
        if (reachedIndex > nextCheckpointIndex) {
            nextCheckpointIndex = reachedIndex
            val cpName = route.checkpoints[(reachedIndex - 1) % route.checkpoints.size]
            checkpointBannerText = cpName
            checkpointBannerTimer = 2.8f
            score += 300
            if (gameMode == GameMode.CHALLENGE) {
                fuel = min(1f, fuel + 0.16f)
            }
            onEvent(DrivingEvent.CheckpointReached(cpName))
        }

        spawnAheadIfNeeded()
        updateTraffic(dt, onEvent)
        updateHazards(onEvent)
        updatePickups(onEvent)
        updateParticlesAndRain(dt)
        pruneBehind()

        if (gameMode == GameMode.CHALLENGE) {
            when {
                fuel <= 0.001f -> {
                    speedKmh = 0f
                    runEndReason = RunEndReason.OUT_OF_FUEL
                }
                health <= 0.001f -> {
                    speedKmh = 0f
                    runEndReason = RunEndReason.VEHICLE_DAMAGED
                }
            }
        }
    }

    private fun emitParticles3D(
        surface: SurfaceType,
        inDeepMud: Boolean,
        isOffShoulder: Boolean,
        drifting: Boolean
    ) {
        if (abs(speedKmh) < 10f) return
        val chance = when {
            inDeepMud -> 0.90f
            drifting -> 0.85f
            surface == SurfaceType.LATERITE_DIRT || isOffShoulder -> 0.48f
            surface == SurfaceType.WET_GHAT && speedKmh > 45f -> 0.30f
            else -> 0.08f
        }
        if (rng.nextFloat() < chance) {
            val px = roadCenterAt(worldZ) + playerLateralOffsetM
            val py = roadElevationAt(worldZ) + 0.25f
            val side = if (rng.nextBoolean()) -1f else 1f
            val pColor = when {
                inDeepMud -> Color(0xFF5C2B14)
                surface == SurfaceType.LATERITE_DIRT || isOffShoulder -> Color(0xFFAF5A36)
                drifting -> Color(0xFFD6DCD9)
                surface == SurfaceType.WET_GHAT -> Color(0xFFCFE8F2)
                else -> Color(0xFFBFC8C4)
            }
            particles += Particle3D(
                x = px + side * playerWidthM * 0.44f,
                y = py,
                z = worldZ - playerLengthM * 0.45f,
                vx = side * (0.8f + rng.nextFloat() * 1.8f) - lateralVelMps * 0.25f,
                vy = 1.2f + rng.nextFloat() * 2.2f,
                vz = -(2f + speedKmh * 0.07f),
                life = 0.45f + rng.nextFloat() * 0.35f,
                maxLife = 0.8f,
                sizeM = if (inDeepMud || drifting) 0.42f + rng.nextFloat() * 0.35f else 0.28f + rng.nextFloat() * 0.22f,
                color = pColor
            )
            if (particles.size > 85) particles.removeAt(0)
        }
    }

    private fun spawnAheadIfNeeded() {
        val targetSpawnZ = worldZ + 200f
        while (spawnedUpToZ < targetSpawnZ) {
            val stepZ = 10f
            val z = spawnedUpToZ
            spawnedUpToZ += stepZ

            spawnPropsAt(z)

            if (isTimberBridgeAt(z)) continue

            // Traffic spawning
            if (z > 45f && rng.nextFloat() < 0.20f * route.trafficDensity) {
                val tooClose = traffic.any { abs(it.z - z) < 34f }
                if (!tooClose) {
                    val oncoming = rng.nextFloat() < 0.56f
                    val kind = pickTrafficKind()
                    val laneSign = if (oncoming) -1f else 1f
                    val laneM = laneSign * (roadHalfWidthAt(z) * 0.48f)
                    val color = when (kind) {
                        TrafficKind.KSRTC_BUS -> Color(0xFFD62828)
                        TrafficKind.AUTO -> Color(0xFFF59E0B)
                        TrafficKind.ESTATE_JEEP -> listOf(Color(0xFF2E593F), Color(0xFF6B7280), Color(0xFF1E3A5F)).random(rng)
                        TrafficKind.TOURIST_VAN -> listOf(Color(0xFFF1F5F9), Color(0xFFD6D3D1), Color(0xFFFDE68A)).random(rng)
                    }
                    traffic += TrafficEntity(
                        id = nextEntityId++,
                        kind = kind,
                        z = z,
                        laneOffsetM = laneM,
                        oncoming = oncoming,
                        speedKmh = kind.baseSpeedKmh * (0.85f + rng.nextFloat() * 0.3f),
                        bodyColor = color
                    )
                }
            }

            // Hazards spawning
            if (z > 32f && rng.nextFloat() < 0.25f * route.hazardDensity) {
                val closeHaz = hazards.any { abs(it.z - z) < 22f }
                if (!closeHaz) {
                    val surface = baseSurfaceAt(z)
                    val kind = when {
                        surface == SurfaceType.LATERITE_DIRT -> {
                            when (rng.nextInt(10)) {
                                in 0..5 -> HazardKind.MUD_PUDDLE
                                in 6..8 -> HazardKind.ROCK_RUT
                                else -> HazardKind.FALLEN_BRANCH
                            }
                        }
                        route == RouteId.VILLAGE_ROAD -> {
                            if (rng.nextFloat() < 0.68f) HazardKind.SPEED_BREAKER else HazardKind.MUD_PUDDLE
                        }
                        else -> {
                            if (rng.nextFloat() < 0.55f) HazardKind.MUD_PUDDLE else HazardKind.ROCK_RUT
                        }
                    }
                    val hw = roadHalfWidthAt(z)
                    val (offM, wM, lenM) = when (kind) {
                        HazardKind.SPEED_BREAKER -> Triple(0f, hw * 1.92f, 1.5f)
                        HazardKind.MUD_PUDDLE -> Triple(
                            (rng.nextFloat() * 2f - 1f) * hw * 0.52f,
                            2.8f + rng.nextFloat() * 2.2f,
                            6.5f + rng.nextFloat() * 5.0f
                        )
                        HazardKind.ROCK_RUT -> Triple(
                            (rng.nextFloat() * 2f - 1f) * hw * 0.62f,
                            1.3f + rng.nextFloat() * 0.6f,
                            1.5f
                        )
                        HazardKind.FALLEN_BRANCH -> Triple(
                            (if (rng.nextBoolean()) -1f else 1f) * hw * 0.52f,
                            2.4f,
                            1.3f
                        )
                    }
                    hazards += HazardEntity(
                        id = nextEntityId++,
                        kind = kind,
                        z = z,
                        offsetM = offM,
                        widthM = wM,
                        lengthM = lenM
                    )
                }
            }

            // Pickups in Challenge mode
            if (gameMode == GameMode.CHALLENGE && z > 80f && rng.nextFloat() < 0.095f) {
                val closePickup = pickups.any { abs(it.z - z) < 65f }
                if (!closePickup) {
                    val kind = if (fuel < health + 0.1f) PickupKind.FUEL_CAN else PickupKind.REPAIR_WRENCH
                    pickups += PickupEntity(
                        id = nextEntityId++,
                        kind = kind,
                        z = z,
                        offsetM = (rng.nextFloat() * 2f - 1f) * roadHalfWidthAt(z) * 0.55f
                    )
                }
            }
        }
    }

    private fun pickTrafficKind(): TrafficKind {
        return when (route) {
            RouteId.VILLAGE_ROAD -> listOf(
                TrafficKind.AUTO, TrafficKind.AUTO, TrafficKind.KSRTC_BUS, TrafficKind.TOURIST_VAN
            ).random(rng)
            RouteId.MUNNAR_HAIRPINS -> listOf(
                TrafficKind.TOURIST_VAN, TrafficKind.ESTATE_JEEP, TrafficKind.KSRTC_BUS, TrafficKind.AUTO
            ).random(rng)
            RouteId.MONSOON_OFFROAD -> listOf(
                TrafficKind.ESTATE_JEEP, TrafficKind.ESTATE_JEEP, TrafficKind.AUTO
            ).random(rng)
            RouteId.COASTAL_MIX -> listOf(
                TrafficKind.AUTO, TrafficKind.TOURIST_VAN, TrafficKind.KSRTC_BUS, TrafficKind.ESTATE_JEEP
            ).random(rng)
        }
    }

    private fun spawnPropsAt(z: Float) {
        val hw = roadHalfWidthAt(z)
        for (side in listOf(-1f, 1f)) {
            if (rng.nextFloat() > 0.78f) continue
            val kind = when (route) {
                RouteId.MUNNAR_HAIRPINS -> {
                    val bend = abs(roadSlopeXAt(z + 6f) - roadSlopeXAt(z - 6f))
                    when {
                        bend > 0.25f && rng.nextFloat() < 0.52f -> PropKind.CHEVRON_SIGN
                        rng.nextFloat() < 0.55f -> PropKind.TEA_BUSH
                        else -> PropKind.EUCALYPTUS
                    }
                }
                RouteId.VILLAGE_ROAD -> {
                    when (rng.nextInt(10)) {
                        0, 1 -> PropKind.CHAYAKADA_SHOP
                        2 -> PropKind.MILESTONE
                        else -> PropKind.COCONUT_PALM
                    }
                }
                RouteId.MONSOON_OFFROAD -> {
                    when (rng.nextInt(10)) {
                        in 0..5 -> PropKind.BAMBOO_CLUSTER
                        in 6..8 -> PropKind.COCONUT_PALM
                        else -> PropKind.EUCALYPTUS
                    }
                }
                RouteId.COASTAL_MIX -> {
                    when {
                        isCoastalBackwaterSection(z) && rng.nextFloat() < 0.35f -> PropKind.HOUSEBOAT
                        isCoastalOffroadSection(z) && rng.nextFloat() < 0.45f -> PropKind.BAMBOO_CLUSTER
                        rng.nextFloat() < 0.14f -> PropKind.CHAYAKADA_SHOP
                        else -> PropKind.COCONUT_PALM
                    }
                }
            }

            val extraM = when (kind) {
                PropKind.CHEVRON_SIGN, PropKind.MILESTONE -> 1.1f
                PropKind.CHAYAKADA_SHOP -> 4.6f + rng.nextFloat() * 2.2f
                PropKind.HOUSEBOAT -> 9.0f + rng.nextFloat() * 7.0f
                else -> 2.4f + rng.nextFloat() * 8.5f
            }
            props += RoadsideProp(
                id = nextEntityId++,
                kind = kind,
                z = z + rng.nextFloat() * 6f,
                sideOffsetM = side * (hw + extraM),
                scale = 0.85f + rng.nextFloat() * 0.40f,
                variant = rng.nextInt(3)
            )
        }
    }

    private fun updateTraffic(dt: Float, onEvent: (DrivingEvent) -> Unit) {
        for (car in traffic) {
            val dir = if (car.oncoming) -1f else 1f
            car.z += dir * (car.speedKmh / 3.6f) * dt * 0.85f
            car.laneOffsetM += car.yieldedOffsetM * dt * 1.4f
            car.yieldedOffsetM *= max(0f, 1f - dt * 1.5f)
            val maxLane = roadHalfWidthAt(car.z) * 0.72f
            car.laneOffsetM = car.laneOffsetM.coerceIn(-maxLane, maxLane)

            val dz = abs(car.z - worldZ)
            val dx = abs(car.laneOffsetM - playerLateralOffsetM)

            val hitZ = (car.kind.lengthM + playerLengthM) * 0.46f
            val hitX = (car.kind.widthM + playerWidthM) * 0.45f

            if (dz < hitZ && dx < hitX) {
                val pushDir = if (playerLateralOffsetM >= car.laneOffsetM) 1f else -1f
                playerLateralOffsetM += pushDir * 1.1f
                lateralVelMps += pushDir * 5.2f
                speedKmh = max(8f, speedKmh * 0.48f)
                car.z += if (car.z >= worldZ) 3.2f else -3.2f
                triggerShake(0.35f, 0.45f)
                bounceIntensity = 0.25f
                if (gameMode == GameMode.CHALLENGE) {
                    val dmgScale = 1.25f - vehicle.stability * 0.45f
                    health = max(0f, health - 0.16f * dmgScale)
                }
                showToast("Traffic Impact!")
                onEvent(DrivingEvent.HeavyImpact)
            } else if (!car.passedByPlayer && car.z < worldZ - 3f) {
                car.passedByPlayer = true
                if (speedKmh > 30f && dx < hitX + 2.6f) {
                    cleanPasses++
                    score += 90
                }
            }
        }
    }

    private fun updateHazards(onEvent: (DrivingEvent) -> Unit) {
        for (h in hazards) {
            if (h.triggered) continue
            val dz = abs(h.z - worldZ)
            val dx = abs(h.offsetM - playerLateralOffsetM)

            if (dz < h.lengthM * 0.52f && dx < (h.widthM * 0.5f + playerWidthM * 0.35f)) {
                when (h.kind) {
                    HazardKind.SPEED_BREAKER -> {
                        h.triggered = true
                        if (speedKmh > 46f) {
                            val hop = 1.28f - vehicle.stability * 0.62f
                            bounceIntensity = 0.32f * hop
                            triggerShake(0.20f, 0.22f * hop)
                            speedKmh *= 0.88f
                            showToast("Speed Hump! Slow down")
                            onEvent(DrivingEvent.LightBump)
                        } else {
                            bounceIntensity = 0.10f
                        }
                    }
                    HazardKind.ROCK_RUT, HazardKind.FALLEN_BRANCH -> {
                        h.triggered = true
                        val resilience = if (is4x4Engaged) 0.92f else vehicle.offroadGrip
                        speedKmh *= (0.68f + 0.24f * resilience)
                        bounceIntensity = 0.28f * (1.2f - resilience * 0.5f)
                        triggerShake(0.26f, 0.30f * (1.2f - resilience * 0.5f))
                        if (gameMode == GameMode.CHALLENGE) {
                            health = max(0f, health - 0.09f * (1.25f - resilience * 0.6f))
                        }
                        onEvent(DrivingEvent.LightBump)
                    }
                    HazardKind.MUD_PUDDLE -> {
                        h.triggered = true
                        if (!is4x4Engaged && vehicle.offroadGrip < 0.7f && speedKmh > 28f) {
                            showToast("Deep Monsoon Mud!")
                        }
                        onEvent(DrivingEvent.LightBump)
                    }
                }
            }
        }
    }

    private fun updatePickups(onEvent: (DrivingEvent) -> Unit) {
        for (p in pickups) {
            if (p.collected) continue
            if (abs(p.z - worldZ) < 3.6f && abs(p.offsetM - playerLateralOffsetM) < (playerWidthM * 0.65f + 1.2f)) {
                p.collected = true
                when (p.kind) {
                    PickupKind.FUEL_CAN -> {
                        fuel = min(1f, fuel + 0.34f)
                        showToast("+34% Diesel Refill")
                    }
                    PickupKind.REPAIR_WRENCH -> {
                        health = min(1f, health + 0.28f)
                        showToast("+28% Workshop Repair")
                    }
                }
                score += 140
                onEvent(DrivingEvent.PickupCollected)
            }
        }
    }

    private fun updateParticlesAndRain(dt: Float) {
        val iter = particles.iterator()
        while (iter.hasNext()) {
            val p = iter.next()
            p.life -= dt
            if (p.life <= 0f) {
                iter.remove()
            } else {
                p.x += p.vx * dt
                p.y += p.vy * dt
                p.vy -= 5.8f * dt
                p.z += p.vz * dt
            }
        }

        val rainSpeedBoost = 1f + (speedKmh / 95f) * 0.7f
        for (d in rainDrops) {
            d.sy += d.speed * rainSpeedBoost * dt
            d.sx -= 0.22f * dt
            if (d.sy > 1.06f) {
                d.sy = -0.05f
                d.sx = rng.nextFloat() * 1.25f
            }
            if (d.sx < -0.1f) d.sx += 1.25f
        }
    }

    private fun pruneBehind() {
        val cutoff = worldZ - 26f
        traffic.removeAll { it.z < cutoff || it.z > worldZ + 260f }
        hazards.removeAll { it.z < cutoff }
        pickups.removeAll { it.z < cutoff || it.collected }
        props.removeAll { it.z < cutoff }
    }

    private fun triggerShake(duration: Float, strength: Float) {
        shakeTimer = max(shakeTimer, duration)
        shakeStrength = max(shakeStrength, strength)
    }

    private fun currentPlayerSurface(): SurfaceType {
        for (h in hazards) {
            if (h.kind == HazardKind.MUD_PUDDLE) {
                if (abs(h.z - worldZ) < h.lengthM * 0.56f &&
                    abs(playerLateralOffsetM - h.offsetM) < (h.widthM * 0.55f + playerWidthM * 0.35f)
                ) {
                    return SurfaceType.DEEP_MUD
                }
            }
        }
        return baseSurfaceAt(worldZ)
    }

    /**
     * Generates live Pacenote Rally co-driver callouts by scanning the upcoming 3D road & hazards!
     */
    private fun computePacenote(): PacenoteCallout? {
        // 1. Check upcoming Timber Bridge
        for (dz in 22..72 step 8) {
            if (isTimberBridgeAt(worldZ + dz)) {
                return PacenoteCallout(
                    direction = 0,
                    headline = "TIMBER BRIDGE",
                    detail = "NARROW • KEEP CENTER",
                    severity = PacenoteSeverity.HAZARD
                )
            }
        }

        // 2. Check upcoming deep mud puddle or speed breaker
        val nextHazard = hazards.firstOrNull { !it.triggered && (it.z - worldZ) in 16f..68f }
        if (nextHazard != null) {
            when (nextHazard.kind) {
                HazardKind.MUD_PUDDLE -> return PacenoteCallout(
                    direction = 0,
                    headline = "DEEP MUD PIT",
                    detail = if (vehicle.has4x4LowRange && !is4x4Engaged) "ENGAGE 4x4 LOW!" else "HOLD THROTTLE",
                    severity = PacenoteSeverity.HAZARD
                )
                HazardKind.SPEED_BREAKER -> return PacenoteCallout(
                    direction = 0,
                    headline = "SPEED HUMP",
                    detail = "BRAKE • VILLAGE ZONE",
                    severity = PacenoteSeverity.MEDIUM
                )
                else -> Unit
            }
        }

        // 3. Measure upcoming 3D curve & hill crest (20m..85m ahead)
        val slopeNear = roadSlopeXAt(worldZ + 12f)
        val slopeMid = roadSlopeXAt(worldZ + 45f)
        val slopeFar = roadSlopeXAt(worldZ + 78f)
        val delta = (slopeFar - slopeNear)
        val absDelta = abs(delta)
        val dir = if (delta > 0f) 1 else -1
        val dirWord = if (dir < 0) "LEFT" else "RIGHT"

        val crestAhead = roadSlopeYAt(worldZ + 18f) > 0.08f && roadSlopeYAt(worldZ + 52f) < -0.02f
        val crestSuffix = if (crestAhead) " • OVER CREST" else ""

        return when {
            absDelta > 0.72f -> PacenoteCallout(
                direction = dir,
                headline = "HAIRPIN $dirWord",
                detail = "BRAKE HARD • DRIFT$crestSuffix",
                severity = PacenoteSeverity.SHARP
            )
            absDelta > 0.46f -> PacenoteCallout(
                direction = dir,
                headline = "$dirWord 2",
                detail = "TIGHTENS • DON'T CUT$crestSuffix",
                severity = PacenoteSeverity.SHARP
            )
            absDelta > 0.25f -> PacenoteCallout(
                direction = dir,
                headline = "$dirWord 3",
                detail = "MEDIUM BEND$crestSuffix",
                severity = PacenoteSeverity.MEDIUM
            )
            crestAhead -> PacenoteCallout(
                direction = 0,
                headline = "BLIND CREST",
                detail = "KEEP CENTER • STAY FLAT",
                severity = PacenoteSeverity.EASY
            )
            absDelta > 0.14f -> PacenoteCallout(
                direction = dir,
                headline = "$dirWord 5",
                detail = "FAST SWEEPER",
                severity = PacenoteSeverity.EASY
            )
            else -> null
        }
    }

    fun snapshotWorld(brakePressed: Boolean): WorldRenderState {
        val playerX = roadCenterAt(worldZ) + playerLateralOffsetM
        val playerY = roadElevationAt(worldZ)
        val roadYaw = atan(roadSlopeXAt(worldZ))
        val roadPitch = atan(roadSlopeYAt(worldZ))
        val bounceY = abs(sin(bouncePhase)) * bounceIntensity
        val shake = if (shakeTimer > 0f) shakeStrength else 0f

        return WorldRenderState(
            route = route,
            vehicle = vehicle,
            cameraView = cameraView,
            worldZ = worldZ,
            playerX = playerX,
            playerY = playerY,
            playerYawRad = roadYaw + driftSlipRad,
            playerPitchRad = roadPitch,
            playerRollRad = rollRad,
            steerVisualAngle = steerSmoothed,
            wheelSpinDeg = wheelSpinDeg,
            speedKmh = speedKmh,
            bounceOffsetY = bounceY,
            shakeIntensity = shake,
            headlightsOn = headlightsOn,
            brakeLightsOn = brakePressed && speedKmh > 2f,
            is4x4Engaged = is4x4Engaged,
            isDrifting = isDrifting,
            hornPulse = hornPulse,
            lightningAlpha = lightningAlpha,
            timeSeconds = timeSeconds,
            surface = currentPlayerSurface(),
            traffic = traffic.toList(),
            hazards = hazards.toList(),
            pickups = pickups.toList(),
            props = props.toList(),
            particles = particles.toList(),
            rainDrops = rainDrops.toList()
        )
    }

    fun snapshotHud(): HudState {
        val gear = when {
            speedKmh < -1f -> "R"
            speedKmh < 3f -> "N"
            is4x4Engaged -> "4L"
            speedKmh < 24f -> "1"
            speedKmh < 46f -> "2"
            speedKmh < 70f -> "3"
            speedKmh < 92f -> "4"
            else -> "5"
        }
        val offRoad = abs(playerLateralOffsetM) > (roadHalfWidthAt(worldZ) - playerWidthM * 0.35f)
        return HudState(
            speedKmh = abs(speedKmh).toInt(),
            gearLabel = gear,
            distanceMeters = worldZ.toInt(),
            score = score,
            cleanPasses = cleanPasses,
            fuel = fuel,
            health = health,
            surface = currentPlayerSurface(),
            cameraView = cameraView,
            is4x4Engaged = is4x4Engaged,
            headlightsOn = headlightsOn,
            isDrifting = isDrifting,
            isPaused = isPaused,
            runEndReason = runEndReason,
            activeCheckpointBanner = checkpointBannerText,
            activeToast = toastText,
            pacenote = computePacenote(),
            peakSpeedKmh = peakSpeedKmh,
            isOffRoadShoulder = offRoad
        )
    }
}
