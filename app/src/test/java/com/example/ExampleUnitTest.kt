package com.example

import com.example.engine.DrivingEngine
import com.example.model.ControlInput
import com.example.model.GameMode
import com.example.model.RouteId
import com.example.model.VehicleType
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun ksrtcBusAcceleratesAlongMunnarHairpins() {
        val engine = DrivingEngine(
            route = RouteId.MUNNAR_HAIRPINS,
            vehicle = VehicleType.KSRTC_BUS,
            gameMode = GameMode.FREE_DRIVE
        )
        repeat(120) {
            engine.step(0.016f, ControlInput(gasPressed = true)) {}
        }
        val hud = engine.snapshotHud()
        assertTrue("Expected positive forward speed", hud.speedKmh > 30)
        assertTrue("Expected forward distance traveled", hud.distanceMeters > 8)
    }

    @Test
    fun jeep4x4LowRangeTogglesOnWayanadOffroad() {
        val engine = DrivingEngine(
            route = RouteId.MONSOON_OFFROAD,
            vehicle = VehicleType.JEEP_4X4,
            gameMode = GameMode.CHALLENGE
        )
        assertTrue(engine.snapshotHud().is4x4Engaged)
        engine.toggle4x4()
        assertFalse(engine.snapshotHud().is4x4Engaged)
    }

    @Test
    fun autorickshawTurnsSharperThanKsrtcBus() {
        val autoEngine = DrivingEngine(RouteId.VILLAGE_ROAD, VehicleType.AUTORICKSHAW, GameMode.FREE_DRIVE)
        val busEngine = DrivingEngine(RouteId.VILLAGE_ROAD, VehicleType.KSRTC_BUS, GameMode.FREE_DRIVE)

        repeat(40) {
            autoEngine.step(0.016f, ControlInput(gasPressed = true)) {}
            busEngine.step(0.016f, ControlInput(gasPressed = true)) {}
        }
        val autoStartX = autoEngine.snapshotWorld(false).playerX
        val busStartX = busEngine.snapshotWorld(false).playerX

        repeat(20) {
            autoEngine.step(0.016f, ControlInput(gasPressed = true, steerRight = true)) {}
            busEngine.step(0.016f, ControlInput(gasPressed = true, steerRight = true)) {}
        }
        val autoDelta = autoEngine.snapshotWorld(false).playerX - autoStartX
        val busDelta = busEngine.snapshotWorld(false).playerX - busStartX
        assertTrue("Autorickshaw should steer more nimbly than KSRTC bus", autoDelta > busDelta)
    }
}
