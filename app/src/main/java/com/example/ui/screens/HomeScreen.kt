package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.ElectricRickshaw
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Landscape
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Speed
import com.example.R
import com.example.model.AppPreferences
import com.example.model.ControlStyle
import com.example.model.GameMode
import com.example.model.GraphicsQuality
import com.example.model.RouteId
import com.example.model.VehicleType
import com.example.ui.canvas.VehiclePreviewCanvas
import com.example.ui.theme.AutoMarigold
import com.example.ui.theme.ForestDeep
import com.example.ui.theme.ForestSurface
import com.example.ui.theme.ForestSurfaceBright
import com.example.ui.theme.ForestSurfaceElevated
import com.example.ui.theme.IvoryText
import com.example.ui.theme.KsrtcCrimson
import com.example.ui.theme.MistTeal
import com.example.ui.theme.MutedSageText
import com.example.ui.theme.PalmEmerald
import java.util.Locale

@Composable
fun HomeScreen(
    preferences: AppPreferences,
    onSelectRoute: (RouteId) -> Unit,
    onSelectVehicle: (VehicleType) -> Unit,
    onSelectMode: (GameMode) -> Unit,
    onSelectControlStyle: (ControlStyle) -> Unit,
    onSelectGraphicsQuality: (GraphicsQuality) -> Unit,
    onToggleSound: () -> Unit,
    onToggleHaptics: () -> Unit,
    onStartDrive: () -> Unit
) {
    val scrollState = rememberScrollState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0C1D16), ForestDeep, Color(0xFF07110D))
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .verticalScroll(scrollState)
                .padding(bottom = 112.dp)
        ) {
            // Top Kerala Drive Brand Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(PalmEmerald)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "GOD'S OWN ROADS",
                            style = MaterialTheme.typography.labelSmall,
                            color = AutoMarigold
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.app_name).uppercase(),
                        style = MaterialTheme.typography.displaySmall,
                        color = IvoryText
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = if (preferences.soundEnabled) ForestSurfaceBright else ForestSurface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        IconButton(
                            onClick = onToggleSound,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("sound_toggle_button")
                        ) {
                            Icon(
                                imageVector = if (preferences.soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                                contentDescription = stringResource(R.string.cd_sound_toggle),
                                tint = if (preferences.soundEnabled) PalmEmerald else MutedSageText
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = if (preferences.hapticsEnabled) ForestSurfaceBright else ForestSurface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        IconButton(
                            onClick = onToggleHaptics,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("haptics_toggle_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Vibration,
                                contentDescription = stringResource(R.string.cd_haptics_toggle),
                                tint = if (preferences.hapticsEnabled) AutoMarigold else MutedSageText
                            )
                        }
                    }
                }
            }

            // SECTION 1: Scenic Kerala Routes Carousel
            SectionHeader(
                title = stringResource(R.string.select_route),
                badge = "${RouteId.entries.size} SCENIC BIOMES",
                icon = Icons.Default.Landscape
            )

            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(RouteId.entries) { route ->
                    RouteShowcaseCard(
                        route = route,
                        isSelected = route == preferences.selectedRoute,
                        bestMeters = preferences.bestDistancesMeters[route] ?: 0,
                        onClick = { onSelectRoute(route) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // SECTION 2: Authentic Kerala Vehicles Garage
            SectionHeader(
                title = stringResource(R.string.select_vehicle),
                badge = preferences.selectedVehicle.localNickname.uppercase(),
                icon = Icons.Default.DirectionsCar
            )

            // Vehicle quick selector chips
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(VehicleType.entries) { vehicle ->
                    val selected = vehicle == preferences.selectedVehicle
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) PalmEmerald else ForestSurfaceElevated,
                        border = BorderStroke(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) IvoryText else MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectVehicle(vehicle) }
                            .testTag("vehicle_chip_${vehicle.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = vehicleIcon(vehicle),
                                contentDescription = null,
                                tint = if (selected) ForestDeep else IvoryText,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = vehicle.localNickname,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (selected) ForestDeep else IvoryText,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Featured Selected Vehicle Spec & Live Animated Preview Card
            VehicleDetailCard(
                vehicle = preferences.selectedVehicle,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            )

            Spacer(modifier = Modifier.height(20.dp))

            // SECTION 3: Mode & Controls Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ModeOptionTile(
                    title = stringResource(R.string.mode_free_drive),
                    subtitle = "Relaxed cruise",
                    icon = Icons.Default.Explore,
                    selected = preferences.gameMode == GameMode.FREE_DRIVE,
                    onClick = { onSelectMode(GameMode.FREE_DRIVE) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("mode_free_drive")
                )
                ModeOptionTile(
                    title = stringResource(R.string.mode_challenge),
                    subtitle = "Fuel & health",
                    icon = Icons.Default.Flag,
                    selected = preferences.gameMode == GameMode.CHALLENGE,
                    onClick = { onSelectMode(GameMode.CHALLENGE) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("mode_challenge")
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Steering Control Style Selector
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ControlOptionChip(
                    label = stringResource(R.string.controls_buttons),
                    icon = Icons.Default.Gamepad,
                    selected = preferences.controlStyle == ControlStyle.BUTTONS,
                    onClick = { onSelectControlStyle(ControlStyle.BUTTONS) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("control_buttons")
                )
                ControlOptionChip(
                    label = stringResource(R.string.controls_wheel),
                    icon = Icons.Default.RadioButtonChecked,
                    selected = preferences.controlStyle == ControlStyle.WHEEL,
                    onClick = { onSelectControlStyle(ControlStyle.WHEEL) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("control_wheel")
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Graphics Quality Preset Selector (Classic vs High 3D — like Pace Note Rally!)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ControlOptionChip(
                    label = stringResource(R.string.graphics_classic),
                    icon = Icons.Default.Speed,
                    selected = preferences.graphicsQuality == GraphicsQuality.CLASSIC,
                    onClick = { onSelectGraphicsQuality(GraphicsQuality.CLASSIC) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("graphics_classic_button")
                )
                ControlOptionChip(
                    label = stringResource(R.string.graphics_high),
                    icon = Icons.Default.AutoAwesome,
                    selected = preferences.graphicsQuality == GraphicsQuality.HIGH,
                    onClick = { onSelectGraphicsQuality(GraphicsQuality.HIGH) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("graphics_high_button")
                )
            }
        }

        // Sticky Bottom Launch CTA with Navigation Bar Insets
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, ForestDeep.copy(alpha = 0.94f), ForestDeep)
                    )
                )
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Button(
                onClick = onStartDrive,
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .height(58.dp)
                    .testTag("start_drive_button"),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PalmEmerald,
                    contentColor = ForestDeep
                )
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(26.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "${stringResource(R.string.start_drive).uppercase()} • ${preferences.selectedRoute.title.substringBefore(" ").uppercase()}",
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp),
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    badge: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = PalmEmerald,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = IvoryText
            )
        }
        Text(
            text = badge,
            style = MaterialTheme.typography.labelSmall,
            color = AutoMarigold
        )
    }
}

@Composable
private fun RouteShowcaseCard(
    route: RouteId,
    isSelected: Boolean,
    bestMeters: Int,
    onClick: () -> Unit
) {
    val borderColor = if (isSelected) PalmEmerald else MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = ForestSurfaceElevated,
        border = BorderStroke(if (isSelected) 2.5.dp else 1.dp, borderColor),
        modifier = Modifier
            .width(276.dp)
            .height(198.dp)
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag("route_card_${route.id}")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = route.bannerRes),
                contentDescription = route.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            // Scrim for crisp high-contrast typography
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0x5508140E),
                                Color(0x3308140E),
                                Color(0xE808140E)
                            )
                        )
                    )
            )

            // Top Row: Difficulty + Best Distance Badge
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isSelected) PalmEmerald else Color(0xCC0C1D16)
                ) {
                    Text(
                        text = route.difficultyLabel.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) ForestDeep else IvoryText,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                if (bestMeters > 0) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xCC182B22)
                    ) {
                        Text(
                            text = String.format(Locale.US, "BEST %.2f KM", bestMeters / 1000f),
                            style = MaterialTheme.typography.labelSmall,
                            color = AutoMarigold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Bottom Info
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(14.dp)
            ) {
                Text(
                    text = route.regionTag,
                    style = MaterialTheme.typography.labelSmall,
                    color = MistTeal
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = route.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = IvoryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = route.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = IvoryText.copy(alpha = 0.85f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun VehicleDetailCard(
    vehicle: VehicleType,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = ForestSurfaceElevated,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Live animated road preview of the vehicle
                Box(
                    modifier = Modifier
                        .width(108.dp)
                        .height(142.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.5.dp, PalmEmerald.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                ) {
                    VehiclePreviewCanvas(
                        vehicle = vehicle,
                        modifier = Modifier.fillMaxSize()
                    )
                    if (vehicle.has4x4LowRange) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = AutoMarigold,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 6.dp)
                        ) {
                            Text(
                                text = "4x4 LOW",
                                style = MaterialTheme.typography.labelSmall,
                                color = ForestDeep,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                // Specs & Stat Bars
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = vehicle.displayName,
                        style = MaterialTheme.typography.titleLarge,
                        color = IvoryText
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = vehicle.tagline,
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSageText,
                        maxLines = 2
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    StatMeterRow(
                        label = stringResource(R.string.stat_speed),
                        value = vehicle.speedRating,
                        barColor = PalmEmerald,
                        valueText = "${vehicle.maxSpeedKmh.toInt()} km/h"
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    StatMeterRow(
                        label = stringResource(R.string.stat_handling),
                        value = vehicle.handling,
                        barColor = MistTeal,
                        valueText = "${(vehicle.handling * 100).toInt()}%"
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    StatMeterRow(
                        label = stringResource(R.string.stat_offroad),
                        value = vehicle.offroadGrip,
                        barColor = AutoMarigold,
                        valueText = "${(vehicle.offroadGrip * 100).toInt()}%"
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    StatMeterRow(
                        label = stringResource(R.string.stat_weight),
                        value = vehicle.stability,
                        barColor = KsrtcCrimson,
                        valueText = "${(vehicle.stability * 100).toInt()}%"
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Unique Kerala Handling Trait Banner
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ForestSurface
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Terrain,
                        contentDescription = null,
                        tint = AutoMarigold,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = vehicle.handlingTrait,
                        style = MaterialTheme.typography.bodySmall,
                        color = IvoryText.copy(alpha = 0.9f)
                    )
                }
            }
        }
    }
}

@Composable
private fun StatMeterRow(
    label: String,
    value: Float,
    barColor: Color,
    valueText: String
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, style = MaterialTheme.typography.bodySmall, color = MutedSageText)
            Text(text = valueText, style = MaterialTheme.typography.labelSmall, color = IvoryText)
        }
        Spacer(modifier = Modifier.height(3.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(ForestDeep)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(value.coerceIn(0.08f, 1f))
                    .height(6.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(barColor)
            )
        }
    }
}

@Composable
private fun ModeOptionTile(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (selected) ForestSurfaceBright else ForestSurface,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) PalmEmerald else MaterialTheme.colorScheme.outline
        ),
        modifier = modifier
            .height(64.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) PalmEmerald else MutedSageText,
                modifier = Modifier.size(22.dp)
            )
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = IvoryText,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedSageText
                )
            }
        }
    }
}

@Composable
private fun ControlOptionChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) AutoMarigold.copy(alpha = 0.2f) else ForestSurface,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) AutoMarigold else MaterialTheme.colorScheme.outline
        ),
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) AutoMarigold else MutedSageText,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = if (selected) IvoryText else MutedSageText
            )
        }
    }
}

private fun vehicleIcon(vehicle: VehicleType) = when (vehicle) {
    VehicleType.JEEP_4X4 -> Icons.Default.Terrain
    VehicleType.KSRTC_BUS -> Icons.Default.DirectionsBus
    VehicleType.AUTORICKSHAW -> Icons.Default.ElectricRickshaw
    VehicleType.HERITAGE_SEDAN -> Icons.Default.DirectionsCar
}
