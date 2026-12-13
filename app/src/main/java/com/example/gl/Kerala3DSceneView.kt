package com.example.gl

import android.opengl.GLSurfaceView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.engine.DrivingEngine
import com.example.engine.WorldRenderState
import com.example.model.GraphicsQuality

/**
 * Hosts the OpenGL ES 2.0 3D GLSurfaceView inside Jetpack Compose with clean lifecycle management,
 * live Classic / High graphics preset switching, and monsoon rain streak overlay.
 */
@Composable
fun Kerala3DSceneView(
    engine: DrivingEngine,
    state: WorldRenderState,
    graphicsQuality: GraphicsQuality,
    modifier: Modifier = Modifier
) {
    val renderer = remember { KeralaGLRenderer() }
    renderer.engineRef = engine
    renderer.renderState = state
    renderer.graphicsQuality = graphicsQuality

    val lifecycleOwner = LocalLifecycleOwner.current
    var glSurfaceRef = remember<GLSurfaceView?> { null }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> glSurfaceRef?.onResume()
                Lifecycle.Event.ON_PAUSE -> glSurfaceRef?.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            glSurfaceRef?.onPause()
            glSurfaceRef = null
        }
    }

    Box(modifier = modifier) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                GLSurfaceView(ctx).apply {
                    setEGLContextClientVersion(2)
                    setEGLConfigChooser(8, 8, 8, 8, 16, 0)
                    setRenderer(renderer)
                    renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
                    glSurfaceRef = this
                }
            }
        )

        // Screen-space rain streaks for Wayanad monsoon & misty ghats
        if (state.rainDrops.isNotEmpty()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                for (drop in state.rainDrops) {
                    val sx = drop.sx * w
                    val sy = drop.sy * h
                    val len = drop.length * h
                    drawLine(
                        color = Color(0x88D8EEFF),
                        start = Offset(sx, sy),
                        end = Offset(sx - len * 0.24f, sy + len),
                        strokeWidth = 2.4f,
                        cap = StrokeCap.Round
                    )
                }
            }
        }
    }
}
