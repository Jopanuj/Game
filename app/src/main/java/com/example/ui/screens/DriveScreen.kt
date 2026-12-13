package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Garage
import androidx.compose.material.icons.filled.Highlight
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material.icons.filled.TurnLeft
import androidx.compose.material.icons.filled.TurnRight
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.engine.DrivingEngine
import com.example.engine.WorldRenderState
import com.example.gl.Kerala3DSceneView
import androidx.compose.material.icons.filled.AutoAwesome
import com.example.model.ControlInput
import com.example.model.ControlStyle
import com.example.model.GameMode
import com.example.model.GraphicsQuality
import com.example.model.HudState
import com.example.model.PacenoteCallout
import com.example.model.PacenoteSeverity
import com.example.model.RouteId
import com.example.model.RunEndReason
import com.example.model.SurfaceType
import com.example.model.VehicleType
import com.example.ui.theme.AutoMarigold
import com.example.ui.theme.ForestDeep
import com.example.ui.theme.ForestSurface
import com.example.ui.theme.ForestSurfaceElevated
import com.example.ui.theme.IvoryText
import com.example.ui.theme.KsrtcCrimson
import com.example.ui.theme.LateriteClay
import com.example.ui.theme.MistTeal
import com.example.ui.theme.MutedSageText
import com.example.ui.theme.PalmEmerald
import java.util.Locale

@Composable
fun DriveScreen(
    engine: DrivingEngine,
    worldState: WorldRenderState,
    hudState: HudState,
    route: RouteId,
    vehicle: VehicleType,
    gameMode: GameMode,
    controlStyle: ControlStyle,
    graphicsQuality: GraphicsQuality,
    bestMeters: Int,
    onStepFrame: (Float, ControlInput) -> Unit,
    onTogglePause: () -> Unit,
    onCycleCamera: () -> Unit,
    onToggleGraphicsQuality: () -> Unit,
    onToggle4x4: () -> Unit,
    onToggleHeadlights: () -> Unit,
    onHonkHorn: () -> Unit,
    onRestart: () -> Unit,
    onExitToGarage: () -> Unit
) {
    var steerLeft by remember { mutableStateOf(false) }
    var steerRight by remember { mutableStateOf(false) }
    var wheelAxis by remember { mutableFloatStateOf(0f) }
    var gasPressed by remember { mutableStateOf(false) }
    var brakePressed by remember { mutableStateOf(false) }
    var handbrakePressed by remember { mutableStateOf(false) }

    BackHandler {
        if (hudState.isPaused || hudState.runEndReason != null) {
            onExitToGarage()
        } else {
            onTogglePause()
        }
    }

    LaunchedEffect(engine) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameTimeNanos ->
                if (lastNanos != 0L) {
                    val dt = (frameTimeNanos - lastNanos) / 1_000_000_000f
                    onStepFrame(
                        dt,
                        ControlInput(
                            steerLeft = steerLeft,
                            steerRight = steerRight,
                            wheelSteerAxis = wheelAxis,
                            gasPressed = gasPressed,
                            brakePressed = brakePressed,
                            handbrakePressed = handbrakePressed
                        )
                    )
                }
                lastNanos = frameTimeNanos
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // FULL-BLEED HARDWARE-ACCELERATED 3D OPENGL ES SCENE
        Kerala3DSceneView(
            engine = engine,
            state = worldState,
            graphicsQuality = graphicsQuality,
            modifier = Modifier.fillMaxSize()
        )

        // TOP TELEMETRY & PACENOTE RALLY CO-DRIVER HUD
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                // Digital Speedometer + Gear + Surface Grip
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ForestDeep.copy(alpha = 0.82f),
                    border = BorderStroke(1.dp, PalmEmerald.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.Start) {
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = hudState.speedKmh.toString().padStart(2, '0'),
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontFamily = MaterialTheme.typography.labelMedium.fontFamily,
                                        fontSize = 26.sp
                                    ),
                                    color = IvoryText,
                                    modifier = Modifier.testTag("hud_speed_text")
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = stringResource(R.string.hud_kmh),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MutedSageText,
                                    modifier = Modifier.padding(bottom = 3.dp)
                                )
                            }
                            SurfaceChip(surface = hudState.surface, isOffRoad = hudState.isOffRoadShoulder)
                        }

                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    when {
                                        hudState.isDrifting -> KsrtcCrimson
                                        hudState.gearLabel == "4L" -> AutoMarigold
                                        else -> ForestSurfaceElevated
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = hudState.gearLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (hudState.gearLabel == "4L") ForestDeep else IvoryText,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }

                // Distance, Score & Pause
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ForestDeep.copy(alpha = 0.82f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.End
                        ) {
                            Text(
                                text = String.format(Locale.US, "%.2f %s", hudState.distanceMeters / 1000f, stringResource(R.string.hud_km)),
                                style = MaterialTheme.typography.labelMedium,
                                color = IvoryText,
                                modifier = Modifier.testTag("hud_distance_text")
                            )
                            Text(
                                text = "${hudState.score} ${stringResource(R.string.hud_score)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = AutoMarigold
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = ForestDeep.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        IconButton(
                            onClick = onTogglePause,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("pause_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Pause,
                                contentDescription = stringResource(R.string.action_pause),
                                tint = IvoryText
                            )
                        }
                    }
                }
            }

            // Challenge Mode Fuel & Body Gauges
            if (gameMode == GameMode.CHALLENGE) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CompactGaugeBar(
                        icon = Icons.Default.LocalGasStation,
                        label = stringResource(R.string.hud_fuel),
                        progress = hudState.fuel,
                        color = if (hudState.fuel < 0.25f) KsrtcCrimson else AutoMarigold,
                        modifier = Modifier.weight(1f)
                    )
                    CompactGaugeBar(
                        icon = Icons.Default.Build,
                        label = stringResource(R.string.hud_health),
                        progress = hudState.health,
                        color = if (hudState.health < 0.30f) KsrtcCrimson else PalmEmerald,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // PACENOTE RALLY CO-DRIVER CALLOUT BANNER (PacenoteRally-inspired!)
            AnimatedVisibility(
                visible = hudState.pacenote != null && hudState.activeCheckpointBanner == null,
                enter = fadeIn() + slideInVertically { -it / 2 },
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(top = 10.dp)
            ) {
                hudState.pacenote?.let { note ->
                    PacenoteRallyCard(callout = note)
                }
            }

            // Checkpoint Reached Banner
            AnimatedVisibility(
                visible = hudState.activeCheckpointBanner != null,
                enter = fadeIn() + slideInVertically { -it },
                exit = fadeOut() + slideOutVertically { -it },
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(top = 10.dp)
            ) {
                hudState.activeCheckpointBanner?.let { cpName ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = PalmEmerald,
                        border = BorderStroke(2.dp, IvoryText)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "STAGE CHECKPOINT",
                                style = MaterialTheme.typography.labelSmall,
                                color = ForestDeep,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = cpName.uppercase(),
                                style = MaterialTheme.typography.titleMedium,
                                color = ForestDeep,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }

            // Transient Feedback Toast
            AnimatedVisibility(
                visible = hudState.activeToast != null && hudState.activeCheckpointBanner == null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(top = 6.dp)
            ) {
                hudState.activeToast?.let { toast ->
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = ForestDeep.copy(alpha = 0.88f),
                        border = BorderStroke(1.dp, AutoMarigold.copy(alpha = 0.65f))
                    ) {
                        Text(
                            text = toast,
                            style = MaterialTheme.typography.labelMedium,
                            color = AutoMarigold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }

        // BOTTOM ERGONOMIC 3D DRIVING COCKPIT CONTROLS
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Vehicle & 3D Camera Utility Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    UtilityActionPill(
                        label = stringResource(R.string.action_horn),
                        icon = Icons.Default.Campaign,
                        active = worldState.hornPulse > 0.1f,
                        activeColor = AutoMarigold,
                        contentDesc = stringResource(R.string.cd_horn),
                        testTag = "horn_button",
                        onClick = onHonkHorn
                    )
                    UtilityActionPill(
                        label = stringResource(R.string.action_lights),
                        icon = Icons.Default.Highlight,
                        active = hudState.headlightsOn,
                        activeColor = Color(0xFFFDE047),
                        contentDesc = stringResource(R.string.cd_headlights),
                        testTag = "headlights_button",
                        onClick = onToggleHeadlights
                    )
                    UtilityActionPill(
                        label = hudState.cameraView.label,
                        icon = Icons.Default.Videocam,
                        active = false,
                        activeColor = MistTeal,
                        contentDesc = stringResource(R.string.cd_camera),
                        testTag = "camera_toggle_button",
                        onClick = onCycleCamera
                    )
                }

                if (vehicle.has4x4LowRange) {
                    UtilityActionPill(
                        label = stringResource(R.string.action_4wd),
                        icon = Icons.Default.Terrain,
                        active = hudState.is4x4Engaged,
                        activeColor = PalmEmerald,
                        contentDesc = stringResource(R.string.cd_four_wheel_drive),
                        testTag = "four_wd_button",
                        onClick = onToggle4x4
                    )
                }
            }

            // Primary Steering (Left) & Pedals + Handbrake Drift (Right)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                if (controlStyle == ControlStyle.BUTTONS) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        HoldControlPad(
                            pressed = steerLeft,
                            onPressedChange = { steerLeft = it },
                            containerColor = ForestDeep.copy(alpha = 0.78f),
                            activeColor = PalmEmerald,
                            contentDesc = stringResource(R.string.cd_steer_left),
                            modifier = Modifier
                                .size(72.dp)
                                .testTag("steer_left_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = null,
                                tint = if (steerLeft) ForestDeep else IvoryText,
                                modifier = Modifier.size(38.dp)
                            )
                        }

                        HoldControlPad(
                            pressed = steerRight,
                            onPressedChange = { steerRight = it },
                            containerColor = ForestDeep.copy(alpha = 0.78f),
                            activeColor = PalmEmerald,
                            contentDesc = stringResource(R.string.cd_steer_right),
                            modifier = Modifier
                                .size(72.dp)
                                .testTag("steer_right_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = if (steerRight) ForestDeep else IvoryText,
                                modifier = Modifier.size(38.dp)
                            )
                        }
                    }
                } else {
                    DragSteeringWheel(
                        axis = wheelAxis,
                        onAxisChange = { wheelAxis = it },
                        modifier = Modifier
                            .size(128.dp)
                            .testTag("steering_wheel_control")
                    )
                }

                // RIGHT THUMB: Handbrake Drift + Brake/Reverse + Accelerator Gas Pedal
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    HoldControlPad(
                        pressed = handbrakePressed,
                        onPressedChange = { handbrakePressed = it },
                        containerColor = Color(0xCC4A2C06),
                        activeColor = AutoMarigold,
                        contentDesc = stringResource(R.string.cd_drift),
                        modifier = Modifier
                            .width(58.dp)
                            .height(64.dp)
                            .testTag("drift_button")
                    ) {
                        Text(
                            text = stringResource(R.string.action_drift),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (handbrakePressed) ForestDeep else IvoryText,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    HoldControlPad(
                        pressed = brakePressed,
                        onPressedChange = { brakePressed = it },
                        containerColor = Color(0xCC451212),
                        activeColor = KsrtcCrimson,
                        contentDesc = stringResource(R.string.cd_brake),
                        modifier = Modifier
                            .width(64.dp)
                            .height(74.dp)
                            .testTag("brake_pedal")
                    ) {
                        Text(
                            text = stringResource(R.string.action_brake),
                            style = MaterialTheme.typography.labelSmall,
                            color = IvoryText,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    HoldControlPad(
                        pressed = gasPressed,
                        onPressedChange = { gasPressed = it },
                        containerColor = Color(0xCC0D3D24),
                        activeColor = PalmEmerald,
                        contentDesc = stringResource(R.string.cd_accelerate),
                        modifier = Modifier
                            .width(74.dp)
                            .height(98.dp)
                            .testTag("gas_pedal")
                    ) {
                        Text(
                            text = stringResource(R.string.action_gas),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (gasPressed) ForestDeep else IvoryText,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }

        if (hudState.isPaused || hudState.runEndReason != null) {
            DriveOverlayDialog(
                route = route,
                vehicle = vehicle,
                hudState = hudState,
                graphicsQuality = graphicsQuality,
                bestMeters = maxOf(bestMeters, hudState.distanceMeters),
                onToggleGraphicsQuality = onToggleGraphicsQuality,
                onResume = onTogglePause,
                onRestart = onRestart,
                onExitToGarage = onExitToGarage
            )
        }
    }
}

@Composable
private fun PacenoteRallyCard(callout: PacenoteCallout) {
    val accent = when (callout.severity) {
        PacenoteSeverity.SHARP -> KsrtcCrimson
        PacenoteSeverity.HAZARD -> LateriteClay
        PacenoteSeverity.MEDIUM -> AutoMarigold
        PacenoteSeverity.EASY -> PalmEmerald
    }
    val icon = when {
        callout.direction < 0 -> Icons.Default.TurnLeft
        callout.direction > 0 -> Icons.Default.TurnRight
        else -> Icons.Default.Warning
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ForestDeep.copy(alpha = 0.86f),
        border = BorderStroke(2.dp, accent),
        modifier = Modifier.testTag("pacenote_callout_card")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(accent),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = callout.headline,
                    tint = if (callout.severity == PacenoteSeverity.SHARP) IvoryText else ForestDeep,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column {
                Text(
                    text = callout.headline,
                    style = MaterialTheme.typography.titleSmall,
                    color = IvoryText,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = callout.detail,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent
                )
            }
        }
    }
}

@Composable
private fun SurfaceChip(surface: SurfaceType, isOffRoad: Boolean) {
    val (labelRes, color) = when {
        surface == SurfaceType.DEEP_MUD -> R.string.surface_mud to LateriteClay
        surface == SurfaceType.TIMBER_BRIDGE -> R.string.surface_bridge to AutoMarigold
        surface == SurfaceType.LATERITE_DIRT || isOffRoad -> R.string.surface_laterite to LateriteClay
        surface == SurfaceType.WET_GHAT -> R.string.surface_wet to MistTeal
        else -> R.string.surface_asphalt to PalmEmerald
    }
    Text(
        text = stringResource(labelRes),
        style = MaterialTheme.typography.labelSmall,
        color = color,
        fontWeight = FontWeight.Bold
    )
}

@Composable
private fun CompactGaugeBar(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    progress: Float,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = ForestDeep.copy(alpha = 0.80f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = color,
                modifier = Modifier.size(16.dp)
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(ForestSurface)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress.coerceIn(0f, 1f))
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(color)
                )
            }
            Text(
                text = "${(progress * 100).toInt()}%",
                style = MaterialTheme.typography.labelSmall,
                color = IvoryText
            )
        }
    }
}

@Composable
private fun UtilityActionPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    active: Boolean,
    activeColor: Color,
    contentDesc: String,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (active) activeColor else ForestDeep.copy(alpha = 0.80f),
        border = BorderStroke(1.5.dp, if (active) IvoryText else MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .height(48.dp)
            .semantics { contentDescription = contentDesc }
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (active) ForestDeep else IvoryText,
                modifier = Modifier.size(17.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (active) ForestDeep else IvoryText,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
private fun HoldControlPad(
    pressed: Boolean,
    onPressedChange: (Boolean) -> Unit,
    containerColor: Color,
    activeColor: Color,
    contentDesc: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (pressed) activeColor else containerColor,
        border = BorderStroke(
            width = if (pressed) 2.5.dp else 1.5.dp,
            color = if (pressed) IvoryText else IvoryText.copy(alpha = 0.35f)
        ),
        modifier = modifier
            .semantics { contentDescription = contentDesc }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    onPressedChange(true)
                    waitForUpOrCancellation()
                    onPressedChange(false)
                }
            }
    ) {
        Box(contentAlignment = Alignment.Center) {
            content()
        }
    }
}

@Composable
private fun DragSteeringWheel(
    axis: Float,
    onAxisChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .semantics { contentDescription = "Steering wheel" }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val startX = down.position.x
                    drag(down.id) { change ->
                        val dx = change.position.x - startX
                        val norm = (dx / (size.width * 0.45f)).coerceIn(-1f, 1f)
                        onAxisChange(norm)
                        change.consume()
                    }
                    onAxisChange(0f)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = size.minDimension * 0.44f
            val center = Offset(size.width * 0.5f, size.height * 0.5f)
            drawCircle(color = ForestDeep.copy(alpha = 0.72f), radius = r, center = center)
            rotate(axis * 58f, pivot = center) {
                drawCircle(
                    color = IvoryText,
                    radius = r,
                    center = center,
                    style = Stroke(width = 14f)
                )
                drawCircle(
                    color = AutoMarigold,
                    radius = 7f,
                    center = Offset(center.x, center.y - r)
                )
                drawLine(
                    color = MutedSageText,
                    start = Offset(center.x - r * 0.85f, center.y),
                    end = Offset(center.x + r * 0.85f, center.y),
                    strokeWidth = 10f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = MutedSageText,
                    start = center,
                    end = Offset(center.x, center.y + r * 0.85f),
                    strokeWidth = 10f,
                    cap = StrokeCap.Round
                )
                drawCircle(color = PalmEmerald, radius = r * 0.24f, center = center)
            }
        }
    }
}

@Composable
private fun DriveOverlayDialog(
    route: RouteId,
    vehicle: VehicleType,
    hudState: HudState,
    graphicsQuality: GraphicsQuality,
    bestMeters: Int,
    onToggleGraphicsQuality: () -> Unit,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onExitToGarage: () -> Unit
) {
    val isEnded = hudState.runEndReason != null
    val titleText = when (hudState.runEndReason) {
        RunEndReason.OUT_OF_FUEL -> stringResource(R.string.run_finished_fuel)
        RunEndReason.VEHICLE_DAMAGED -> stringResource(R.string.run_finished_damage)
        null -> stringResource(R.string.paused_title)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xBB050D09)),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = ForestSurfaceElevated,
            border = BorderStroke(1.5.dp, PalmEmerald.copy(alpha = 0.6f)),
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .padding(24.dp)
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "${route.title} • ${vehicle.localNickname}".uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = AutoMarigold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = titleText,
                    style = MaterialTheme.typography.headlineMedium,
                    color = IvoryText
                )

                Spacer(modifier = Modifier.height(16.dp))

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ForestDeep,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SummaryStatRow(
                            label = stringResource(R.string.run_summary_distance),
                            value = String.format(Locale.US, "%.2f km", hudState.distanceMeters / 1000f)
                        )
                        SummaryStatRow(
                            label = stringResource(R.string.run_summary_top_speed),
                            value = "${hudState.peakSpeedKmh} km/h"
                        )
                        SummaryStatRow(
                            label = stringResource(R.string.run_summary_near_miss),
                            value = hudState.cleanPasses.toString()
                        )
                        SummaryStatRow(
                            label = stringResource(R.string.run_summary_best),
                            value = String.format(Locale.US, "%.2f km", bestMeters / 1000f),
                            highlight = true
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Quick Graphics Quality Toggle right inside Pause menu!
                OutlinedButton(
                    onClick = onToggleGraphicsQuality,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("pause_graphics_toggle"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, AutoMarigold.copy(alpha = 0.7f))
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = AutoMarigold)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${stringResource(R.string.graphics_label)}: ${graphicsQuality.label.uppercase()}",
                        color = IvoryText,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (!isEnded) {
                    Button(
                        onClick = onResume,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("resume_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PalmEmerald,
                            contentColor = ForestDeep
                        )
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.action_resume), fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                Button(
                    onClick = onRestart,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("restart_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isEnded) PalmEmerald else ForestSurface,
                        contentColor = if (isEnded) ForestDeep else IvoryText
                    )
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.action_restart), fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedButton(
                    onClick = onExitToGarage,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("garage_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Icon(Icons.Default.Garage, contentDescription = null, tint = IvoryText)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.action_garage), color = IvoryText)
                }
            }
        }
    }
}

@Composable
private fun SummaryStatRow(
    label: String,
    value: String,
    highlight: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = MutedSageText)
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = if (highlight) AutoMarigold else IvoryText,
            fontWeight = FontWeight.Bold
        )
    }
}
