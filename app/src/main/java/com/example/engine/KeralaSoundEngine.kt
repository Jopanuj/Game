package com.example.engine

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.model.VehicleType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

/**
 * Lightweight procedural synthesizer for authentic Kerala vehicle horns & tactile impacts.
 * Zero external audio assets needed; safely degrades if AudioTrack is unavailable.
 */
class KeralaSoundEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val sampleRate = 22050

    @Volatile
    var enabled: Boolean = true

    fun playHorn(vehicle: VehicleType) {
        if (!enabled) return
        scope.launch {
            val durationMs = when (vehicle) {
                VehicleType.KSRTC_BUS -> 460
                VehicleType.AUTORICKSHAW -> 240
                else -> 320
            }
            val numSamples = (sampleRate * durationMs) / 1000
            val pcm = ShortArray(numSamples)
            val f1 = vehicle.hornBaseHz.toDouble()
            val f2 = vehicle.hornSecondHz.toDouble()
            for (i in 0 until numSamples) {
                val t = i.toDouble() / sampleRate
                val env = when {
                    i < numSamples * 0.08 -> i / (numSamples * 0.08)
                    i > numSamples * 0.82 -> (numSamples - i) / (numSamples * 0.18)
                    else -> 1.0
                }
                // Rich brass/air-horn harmonics
                val wave = if (vehicle == VehicleType.KSRTC_BUS) {
                    val pulse = if (t < 0.20 || t > 0.24) 1.0 else 0.15
                    pulse * (
                        0.45 * sin(2.0 * PI * f1 * t) +
                            0.35 * sin(2.0 * PI * f2 * t) +
                            0.20 * sin(2.0 * PI * f1 * 2.0 * t)
                        )
                } else {
                    0.55 * sin(2.0 * PI * f1 * t) +
                        0.30 * sin(2.0 * PI * f2 * t) +
                        0.15 * sin(2.0 * PI * f1 * 3.0 * t)
                }
                pcm[i] = (wave * env * 9500.0).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            playPcm(pcm)
        }
    }

    fun playBump(heavy: Boolean) {
        if (!enabled) return
        scope.launch {
            val durationMs = if (heavy) 160 else 95
            val numSamples = (sampleRate * durationMs) / 1000
            val pcm = ShortArray(numSamples)
            val startFreq = if (heavy) 135.0 else 190.0
            for (i in 0 until numSamples) {
                val progress = i.toDouble() / numSamples
                val env = (1.0 - progress) * (1.0 - progress)
                val freq = startFreq * (1.0 - 0.6 * progress)
                val t = i.toDouble() / sampleRate
                val sample = sin(2.0 * PI * freq * t) * env * if (heavy) 12000.0 else 7000.0
                pcm[i] = sample.toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            playPcm(pcm)
        }
    }

    fun playPickupChime() {
        if (!enabled) return
        scope.launch {
            val durationMs = 210
            val numSamples = (sampleRate * durationMs) / 1000
            val pcm = ShortArray(numSamples)
            for (i in 0 until numSamples) {
                val t = i.toDouble() / sampleRate
                val progress = i.toDouble() / numSamples
                val freq = if (progress < 0.45) 660.0 else 880.0
                val env = (1.0 - progress).coerceAtLeast(0.0)
                val sample = sin(2.0 * PI * freq * t) * env * 7500.0
                pcm[i] = sample.toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            playPcm(pcm)
        }
    }

    private fun playPcm(pcm: ShortArray) {
        runCatching {
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(pcm.size * 2)
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(pcm, 0, pcm.size)
            track.play()
            Thread.sleep((pcm.size * 1000L) / sampleRate + 60L)
            track.stop()
            track.release()
        }
    }
}
