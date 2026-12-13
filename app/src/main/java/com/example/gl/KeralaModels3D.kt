package com.example.gl

import com.example.engine.PropKind
import com.example.model.VehicleType
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class WheelMount(
    val x: Float,
    val y: Float,
    val z: Float,
    val radius: Float,
    val width: Float,
    val steerable: Boolean
)

/**
 * 3D interior dashboard & rotating steering wheel / auto-rickshaw handlebar rendered in COCKPIT view.
 */
data class CockpitRig3D(
    val dashboardMesh: Mesh3D,
    val steeringMesh: Mesh3D,
    val wheelPivotX: Float,
    val wheelPivotY: Float,
    val wheelPivotZ: Float,
    val wheelTiltDeg: Float,
    val isHandlebar: Boolean = false
)

data class VehicleModel3D(
    val bodyMesh: Mesh3D,
    val wheelMesh: Mesh3D,
    val headlightMesh: Mesh3D,
    val brakeLightMesh: Mesh3D,
    val cockpitRig: CockpitRig3D,
    val wheels: List<WheelMount>,
    val shadowWidth: Float,
    val shadowLength: Float,
    val cockpitEyeY: Float,
    val cockpitEyeZ: Float,
    val chaseDist: Float,
    val chaseHeight: Float
)

/**
 * Procedural realistic-stylized 3D model library for authentic Kerala vehicles,
 * 3D cockpit interiors, Western Ghats mountain ridges, clouds, and Kerala roadside props.
 */
object KeralaModels3D {

    fun buildVehicleModel(type: VehicleType): VehicleModel3D = when (type) {
        VehicleType.JEEP_4X4 -> buildJeep4x4()
        VehicleType.KSRTC_BUS -> buildKsrtcBus()
        VehicleType.AUTORICKSHAW -> buildAutorickshaw()
        VehicleType.HERITAGE_SEDAN -> buildHeritageSedan()
    }

    private fun buildJeep4x4(): VehicleModel3D {
        val b = MeshBuilder()
        val hl = MeshBuilder()
        val bl = MeshBuilder()

        val bodyGreen = Rgb.hex(0x2F6842)
        val darkGreen = Rgb.hex(0x1E462C)
        val hoodLight = Rgb.hex(0x3F8556)
        val steel = Rgb.hex(0x22282D)
        val chrome = Rgb.hex(0xD4DCE3)
        val glass = Rgb.hex(0x88D8FA)
        val tanSeat = Rgb.hex(0xA66E3E)
        val rollBar = Rgb.hex(0xE8C468)
        val headlight = Rgb.hex(0xFFF6B3)
        val taillight = Rgb.hex(0xFF2E2E)

        // Heavy steel chassis frame, side step rails & front bull-bar
        b.addBox(0f, 0.42f, 0f, 1.56f, 0.24f, 3.68f, steel)
        b.addBox(-0.90f, 0.48f, 0.0f, 0.16f, 0.08f, 1.55f, steel)
        b.addBox(0.90f, 0.48f, 0.0f, 0.16f, 0.08f, 1.55f, steel)
        b.addBox(0f, 0.56f, 1.94f, 1.72f, 0.22f, 0.20f, steel)
        b.addBox(-0.46f, 0.88f, 1.94f, 0.09f, 0.46f, 0.09f, steel)
        b.addBox(0.46f, 0.88f, 1.94f, 0.09f, 0.46f, 0.09f, steel)
        b.addBox(0f, 1.06f, 1.94f, 1.00f, 0.09f, 0.09f, steel)
        // Rear exhaust pipe
        b.addBox(-0.56f, 0.40f, -1.94f, 0.10f, 0.10f, 0.34f, chrome)

        // Lower body tub + wide chunky wheel arches
        b.addBox(0f, 0.78f, -0.10f, 1.68f, 0.56f, 3.56f, bodyGreen, topColor = darkGreen)
        b.addBox(-0.94f, 0.86f, 1.20f, 0.30f, 0.14f, 0.98f, steel)
        b.addBox(0.94f, 0.86f, 1.20f, 0.30f, 0.14f, 0.98f, steel)
        b.addBox(-0.94f, 0.86f, -1.16f, 0.30f, 0.14f, 0.98f, steel)
        b.addBox(0.94f, 0.86f, -1.16f, 0.30f, 0.14f, 0.98f, steel)

        // Sculpted tapered Jeep bonnet + hood vents
        b.addTaperedBox(
            cx = 0f, yBottom = 0.96f, yTop = 1.26f, cz = 1.02f,
            wBot = 1.50f, dBot = 1.48f, wTop = 1.32f, dTop = 1.38f,
            color = bodyGreen, topColor = hoodLight, frontColor = darkGreen
        )
        b.addBox(0f, 1.27f, 0.78f, 0.62f, 0.04f, 0.24f, steel)

        // Slatted 7-slot Jeep front grille + chrome bezel rings
        b.addBox(0f, 0.98f, 1.78f, 1.28f, 0.44f, 0.08f, darkGreen)
        for (slot in -2..2) {
            b.addBox(slot * 0.15f, 0.98f, 1.83f, 0.06f, 0.30f, 0.04f, steel)
        }
        // Emissive headlamps & roof spotlights
        hl.addBox(-0.56f, 1.02f, 1.84f, 0.25f, 0.25f, 0.08f, headlight)
        hl.addBox(0.56f, 1.02f, 1.84f, 0.25f, 0.25f, 0.08f, headlight)
        hl.addBox(-0.42f, 2.09f, -0.40f, 0.24f, 0.18f, 0.14f, headlight)
        hl.addBox(0.42f, 2.09f, -0.40f, 0.24f, 0.18f, 0.14f, headlight)

        // Windshield frame + reflective tinted glass + side mirrors
        b.addBox(0f, 1.58f, 0.36f, 1.60f, 0.64f, 0.12f, bodyGreen)
        b.addBox(0f, 1.58f, 0.38f, 1.40f, 0.48f, 0.14f, glass)
        b.addBox(-0.92f, 1.34f, 0.36f, 0.22f, 0.16f, 0.08f, steel)
        b.addBox(0.92f, 1.34f, 0.36f, 0.22f, 0.16f, 0.08f, steel)

        // Open-top tan seats + golden 4x4 roll-bar cage
        b.addBox(-0.40f, 1.22f, -0.35f, 0.56f, 0.52f, 0.46f, tanSeat)
        b.addBox(0.40f, 1.22f, -0.35f, 0.56f, 0.52f, 0.46f, tanSeat)
        b.addBox(0f, 1.16f, -1.18f, 1.32f, 0.44f, 0.48f, tanSeat)

        b.addBox(-0.74f, 1.52f, -0.45f, 0.10f, 0.92f, 0.10f, rollBar)
        b.addBox(0.74f, 1.52f, -0.45f, 0.10f, 0.92f, 0.10f, rollBar)
        b.addBox(-0.74f, 1.52f, -1.55f, 0.10f, 0.92f, 0.10f, rollBar)
        b.addBox(0.74f, 1.52f, -1.55f, 0.10f, 0.92f, 0.10f, rollBar)
        b.addBox(0f, 1.96f, -0.45f, 1.56f, 0.10f, 0.10f, rollBar)
        b.addBox(0f, 1.96f, -1.55f, 1.56f, 0.10f, 0.10f, rollBar)
        b.addBox(-0.74f, 1.96f, -1.00f, 0.10f, 0.10f, 1.20f, rollBar)
        b.addBox(0.74f, 1.96f, -1.00f, 0.10f, 0.10f, 1.20f, rollBar)

        // Rear chunky spare tire + license plate + glowing brake lamps
        b.addBox(0f, 1.04f, -1.98f, 0.80f, 0.80f, 0.30f, steel)
        b.addBox(0f, 1.04f, -2.14f, 0.44f, 0.44f, 0.06f, chrome)
        b.addBox(0f, 0.52f, -1.90f, 0.64f, 0.16f, 0.08f, Rgb.hex(0xF8FAFC))

        bl.addBox(-0.68f, 0.88f, -1.91f, 0.28f, 0.24f, 0.09f, taillight)
        bl.addBox(0.68f, 0.88f, -1.91f, 0.28f, 0.24f, 0.09f, taillight)

        val wb = MeshBuilder().apply {
            addWheelCylinder(0.46f, 0.35f, 14, Rgb.hex(0x16191D), Rgb.hex(0xCBD5E1))
        }.build()

        return VehicleModel3D(
            bodyMesh = b.build(),
            wheelMesh = wb,
            headlightMesh = hl.build(),
            brakeLightMesh = bl.build(),
            cockpitRig = buildJeepCockpitRig(),
            wheels = listOf(
                WheelMount(-0.92f, 0.46f, 1.22f, 0.46f, 0.35f, steerable = true),
                WheelMount(0.92f, 0.46f, 1.22f, 0.46f, 0.35f, steerable = true),
                WheelMount(-0.92f, 0.46f, -1.16f, 0.46f, 0.35f, steerable = false),
                WheelMount(0.92f, 0.46f, -1.16f, 0.46f, 0.35f, steerable = false)
            ),
            shadowWidth = 2.55f,
            shadowLength = 4.65f,
            cockpitEyeY = 1.66f,
            cockpitEyeZ = 0.22f,
            chaseDist = 6.7f,
            chaseHeight = 2.65f
        )
    }

    private fun buildKsrtcBus(): VehicleModel3D {
        val b = MeshBuilder()
        val hl = MeshBuilder()
        val bl = MeshBuilder()

        val crimson = Rgb.hex(0xD62828)
        val deepRed = Rgb.hex(0x9E1919)
        val cream = Rgb.hex(0xF5ECD6)
        val marigold = Rgb.hex(0xF59E0B)
        val darkGlass = Rgb.hex(0x1C2E3F)
        val silver = Rgb.hex(0xCBD5E1)
        val steel = Rgb.hex(0x1E242B)
        val headlight = Rgb.hex(0xFFF6B3)
        val taillight = Rgb.hex(0xFF2424)

        b.addBox(0f, 1.05f, 0f, 2.46f, 1.10f, 7.60f, crimson, frontColor = deepRed, backColor = crimson)
        b.addBox(0f, 1.88f, 0f, 2.48f, 0.58f, 7.56f, cream)
        // Heritage gold pinstripe along bus body
        b.addBox(0f, 1.60f, 0f, 2.51f, 0.08f, 7.58f, marigold)
        b.addBox(0f, 2.46f, 0f, 2.42f, 0.72f, 7.46f, darkGlass)
        for (pz in listOf(-2.8f, -1.4f, 0f, 1.4f, 2.8f)) {
            b.addBox(-1.22f, 2.46f, pz, 0.08f, 0.74f, 0.22f, cream)
            b.addBox(1.22f, 2.46f, pz, 0.08f, 0.74f, 0.22f, cream)
        }
        b.addTaperedBox(
            cx = 0f, yBottom = 2.82f, yTop = 3.16f, cz = 0f,
            wBot = 2.44f, dBot = 7.44f, wTop = 2.16f, dTop = 7.04f,
            color = crimson, topColor = cream, frontColor = marigold, backColor = crimson
        )

        // Silver rooftop luggage rack + cargo bars
        b.addBox(0f, 3.28f, -0.55f, 1.84f, 0.22f, 4.40f, silver)
        b.addBox(0f, 3.30f, -0.55f, 1.62f, 0.16f, 4.10f, cream)

        // Tall bus wing mirrors
        b.addBox(-1.42f, 2.24f, 3.68f, 0.16f, 0.44f, 0.14f, steel)
        b.addBox(1.42f, 2.24f, 3.68f, 0.16f, 0.44f, 0.14f, steel)

        // Front bumper, grille & emissive headlamps
        b.addBox(0f, 0.56f, 3.88f, 2.50f, 0.26f, 0.22f, steel)
        b.addBox(0f, 1.08f, 3.84f, 1.38f, 0.48f, 0.08f, steel)
        hl.addBox(-0.92f, 0.96f, 3.86f, 0.36f, 0.26f, 0.10f, headlight)
        hl.addBox(0.92f, 0.96f, 3.86f, 0.36f, 0.26f, 0.10f, headlight)
        hl.addBox(0f, 2.98f, 3.68f, 1.56f, 0.18f, 0.08f, marigold)

        // Rear bumper, iconic yellow stripe, roof access ladder & glowing brake lamps
        b.addBox(0f, 0.56f, -3.88f, 2.50f, 0.26f, 0.22f, steel)
        b.addBox(0f, 1.48f, -3.84f, 2.26f, 0.20f, 0.08f, marigold)
        b.addBox(0.86f, 2.20f, -3.84f, 0.08f, 1.75f, 0.10f, silver)
        b.addBox(1.12f, 2.20f, -3.84f, 0.08f, 1.75f, 0.10f, silver)
        bl.addBox(-0.90f, 0.98f, -3.86f, 0.46f, 0.28f, 0.10f, taillight)
        bl.addBox(0.90f, 0.98f, -3.86f, 0.46f, 0.28f, 0.10f, taillight)

        val wb = MeshBuilder().apply {
            addWheelCylinder(0.52f, 0.36f, 14, Rgb.hex(0x15181C), Rgb.hex(0xCBD5E1))
        }.build()

        return VehicleModel3D(
            bodyMesh = b.build(),
            wheelMesh = wb,
            headlightMesh = hl.build(),
            brakeLightMesh = bl.build(),
            cockpitRig = buildBusCockpitRig(),
            wheels = listOf(
                WheelMount(-1.20f, 0.52f, 2.35f, 0.52f, 0.36f, steerable = true),
                WheelMount(1.20f, 0.52f, 2.35f, 0.52f, 0.36f, steerable = true),
                WheelMount(-1.20f, 0.52f, -2.25f, 0.52f, 0.36f, steerable = false),
                WheelMount(1.20f, 0.52f, -2.25f, 0.52f, 0.36f, steerable = false)
            ),
            shadowWidth = 3.10f,
            shadowLength = 8.40f,
            cockpitEyeY = 2.48f,
            cockpitEyeZ = 2.90f,
            chaseDist = 10.6f,
            chaseHeight = 4.35f
        )
    }

    private fun buildAutorickshaw(): VehicleModel3D {
        val b = MeshBuilder()
        val hl = MeshBuilder()
        val bl = MeshBuilder()

        val blackHull = Rgb.hex(0x1B1F24)
        val marigold = Rgb.hex(0xF59E0B)
        val brightYellow = Rgb.hex(0xFBBF24)
        val glass = Rgb.hex(0x93C5FD)
        val silver = Rgb.hex(0xCBD5E1)
        val seatBrown = Rgb.hex(0x633D22)
        val headlight = Rgb.hex(0xFFF9C4)
        val taillight = Rgb.hex(0xFF2828)

        b.addBox(0f, 0.58f, -0.18f, 1.38f, 0.56f, 2.10f, blackHull)
        b.addTaperedBox(
            cx = 0f, yBottom = 0.34f, yTop = 1.06f, cz = 0.96f,
            wBot = 0.72f, dBot = 0.65f, wTop = 1.24f, dTop = 0.52f,
            color = blackHull, topColor = marigold, frontColor = blackHull
        )
        b.addBox(0f, 0.58f, 1.28f, 0.88f, 0.18f, 0.14f, marigold)
        hl.addBox(0f, 0.74f, 1.30f, 0.28f, 0.28f, 0.12f, headlight)

        b.addBox(0f, 1.32f, 0.86f, 1.28f, 0.52f, 0.10f, marigold)
        b.addBox(0f, 1.34f, 0.88f, 1.06f, 0.38f, 0.12f, glass)

        b.addBox(0f, 0.96f, -0.74f, 1.24f, 0.44f, 0.44f, seatBrown)
        b.addBox(0f, 0.92f, -1.16f, 1.36f, 0.62f, 0.24f, blackHull)
        // Bright marigold arched canopy with top ribs
        b.addTaperedBox(
            cx = 0f, yBottom = 1.56f, yTop = 1.88f, cz = -0.15f,
            wBot = 1.36f, dBot = 2.18f, wTop = 1.12f, dTop = 1.88f,
            color = marigold, topColor = brightYellow, frontColor = marigold, backColor = marigold
        )
        b.addBox(0f, 1.90f, 0.22f, 1.10f, 0.05f, 0.08f, Rgb.hex(0xD97706))
        b.addBox(0f, 1.90f, -0.48f, 1.10f, 0.05f, 0.08f, Rgb.hex(0xD97706))
        b.addBox(-0.62f, 1.22f, -1.10f, 0.08f, 0.72f, 0.08f, silver)
        b.addBox(0.62f, 1.22f, -1.10f, 0.08f, 0.72f, 0.08f, silver)

        b.addBox(0f, 0.42f, -1.32f, 1.44f, 0.14f, 0.12f, silver)
        bl.addBox(-0.52f, 0.66f, -1.32f, 0.24f, 0.20f, 0.09f, taillight)
        bl.addBox(0.52f, 0.66f, -1.32f, 0.24f, 0.20f, 0.09f, taillight)

        val wb = MeshBuilder().apply {
            addWheelCylinder(0.28f, 0.20f, 12, Rgb.hex(0x16191D), Rgb.hex(0xE2E8F0))
        }.build()

        return VehicleModel3D(
            bodyMesh = b.build(),
            wheelMesh = wb,
            headlightMesh = hl.build(),
            brakeLightMesh = bl.build(),
            cockpitRig = buildAutoCockpitRig(),
            wheels = listOf(
                WheelMount(0f, 0.28f, 1.02f, 0.28f, 0.20f, steerable = true),
                WheelMount(-0.66f, 0.28f, -0.78f, 0.28f, 0.20f, steerable = false),
                WheelMount(0.66f, 0.28f, -0.78f, 0.28f, 0.20f, steerable = false)
            ),
            shadowWidth = 1.95f,
            shadowLength = 3.10f,
            cockpitEyeY = 1.38f,
            cockpitEyeZ = 0.45f,
            chaseDist = 5.4f,
            chaseHeight = 2.25f
        )
    }

    private fun buildHeritageSedan(): VehicleModel3D {
        val b = MeshBuilder()
        val hl = MeshBuilder()
        val bl = MeshBuilder()

        val ivory = Rgb.hex(0xF3EEE0)
        val ivoryShade = Rgb.hex(0xDFD7C2)
        val chrome = Rgb.hex(0xDCE4EC)
        val glass = Rgb.hex(0x213245)
        val rackDark = Rgb.hex(0x263238)
        val headlight = Rgb.hex(0xFFF6B3)
        val taillight = Rgb.hex(0xFF2828)

        b.addBox(0f, 0.44f, 2.15f, 1.84f, 0.16f, 0.16f, chrome)
        b.addBox(0f, 0.44f, -2.15f, 1.84f, 0.16f, 0.16f, chrome)
        b.addBox(0.58f, 0.36f, -2.18f, 0.09f, 0.09f, 0.24f, chrome)

        b.addBox(0f, 0.74f, 0f, 1.80f, 0.58f, 4.18f, ivory, topColor = ivoryShade)
        b.addTaperedBox(
            cx = 0f, yBottom = 0.98f, yTop = 1.14f, cz = 1.32f,
            wBot = 1.66f, dBot = 1.38f, wTop = 1.42f, dTop = 1.24f,
            color = ivory, topColor = ivory
        )
        b.addTaperedBox(
            cx = 0f, yBottom = 0.98f, yTop = 1.10f, cz = -1.42f,
            wBot = 1.64f, dBot = 1.15f, wTop = 1.42f, dTop = 0.98f,
            color = ivory, topColor = ivoryShade
        )
        b.addTaperedBox(
            cx = 0f, yBottom = 1.02f, yTop = 1.58f, cz = -0.10f,
            wBot = 1.64f, dBot = 2.04f, wTop = 1.34f, dTop = 1.48f,
            color = glass, topColor = ivory, frontColor = glass, backColor = glass
        )
        b.addBox(0f, 1.65f, -0.12f, 1.10f, 0.12f, 1.06f, rackDark)
        // Side mirrors
        b.addBox(-0.96f, 1.12f, 0.52f, 0.18f, 0.12f, 0.08f, chrome)
        b.addBox(0.96f, 1.12f, 0.52f, 0.18f, 0.12f, 0.08f, chrome)

        b.addBox(0f, 0.78f, 2.11f, 0.92f, 0.30f, 0.08f, chrome)
        hl.addBox(-0.68f, 0.84f, 2.13f, 0.26f, 0.26f, 0.08f, headlight)
        hl.addBox(0.68f, 0.84f, 2.13f, 0.26f, 0.26f, 0.08f, headlight)
        bl.addBox(-0.68f, 0.82f, -2.13f, 0.28f, 0.22f, 0.08f, taillight)
        bl.addBox(0.68f, 0.82f, -2.13f, 0.28f, 0.22f, 0.08f, taillight)

        val wb = MeshBuilder().apply {
            addWheelCylinder(0.36f, 0.26f, 14, Rgb.hex(0x16191D), Rgb.hex(0xE2E8F0))
        }.build()

        return VehicleModel3D(
            bodyMesh = b.build(),
            wheelMesh = wb,
            headlightMesh = hl.build(),
            brakeLightMesh = bl.build(),
            cockpitRig = buildSedanCockpitRig(),
            wheels = listOf(
                WheelMount(-0.88f, 0.36f, 1.28f, 0.36f, 0.26f, steerable = true),
                WheelMount(0.88f, 0.36f, 1.28f, 0.36f, 0.26f, steerable = true),
                WheelMount(-0.88f, 0.36f, -1.26f, 0.36f, 0.26f, steerable = false),
                WheelMount(0.88f, 0.36f, -1.26f, 0.36f, 0.26f, steerable = false)
            ),
            shadowWidth = 2.40f,
            shadowLength = 4.85f,
            cockpitEyeY = 1.40f,
            cockpitEyeZ = 0.38f,
            chaseDist = 6.8f,
            chaseHeight = 2.55f
        )
    }

    // --- AUTHENTIC 3D COCKPIT INTERIOR RIGS (Rendered in camera-space when CameraView == COCKPIT) ---
    // Camera looks toward -Z in camera space, so cockpit elements live at Z = -0.75..-1.40!

    private fun buildJeepCockpitRig(): CockpitRig3D {
        val d = MeshBuilder()
        val dashDark = Rgb.hex(0x1C2520)
        val jeepGreen = Rgb.hex(0x2F6842)
        val dialGlow = Rgb.hex(0x2DD475)
        val dialAmber = Rgb.hex(0xF59E0B)

        // Rugged metal Jeep dashboard + top hood peek
        d.addBox(0f, -0.44f, -1.05f, 1.68f, 0.34f, 0.36f, dashDark, topColor = jeepGreen)
        // Glowing speedo & 4x4 gauge pods
        d.addBox(-0.14f, -0.32f, -0.87f, 0.14f, 0.10f, 0.04f, dialGlow)
        d.addBox(0.06f, -0.32f, -0.87f, 0.12f, 0.10f, 0.04f, dialAmber)
        // Left & right green Jeep windshield A-pillars + header bar
        d.addBox(-0.82f, 0.12f, -1.08f, 0.10f, 1.10f, 0.10f, jeepGreen)
        d.addBox(0.82f, 0.12f, -1.08f, 0.10f, 1.10f, 0.10f, jeepGreen)
        d.addBox(0f, 0.62f, -1.08f, 1.72f, 0.10f, 0.12f, jeepGreen)

        val sw = MeshBuilder()
        sw.addSteeringWheelRing(0.24f, 0.036f, 20, Rgb.hex(0x1B1F23), Rgb.hex(0xF59E0B))
        // 3 chunky offroad spokes + hub
        sw.addBox(0f, 0f, 0f, 0.44f, 0.045f, 0.03f, Rgb.hex(0x3B444B))
        sw.addBox(0f, -0.11f, 0f, 0.055f, 0.22f, 0.03f, Rgb.hex(0x3B444B))
        sw.addBox(0f, 0f, -0.01f, 0.11f, 0.11f, 0.05f, Rgb.hex(0xE8C468))

        return CockpitRig3D(d.build(), sw.build(), wheelPivotX = 0.0f, wheelPivotY = -0.34f, wheelPivotZ = -0.78f, wheelTiltDeg = -18f)
    }

    private fun buildBusCockpitRig(): CockpitRig3D {
        val d = MeshBuilder()
        val dashSlate = Rgb.hex(0x222A32)
        val crimson = Rgb.hex(0xD62828)
        val marigold = Rgb.hex(0xF59E0B)

        // Wide low KSRTC bus dashboard cowl + crimson corner pillars + yellow header banner
        d.addBox(0f, -0.48f, -1.05f, 1.95f, 0.30f, 0.40f, dashSlate, topColor = Rgb.hex(0x2F3944))
        d.addBox(-0.22f, -0.36f, -0.86f, 0.18f, 0.09f, 0.04f, marigold)
        d.addBox(0.02f, -0.36f, -0.86f, 0.14f, 0.09f, 0.04f, Rgb.hex(0x2DD475))
        d.addBox(-0.92f, 0.14f, -1.08f, 0.11f, 1.24f, 0.12f, crimson)
        d.addBox(0.92f, 0.14f, -1.08f, 0.11f, 1.24f, 0.12f, crimson)
        d.addBox(0f, 0.68f, -1.06f, 1.96f, 0.14f, 0.12f, marigold)

        val sw = MeshBuilder()
        // Iconic wide flat-angled KSRTC bus steering wheel
        sw.addSteeringWheelRing(0.29f, 0.032f, 22, Rgb.hex(0x181B1F), Rgb.hex(0xEF4444))
        sw.addBox(0f, 0f, 0f, 0.54f, 0.045f, 0.03f, Rgb.hex(0x363D45))
        sw.addBox(0f, 0f, -0.01f, 0.12f, 0.12f, 0.05f, Rgb.hex(0xD62828))

        return CockpitRig3D(d.build(), sw.build(), wheelPivotX = 0.0f, wheelPivotY = -0.38f, wheelPivotZ = -0.76f, wheelTiltDeg = -40f)
    }

    private fun buildAutoCockpitRig(): CockpitRig3D {
        val d = MeshBuilder()
        val marigold = Rgb.hex(0xF59E0B)
        val black = Rgb.hex(0x1B1F24)

        // Iconic yellow Kerala Auto-Rickshaw windshield frame & narrow front nose cowl
        d.addBox(0f, -0.45f, -1.02f, 1.38f, 0.28f, 0.28f, black, topColor = marigold)
        d.addBox(-0.66f, 0.10f, -1.02f, 0.09f, 1.06f, 0.09f, marigold)
        d.addBox(0.66f, 0.10f, -1.02f, 0.09f, 1.06f, 0.09f, marigold)
        d.addBox(0f, 0.60f, -1.02f, 1.40f, 0.12f, 0.10f, marigold)

        // Authentic central Auto-Rickshaw handlebars + rubber grips + center speedo pod!
        val hb = MeshBuilder()
        hb.addBox(0f, 0f, 0f, 0.62f, 0.048f, 0.048f, Rgb.hex(0xCBD5E1))
        hb.addBox(-0.27f, 0f, 0.02f, 0.18f, 0.066f, 0.066f, Rgb.hex(0x181B1F))
        hb.addBox(0.27f, 0f, 0.02f, 0.18f, 0.066f, 0.066f, Rgb.hex(0x181B1F))
        hb.addBox(0f, 0.04f, -0.02f, 0.16f, 0.10f, 0.08f, marigold)
        hb.addBox(0f, 0.04f, 0.025f, 0.10f, 0.06f, 0.02f, Rgb.hex(0x2DD475))

        return CockpitRig3D(
            dashboardMesh = d.build(),
            steeringMesh = hb.build(),
            wheelPivotX = 0.0f,
            wheelPivotY = -0.32f,
            wheelPivotZ = -0.78f,
            wheelTiltDeg = 0f,
            isHandlebar = true
        )
    }

    private fun buildSedanCockpitRig(): CockpitRig3D {
        val d = MeshBuilder()
        val ivory = Rgb.hex(0xEFEAD8)
        val dashDark = Rgb.hex(0x1E262B)
        val chrome = Rgb.hex(0xD8E2EA)

        d.addBox(0f, -0.44f, -1.05f, 1.66f, 0.30f, 0.34f, dashDark, topColor = ivory)
        d.addBox(-0.14f, -0.33f, -0.88f, 0.14f, 0.10f, 0.04f, chrome)
        d.addBox(0.06f, -0.33f, -0.88f, 0.12f, 0.10f, 0.04f, Rgb.hex(0xF59E0B))
        d.addBox(-0.80f, 0.12f, -1.08f, 0.09f, 1.08f, 0.10f, ivory)
        d.addBox(0.80f, 0.12f, -1.08f, 0.09f, 1.08f, 0.10f, ivory)
        d.addBox(0f, 0.62f, -1.08f, 1.68f, 0.10f, 0.12f, ivory)

        val sw = MeshBuilder()
        sw.addSteeringWheelRing(0.24f, 0.028f, 22, Rgb.hex(0x1C2024), Rgb.hex(0xD8E2EA))
        sw.addBox(0f, 0f, 0f, 0.46f, 0.032f, 0.028f, chrome)
        sw.addBox(0f, 0f, -0.01f, 0.10f, 0.10f, 0.045f, Rgb.hex(0x1C2024))

        return CockpitRig3D(d.build(), sw.build(), wheelPivotX = 0.0f, wheelPivotY = -0.34f, wheelPivotZ = -0.78f, wheelTiltDeg = -20f)
    }

    /**
     * Builds a 360-degree distant Western Ghats mountain silhouette ring around the horizon!
     */
    fun buildMountainRingMesh(radius: Float, baseHeight: Float, peakAmp: Float, colorA: Rgb, colorB: Rgb): Mesh3D {
        val b = MeshBuilder()
        val segs = 48
        for (i in 0 until segs) {
            val a0 = (i * 2.0 * PI / segs).toFloat()
            val a1 = ((i + 1) * 2.0 * PI / segs).toFloat()
            val h0 = baseHeight + (sin(a0 * 5f) * 0.5f + cos(a0 * 11f + 0.8f) * 0.35f + sin(a0 * 17f) * 0.15f + 0.8f) * peakAmp
            val h1 = baseHeight + (sin(a1 * 5f) * 0.5f + cos(a1 * 11f + 0.8f) * 0.35f + sin(a1 * 17f) * 0.15f + 0.8f) * peakAmp

            val x0 = cos(a0) * radius; val z0 = sin(a0) * radius
            val x1 = cos(a1) * radius; val z1 = sin(a1) * radius
            val col = if (i % 2 == 0) colorA else colorB
            b.addQuad(
                x0, -14f, z0,
                x1, -14f, z1,
                x1, h1, z1,
                x0, h0, z0,
                col
            )
        }
        return b.build()
    }

    /**
     * Builds a puffy stylized 3D cloud cluster floating in the Kerala sky.
     */
    fun buildCloudMesh(color: Rgb): Mesh3D {
        val b = MeshBuilder()
        val shade = Rgb(color.r * 0.86f, color.g * 0.88f, color.b * 0.92f)
        b.addBox(0f, 0f, 0f, 16f, 4.2f, 9f, shade, topColor = color)
        b.addBox(-4.5f, 2.0f, 0.5f, 8.5f, 3.8f, 6.5f, color)
        b.addBox(4.0f, 1.4f, -0.8f, 7.5f, 3.2f, 6.0f, color)
        return b.build()
    }

    fun buildSunDiscMesh(color: Rgb): Mesh3D {
        val b = MeshBuilder()
        val segs = 16
        val r = 1f
        for (i in 0 until segs) {
            val a0 = (i * 2.0 * PI / segs).toFloat()
            val a1 = ((i + 1) * 2.0 * PI / segs).toFloat()
            b.addTri(0f, 0f, 0f, cos(a0) * r, sin(a0) * r, 0f, cos(a1) * r, sin(a1) * r, 0f, color)
        }
        return b.build()
    }

    fun buildTexturedFlatQuad(color: Rgb = Rgb(1f, 1f, 1f)): Mesh3D {
        return MeshBuilder().apply {
            addQuad(-0.5f, 0f, -0.5f, 0.5f, 0f, -0.5f, 0.5f, 0f, 0.5f, -0.5f, 0f, 0.5f, color, 0f, 0f, 1f, 1f)
        }.build()
    }

    fun buildTouristVanMesh(): Mesh3D {
        val b = MeshBuilder()
        val white = Rgb.hex(0xEEF2F6)
        val blueStripe = Rgb.hex(0x2563EB)
        val glass = Rgb.hex(0x1E293B)
        b.addBox(0f, 0.96f, 0f, 1.98f, 1.20f, 4.45f, white)
        b.addBox(0f, 1.82f, -0.10f, 1.90f, 0.65f, 4.05f, glass, topColor = white)
        b.addBox(0f, 1.15f, 0f, 2.02f, 0.18f, 4.48f, blueStripe)
        b.addBox(-0.68f, 0.80f, 2.24f, 0.30f, 0.22f, 0.08f, Rgb.hex(0xFEF08A))
        b.addBox(0.68f, 0.80f, 2.24f, 0.30f, 0.22f, 0.08f, Rgb.hex(0xFEF08A))
        b.addBox(-0.68f, 0.80f, -2.24f, 0.30f, 0.22f, 0.08f, Rgb.hex(0xEF4444))
        b.addBox(0.68f, 0.80f, -2.24f, 0.30f, 0.22f, 0.08f, Rgb.hex(0xEF4444))
        return b.build()
    }

    fun buildPropMesh(kind: PropKind): Mesh3D = when (kind) {
        PropKind.COCONUT_PALM -> buildCoconutPalm()
        PropKind.TEA_BUSH -> buildTeaBush()
        PropKind.EUCALYPTUS -> buildEucalyptus()
        PropKind.CHAYAKADA_SHOP -> buildChayakada()
        PropKind.BAMBOO_CLUSTER -> buildBambooCluster()
        PropKind.HOUSEBOAT -> buildHouseboat()
        PropKind.CHEVRON_SIGN -> buildChevronSign()
        PropKind.MILESTONE -> buildMilestone()
    }

    private fun buildCoconutPalm(): Mesh3D {
        val b = MeshBuilder()
        val trunk = Rgb.hex(0x7C5436)
        val trunkDark = Rgb.hex(0x5E3E26)
        val frondA = Rgb.hex(0x1E873F)
        val frondB = Rgb.hex(0x2EA651)
        val coconut = Rgb.hex(0x6B4226)

        b.addVerticalCylinder(0f, 0f, 3.0f, 0f, 0.34f, 0.27f, 6, trunk, leanX = 0.45f)
        b.addVerticalCylinder(0.45f, 3.0f, 6.0f, 0f, 0.27f, 0.22f, 6, trunkDark, leanX = 0.65f)
        b.addVerticalCylinder(1.10f, 6.0f, 8.6f, 0f, 0.22f, 0.16f, 6, trunk, leanX = 0.55f)

        val crownX = 1.65f
        val crownY = 8.6f
        b.addBox(crownX, crownY - 0.15f, 0f, 0.55f, 0.45f, 0.55f, coconut)

        for (i in 0 until 7) {
            val a = (i * 2.0 * PI / 7.0).toFloat()
            val dx = cos(a); val dz = sin(a)
            val px = -dz * 0.42f; val pz = dx * 0.42f
            val midX = crownX + dx * 1.9f; val midY = crownY + 0.85f; val midZ = dz * 1.9f
            val tipX = crownX + dx * 3.7f; val tipY = crownY - 0.55f; val tipZ = dz * 3.7f
            val col = if (i % 2 == 0) frondA else frondB
            b.addTri(crownX, crownY, 0f, midX + px, midY, midZ + pz, midX - px, midY, midZ - pz, col)
            b.addTri(midX + px, midY, midZ + pz, tipX, tipY, tipZ, midX - px, midY, midZ - pz, col)
        }
        return b.build()
    }

    private fun buildTeaBush(): Mesh3D {
        val b = MeshBuilder()
        val deep = Rgb.hex(0x165E30)
        val fresh = Rgb.hex(0x30994B)
        val sprout = Rgb.hex(0x4ADE80)
        b.addTaperedBox(0f, 0f, 1.35f, 0f, 3.8f, 3.0f, 3.4f, 2.5f, deep, topColor = fresh)
        b.addBox(0.3f, 1.45f, 0.2f, 2.4f, 0.35f, 1.8f, fresh, topColor = sprout)
        return b.build()
    }

    private fun buildEucalyptus(): Mesh3D {
        val b = MeshBuilder()
        val bark = Rgb.hex(0x8D7B68)
        val leaf1 = Rgb.hex(0x1B5E4A)
        val leaf2 = Rgb.hex(0x2E7D64)
        b.addVerticalCylinder(0f, 0f, 6.2f, 0f, 0.32f, 0.18f, 6, bark)
        b.addTaperedBox(0f, 4.8f, 9.5f, 0f, 3.2f, 3.2f, 1.2f, 1.2f, leaf1, topColor = leaf2)
        b.addTaperedBox(0f, 8.2f, 11.8f, 0f, 2.1f, 2.1f, 0.2f, 0.2f, leaf2, topColor = leaf2)
        return b.build()
    }

    private fun buildChayakada(): Mesh3D {
        val b = MeshBuilder()
        val wallCream = Rgb.hex(0xE8D8B8)
        val wallBlue = Rgb.hex(0x2563EB)
        val roofClay = Rgb.hex(0xC24126)
        val roofRidge = Rgb.hex(0xE06A4B)
        val warmLight = Rgb.hex(0xFDE047)
        b.addBox(0f, 0.65f, 0f, 4.4f, 1.3f, 5.2f, wallBlue)
        b.addBox(0f, 2.1f, 0f, 4.4f, 1.6f, 5.2f, wallCream)
        b.addBox(0f, 1.8f, 2.64f, 2.4f, 1.1f, 0.12f, warmLight)
        b.addBox(2.24f, 1.8f, 0f, 0.12f, 1.1f, 2.6f, warmLight)
        b.addBox(-2.24f, 1.8f, 0f, 0.12f, 1.1f, 2.6f, warmLight)
        b.addTaperedBox(0f, 2.85f, 4.65f, 0f, 5.6f, 6.2f, 0.6f, 4.8f, roofClay, topColor = roofRidge)
        return b.build()
    }

    private fun buildBambooCluster(): Mesh3D {
        val b = MeshBuilder()
        val stalk = Rgb.hex(0x65A30D)
        val foliage = Rgb.hex(0x166534)
        val offsets = listOf(-0.6f to -0.4f, 0.5f to -0.3f, 0.0f to 0.5f, -0.3f to 0.2f)
        for ((ox, oz) in offsets) {
            b.addVerticalCylinder(ox, 0f, 7.8f, oz, 0.12f, 0.08f, 5, stalk, leanX = ox * 1.1f, leanZ = oz * 0.9f)
        }
        b.addTaperedBox(0f, 5.6f, 9.2f, 0f, 3.8f, 3.6f, 1.8f, 1.6f, foliage, topColor = Rgb.hex(0x228B44))
        return b.build()
    }

    private fun buildHouseboat(): Mesh3D {
        val b = MeshBuilder()
        val hullWood = Rgb.hex(0x5C3317)
        val thatch = Rgb.hex(0xC69C58)
        val lantern = Rgb.hex(0xFDE047)
        b.addTaperedBox(0f, 0.0f, 0.95f, 0f, 2.4f, 7.6f, 3.1f, 9.2f, hullWood, topColor = Rgb.hex(0x7A4824))
        b.addTaperedBox(0f, 0.95f, 2.65f, -0.4f, 2.6f, 5.4f, 1.6f, 4.6f, thatch, topColor = Rgb.hex(0xDAB470))
        b.addBox(0f, 1.45f, 2.8f, 0.55f, 0.55f, 0.55f, lantern)
        return b.build()
    }

    private fun buildChevronSign(): Mesh3D {
        val b = MeshBuilder()
        b.addBox(0f, 1.1f, 0f, 0.16f, 2.2f, 0.16f, Rgb.hex(0xCBD5E1))
        b.addBox(0f, 2.15f, 0f, 1.25f, 0.92f, 0.12f, Rgb.hex(0xFACC15))
        b.addBox(0f, 2.15f, 0.07f, 0.52f, 0.58f, 0.06f, Rgb.hex(0x111827))
        return b.build()
    }

    private fun buildMilestone(): Mesh3D {
        val b = MeshBuilder()
        b.addBox(0f, 0.45f, 0f, 0.65f, 0.90f, 0.35f, Rgb.hex(0xF8FAFC))
        b.addBox(0f, 1.05f, 0f, 0.65f, 0.36f, 0.35f, Rgb.hex(0xF59E0B))
        return b.build()
    }

    fun buildRockMesh(): Mesh3D {
        val b = MeshBuilder()
        b.addTaperedBox(0f, 0f, 0.85f, 0f, 1.55f, 1.45f, 0.85f, 0.72f, Rgb.hex(0x57534E), topColor = Rgb.hex(0x78716C))
        return b.build()
    }

    fun buildBranchMesh(): Mesh3D {
        val b = MeshBuilder()
        b.addBox(0f, 0.28f, 0f, 2.4f, 0.32f, 0.42f, Rgb.hex(0x4E342E))
        b.addBox(0.8f, 0.46f, 0.1f, 0.95f, 0.55f, 0.85f, Rgb.hex(0x2E7D32))
        return b.build()
    }

    fun buildPickupMesh(isFuel: Boolean): Mesh3D {
        val b = MeshBuilder()
        val main = if (isFuel) Rgb.hex(0xF59E0B) else Rgb.hex(0x22C55E)
        val cap = if (isFuel) Rgb.hex(0xFEF08A) else Rgb.hex(0xBBF7D0)
        b.addBox(0f, 0.85f, 0f, 0.95f, 1.05f, 0.55f, main, topColor = cap)
        b.addBox(0f, 1.52f, 0f, 0.45f, 0.25f, 0.35f, cap)
        return b.build()
    }

    fun buildUnitCube(color: Rgb): Mesh3D {
        return MeshBuilder().apply { addBox(0f, 0f, 0f, 1f, 1f, 1f, color) }.build()
    }
}
