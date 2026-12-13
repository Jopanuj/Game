package com.example.model

import androidx.compose.ui.graphics.Color

enum class VehicleType(
    val id: String,
    val displayName: String,
    val localNickname: String,
    val tagline: String,
    val handlingTrait: String,
    val maxSpeedKmh: Float,
    val acceleration: Float,
    val braking: Float,
    val handling: Float,      // 0.0 - 1.0 agility & steering responsiveness
    val offroadGrip: Float,   // 0.0 - 1.0 resistance to mud drag & ruts
    val stability: Float,     // 0.0 - 1.0 mass & resistance to bumps/drift
    val has4x4LowRange: Boolean,
    val widthUnits: Float,    // normalized road-space width
    val lengthUnits: Float,   // normalized road-space length
    val primaryColor: Color,
    val accentColor: Color,
    val roofColor: Color,
    val hornBaseHz: Float,
    val hornSecondHz: Float
) {
    JEEP_4X4(
        id = "jeep_4x4",
        displayName = "Malabar 4x4 Jeep",
        localNickname = "Estate 4x4",
        tagline = "Open-top Western Ghats trail conqueror with 4x4 Low gear",
        handlingTrait = "Toggle 4x4 Low to power through Wayanad monsoon mud & steep hairpins.",
        maxSpeedKmh = 98f,
        acceleration = 34f,
        braking = 46f,
        handling = 0.82f,
        offroadGrip = 0.96f,
        stability = 0.84f,
        has4x4LowRange = true,
        widthUnits = 0.145f,
        lengthUnits = 0.255f,
        primaryColor = Color(0xFF2D5A3D),
        accentColor = Color(0xFFE8C468),
        roofColor = Color(0xFF1F2B24),
        hornBaseHz = 390f,
        hornSecondHz = 490f
    ),
    KSRTC_BUS(
        id = "ksrtc_bus",
        displayName = "KSRTC Fast Passenger",
        localNickname = "Aanavandi",
        tagline = "Iconic crimson & cream Kerala state bus with heavy momentum",
        handlingTrait = "Wide turning arc & long braking distance—brake early before Munnar bends! Loud air horn clears traffic.",
        maxSpeedKmh = 104f,
        acceleration = 24f,
        braking = 28f,
        handling = 0.56f,
        offroadGrip = 0.54f,
        stability = 0.96f,
        has4x4LowRange = false,
        widthUnits = 0.195f,
        lengthUnits = 0.43f,
        primaryColor = Color(0xFFD62828),
        accentColor = Color(0xFFFFE8A3),
        roofColor = Color(0xFFF3E9D2),
        hornBaseHz = 240f,
        hornSecondHz = 305f
    ),
    AUTORICKSHAW(
        id = "autorickshaw",
        displayName = "Kerala Auto-Rickshaw",
        localNickname = "Mukkali Auto",
        tagline = "Ultra-nimble black & marigold three-wheeler built for busy lanes",
        handlingTrait = "Razor-sharp steering weaves easily through village traffic, but hops over bumps & slows in deep mud.",
        maxSpeedKmh = 78f,
        acceleration = 40f,
        braking = 54f,
        handling = 0.98f,
        offroadGrip = 0.42f,
        stability = 0.48f,
        has4x4LowRange = false,
        widthUnits = 0.115f,
        lengthUnits = 0.185f,
        primaryColor = Color(0xFF1C1F22),
        accentColor = Color(0xFFF59E0B),
        roofColor = Color(0xFFFBBF24),
        hornBaseHz = 540f,
        hornSecondHz = 680f
    ),
    HERITAGE_SEDAN(
        id = "heritage_sedan",
        displayName = "Classic Kerala Sedan",
        localNickname = "Heritage Ambii",
        tagline = "Timeless ivory road cruiser with smooth highway suspension",
        handlingTrait = "Highest cruising speed on village asphalt and smooth balance for mixed road-to-offroad drives.",
        maxSpeedKmh = 114f,
        acceleration = 30f,
        braking = 40f,
        handling = 0.78f,
        offroadGrip = 0.62f,
        stability = 0.80f,
        has4x4LowRange = false,
        widthUnits = 0.145f,
        lengthUnits = 0.275f,
        primaryColor = Color(0xFFF3EFE0),
        accentColor = Color(0xFF263238),
        roofColor = Color(0xFFE5DFC8),
        hornBaseHz = 420f,
        hornSecondHz = 528f
    );

    val speedRating: Float get() = (maxSpeedKmh / 120f).coerceIn(0.2f, 1f)

    companion object {
        fun fromId(id: String?): VehicleType = entries.firstOrNull { it.id == id } ?: JEEP_4X4
    }
}
