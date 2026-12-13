package com.example.gl

import android.graphics.Bitmap
import android.graphics.Color
import android.opengl.GLES20
import android.opengl.GLUtils
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Generates crisp, seamless 256x256 procedural OpenGL ES 2.0 textures in memory at startup:
 * Kerala asphalt grain, wet red laterite mud, lush tea/grass terrain, timber bridge planks,
 * shimmering backwater ripples, and soft radial vehicle contact shadows.
 */
class KeralaTextureBank {
    val asphaltTex: Int
    val lateriteTex: Int
    val grassTex: Int
    val waterTex: Int
    val timberTex: Int
    val shadowTex: Int
    val mudPuddleTex: Int

    init {
        asphaltTex = uploadSeamlessTexture(generateAsphaltBitmap())
        lateriteTex = uploadSeamlessTexture(generateLateriteBitmap())
        grassTex = uploadSeamlessTexture(generateGrassBitmap())
        waterTex = uploadSeamlessTexture(generateWaterBitmap())
        timberTex = uploadSeamlessTexture(generateTimberBitmap())
        shadowTex = uploadClampedTexture(generateContactShadowBitmap())
        mudPuddleTex = uploadClampedTexture(generateMudPuddleBitmap())
    }

    private fun hash2(x: Int, y: Int, seed: Int): Float {
        var n = x * 374761393 + y * 668265263 + seed * 1442695041
        n = (n xor (n shr 13)) * 1274126177
        return ((n xor (n shr 16)) and 0x7FFFFFFF).toFloat() / 0x7FFFFFFF.toFloat()
    }

    private fun smoothNoise(u: Float, v: Float, period: Int, seed: Int): Float {
        val x = u * period
        val y = v * period
        val xi = x.toInt()
        val yi = y.toInt()
        val fx = x - xi
        val fy = y - yi
        val sx = fx * fx * (3f - 2f * fx)
        val sy = fy * fy * (3f - 2f * fy)

        val x0 = ((xi % period) + period) % period
        val x1 = (x0 + 1) % period
        val y0 = ((yi % period) + period) % period
        val y1 = (y0 + 1) % period

        val n00 = hash2(x0, y0, seed)
        val n10 = hash2(x1, y0, seed)
        val n01 = hash2(x0, y1, seed)
        val n11 = hash2(x1, y1, seed)

        val nx0 = n00 + (n10 - n00) * sx
        val nx1 = n01 + (n11 - n01) * sx
        return nx0 + (nx1 - nx0) * sy
    }

    private fun generateAsphaltBitmap(): Bitmap {
        val size = 256
        val pixels = IntArray(size * size)
        for (y in 0 until size) {
            val v = y.toFloat() / size
            for (x in 0 until size) {
                val u = x.toFloat() / size
                val coarse = smoothNoise(u, v, 8, 11)
                val fine = hash2(x, y, 23)
                // Subtle longitudinal tire wear bands on left & right lanes
                val laneWear = sin(u * 2.0 * PI * 2.0).toFloat() * 0.05f
                val shade = (0.76f + (coarse - 0.5f) * 0.22f + (fine - 0.5f) * 0.14f - laneWear).coerceIn(0.45f, 1f)
                val r = (shade * 238).toInt().coerceIn(0, 255)
                val g = (shade * 242).toInt().coerceIn(0, 255)
                val b = (shade * 248).toInt().coerceIn(0, 255)
                pixels[y * size + x] = Color.argb(255, r, g, b)
            }
        }
        return Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
    }

    private fun generateLateriteBitmap(): Bitmap {
        val size = 256
        val pixels = IntArray(size * size)
        for (y in 0 until size) {
            val v = y.toFloat() / size
            for (x in 0 until size) {
                val u = x.toFloat() / size
                val patch = smoothNoise(u, v, 6, 31)
                val pebble = smoothNoise(u, v, 24, 47)
                val grit = hash2(x, y, 59)
                // Longitudinal muddy clay tire tracks
                val rut = cos(u * 2.0 * PI * 2.0).toFloat() * 0.08f
                val vVal = (0.78f + (patch - 0.5f) * 0.28f + (pebble - 0.5f) * 0.16f + (grit - 0.5f) * 0.12f - rut).coerceIn(0.4f, 1f)
                val r = (vVal * 255).toInt().coerceIn(0, 255)
                val g = (vVal * 212).toInt().coerceIn(0, 255)
                val b = (vVal * 186).toInt().coerceIn(0, 255)
                pixels[y * size + x] = Color.argb(255, r, g, b)
            }
        }
        return Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
    }

    private fun generateGrassBitmap(): Bitmap {
        val size = 256
        val pixels = IntArray(size * size)
        for (y in 0 until size) {
            val v = y.toFloat() / size
            for (x in 0 until size) {
                val u = x.toFloat() / size
                val hillBand = smoothNoise(u, v, 8, 71)
                val leafGrain = smoothNoise(u, v, 32, 83)
                val blade = hash2(x, y, 97)
                // Subtle contoured Kerala tea-plantation terrace lines
                val terrace = sin((u * 4f + v * 2f) * PI).toFloat() * 0.06f
                val valG = (0.78f + (hillBand - 0.5f) * 0.24f + (leafGrain - 0.5f) * 0.16f + (blade - 0.5f) * 0.10f + terrace).coerceIn(0.42f, 1f)
                val r = (valG * 224).toInt().coerceIn(0, 255)
                val g = (valG * 252).toInt().coerceIn(0, 255)
                val b = (valG * 215).toInt().coerceIn(0, 255)
                pixels[y * size + x] = Color.argb(255, r, g, b)
            }
        }
        return Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
    }

    private fun generateWaterBitmap(): Bitmap {
        val size = 256
        val pixels = IntArray(size * size)
        for (y in 0 until size) {
            val v = y.toFloat() / size
            for (x in 0 until size) {
                val u = x.toFloat() / size
                val w1 = sin((u * 6f + v * 2f) * 2.0 * PI).toFloat()
                val w2 = cos((u * 3f - v * 5f) * 2.0 * PI).toFloat()
                val n = smoothNoise(u, v, 12, 113)
                val shimmer = ((w1 * 0.35f + w2 * 0.35f + (n - 0.5f) * 0.8f) * 0.18f + 0.80f).coerceIn(0.48f, 1f)
                val r = (shimmer * 185).toInt().coerceIn(0, 255)
                val g = (shimmer * 245).toInt().coerceIn(0, 255)
                val b = (shimmer * 242).toInt().coerceIn(0, 255)
                pixels[y * size + x] = Color.argb(255, r, g, b)
            }
        }
        return Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
    }

    private fun generateTimberBitmap(): Bitmap {
        val size = 256
        val pixels = IntArray(size * size)
        for (y in 0 until size) {
            val v = y.toFloat() / size
            val plankGap = ((y % 32) < 3)
            for (x in 0 until size) {
                val u = x.toFloat() / size
                val grain = smoothNoise(u * 0.4f, v * 3f, 16, 131)
                val fine = hash2(x, y, 149)
                val base = if (plankGap) 0.32f else (0.76f + (grain - 0.5f) * 0.24f + (fine - 0.5f) * 0.08f)
                val s = base.coerceIn(0.25f, 1f)
                val r = (s * 245).toInt().coerceIn(0, 255)
                val g = (s * 224).toInt().coerceIn(0, 255)
                val b = (s * 195).toInt().coerceIn(0, 255)
                pixels[y * size + x] = Color.argb(255, r, g, b)
            }
        }
        return Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
    }

    private fun generateContactShadowBitmap(): Bitmap {
        val size = 128
        val pixels = IntArray(size * size)
        for (y in 0 until size) {
            val dy = (y.toFloat() / (size - 1)) * 2f - 1f
            for (x in 0 until size) {
                val dx = (x.toFloat() / (size - 1)) * 2f - 1f
                // Soft rounded-rectangle / oval shadow falloff
                val d = sqrt(dx * dx * 1.15f + dy * dy * 1.05f)
                val alpha = (exp(-d * d * 2.8f) * (1f - d.coerceIn(0f, 1f))).coerceIn(0f, 1f)
                val aInt = (alpha * 215f).toInt().coerceIn(0, 255)
                pixels[y * size + x] = Color.argb(aInt, 8, 12, 10)
            }
        }
        return Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
    }

    private fun generateMudPuddleBitmap(): Bitmap {
        val size = 128
        val pixels = IntArray(size * size)
        for (y in 0 until size) {
            val dy = (y.toFloat() / (size - 1)) * 2f - 1f
            for (x in 0 until size) {
                val dx = (x.toFloat() / (size - 1)) * 2f - 1f
                val wobble = smoothNoise(x / 128f, y / 128f, 6, 173) * 0.25f
                val dist = sqrt(dx * dx + dy * dy) + wobble - 0.12f
                val alpha = ((1f - dist) * 2.4f).coerceIn(0f, 1f)
                val centerWater = (1f - dist * 1.35f).coerceIn(0f, 1f)
                val r = (92 + centerWater * 48).toInt().coerceIn(0, 255)
                val g = (48 + centerWater * 62).toInt().coerceIn(0, 255)
                val b = (26 + centerWater * 76).toInt().coerceIn(0, 255)
                pixels[y * size + x] = Color.argb((alpha * 238).toInt().coerceIn(0, 255), r, g, b)
            }
        }
        return Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
    }

    private fun uploadSeamlessTexture(bmp: Bitmap): Int = uploadTexture(bmp, repeat = true)
    private fun uploadClampedTexture(bmp: Bitmap): Int = uploadTexture(bmp, repeat = false)

    private fun uploadTexture(bmp: Bitmap, repeat: Boolean): Int {
        val ids = IntArray(1)
        GLES20.glGenTextures(1, ids, 0)
        val id = ids[0]
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, id)
        val wrap = if (repeat) GLES20.GL_REPEAT else GLES20.GL_CLAMP_TO_EDGE
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, wrap)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, wrap)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR_MIPMAP_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
        GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D)
        bmp.recycle()
        return id
    }
}
