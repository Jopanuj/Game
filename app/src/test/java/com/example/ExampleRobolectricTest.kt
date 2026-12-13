package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.engine.DrivingEngine
import com.example.model.ControlInput
import com.example.model.GameMode
import com.example.model.RouteId
import com.example.model.VehicleType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name matches Kerala Drive`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Kerala Drive", appName)
    }

    @Test
    fun `vehicles accelerate and travel along Munnar hairpins`() {
        val engine = DrivingEngine(
            route = RouteId.MUNNAR_HAIRPINS,
            vehicle = VehicleType.KSRTC_BUS,
            gameMode = GameMode.FREE_DRIVE
        )
        repeat(60) {
            engine.step(0.016f, ControlInput(gasPressed = true)) {}
        }
        val hud = engine.snapshotHud()
        assertTrue("Expected positive forward speed", hud.speedKmh > 10)
        assertTrue("Expected forward distance traveled", hud.distanceMeters > 2)
    }

    @Test
    fun `jeep 4x4 low range toggles cleanly on Wayanad offroad`() {
        val engine = DrivingEngine(
            route = RouteId.MONSOON_OFFROAD,
            vehicle = VehicleType.JEEP_4X4,
            gameMode = GameMode.CHALLENGE
        )
        assertTrue(engine.snapshotHud().is4x4Engaged)
        engine.toggle4x4()
        assertTrue(!engine.snapshotHud().is4x4Engaged)
    }
}
