package com.example.ui.canvas

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import com.example.gl.KeralaModels3D
import com.example.gl.Mesh3D
import com.example.model.VehicleType
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private data class ProjectedTri(
    val x0: Float, val y0: Float,
    val x1: Float, val y1: Float,
    val x2: Float, val y2: Float,
    val depth: Float,
    val color: Color
)

/**
 * Live rotating 3D showcase turntable in the Garage using the exact 3D vehicle meshes
 * rendered by the OpenGL ES engine (with painter's-algorithm depth sorting and directional lighting).
 */
@Composable
fun VehiclePreviewCanvas(
    vehicle: VehicleType,
    modifier: Modifier = Modifier
) {
    val model = remember(vehicle) { KeralaModels3D.buildVehicleModel(vehicle) }

    val transition = rememberInfiniteTransition(label = "garage_3d_turntable")
    val angleRad by transition.animateFloat(
        initialValue = 0f,
        targetValue = 6.283185f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "turntable_yaw"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Moody Kerala twilight showroom studio backdrop
        drawRect(
            brush = Brush.verticalGradient(
                listOf(Color(0xFF163528), Color(0xFF0C1E17), Color(0xFF091410))
            )
        )

        // Subtle glowing showroom turntable ring beneath vehicle
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x442DD475), Color(0x112DD475), Color.Transparent),
                center = Offset(w * 0.5f, h * 0.72f),
                radius = w * 0.48f
            ),
            topLeft = Offset(w * 0.08f, h * 0.56f),
            size = androidx.compose.ui.geometry.Size(w * 0.84f, h * 0.30f)
        )

        val camDist = when (vehicle) {
            VehicleType.KSRTC_BUS -> 9.6f
            VehicleType.AUTORICKSHAW -> 4.8f
            else -> 6.4f
        }
        val yCenterOffset = when (vehicle) {
            VehicleType.KSRTC_BUS -> 1.45f
            else -> 0.85f
        }
        val pitchRad = 0.34f
        val cosY = cos(angleRad); val sinY = sin(angleRad)
        val cosP = cos(pitchRad); val sinP = sin(pitchRad)
        val fov = min(w, h) * 1.45f

        val tris = ArrayList<ProjectedTri>(320)

        fun collectMesh(mesh: Mesh3D, ox: Float, oy: Float, oz: Float) {
            val v = mesh.vertices
            val step = Mesh3D.FLOATS_PER_VERTEX
            var i = 0
            while (i + step * 3 <= v.size) {
                var sx0 = 0f; var sy0 = 0f; var z0 = 0f
                var sx1 = 0f; var sy1 = 0f; var z1 = 0f
                var sx2 = 0f; var sy2 = 0f; var z2 = 0f

                for (k in 0..2) {
                    val idx = i + k * step
                    val vx = v[idx] + ox
                    val vy = v[idx + 1] + oy - yCenterOffset
                    val vz = v[idx + 2] + oz

                    // Rotate around Y (turntable spin)
                    val rx = vx * cosY - vz * sinY
                    val rz = vx * sinY + vz * cosY
                    // Tilt camera pitch around X
                    val ry = vy * cosP - rz * sinP
                    val fz = vy * sinP + rz * cosP + camDist

                    val invZ = fov / fz.coerceAtLeast(0.5f)
                    val px = w * 0.5f + rx * invZ
                    val py = h * 0.58f - ry * invZ
                    when (k) {
                        0 -> { sx0 = px; sy0 = py; z0 = fz }
                        1 -> { sx1 = px; sy1 = py; z1 = fz }
                        else -> { sx2 = px; sy2 = py; z2 = fz }
                    }
                }

                // Directional sun lighting matching OpenGL shader
                val nx = v[i + 3] * cosY - v[i + 5] * sinY
                val ny = v[i + 4]
                val nz = v[i + 3] * sinY + v[i + 5] * cosY
                val ndotl = (nx * 0.45f + ny * 0.80f - nz * 0.38f).coerceAtLeast(0f)
                val light = (0.48f + ny * 0.14f + ndotl * 0.55f).coerceIn(0.28f, 1.2f)

                val r = (v[i + 6] * light).coerceIn(0f, 1f)
                val g = (v[i + 7] * light).coerceIn(0f, 1f)
                val b = (v[i + 8] * light).coerceIn(0f, 1f)

                tris += ProjectedTri(
                    sx0, sy0, sx1, sy1, sx2, sy2,
                    depth = (z0 + z1 + z2) / 3f,
                    color = Color(r, g, b, 1f)
                )
                i += step * 3
            }
        }

        collectMesh(model.bodyMesh, 0f, 0f, 0f)
        collectMesh(model.headlightMesh, 0f, 0f, 0f)
        collectMesh(model.brakeLightMesh, 0f, 0f, 0f)
        for (wh in model.wheels) {
            collectMesh(model.wheelMesh, wh.x, wh.y, wh.z)
        }

        // Back-to-front painter's sort for crisp 3D occlusion
        tris.sortByDescending { it.depth }

        val path = Path()
        for (t in tris) {
            path.reset()
            path.moveTo(t.x0, t.y0)
            path.lineTo(t.x1, t.y1)
            path.lineTo(t.x2, t.y2)
            path.close()
            drawPath(path = path, color = t.color)
        }
    }
}
