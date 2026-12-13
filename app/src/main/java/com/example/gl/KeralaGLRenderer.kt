package com.example.gl

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.engine.DrivingEngine
import com.example.engine.HazardKind
import com.example.engine.PickupKind
import com.example.engine.PropKind
import com.example.engine.TrafficKind
import com.example.engine.WorldRenderState
import com.example.model.CameraView
import com.example.model.GraphicsQuality
import com.example.model.RouteId
import com.example.model.SurfaceType
import com.example.model.VehicleType
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Hardware-accelerated OpenGL ES 2.0 3D renderer for Kerala Drive.
 * Supports Classic and High 3D graphics presets with procedural surface textures,
 * Blinn-Phong specular highlights, grounded vehicle contact shadows, glowing brake/headlights,
 * Western Ghats mountain silhouettes, sun halo, drifting 3D clouds, and a live 3D Cockpit interior!
 */
class KeralaGLRenderer : GLSurfaceView.Renderer {

    @Volatile
    var engineRef: DrivingEngine? = null

    @Volatile
    var renderState: WorldRenderState? = null

    @Volatile
    var graphicsQuality: GraphicsQuality = GraphicsQuality.HIGH

    // GLSL shader programs
    private var worldProgram = 0
    private var skyProgram = 0

    // World shader handles
    private var aPosLoc = 0
    private var aNormalLoc = 0
    private var aColorLoc = 0
    private var aTexCoordLoc = 0
    private var uMvpLoc = 0
    private var uModelLoc = 0
    private var uCamPosLoc = 0
    private var uSunDirLoc = 0
    private var uSunColorLoc = 0
    private var uFogColorLoc = 0
    private var uFogDensityLoc = 0
    private var uEmissiveBoostLoc = 0
    private var uSpecularLoc = 0
    private var uUseTexLoc = 0
    private var uAlphaLoc = 0
    private var uTexSamplerLoc = 0

    // Sky shader handles
    private var skyPosLoc = 0
    private var skyColorLoc = 0

    // Procedural texture bank
    private lateinit var textures: KeralaTextureBank

    // Pre-built static 3D meshes
    private val vehicleModels = mutableMapOf<VehicleType, VehicleModel3D>()
    private val propMeshes = mutableMapOf<PropKind, Mesh3D>()
    private lateinit var vanMesh: Mesh3D
    private lateinit var rockMesh: Mesh3D
    private lateinit var branchMesh: Mesh3D
    private lateinit var fuelPickupMesh: Mesh3D
    private lateinit var repairPickupMesh: Mesh3D
    private lateinit var speedHumpMesh: Mesh3D
    private lateinit var particleMesh: Mesh3D
    private lateinit var headlightConeMesh: Mesh3D
    private lateinit var flatUnitQuad: Mesh3D
    private lateinit var farMountainsMesh: Mesh3D
    private lateinit var nearMountainsMesh: Mesh3D
    private lateinit var cloudMesh: Mesh3D
    private lateinit var stormCloudMesh: Mesh3D
    private lateinit var sunCoreMesh: Mesh3D
    private lateinit var sunHaloMesh: Mesh3D

    // Batched dynamic buffers for textured terrain/road/markings (zero per-frame GC!)
    private class DynBatch(val maxVerts: Int) {
        val array = FloatArray(maxVerts * Mesh3D.FLOATS_PER_VERTEX)
        val buffer: FloatBuffer = ByteBuffer
            .allocateDirect(array.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
        var count = 0

        fun reset() { count = 0 }

        fun upload() {
            if (count == 0) return
            buffer.clear()
            buffer.put(array, 0, count * Mesh3D.FLOATS_PER_VERTEX)
            buffer.position(0)
        }

        fun pushQuad(
            ax: Float, ay: Float, az: Float,
            bx: Float, by: Float, bz: Float,
            cx: Float, cy: Float, cz: Float,
            dx: Float, dy: Float, dz: Float,
            color: Rgb,
            u0: Float, v0: Float, u1: Float, v1: Float
        ) {
            if (count + 6 > maxVerts) return
            val ux = bx - ax; val uy = by - ay; val uz = bz - az
            val vx = cx - ax; val vy = cy - ay; val vz = cz - az
            var nx = uy * vz - uz * vy
            var ny = uz * vx - ux * vz
            var nz = ux * vy - uy * vx
            val len = sqrt(nx * nx + ny * ny + nz * nz)
            if (len > 1e-5f) {
                nx /= len; ny /= len; nz /= len
                if (ny < 0f) { nx = -nx; ny = -ny; nz = -nz }
            } else {
                nx = 0f; ny = 1f; nz = 0f
            }
            put(ax, ay, az, nx, ny, nz, color, u0, v0)
            put(bx, by, bz, nx, ny, nz, color, u1, v0)
            put(cx, cy, cz, nx, ny, nz, color, u1, v1)
            put(ax, ay, az, nx, ny, nz, color, u0, v0)
            put(cx, cy, cz, nx, ny, nz, color, u1, v1)
            put(dx, dy, dz, nx, ny, nz, color, u0, v1)
        }

        private fun put(x: Float, y: Float, z: Float, nx: Float, ny: Float, nz: Float, c: Rgb, u: Float, v: Float) {
            val o = count * Mesh3D.FLOATS_PER_VERTEX
            array[o] = x; array[o + 1] = y; array[o + 2] = z
            array[o + 3] = nx; array[o + 4] = ny; array[o + 5] = nz
            array[o + 6] = c.r; array[o + 7] = c.g; array[o + 8] = c.b
            array[o + 9] = u; array[o + 10] = v
            count++
        }
    }

    private val asphaltBatch = DynBatch(1800)
    private val lateriteBatch = DynBatch(2400)
    private val timberBatch = DynBatch(900)
    private val grassBatch = DynBatch(2400)
    private val waterBatch = DynBatch(1800)
    private val untexturedBatch = DynBatch(2400)

    // Sky fullscreen gradient quad
    private val skyArray = FloatArray(6 * 5)
    private val skyBuffer: FloatBuffer = ByteBuffer
        .allocateDirect(skyArray.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()

    // Reusable matrices
    private val projMatrix = FloatArray(16)
    private val cockpitProjMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)
    private val wheelMatrix = FloatArray(16)
    private val identityMatrix = FloatArray(16).also { Matrix.setIdentityM(it, 0) }

    // Smoothed camera state
    private var camX = 0f
    private var camY = 4f
    private var camZ = -8f
    private var camInit = false

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glDepthFunc(GLES20.GL_LEQUAL)
        GLES20.glDisable(GLES20.GL_CULL_FACE)

        worldProgram = buildProgram(WORLD_VERTEX_SHADER, WORLD_FRAGMENT_SHADER)
        aPosLoc = GLES20.glGetAttribLocation(worldProgram, "aPosition")
        aNormalLoc = GLES20.glGetAttribLocation(worldProgram, "aNormal")
        aColorLoc = GLES20.glGetAttribLocation(worldProgram, "aColor")
        aTexCoordLoc = GLES20.glGetAttribLocation(worldProgram, "aTexCoord")
        uMvpLoc = GLES20.glGetUniformLocation(worldProgram, "uMVPMatrix")
        uModelLoc = GLES20.glGetUniformLocation(worldProgram, "uModelMatrix")
        uCamPosLoc = GLES20.glGetUniformLocation(worldProgram, "uCamPos")
        uSunDirLoc = GLES20.glGetUniformLocation(worldProgram, "uSunDir")
        uSunColorLoc = GLES20.glGetUniformLocation(worldProgram, "uSunColor")
        uFogColorLoc = GLES20.glGetUniformLocation(worldProgram, "uFogColor")
        uFogDensityLoc = GLES20.glGetUniformLocation(worldProgram, "uFogDensity")
        uEmissiveBoostLoc = GLES20.glGetUniformLocation(worldProgram, "uEmissiveBoost")
        uSpecularLoc = GLES20.glGetUniformLocation(worldProgram, "uSpecularStrength")
        uUseTexLoc = GLES20.glGetUniformLocation(worldProgram, "uUseTexture")
        uAlphaLoc = GLES20.glGetUniformLocation(worldProgram, "uAlphaOverride")
        uTexSamplerLoc = GLES20.glGetUniformLocation(worldProgram, "uTexture")

        skyProgram = buildProgram(SKY_VERTEX_SHADER, SKY_FRAGMENT_SHADER)
        skyPosLoc = GLES20.glGetAttribLocation(skyProgram, "aPos")
        skyColorLoc = GLES20.glGetAttribLocation(skyProgram, "aColor")

        // Generate all seamless procedural OpenGL textures
        textures = KeralaTextureBank()

        // Build all 3D models once on GL thread
        VehicleType.entries.forEach { vehicleModels[it] = KeralaModels3D.buildVehicleModel(it) }
        PropKind.entries.forEach { propMeshes[it] = KeralaModels3D.buildPropMesh(it) }
        vanMesh = KeralaModels3D.buildTouristVanMesh()
        rockMesh = KeralaModels3D.buildRockMesh()
        branchMesh = KeralaModels3D.buildBranchMesh()
        fuelPickupMesh = KeralaModels3D.buildPickupMesh(isFuel = true)
        repairPickupMesh = KeralaModels3D.buildPickupMesh(isFuel = false)
        particleMesh = KeralaModels3D.buildUnitCube(Rgb(1f, 1f, 1f))
        flatUnitQuad = KeralaModels3D.buildTexturedFlatQuad()

        farMountainsMesh = KeralaModels3D.buildMountainRingMesh(
            radius = 210f, baseHeight = 14f, peakAmp = 26f,
            colorA = Rgb.hex(0x2A545E), colorB = Rgb.hex(0x234752)
        )
        nearMountainsMesh = KeralaModels3D.buildMountainRingMesh(
            radius = 165f, baseHeight = 6f, peakAmp = 16f,
            colorA = Rgb.hex(0x1D5438), colorB = Rgb.hex(0x16422C)
        )
        cloudMesh = KeralaModels3D.buildCloudMesh(Rgb.hex(0xF6FAF8))
        stormCloudMesh = KeralaModels3D.buildCloudMesh(Rgb.hex(0x465A66))
        sunCoreMesh = KeralaModels3D.buildSunDiscMesh(Rgb.hex(0xFFF6C4))
        sunHaloMesh = KeralaModels3D.buildSunDiscMesh(Rgb.hex(0xFCD377))

        speedHumpMesh = MeshBuilder().apply {
            val stripes = 8
            val sw = 1f / stripes
            for (i in 0 until stripes) {
                val xCenter = -0.5f + (i + 0.5f) * sw
                val col = if (i % 2 == 0) Rgb.hex(0xFACC15) else Rgb.hex(0x1E293B)
                addBox(xCenter, 0.14f, 0f, sw * 0.98f, 0.28f, 1.0f, col)
            }
        }.build()

        // Twin soft forward headlight road cones
        headlightConeMesh = MeshBuilder().apply {
            val beamCol = Rgb.hex(0xFFF5B8)
            addQuad(-0.92f, 0.14f, 2.0f, -0.10f, 0.14f, 2.0f, 0.9f, 0.14f, 24.0f, -4.2f, 0.14f, 24.0f, beamCol)
            addQuad(0.10f, 0.14f, 2.0f, 0.92f, 0.14f, 2.0f, 4.2f, 0.14f, 24.0f, -0.9f, 0.14f, 24.0f, beamCol)
        }.build()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        val aspect = width.toFloat() / height.coerceAtLeast(1).toFloat()
        Matrix.perspectiveM(projMatrix, 0, 58f, aspect, 0.45f, 320f)
        Matrix.perspectiveM(cockpitProjMatrix, 0, 58f, aspect, 0.12f, 15f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val state = renderState
        val engine = engineRef
        if (state == null || engine == null) {
            GLES20.glClearColor(0.05f, 0.11f, 0.08f, 1f)
            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
            return
        }

        val highQuality = graphicsQuality == GraphicsQuality.HIGH
        val atmo = biomeAtmosphere(state)

        GLES20.glClearColor(atmo.fog.r, atmo.fog.g, atmo.fog.b, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        // 1. Full-screen Sky Gradient Backdrop
        drawSkyGradient(atmo.skyTop, atmo.skyHorizon)

        // 2. Setup 3D Perspective Camera
        val playerModel = vehicleModels[state.vehicle] ?: return
        val lookAheadZ = state.worldZ + 28f
        val lookAheadX = engine.roadCenterAt(lookAheadZ) * 0.55f + state.playerX * 0.45f
        val lookAheadY = engine.roadElevationAt(lookAheadZ) + 1.2f

        val shakeX = if (state.shakeIntensity > 0f) sin(state.timeSeconds * 65f) * state.shakeIntensity else 0f
        val shakeY = if (state.shakeIntensity > 0f) cos(state.timeSeconds * 78f) * state.shakeIntensity * 0.6f else 0f

        when (state.cameraView) {
            CameraView.CHASE, CameraView.FAR_CHASE -> {
                val distMul = if (state.cameraView == CameraView.FAR_CHASE) 1.48f else 1.0f
                val heightMul = if (state.cameraView == CameraView.FAR_CHASE) 1.52f else 1.0f
                val targetCamZ = state.worldZ - playerModel.chaseDist * distMul
                val targetCamX = state.playerX - sin(state.playerYawRad) * 2.2f
                val targetCamY = state.playerY + playerModel.chaseHeight * heightMul

                if (!camInit || abs(targetCamZ - camZ) > 25f) {
                    camX = targetCamX; camY = targetCamY; camZ = targetCamZ
                    camInit = true
                } else {
                    camX += (targetCamX - camX) * 0.22f
                    camY += (targetCamY - camY) * 0.20f
                    camZ += (targetCamZ - camZ) * 0.34f
                }

                Matrix.setLookAtM(
                    viewMatrix, 0,
                    camX + shakeX, camY + shakeY, camZ,
                    lookAheadX, lookAheadY, lookAheadZ,
                    0f, 1f, 0f
                )
            }
            CameraView.COCKPIT -> {
                val eyeX = state.playerX + sin(state.playerYawRad) * playerModel.cockpitEyeZ
                val eyeY = state.playerY + playerModel.cockpitEyeY + state.bounceOffsetY
                val eyeZ = state.worldZ + cos(state.playerYawRad) * playerModel.cockpitEyeZ
                camX = eyeX; camY = eyeY; camZ = eyeZ
                camInit = false

                val dirX = sin(state.playerYawRad)
                val dirY = sin(state.playerPitchRad) - 0.03f
                val dirZ = cos(state.playerYawRad)
                Matrix.setLookAtM(
                    viewMatrix, 0,
                    eyeX + shakeX * 0.35f, eyeY + shakeY * 0.35f, eyeZ,
                    eyeX + dirX * 30f, eyeY + dirY * 30f, eyeZ + dirZ * 30f,
                    0f, 1f, 0f
                )
            }
        }

        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        // 3. Configure Main 3D Shader Uniforms
        GLES20.glUseProgram(worldProgram)
        GLES20.glUniform3f(uCamPosLoc, camX, camY, camZ)
        GLES20.glUniform3f(uSunDirLoc, atmo.sunX, atmo.sunY, atmo.sunZ)
        GLES20.glUniform3f(uSunColorLoc, atmo.sunColor.r, atmo.sunColor.g, atmo.sunColor.b)
        GLES20.glUniform3f(uFogColorLoc, atmo.fog.r, atmo.fog.g, atmo.fog.b)
        GLES20.glUniform1f(uFogDensityLoc, atmo.fogDensity)
        GLES20.glUniform1f(uEmissiveBoostLoc, 0f)
        GLES20.glUniform1f(uSpecularLoc, 0f)
        GLES20.glUniform1f(uUseTexLoc, 0f)
        GLES20.glUniform1f(uAlphaLoc, 1f)
        GLES20.glUniform1i(uTexSamplerLoc, 0)

        // 4. Distant Western Ghats Mountains, Glowing Sun & Drifting 3D Clouds!
        drawHorizonSkyElements(state, atmo, highQuality)

        // 5. Enable Depth Buffer for Full 3D Terrain, Road & Entities
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glUniform1f(uFogDensityLoc, atmo.fogDensity)

        buildDynamicRoadAndTerrain(engine, state, highQuality)
        drawRoadAndTerrainBatches(state, highQuality)

        // 6. Hazards (Glossy Textured Mud Puddles, Striped Speed Breakers, Rocks, Branches)
        for (h in state.hazards) {
            if (h.z < state.worldZ - 14f || h.z > state.worldZ + (if (highQuality) 195f else 155f)) continue
            val hx = engine.roadCenterAt(h.z) + h.offsetM
            val hy = engine.roadElevationAt(h.z)
            val yawDeg = Math.toDegrees(atan(engine.roadSlopeXAt(h.z)).toDouble()).toFloat()
            val pitchDeg = -Math.toDegrees(atan(engine.roadSlopeYAt(h.z)).toDouble()).toFloat()

            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, hx, hy + 0.05f, h.z)
            Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
            Matrix.rotateM(modelMatrix, 0, pitchDeg, 1f, 0f, 0f)

            when (h.kind) {
                HazardKind.MUD_PUDDLE -> {
                    Matrix.scaleM(modelMatrix, 0, h.widthM, 1f, h.lengthM)
                    GLES20.glEnable(GLES20.GL_BLEND)
                    GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
                    GLES20.glUniform1f(uSpecularLoc, if (highQuality) 0.90f else 0.15f)
                    bindTexture(textures.mudPuddleTex, enable = true)
                    drawMesh(flatUnitQuad)
                    bindTexture(0, enable = false)
                    GLES20.glUniform1f(uSpecularLoc, 0f)
                    GLES20.glDisable(GLES20.GL_BLEND)
                }
                HazardKind.SPEED_BREAKER -> {
                    Matrix.scaleM(modelMatrix, 0, h.widthM, 1f, h.lengthM)
                    drawMesh(speedHumpMesh)
                }
                HazardKind.ROCK_RUT -> {
                    val s = h.widthM * 0.72f
                    Matrix.scaleM(modelMatrix, 0, s, s, s)
                    drawMesh(rockMesh)
                }
                HazardKind.FALLEN_BRANCH -> {
                    drawMesh(branchMesh)
                }
            }
        }

        // 7. Spinning Fuel & Repair Pickups
        for (p in state.pickups) {
            if (p.collected || p.z < state.worldZ - 8f || p.z > state.worldZ + 175f) continue
            val px = engine.roadCenterAt(p.z) + p.offsetM
            val py = engine.roadElevationAt(p.z) + 0.3f + sin(state.timeSeconds * 4f + p.id) * 0.22f
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, px, py, p.z)
            Matrix.rotateM(modelMatrix, 0, (state.timeSeconds * 110f + p.id * 30f) % 360f, 0f, 1f, 0f)
            GLES20.glUniform1f(uEmissiveBoostLoc, 0.35f)
            drawMesh(if (p.kind == PickupKind.FUEL_CAN) fuelPickupMesh else repairPickupMesh)
            GLES20.glUniform1f(uEmissiveBoostLoc, 0f)
        }

        // 8. Roadside Kerala 3D Scenery Props
        val propDrawDist = if (highQuality) 205f else 155f
        for (prop in state.props) {
            if (prop.z < state.worldZ - 18f || prop.z > state.worldZ + propDrawDist) continue
            val mesh = propMeshes[prop.kind] ?: continue
            val wx = engine.roadCenterAt(prop.z) + prop.sideOffsetM
            val wy = terrainElevationAt(engine, state.route, prop.z, prop.sideOffsetM)
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, wx, wy, prop.z)

            if (prop.kind == PropKind.CHAYAKADA_SHOP || prop.kind == PropKind.CHEVRON_SIGN) {
                val faceRoad = if (prop.sideOffsetM < 0f) 90f else -90f
                Matrix.rotateM(modelMatrix, 0, faceRoad, 0f, 1f, 0f)
            } else if (prop.kind == PropKind.COCONUT_PALM) {
                val leanAngle = if (prop.sideOffsetM < 0f) 0f else 180f
                Matrix.rotateM(modelMatrix, 0, leanAngle + prop.variant * 22f, 0f, 1f, 0f)
            } else {
                Matrix.rotateM(modelMatrix, 0, prop.variant * 65f, 0f, 1f, 0f)
            }
            Matrix.scaleM(modelMatrix, 0, prop.scale, prop.scale, prop.scale)
            drawMesh(mesh)
        }

        // 9. 3D Traffic Vehicles with Grounded Contact Shadows & Glowing Lights
        val trafficSpec = if (highQuality) 0.42f else 0.0f
        for (car in state.traffic) {
            if (car.z < state.worldZ - 16f || car.z > state.worldZ + propDrawDist) continue
            val cx = engine.roadCenterAt(car.z) + car.laneOffsetM
            val cy = engine.roadElevationAt(car.z)
            val roadYawDeg = Math.toDegrees(atan(engine.roadSlopeXAt(car.z)).toDouble()).toFloat()
            val roadPitchDeg = -Math.toDegrees(atan(engine.roadSlopeYAt(car.z)).toDouble()).toFloat()
            val yawDeg = if (car.oncoming) roadYawDeg + 180f else roadYawDeg
            val pitchForCar = if (car.oncoming) -roadPitchDeg else roadPitchDeg

            if (highQuality) {
                drawContactShadow(cx, cy, car.z, yawDeg, pitchForCar, car.kind.widthM * 1.25f, car.kind.lengthM * 1.15f)
            }

            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, cx, cy, car.z)
            Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
            Matrix.rotateM(modelMatrix, 0, pitchForCar, 1f, 0f, 0f)

            GLES20.glUniform1f(uSpecularLoc, trafficSpec)
            when (car.kind) {
                TrafficKind.KSRTC_BUS -> drawVehicleFull(vehicleModels[VehicleType.KSRTC_BUS]!!, 0f, state.wheelSpinDeg * 0.7f, headlightsOn = car.oncoming, brakeGlow = false)
                TrafficKind.AUTO -> drawVehicleFull(vehicleModels[VehicleType.AUTORICKSHAW]!!, 0f, state.wheelSpinDeg * 0.7f, headlightsOn = car.oncoming, brakeGlow = false)
                TrafficKind.ESTATE_JEEP -> drawVehicleFull(vehicleModels[VehicleType.JEEP_4X4]!!, 0f, state.wheelSpinDeg * 0.7f, headlightsOn = car.oncoming, brakeGlow = false)
                TrafficKind.TOURIST_VAN -> drawMesh(vanMesh)
            }
            GLES20.glUniform1f(uSpecularLoc, 0f)
        }

        // 10. Player 3D Vehicle + Contact Shadow + Dynamic Brake Glow + Headlight Beams
        val playerYawDeg = Math.toDegrees(state.playerYawRad.toDouble()).toFloat()
        val playerPitchDeg = -Math.toDegrees(state.playerPitchRad.toDouble()).toFloat()
        val playerRollDeg = Math.toDegrees(state.playerRollRad.toDouble()).toFloat()

        if (state.cameraView != CameraView.COCKPIT) {
            if (highQuality) {
                drawContactShadow(
                    state.playerX, state.playerY, state.worldZ,
                    playerYawDeg, playerPitchDeg,
                    playerModel.shadowWidth, playerModel.shadowLength
                )
            }

            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, state.playerX, state.playerY + state.bounceOffsetY, state.worldZ)
            Matrix.rotateM(modelMatrix, 0, playerYawDeg, 0f, 1f, 0f)
            Matrix.rotateM(modelMatrix, 0, playerPitchDeg, 1f, 0f, 0f)
            Matrix.rotateM(modelMatrix, 0, playerRollDeg, 0f, 0f, 1f)

            if (state.headlightsOn) {
                drawHeadlightBeams()
            }

            GLES20.glUniform1f(uSpecularLoc, if (highQuality) 0.55f else 0.1f)
            drawVehicleFull(
                model = playerModel,
                steerDeg = state.steerVisualAngle * 26f,
                wheelSpinDeg = state.wheelSpinDeg,
                headlightsOn = state.headlightsOn,
                brakeGlow = state.brakeLightsOn || state.isDrifting
            )
            GLES20.glUniform1f(uSpecularLoc, 0f)
        } else if (state.headlightsOn) {
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, state.playerX, state.playerY, state.worldZ)
            Matrix.rotateM(modelMatrix, 0, playerYawDeg, 0f, 1f, 0f)
            Matrix.rotateM(modelMatrix, 0, playerPitchDeg, 1f, 0f, 0f)
            drawHeadlightBeams()
        }

        // 11. 3D Dust, Mud Splash & Drift Smoke Particles
        for (p in state.particles) {
            val scale = p.sizeM * (p.life / p.maxLife).coerceIn(0.2f, 1f)
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, p.x, p.y, p.z)
            Matrix.scaleM(modelMatrix, 0, scale, scale, scale)
            GLES20.glUniform1f(uEmissiveBoostLoc, 0.12f)
            drawMesh(particleMesh)
        }
        GLES20.glUniform1f(uEmissiveBoostLoc, 0f)

        // 12. 3D Cockpit Interior Dashboard & Live Rotating Steering Wheel / Handlebar!
        if (state.cameraView == CameraView.COCKPIT) {
            drawCockpitInterior(playerModel.cockpitRig, state, highQuality)
        }
    }

    private fun drawHorizonSkyElements(state: WorldRenderState, atmo: BiomeAtmo, highQuality: Boolean) {
        GLES20.glDisable(GLES20.GL_DEPTH_TEST)
        GLES20.glUniform1f(uFogDensityLoc, 0f)

        // Glowing Sun Disc & Soft Halo (visible in Munnar sunrise, Village midday & Alleppey sunset!)
        if (state.route != RouteId.MONSOON_OFFROAD) {
            GLES20.glEnable(GLES20.GL_BLEND)
            GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
            GLES20.glUniform1f(uEmissiveBoostLoc, 1.0f)

            val sunPosX = camX + atmo.sunX * 220f
            val sunPosY = camY + atmo.sunY * 145f
            val sunPosZ = camZ + 230f

            // Outer soft sun glow halo
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, sunPosX, sunPosY, sunPosZ)
            Matrix.scaleM(modelMatrix, 0, 28f, 28f, 1f)
            GLES20.glUniform1f(uAlphaLoc, 0.34f)
            drawMesh(sunHaloMesh)

            // Crisp bright sun core
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, sunPosX, sunPosY, sunPosZ)
            Matrix.scaleM(modelMatrix, 0, 11f, 11f, 1f)
            GLES20.glUniform1f(uAlphaLoc, 0.96f)
            drawMesh(sunCoreMesh)

            GLES20.glUniform1f(uAlphaLoc, 1f)
            GLES20.glUniform1f(uEmissiveBoostLoc, 0f)
            GLES20.glDisable(GLES20.GL_BLEND)
        }

        // Layered Distant Western Ghats Mountain Silhouettes anchored around camera
        GLES20.glUniform1f(uFogDensityLoc, atmo.fogDensity * 0.42f)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, camX, camY - 10f, camZ)
        drawMesh(farMountainsMesh)

        if (highQuality) {
            GLES20.glUniform1f(uFogDensityLoc, atmo.fogDensity * 0.56f)
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, camX, camY - 12f, camZ)
            Matrix.rotateM(modelMatrix, 0, 28f, 0f, 1f, 0f)
            drawMesh(nearMountainsMesh)

            // Drifting 3D Low-Poly Clouds across the Kerala sky
            val cMesh = if (state.route == RouteId.MONSOON_OFFROAD) stormCloudMesh else cloudMesh
            GLES20.glUniform1f(uFogDensityLoc, atmo.fogDensity * 0.28f)
            for (c in 0 until 8) {
                val drift = (state.timeSeconds * (1.2f + (c % 3) * 0.5f) + c * 38f) % 240f - 120f
                val cz = camZ + 70f + (c % 4) * 38f
                val cy = camY + 34f + (c % 3) * 9f
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, camX + drift, cy, cz)
                val sc = 1.0f + (c % 3) * 0.45f
                Matrix.scaleM(modelMatrix, 0, sc, sc * 0.85f, sc)
                drawMesh(cMesh)
            }
        }
    }

    private fun drawContactShadow(
        wx: Float,
        wy: Float,
        wz: Float,
        yawDeg: Float,
        pitchDeg: Float,
        width: Float,
        length: Float
    ) {
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glDepthMask(false)

        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, wx, wy + 0.06f, wz)
        Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
        Matrix.rotateM(modelMatrix, 0, pitchDeg, 1f, 0f, 0f)
        Matrix.scaleM(modelMatrix, 0, width, 1f, length)

        bindTexture(textures.shadowTex, enable = true)
        drawMesh(flatUnitQuad)
        bindTexture(0, enable = false)

        GLES20.glDepthMask(true)
        GLES20.glDisable(GLES20.GL_BLEND)
    }

    private fun drawHeadlightBeams() {
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glDepthMask(false)
        GLES20.glUniform1f(uEmissiveBoostLoc, 0.9f)
        GLES20.glUniform1f(uAlphaLoc, 0.24f)
        drawMesh(headlightConeMesh)
        GLES20.glUniform1f(uAlphaLoc, 1f)
        GLES20.glUniform1f(uEmissiveBoostLoc, 0f)
        GLES20.glDepthMask(true)
        GLES20.glDisable(GLES20.GL_BLEND)
    }

    private fun drawVehicleFull(
        model: VehicleModel3D,
        steerDeg: Float,
        wheelSpinDeg: Float,
        headlightsOn: Boolean,
        brakeGlow: Boolean
    ) {
        // Main painted chassis & glass
        drawMesh(model.bodyMesh)

        // Headlight lenses (emissive glow when lights are ON!)
        GLES20.glUniform1f(uEmissiveBoostLoc, if (headlightsOn) 1.25f else 0.15f)
        drawMesh(model.headlightMesh)

        // Tail / Brake lamps (flare blazing red when braking or drifting!)
        GLES20.glUniform1f(uEmissiveBoostLoc, if (brakeGlow) 1.45f else 0.22f)
        drawMesh(model.brakeLightMesh)
        GLES20.glUniform1f(uEmissiveBoostLoc, 0f)

        // Spinning & steering 3D wheels
        for (w in model.wheels) {
            System.arraycopy(modelMatrix, 0, wheelMatrix, 0, 16)
            Matrix.translateM(wheelMatrix, 0, w.x, w.y, w.z)
            if (w.steerable) {
                Matrix.rotateM(wheelMatrix, 0, steerDeg, 0f, 1f, 0f)
            }
            Matrix.rotateM(wheelMatrix, 0, wheelSpinDeg, 1f, 0f, 0f)
            drawMeshWithMatrix(model.wheelMesh, wheelMatrix)
        }
    }

    /**
     * Renders the vehicle's authentic 3D dashboard, windshield pillars, and live rotating
     * steering wheel (or Auto-Rickshaw handlebar!) right in front of the driver's eyes!
     */
    private fun drawCockpitInterior(rig: CockpitRig3D, state: WorldRenderState, highQuality: Boolean) {
        GLES20.glClear(GLES20.GL_DEPTH_BUFFER_BIT)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glUniform1f(uFogDensityLoc, 0f)
        GLES20.glUniform3f(uCamPosLoc, 0f, 0f, 0f)
        GLES20.glUniform1f(uSpecularLoc, if (highQuality) 0.35f else 0.05f)

        val vibY = sin(state.timeSeconds * 34f) * (state.speedKmh / 140f) * 0.005f - state.bounceOffsetY * 0.18f
        val swayRollDeg = Math.toDegrees(state.playerRollRad.toDouble()).toFloat() * 0.55f

        // Dashboard + Pillars (camera space: VP = cockpitProjMatrix * identity)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, 0f, vibY, 0f)
        Matrix.rotateM(modelMatrix, 0, swayRollDeg, 0f, 0f, 1f)
        drawCockpitMesh(rig.dashboardMesh, modelMatrix)

        // Live rotating 3D steering wheel or Auto-Rickshaw handlebar!
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, rig.wheelPivotX, rig.wheelPivotY + vibY, rig.wheelPivotZ)
        Matrix.rotateM(modelMatrix, 0, swayRollDeg, 0f, 0f, 1f)
        if (rig.isHandlebar) {
            // Auto-rickshaw handlebar turns around the steering column Y axis!
            Matrix.rotateM(modelMatrix, 0, -state.steerVisualAngle * 28f, 0f, 1f, 0f)
        } else {
            Matrix.rotateM(modelMatrix, 0, rig.wheelTiltDeg, 1f, 0f, 0f)
            Matrix.rotateM(modelMatrix, 0, -state.steerVisualAngle * 92f, 0f, 0f, 1f)
        }
        drawCockpitMesh(rig.steeringMesh, modelMatrix)
        GLES20.glUniform1f(uSpecularLoc, 0f)
    }

    private fun drawCockpitMesh(mesh: Mesh3D, mat: FloatArray) {
        Matrix.multiplyMM(mvpMatrix, 0, cockpitProjMatrix, 0, mat, 0)
        GLES20.glUniformMatrix4fv(uMvpLoc, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(uModelLoc, 1, false, mat, 0)
        bindAndDraw(mesh.buffer, mesh.vertexCount)
    }

    private fun terrainElevationAt(engine: DrivingEngine, route: RouteId, z: Float, sideOffsetM: Float): Float {
        val base = engine.roadElevationAt(z)
        val hw = engine.roadHalfWidthAt(z)
        val beyond = (abs(sideOffsetM) - hw - 1.8f).coerceAtLeast(0f)
        if (engine.isTimberBridgeAt(z) || engine.isCoastalBackwaterSection(z)) {
            return (base - 1.2f).coerceAtMost(0.2f)
        }
        return when (route) {
            RouteId.MUNNAR_HAIRPINS -> {
                if (sideOffsetM < 0f) base + beyond * 0.34f else base - beyond * 0.22f
            }
            RouteId.MONSOON_OFFROAD -> base + beyond * 0.16f
            else -> base + beyond * 0.05f
        }
    }

    private fun buildDynamicRoadAndTerrain(engine: DrivingEngine, state: WorldRenderState, highQuality: Boolean) {
        asphaltBatch.reset()
        lateriteBatch.reset()
        timberBatch.reset()
        grassBatch.reset()
        waterBatch.reset()
        untexturedBatch.reset()

        val sliceLen = 4.0f
        val startZ = ((state.worldZ - 16f) / sliceLen).toInt() * sliceLen
        val sliceCount = if (highQuality) 54 else 42
        val waterScroll = state.timeSeconds * 0.18f

        for (i in 0 until sliceCount) {
            val z0 = startZ + i * sliceLen
            val z1 = z0 + sliceLen

            val c0 = engine.roadCenterAt(z0); val y0 = engine.roadElevationAt(z0); val hw0 = engine.roadHalfWidthAt(z0)
            val c1 = engine.roadCenterAt(z1); val y1 = engine.roadElevationAt(z1); val hw1 = engine.roadHalfWidthAt(z1)

            val surface = engine.baseSurfaceAt(z0)
            val isBridge = surface == SurfaceType.TIMBER_BRIDGE
            val alt = ((z0 / sliceLen).toInt() and 1) == 0

            val vRoad0 = z0 * 0.12f
            val vRoad1 = z1 * 0.12f

            val roadCol = when (surface) {
                SurfaceType.TIMBER_BRIDGE -> Rgb.hex(0x9C6338)
                SurfaceType.LATERITE_DIRT -> if (alt) Rgb.hex(0xA65231) else Rgb.hex(0x9A4B2B)
                SurfaceType.WET_GHAT -> Rgb.hex(0x3B444A)
                else -> Rgb.hex(0x464D54)
            }

            val shoulderCol = when {
                isBridge -> Rgb.hex(0x522912)
                surface == SurfaceType.LATERITE_DIRT -> Rgb.hex(0x6E311A)
                state.route == RouteId.MUNNAR_HAIRPINS -> Rgb.hex(0x7B6C59)
                else -> Rgb.hex(0xAD5F3A)
            }

            val isWaterTerrain = isBridge || engine.isCoastalBackwaterSection(z0)
            val terrainCol = when {
                isWaterTerrain -> Rgb.hex(0x13867E)
                state.route == RouteId.MUNNAR_HAIRPINS -> Rgb.hex(0x2F8546)
                state.route == RouteId.MONSOON_OFFROAD -> Rgb.hex(0x1F5230)
                else -> Rgb.hex(0x367C3A)
            }

            val shW = if (isBridge) 0.55f else 2.4f
            val bankOuter = 48f

            val lFarY0 = terrainElevationAt(engine, state.route, z0, -bankOuter)
            val lFarY1 = terrainElevationAt(engine, state.route, z1, -bankOuter)
            val rFarY0 = terrainElevationAt(engine, state.route, z0, bankOuter)
            val rFarY1 = terrainElevationAt(engine, state.route, z1, bankOuter)
            val lEdgeY0 = if (isWaterTerrain) y0 - 1.2f else y0 - 0.12f
            val lEdgeY1 = if (isWaterTerrain) y1 - 1.2f else y1 - 0.12f

            val terrainBatch = if (isWaterTerrain) waterBatch else grassBatch
            val tv0 = if (isWaterTerrain) z0 * 0.08f + waterScroll else z0 * 0.07f
            val tv1 = if (isWaterTerrain) z1 * 0.08f + waterScroll else z1 * 0.07f

            terrainBatch.pushQuad(
                c0 - bankOuter, lFarY0, z0,
                c0 - hw0 - shW, lEdgeY0, z0,
                c1 - hw1 - shW, lEdgeY1, z1,
                c1 - bankOuter, lFarY1, z1,
                terrainCol, 0f, tv0, 4.5f, tv1
            )
            terrainBatch.pushQuad(
                c0 + hw0 + shW, lEdgeY0, z0,
                c0 + bankOuter, rFarY0, z0,
                c1 + bankOuter, rFarY1, z1,
                c1 + hw1 + shW, lEdgeY1, z1,
                terrainCol, 0f, tv0, 4.5f, tv1
            )

            // Textured shoulders (red laterite earth along Kerala roads!)
            lateriteBatch.pushQuad(
                c0 - hw0 - shW, y0 - 0.08f, z0,
                c0 - hw0, y0, z0,
                c1 - hw1, y1, z1,
                c1 - hw1 - shW, y1 - 0.08f, z1,
                shoulderCol, 0f, vRoad0, 0.5f, vRoad1
            )
            lateriteBatch.pushQuad(
                c0 + hw0, y0, z0,
                c0 + hw0 + shW, y0 - 0.08f, z0,
                c1 + hw1 + shW, y1 - 0.08f, z1,
                c1 + hw1, y1, z1,
                shoulderCol, 0f, vRoad0, 0.5f, vRoad1
            )

            // Main 3D Road Deck routed to its surface texture batch
            val roadBatch = when (surface) {
                SurfaceType.TIMBER_BRIDGE -> timberBatch
                SurfaceType.LATERITE_DIRT -> lateriteBatch
                else -> asphaltBatch
            }
            roadBatch.pushQuad(
                c0 - hw0, y0, z0,
                c0 + hw0, y0, z0,
                c1 + hw1, y1, z1,
                c1 - hw1, y1, z1,
                roadCol, 0f, vRoad0, 1.0f, vRoad1
            )

            // Crisp road markings, timber guardrails & Munnar cliff parapet blocks
            when {
                isBridge -> {
                    val railCol = Rgb.hex(0xD4B082)
                    untexturedBatch.pushQuad(c0 - hw0, y0, z0, c0 - hw0, y0 + 0.85f, z0, c1 - hw1, y1 + 0.85f, z1, c1 - hw1, y1, z1, railCol, 0f, 0f, 1f, 1f)
                    untexturedBatch.pushQuad(c0 + hw0, y0, z0, c0 + hw0, y0 + 0.85f, z0, c1 + hw1, y1 + 0.85f, z1, c1 + hw1, y1, z1, railCol, 0f, 0f, 1f, 1f)
                }
                surface == SurfaceType.LATERITE_DIRT -> {
                    val rutCol = Rgb.hex(0x522110)
                    val rOff = hw0 * 0.44f
                    val rW = 0.62f
                    untexturedBatch.pushQuad(c0 - rOff - rW, y0 + 0.03f, z0, c0 - rOff + rW, y0 + 0.03f, z0, c1 - rOff + rW, y1 + 0.03f, z1, c1 - rOff - rW, y1 + 0.03f, z1, rutCol, 0f, 0f, 1f, 1f)
                    untexturedBatch.pushQuad(c0 + rOff - rW, y0 + 0.03f, z0, c0 + rOff + rW, y0 + 0.03f, z0, c1 + rOff + rW, y1 + 0.03f, z1, c1 + rOff - rW, y1 + 0.03f, z1, rutCol, 0f, 0f, 1f, 1f)
                }
                else -> {
                    val edgeCol = Rgb.hex(0xE2E8F0)
                    val ew = 0.22f
                    untexturedBatch.pushQuad(c0 - hw0 + 0.1f, y0 + 0.03f, z0, c0 - hw0 + 0.1f + ew, y0 + 0.03f, z0, c1 - hw1 + 0.1f + ew, y1 + 0.03f, z1, c1 - hw1 + 0.1f, y1 + 0.03f, z1, edgeCol, 0f, 0f, 1f, 1f)
                    untexturedBatch.pushQuad(c0 + hw0 - 0.1f - ew, y0 + 0.03f, z0, c0 + hw0 - 0.1f, y0 + 0.03f, z0, c1 + hw1 - 0.1f, y1 + 0.03f, z1, c1 + hw1 - 0.1f - ew, y1 + 0.03f, z1, edgeCol, 0f, 0f, 1f, 1f)

                    if (alt) {
                        val dashCol = if (state.route == RouteId.MUNNAR_HAIRPINS) Rgb.hex(0xFACC15) else Rgb.hex(0xF8FAFC)
                        untexturedBatch.pushQuad(c0 - 0.14f, y0 + 0.03f, z0, c0 + 0.14f, y0 + 0.03f, z0, c1 + 0.14f, y1 + 0.03f, z1, c1 - 0.14f, y1 + 0.03f, z1, dashCol, 0f, 0f, 1f, 1f)
                    }

                    if (state.route == RouteId.MUNNAR_HAIRPINS) {
                        val wallCol = if (alt) Rgb.hex(0xE7E5E4) else Rgb.hex(0x27272A)
                        untexturedBatch.pushQuad(
                            c0 + hw0 + 0.35f, y0, z0,
                            c0 + hw0 + 0.35f, y0 + 0.72f, z0,
                            c1 + hw1 + 0.35f, y1 + 0.72f, z1,
                            c1 + hw1 + 0.35f, y1, z1,
                            wallCol, 0f, 0f, 1f, 1f
                        )
                    }
                }
            }
        }
    }

    private fun drawRoadAndTerrainBatches(state: WorldRenderState, highQuality: Boolean) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(uMvpLoc, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(uModelLoc, 1, false, modelMatrix, 0)

        val wetRoadSpec = if (highQuality && state.route == RouteId.MUNNAR_HAIRPINS) 0.58f else if (highQuality) 0.22f else 0f
        drawBatch(asphaltBatch, textures.asphaltTex, highQuality, wetRoadSpec)
        drawBatch(lateriteBatch, textures.lateriteTex, highQuality, if (highQuality && state.route == RouteId.MONSOON_OFFROAD) 0.38f else 0.06f)
        drawBatch(timberBatch, textures.timberTex, highQuality, if (highQuality) 0.14f else 0f)
        drawBatch(grassBatch, textures.grassTex, highQuality, 0f)
        drawBatch(waterBatch, textures.waterTex, highQuality, if (highQuality) 0.85f else 0.1f)
        drawBatch(untexturedBatch, 0, false, 0f)
        GLES20.glUniform1f(uSpecularLoc, 0f)
    }

    private fun drawBatch(batch: DynBatch, texId: Int, useTex: Boolean, specular: Float) {
        if (batch.count == 0) return
        batch.upload()
        GLES20.glUniform1f(uSpecularLoc, specular)
        bindTexture(texId, enable = useTex && texId != 0)
        bindAndDraw(batch.buffer, batch.count)
        bindTexture(0, enable = false)
    }

    private fun bindTexture(texId: Int, enable: Boolean) {
        if (enable && texId != 0) {
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
            GLES20.glUniform1f(uUseTexLoc, 1f)
        } else {
            GLES20.glUniform1f(uUseTexLoc, 0f)
        }
    }

    private fun drawMesh(mesh: Mesh3D) = drawMeshWithMatrix(mesh, modelMatrix)

    private fun drawMeshWithMatrix(mesh: Mesh3D, mat: FloatArray) {
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, mat, 0)
        GLES20.glUniformMatrix4fv(uMvpLoc, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(uModelLoc, 1, false, mat, 0)
        bindAndDraw(mesh.buffer, mesh.vertexCount)
    }

    private fun bindAndDraw(buf: FloatBuffer, count: Int) {
        buf.position(0)
        GLES20.glEnableVertexAttribArray(aPosLoc)
        GLES20.glVertexAttribPointer(aPosLoc, 3, GLES20.GL_FLOAT, false, Mesh3D.STRIDE_BYTES, buf)

        buf.position(3)
        GLES20.glEnableVertexAttribArray(aNormalLoc)
        GLES20.glVertexAttribPointer(aNormalLoc, 3, GLES20.GL_FLOAT, false, Mesh3D.STRIDE_BYTES, buf)

        buf.position(6)
        GLES20.glEnableVertexAttribArray(aColorLoc)
        GLES20.glVertexAttribPointer(aColorLoc, 3, GLES20.GL_FLOAT, false, Mesh3D.STRIDE_BYTES, buf)

        buf.position(9)
        GLES20.glEnableVertexAttribArray(aTexCoordLoc)
        GLES20.glVertexAttribPointer(aTexCoordLoc, 2, GLES20.GL_FLOAT, false, Mesh3D.STRIDE_BYTES, buf)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, count)
    }

    private fun drawSkyGradient(top: Rgb, horizon: Rgb) {
        GLES20.glDisable(GLES20.GL_DEPTH_TEST)
        GLES20.glUseProgram(skyProgram)

        val verts = floatArrayOf(
            -1f, 1f, top.r, top.g, top.b,
            -1f, -0.15f, horizon.r, horizon.g, horizon.b,
            1f, -0.15f, horizon.r, horizon.g, horizon.b,
            -1f, 1f, top.r, top.g, top.b,
            1f, -0.15f, horizon.r, horizon.g, horizon.b,
            1f, 1f, top.r, top.g, top.b
        )
        System.arraycopy(verts, 0, skyArray, 0, verts.size)
        skyBuffer.clear()
        skyBuffer.put(skyArray)
        skyBuffer.position(0)

        GLES20.glEnableVertexAttribArray(skyPosLoc)
        GLES20.glVertexAttribPointer(skyPosLoc, 2, GLES20.GL_FLOAT, false, 20, skyBuffer)
        skyBuffer.position(2)
        GLES20.glEnableVertexAttribArray(skyColorLoc)
        GLES20.glVertexAttribPointer(skyColorLoc, 3, GLES20.GL_FLOAT, false, 20, skyBuffer)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 6)
    }

    private data class BiomeAtmo(
        val skyTop: Rgb,
        val skyHorizon: Rgb,
        val fog: Rgb,
        val fogDensity: Float,
        val sunX: Float,
        val sunY: Float,
        val sunZ: Float,
        val sunColor: Rgb
    )

    private fun biomeAtmosphere(state: WorldRenderState): BiomeAtmo {
        val base = when (state.route) {
            RouteId.MUNNAR_HAIRPINS -> BiomeAtmo(
                skyTop = Rgb.hex(0x2F6E82),
                skyHorizon = Rgb.hex(0xD4E8E0),
                fog = Rgb.hex(0xC6E0DA),
                fogDensity = 0.0132f,
                sunX = 0.28f, sunY = 0.42f, sunZ = 0.85f,
                sunColor = Rgb.hex(0xFFF3CE)
            )
            RouteId.VILLAGE_ROAD -> BiomeAtmo(
                skyTop = Rgb.hex(0x1A6FC0),
                skyHorizon = Rgb.hex(0xBFE6FA),
                fog = Rgb.hex(0xB2DAF0),
                fogDensity = 0.0062f,
                sunX = -0.35f, sunY = 0.62f, sunZ = 0.70f,
                sunColor = Rgb.hex(0xFFFDF0)
            )
            RouteId.MONSOON_OFFROAD -> BiomeAtmo(
                skyTop = Rgb.hex(0x14222B),
                skyHorizon = Rgb.hex(0x3B535E),
                fog = Rgb.hex(0x334A54),
                fogDensity = 0.0148f,
                sunX = 0.25f, sunY = 0.75f, sunZ = 0.45f,
                sunColor = Rgb.hex(0xB7D2E0)
            )
            RouteId.COASTAL_MIX -> BiomeAtmo(
                skyTop = Rgb.hex(0x234E78),
                skyHorizon = Rgb.hex(0xF8BE7C),
                fog = Rgb.hex(0xE8B986),
                fogDensity = 0.0072f,
                sunX = 0.14f, sunY = 0.24f, sunZ = 0.96f,
                sunColor = Rgb.hex(0xFFD596)
            )
        }
        val flash = state.lightningAlpha
        return if (flash > 0.02f) {
            fun boost(c: Rgb) = Rgb(
                (c.r + flash * 0.55f).coerceAtMost(1f),
                (c.g + flash * 0.60f).coerceAtMost(1f),
                (c.b + flash * 0.65f).coerceAtMost(1f)
            )
            base.copy(skyTop = boost(base.skyTop), skyHorizon = boost(base.skyHorizon), fog = boost(base.fog))
        } else {
            base
        }
    }

    private fun buildProgram(vs: String, fs: String): Int {
        val vShader = compileShader(GLES20.GL_VERTEX_SHADER, vs)
        val fShader = compileShader(GLES20.GL_FRAGMENT_SHADER, fs)
        val prog = GLES20.glCreateProgram()
        GLES20.glAttachShader(prog, vShader)
        GLES20.glAttachShader(prog, fShader)
        GLES20.glLinkProgram(prog)
        return prog
    }

    private fun compileShader(type: Int, src: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, src)
        GLES20.glCompileShader(shader)
        return shader
    }

    companion object {
        private const val WORLD_VERTEX_SHADER = """
            uniform mat4 uMVPMatrix;
            uniform mat4 uModelMatrix;
            uniform vec3 uCamPos;
            uniform vec3 uSunDir;
            uniform vec3 uSunColor;
            uniform float uEmissiveBoost;
            uniform float uSpecularStrength;
            attribute vec3 aPosition;
            attribute vec3 aNormal;
            attribute vec3 aColor;
            attribute vec2 aTexCoord;
            varying vec3 vColor;
            varying vec3 vSpec;
            varying vec2 vTexCoord;
            varying float vDist;
            void main() {
                vec4 worldPos = uModelMatrix * vec4(aPosition, 1.0);
                vec3 N = normalize(mat3(uModelMatrix) * aNormal);
                vec3 L = normalize(uSunDir);
                vec3 V = normalize(uCamPos - worldPos.xyz);
                float ndotl = max(dot(N, L), 0.0);
                float hemi = 0.44 + 0.16 * N.y;
                vec3 diffuse = aColor * (vec3(hemi) + uSunColor * ndotl * 0.62 + vec3(uEmissiveBoost));
                vec3 H = normalize(L + V);
                float specPow = pow(max(dot(N, H), 0.0), 26.0);
                vSpec = uSunColor * (specPow * uSpecularStrength);
                vColor = clamp(diffuse, 0.02, 1.55);
                vTexCoord = aTexCoord;
                vDist = length(worldPos.xyz - uCamPos);
                gl_Position = uMVPMatrix * vec4(aPosition, 1.0);
            }
        """

        private const val WORLD_FRAGMENT_SHADER = """
            precision mediump float;
            uniform sampler2D uTexture;
            uniform float uUseTexture;
            uniform vec3 uFogColor;
            uniform float uFogDensity;
            uniform float uAlphaOverride;
            varying vec3 vColor;
            varying vec3 vSpec;
            varying vec2 vTexCoord;
            varying float vDist;
            void main() {
                vec4 texel = vec4(1.0);
                if (uUseTexture > 0.5) {
                    texel = texture2D(uTexture, vTexCoord);
                }
                vec3 baseRgb = vColor * texel.rgb + vSpec;
                float fogFactor = exp(-pow(vDist * uFogDensity, 1.85));
                fogFactor = clamp(fogFactor, 0.0, 1.0);
                vec3 finalRgb = mix(uFogColor, baseRgb, fogFactor);
                gl_FragColor = vec4(finalRgb, texel.a * uAlphaOverride);
            }
        """

        private const val SKY_VERTEX_SHADER = """
            attribute vec2 aPos;
            attribute vec3 aColor;
            varying vec3 vColor;
            void main() {
                vColor = aColor;
                gl_Position = vec4(aPos, 0.999, 1.0);
            }
        """

        private const val SKY_FRAGMENT_SHADER = """
            precision mediump float;
            varying vec3 vColor;
            void main() {
                gl_FragColor = vec4(vColor, 1.0);
            }
        """
    }
}
