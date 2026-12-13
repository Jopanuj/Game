package com.example.gl

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Interleaved 3D mesh buffer: 11 floats per vertex -> [x, y, z, nx, ny, nz, r, g, b, u, v].
 * Supports both textured surfaces and sculpted low-poly vertex-colored 3D models.
 */
class Mesh3D(
    val vertices: FloatArray
) {
    val vertexCount: Int = vertices.size / FLOATS_PER_VERTEX
    val buffer: FloatBuffer = ByteBuffer
        .allocateDirect(vertices.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .apply {
            put(vertices)
            position(0)
        }

    companion object {
        const val FLOATS_PER_VERTEX = 11
        const val STRIDE_BYTES = FLOATS_PER_VERTEX * 4
    }
}

data class Rgb(val r: Float, val g: Float, val b: Float) {
    companion object {
        fun hex(rgb: Int): Rgb = Rgb(
            r = ((rgb shr 16) and 0xFF) / 255f,
            g = ((rgb shr 8) and 0xFF) / 255f,
            b = (rgb and 0xFF) / 255f
        )
    }
}

/**
 * Procedural 3D geometry builder supporting boxes, tapered cabins, cylinders, wheels,
 * steering wheel torus rings, and UV-mapped textured quads with automatic outward normals.
 */
class MeshBuilder {
    private val data = ArrayList<Float>(1024)

    fun addTri(
        ax: Float, ay: Float, az: Float,
        bx: Float, by: Float, bz: Float,
        cx: Float, cy: Float, cz: Float,
        color: Rgb,
        ua: Float = 0f, va: Float = 0f,
        ub: Float = 1f, vb: Float = 0f,
        uc: Float = 1f, vc: Float = 1f
    ) {
        val ux = bx - ax; val uy = by - ay; val uz = bz - az
        val vx = cx - ax; val vy = cy - ay; val vz = cz - az
        var nx = uy * vz - uz * vy
        var ny = uz * vx - ux * vz
        var nz = ux * vy - uy * vx
        val len = sqrt(nx * nx + ny * ny + nz * nz)
        if (len > 1e-5f) {
            nx /= len; ny /= len; nz /= len
        } else {
            nx = 0f; ny = 1f; nz = 0f
        }
        pushVertex(ax, ay, az, nx, ny, nz, color, ua, va)
        pushVertex(bx, by, bz, nx, ny, nz, color, ub, vb)
        pushVertex(cx, cy, cz, nx, ny, nz, color, uc, vc)
    }

    fun addQuad(
        ax: Float, ay: Float, az: Float,
        bx: Float, by: Float, bz: Float,
        cx: Float, cy: Float, cz: Float,
        dx: Float, dy: Float, dz: Float,
        color: Rgb,
        u0: Float = 0f, v0: Float = 0f,
        u1: Float = 1f, v1: Float = 1f
    ) {
        addTri(ax, ay, az, bx, by, bz, cx, cy, cz, color, u0, v0, u1, v0, u1, v1)
        addTri(ax, ay, az, cx, cy, cz, dx, dy, dz, color, u0, v0, u1, v1, u0, v1)
    }

    fun addBox(
        cx: Float, cy: Float, cz: Float,
        w: Float, h: Float, d: Float,
        color: Rgb,
        topColor: Rgb = color,
        frontColor: Rgb = color,
        backColor: Rgb = color
    ) {
        val x0 = cx - w * 0.5f; val x1 = cx + w * 0.5f
        val y0 = cy - h * 0.5f; val y1 = cy + h * 0.5f
        val z0 = cz - d * 0.5f; val z1 = cz + d * 0.5f

        addQuad(x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, frontColor)
        addQuad(x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, backColor)
        addQuad(x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, topColor)
        addQuad(x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, color)
        addQuad(x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, color)
        addQuad(x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, color)
    }

    fun addTaperedBox(
        cx: Float, yBottom: Float, yTop: Float, cz: Float,
        wBot: Float, dBot: Float,
        wTop: Float, dTop: Float,
        color: Rgb,
        topColor: Rgb = color,
        frontColor: Rgb = color,
        backColor: Rgb = color
    ) {
        val bx0 = cx - wBot * 0.5f; val bx1 = cx + wBot * 0.5f
        val bz0 = cz - dBot * 0.5f; val bz1 = cz + dBot * 0.5f
        val tx0 = cx - wTop * 0.5f; val tx1 = cx + wTop * 0.5f
        val tz0 = cz - dTop * 0.5f; val tz1 = cz + dTop * 0.5f

        addQuad(bx0, yBottom, bz1, bx1, yBottom, bz1, tx1, yTop, tz1, tx0, yTop, tz1, frontColor)
        addQuad(bx1, yBottom, bz0, bx0, yBottom, bz0, tx0, yTop, tz0, tx1, yTop, tz0, backColor)
        addQuad(tx0, yTop, tz1, tx1, yTop, tz1, tx1, yTop, tz0, tx0, yTop, tz0, topColor)
        addQuad(bx1, yBottom, bz1, bx1, yBottom, bz0, tx1, yTop, tz0, tx1, yTop, tz1, color)
        addQuad(bx0, yBottom, bz0, bx0, yBottom, bz1, tx0, yTop, tz1, tx0, yTop, tz0, color)
    }

    fun addVerticalCylinder(
        cx: Float, y0: Float, y1: Float, cz: Float,
        rBottom: Float, rTop: Float,
        segments: Int,
        color: Rgb,
        leanX: Float = 0f,
        leanZ: Float = 0f
    ) {
        for (i in 0 until segments) {
            val a0 = (i * 2.0 * PI / segments).toFloat()
            val a1 = ((i + 1) * 2.0 * PI / segments).toFloat()
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            val x0b = cx + c0 * rBottom; val z0b = cz + s0 * rBottom
            val x1b = cx + c1 * rBottom; val z1b = cz + s1 * rBottom
            val x0t = cx + leanX + c0 * rTop; val z0t = cz + leanZ + s0 * rTop
            val x1t = cx + leanX + c1 * rTop; val z1t = cz + leanZ + s1 * rTop
            addQuad(x0b, y0, z0b, x1b, y0, z1b, x1t, y1, z1t, x0t, y1, z0t, color)
        }
    }

    fun addWheelCylinder(
        radius: Float,
        width: Float,
        segments: Int,
        tireColor: Rgb,
        rimColor: Rgb
    ) {
        val xL = -width * 0.5f
        val xR = width * 0.5f
        val rimR = radius * 0.56f
        val hubR = radius * 0.22f
        val hubColor = Rgb.hex(0x2B333C)
        for (i in 0 until segments) {
            val a0 = (i * 2.0 * PI / segments).toFloat()
            val a1 = ((i + 1) * 2.0 * PI / segments).toFloat()
            val y0 = sin(a0) * radius; val z0 = cos(a0) * radius
            val y1 = sin(a1) * radius; val z1 = cos(a1) * radius
            addQuad(xL, y0, z0, xR, y0, z0, xR, y1, z1, xL, y1, z1, tireColor)

            val ry0 = sin(a0) * rimR; val rz0 = cos(a0) * rimR
            val ry1 = sin(a1) * rimR; val rz1 = cos(a1) * rimR
            val hy0 = sin(a0) * hubR; val hz0 = cos(a0) * hubR
            val hy1 = sin(a1) * hubR; val hz1 = cos(a1) * hubR

            // Inner center hub cap + spoked alloy rim look
            val spokeCol = if (i % 2 == 0) rimColor else Rgb(rimColor.r * 0.72f, rimColor.g * 0.72f, rimColor.b * 0.72f)
            addTri(xR + 0.01f, 0f, 0f, xR + 0.01f, hy0, hz0, xR + 0.01f, hy1, hz1, hubColor)
            addTri(xL - 0.01f, 0f, 0f, xL - 0.01f, hy1, hz1, xL - 0.01f, hy0, hz0, hubColor)
            addQuad(xR, hy0, hz0, xR, ry0, rz0, xR, ry1, rz1, xR, hy1, hz1, spokeCol)
            addQuad(xL, ry0, rz0, xL, hy0, hz0, xL, hy1, hz1, xL, ry1, rz1, spokeCol)
            addQuad(xR, ry0, rz0, xR, y0, z0, xR, y1, z1, xR, ry1, rz1, tireColor)
            addQuad(xL, y0, z0, xL, ry0, rz0, xL, ry1, rz1, xL, y1, z1, tireColor)
        }
    }

    /**
     * Adds a 3D steering wheel rim in the XY plane centered at (0, 0, 0) for Cockpit view.
     */
    fun addSteeringWheelRing(
        radius: Float,
        thickness: Float,
        segments: Int,
        rimColor: Rgb,
        topMarkerColor: Rgb
    ) {
        val innerR = radius - thickness
        val halfD = thickness * 0.65f
        for (i in 0 until segments) {
            val a0 = (i * 2.0 * PI / segments).toFloat()
            val a1 = ((i + 1) * 2.0 * PI / segments).toFloat()
            val isTopCenter = (a0 > 1.25f && a0 < 1.88f)
            val col = if (isTopCenter) topMarkerColor else rimColor

            val ix0 = cos(a0) * innerR; val iy0 = sin(a0) * innerR
            val ox0 = cos(a0) * radius; val oy0 = sin(a0) * radius
            val ix1 = cos(a1) * innerR; val iy1 = sin(a1) * innerR
            val ox1 = cos(a1) * radius; val oy1 = sin(a1) * radius

            // Facing driver (-Z)
            addQuad(ix0, iy0, -halfD, ox0, oy0, -halfD, ox1, oy1, -halfD, ix1, iy1, -halfD, col)
            // Outer rim band
            addQuad(ox0, oy0, -halfD, ox0, oy0, halfD, ox1, oy1, halfD, ox1, oy1, -halfD, col)
            // Inner rim band
            addQuad(ix0, iy0, halfD, ix0, iy0, -halfD, ix1, iy1, -halfD, ix1, iy1, halfD, col)
        }
    }

    private fun pushVertex(
        x: Float, y: Float, z: Float,
        nx: Float, ny: Float, nz: Float,
        c: Rgb,
        u: Float, v: Float
    ) {
        data.add(x); data.add(y); data.add(z)
        data.add(nx); data.add(ny); data.add(nz)
        data.add(c.r); data.add(c.g); data.add(c.b)
        data.add(u); data.add(v)
    }

    fun build(): Mesh3D {
        val arr = FloatArray(data.size)
        for (i in data.indices) arr[i] = data[i]
        return Mesh3D(arr)
    }
}
