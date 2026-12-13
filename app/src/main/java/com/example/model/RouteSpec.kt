package com.example.model

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.example.R

enum class SurfaceType(
    val gripMultiplier: Float,
    val dragMultiplier: Float,
    val rumbleIntensity: Float
) {
    ASPHALT(gripMultiplier = 1.0f, dragMultiplier = 1.0f, rumbleIntensity = 0.05f),
    WET_GHAT(gripMultiplier = 0.82f, dragMultiplier = 1.04f, rumbleIntensity = 0.08f),
    LATERITE_DIRT(gripMultiplier = 0.72f, dragMultiplier = 1.18f, rumbleIntensity = 0.35f),
    DEEP_MUD(gripMultiplier = 0.45f, dragMultiplier = 1.65f, rumbleIntensity = 0.65f),
    TIMBER_BRIDGE(gripMultiplier = 0.88f, dragMultiplier = 1.05f, rumbleIntensity = 0.42f)
}

enum class RouteId(
    val id: String,
    val title: String,
    val regionTag: String,
    val subtitle: String,
    val difficultyLabel: String,
    @DrawableRes val bannerRes: Int,
    val terrainColor: Color,
    val terrainAccentColor: Color,
    val roadColor: Color,
    val shoulderColor: Color,
    val baseRoadHalfWidth: Float,
    val curveIntensity: Float,
    val trafficDensity: Float,
    val hazardDensity: Float,
    val mistDensity: Float,
    val rainIntensity: Float,
    val defaultSurface: SurfaceType,
    val checkpoints: List<String>
) {
    MUNNAR_HAIRPINS(
        id = "munnar_hairpins",
        title = "Munnar Misty Hairpins",
        regionTag = "IDUKKI • GHAT ROAD",
        subtitle = "Sweeping tea-estate switchbacks wrapped in drifting mountain fog",
        difficultyLabel = "Technical Bends",
        bannerRes = R.drawable.img_route_munnar_1797144579497,
        terrainColor = Color(0xFF1F4E2D),
        terrainAccentColor = Color(0xFF337342),
        roadColor = Color(0xFF343B40),
        shoulderColor = Color(0xFF6B5D4D),
        baseRoadHalfWidth = 0.34f,
        curveIntensity = 1.0f,
        trafficDensity = 0.55f,
        hazardDensity = 0.45f,
        mistDensity = 0.78f,
        rainIntensity = 0.15f,
        defaultSurface = SurfaceType.WET_GHAT,
        checkpoints = listOf(
            "Adimali Climb",
            "Cheeyappara Falls",
            "Pallivasal Estate",
            "Devikulam Fog Pass",
            "Lockhart Gap",
            "Munnar Top Station"
        )
    ),
    VILLAGE_ROAD(
        id = "village_road",
        title = "Kottayam Village Road",
        regionTag = "CENTRAL KERALA • BUSY TAR",
        subtitle = "Palm-lined two-lane village road with chayakadas, traffic & humps",
        difficultyLabel = "Busy Traffic",
        bannerRes = R.drawable.img_route_village_1797144580864,
        terrainColor = Color(0xFF285C2A),
        terrainAccentColor = Color(0xFF427A37),
        roadColor = Color(0xFF3A3E42),
        shoulderColor = Color(0xFFA05B3B),
        baseRoadHalfWidth = 0.36f,
        curveIntensity = 0.42f,
        trafficDensity = 0.95f,
        hazardDensity = 0.65f,
        mistDensity = 0.08f,
        rainIntensity = 0.0f,
        defaultSurface = SurfaceType.ASPHALT,
        checkpoints = listOf(
            "Ettumanoor Market",
            "Kottayam Junction",
            "Puthuppally Curve",
            "Changanassery Road",
            "Pala Palm Avenue",
            "Thodupuzha Bridge"
        )
    ),
    MONSOON_OFFROAD(
        id = "monsoon_offroad",
        title = "Wayanad Monsoon Track",
        regionTag = "WAYANAD • 4x4 OFFROAD",
        subtitle = "Red laterite jungle mud, deep puddles, rain squalls & timber bridges",
        difficultyLabel = "Deep Offroad",
        bannerRes = R.drawable.img_route_offroad_1797144580766,
        terrainColor = Color(0xFF153821),
        terrainAccentColor = Color(0xFF215230),
        roadColor = Color(0xFF7D3B22),
        shoulderColor = Color(0xFF592917),
        baseRoadHalfWidth = 0.31f,
        curveIntensity = 0.72f,
        trafficDensity = 0.32f,
        hazardDensity = 1.0f,
        mistDensity = 0.36f,
        rainIntensity = 0.95f,
        defaultSurface = SurfaceType.LATERITE_DIRT,
        checkpoints = listOf(
            "Thamarassery Foot",
            "Vythiri Jungle",
            "Kalpetta Red Trail",
            "Chembra Mud Creek",
            "Banasura Ridge",
            "Thirunelli Wilds"
        )
    ),
    COASTAL_MIX(
        id = "coastal_mix",
        title = "Alleppey Road & Offroad",
        regionTag = "KUTTANAD • MIXED ROUTE",
        subtitle = "Backwater bund asphalt seamlessly transitioning into red-earth shortcuts",
        difficultyLabel = "Road + Offroad",
        bannerRes = R.drawable.img_route_coastal_1797144599827,
        terrainColor = Color(0xFF125A56),
        terrainAccentColor = Color(0xFF1C7A6F),
        roadColor = Color(0xFF3E4247),
        shoulderColor = Color(0xFFA85C34),
        baseRoadHalfWidth = 0.35f,
        curveIntensity = 0.58f,
        trafficDensity = 0.68f,
        hazardDensity = 0.72f,
        mistDensity = 0.20f,
        rainIntensity = 0.25f,
        defaultSurface = SurfaceType.ASPHALT,
        checkpoints = listOf(
            "Alappuzha Jetty",
            "Kuttanad Bund",
            "Champakulam Cut",
            "Marari Palm Track",
            "Aroor Backwaters",
            "Fort Kochi Ferry"
        )
    );

    companion object {
        fun fromId(id: String?): RouteId = entries.firstOrNull { it.id == id } ?: MUNNAR_HAIRPINS
    }
}
