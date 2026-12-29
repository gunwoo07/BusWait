package com.example.busalert13

import org.junit.Assert.*
import org.junit.Test

class TrackingTest {
    private val detector = PassageDetector("A")
    private fun bus(order: Int, stopped: Boolean = false, id: String = "A") =
        Bus(id, "서울 1234", order, stopped)

    @Test fun alertsWhenStoppedWithoutRepeatingOnDeparture() {
        assertNull(detector.observe(listOf(bus(13)), 14))
        val result = detector.observe(listOf(bus(14, true)), 14)
        assertEquals(14, result?.stop)
        assertTrue(result!!.toAlarmMessage().contains("부강탕 정류장에 정차"))
        assertNull(detector.observe(listOf(bus(14, true)), 14))
        assertNull(detector.observe(listOf(bus(14)), 14))
        assertNull(detector.observe(listOf(bus(15)), 14))
    }

    @Test fun alreadyStoppedOnFirstRefresh() {
        val waiting = listOf(bus(14, true))
        assertNotNull(PassageDetector("A", waiting).observe(waiting, 14))
        assertNotNull(PassageDetector("A", waiting).observe(listOf(bus(15)), 14))
        assertNull(detector.observe(listOf(bus(14, true, "B")), 14))
    }

    @Test fun passesWithoutStopping() {
        detector.observe(listOf(bus(13)), 14)
        assertTrue(detector.observe(listOf(bus(14)), 14)!!.toAlarmMessage().contains("통과"))
    }

    @Test fun ignoresOtherVehiclesAndRetainsPositionDuringOutage() {
        detector.observe(listOf(bus(12)), 14)
        assertNull(detector.observe(listOf(bus(15, id = "B")), 14))
        assertNull(detector.observe(emptyList(), 14))
        assertEquals(bus(15, true), detector.observe(listOf(bus(15, true)), 14)?.bus)
    }

    @Test fun noAlarmOnStartingAfterDeparture() {
        assertNull(detector.observe(listOf(bus(14)), 14))
        assertNull(detector.observe(listOf(bus(15)), 14))
        assertNull(detector.observe(listOf(bus(16)), 13))
    }

    @Test fun changingStopUsesCurrentVehicleProgress() {
        detector.observe(listOf(bus(13)), 14)
        assertNull(detector.observe(listOf(bus(14)), 18))
        assertNotNull(detector.observe(listOf(bus(18)), 18))
    }

    @Test fun terminalAndNewTrip() {
        detector.observe(listOf(bus(28)), 29)
        assertNotNull(detector.observe(listOf(bus(29, true)), 29))
        assertNull(detector.observe(listOf(bus(29)), 29))
        assertNull(detector.observe(listOf(bus(44)), 14))
        assertNotNull(detector.observe(listOf(bus(1, true)), 1))
        assertNull(detector.observe(listOf(bus(1)), 1))
        assertFalse(bus(29).outbound)
        assertNotEquals(BusConfig.stopName(1), BusConfig.stopName(2))
    }
}

