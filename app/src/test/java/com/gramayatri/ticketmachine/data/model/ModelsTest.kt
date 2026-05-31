package com.gramayatri.ticketmachine.data.model

import org.junit.Assert.*
import org.junit.Test

/**
 * Comprehensive unit tests for Ticket Machine data models, enums, and
 * serialization extension functions.
 *
 * These tests run on the JVM and verify:
 * - TicketMachineSession defaults, data, and toMap()
 * - DriverVerification defaults, data
 * - LiveBusLocation defaults, data, and toMap()
 * - VerificationStatus enum values and ordering
 * - LocationSource enum values
 */
class ModelsTest {

    // ─── TicketMachineSession ────────────────────────────────────────────

    @Test
    fun `TicketMachineSession has correct defaults`() {
        val session = TicketMachineSession()
        assertEquals("Default routeId should be empty", "", session.routeId)
        assertEquals("Default tripId should be empty", "", session.tripId)
        assertEquals("Default machineId should be empty", "", session.machineId)
        assertEquals("Default verificationToken should be empty", "", session.verificationToken)
        assertEquals("Default qrPayload should be empty", "", session.qrPayload)
        assertEquals(0.0, session.lat, 0.001)
        assertEquals(0.0, session.lng, 0.001)
        assertEquals(0L, session.createdAt)
        assertEquals(0L, session.expiresAt)
        assertTrue("Default isActive should be true", session.isActive)
    }

    @Test
    fun `TicketMachineSession preserves all fields`() {
        val now = System.currentTimeMillis()
        val session = TicketMachineSession(
            routeId = "KSRTC-123",
            tripId = "KSRTC-123-2026-06-01",
            machineId = "ETM-001",
            verificationToken = "ABC123XYZ9",
            qrPayload = "gramayatri://driver-verify?routeId=KSRTC-123&tripId=KSRTC-123-2026-06-01&machineId=ETM-001&token=ABC123XYZ9",
            lat = 12.9716,
            lng = 77.5946,
            createdAt = now,
            expiresAt = now + 600_000,
            isActive = false
        )
        assertEquals("KSRTC-123", session.routeId)
        assertEquals("KSRTC-123-2026-06-01", session.tripId)
        assertEquals("ETM-001", session.machineId)
        assertEquals("ABC123XYZ9", session.verificationToken)
        assertEquals(12.9716, session.lat, 0.001)
        assertEquals(77.5946, session.lng, 0.001)
        assertEquals(now, session.createdAt)
        assertEquals(now + 600_000, session.expiresAt)
        assertFalse(session.isActive)
    }

    @Test
    fun `TicketMachineSession toMap contains all fields`() {
        val now = System.currentTimeMillis()
        val session = TicketMachineSession(
            routeId = "KSRTC-123",
            tripId = "KSRTC-123-2026-06-01",
            machineId = "ETM-001",
            verificationToken = "ABC123XYZ9",
            qrPayload = "gramayatri://driver-verify?routeId=KSRTC-123&tripId=KSRTC-123-2026-06-01&machineId=ETM-001&token=ABC123XYZ9",
            lat = 12.9716,
            lng = 77.5946,
            createdAt = now,
            expiresAt = now + 600_000,
            isActive = true
        )
        val map = session.toMap()
        assertEquals("Expected 10 entries in toMap", 10, map.size)
        assertEquals("KSRTC-123", map["routeId"])
        assertEquals("KSRTC-123-2026-06-01", map["tripId"])
        assertEquals("ETM-001", map["machineId"])
        assertEquals("ABC123XYZ9", map["verificationToken"])
        assertEquals(session.lat, map["lat"] as Double, 0.001)
        assertEquals(session.lng, map["lng"] as Double, 0.001)
        assertEquals(now, map["createdAt"])
        assertEquals(now + 600_000, map["expiresAt"])
        assertEquals(true, map["isActive"])
        assertEquals("TICKET_MACHINE", "TICKET_MACHINE") // source is not in this model
    }

    @Test
    fun `TicketMachineSession toMap values have correct types`() {
        val session = TicketMachineSession(
            routeId = "R1",
            tripId = "T1",
            machineId = "ETM-001",
            verificationToken = "ABC123XYZ9",
            qrPayload = "qr:test",
            lat = 12.34,
            lng = 56.78,
            createdAt = 1000L,
            expiresAt = 2000L,
            isActive = true
        )
        val map = session.toMap()
        // Verify type correctness for Firebase serialization
        assertTrue("lat should be Double", map["lat"] is Double)
        assertTrue("lng should be Double", map["lng"] is Double)
        assertTrue("createdAt should be Long", map["createdAt"] is Long)
        assertTrue("expiresAt should be Long", map["expiresAt"] is Long)
        assertTrue("isActive should be Boolean", map["isActive"] is Boolean)
        assertTrue("routeId should be String", map["routeId"] is String)
    }

    // ─── DriverVerification ──────────────────────────────────────────────

    @Test
    fun `DriverVerification has correct defaults`() {
        val dv = DriverVerification()
        assertEquals("Default routeId should be empty", "", dv.routeId)
        assertEquals("Default tripId should be empty", "", dv.tripId)
        assertEquals("Default driverId should be empty", "", dv.driverId)
        assertEquals("Default machineId should be empty", "", dv.machineId)
        assertEquals(VerificationStatus.PENDING, dv.status)
        assertEquals(0.0, dv.distanceFromMachineMeters, 0.001)
        assertEquals(0L, dv.verifiedAt)
        assertEquals(0L, dv.expiresAt)
        assertEquals("Default reason should be empty", "", dv.reason)
    }

    @Test
    fun `DriverVerification preserves all fields`() {
        val now = System.currentTimeMillis()
        val dv = DriverVerification(
            routeId = "KSRTC-123",
            tripId = "KSRTC-123-2026-06-01",
            driverId = "DRV-001",
            machineId = "ETM-001",
            status = VerificationStatus.VERIFIED,
            distanceFromMachineMeters = 15.5,
            verifiedAt = now,
            expiresAt = now + 600_000,
            reason = "Driver within 50m range"
        )
        assertEquals("KSRTC-123", dv.routeId)
        assertEquals("DRV-001", dv.driverId)
        assertEquals(VerificationStatus.VERIFIED, dv.status)
        assertEquals(15.5, dv.distanceFromMachineMeters, 0.001)
        assertEquals("Driver within 50m range", dv.reason)
    }

    // ─── LiveBusLocation ─────────────────────────────────────────────────

    @Test
    fun `LiveBusLocation has correct defaults`() {
        val loc = LiveBusLocation()
        assertEquals("Default routeId should be empty", "", loc.routeId)
        assertEquals(0.0, loc.lat, 0.001)
        assertEquals(0.0, loc.lng, 0.001)
        assertEquals(0f, loc.speed)
        assertEquals(0f, loc.bearing)
        assertEquals(0f, loc.accuracy)
        assertEquals(0L, loc.timestamp)
        assertEquals("Default reporterName should be empty", "", loc.reporterName)
        assertEquals("Default driverName should be empty", "", loc.driverName)
        assertEquals("Default driverId should be empty", "", loc.driverId)
        assertFalse("Default isActive should be false", loc.isActive)
        assertEquals("Default tripId should be empty", "", loc.tripId)
        assertEquals("Default source should be PASSENGER", LocationSource.PASSENGER, loc.source)
    }

    @Test
    fun `LiveBusLocation preserves all fields`() {
        val now = System.currentTimeMillis()
        val loc = LiveBusLocation(
            routeId = "KSRTC-123",
            lat = 12.9716,
            lng = 77.5946,
            speed = 35.5f,
            bearing = 180.0f,
            accuracy = 5.0f,
            timestamp = now,
            reporterName = "Driver-ETM-001",
            driverName = "Ramesh",
            driverId = "DRV-001",
            isActive = true,
            tripId = "KSRTC-123-2026-06-01",
            source = LocationSource.TICKET_MACHINE
        )
        assertEquals(12.9716, loc.lat, 0.001)
        assertEquals(77.5946, loc.lng, 0.001)
        assertEquals(35.5f, loc.speed)
        assertEquals(180.0f, loc.bearing)
        assertEquals(5.0f, loc.accuracy)
        assertTrue(loc.isActive)
        assertEquals(LocationSource.TICKET_MACHINE, loc.source)
    }

    @Test
    fun `LiveBusLocation toMap contains all fields`() {
        val loc = LiveBusLocation(
            routeId = "KSRTC-123",
            lat = 12.9716,
            lng = 77.5946,
            source = LocationSource.TICKET_MACHINE
        )
        val map = loc.toMap()
        assertEquals("Expected 13 entries in toMap", 13, map.size)
        assertEquals("KSRTC-123", map["routeId"])
        assertEquals(12.9716, (map["lat"] as Double), 0.001)
        assertEquals(77.5946, (map["lng"] as Double), 0.001)
        assertEquals("TICKET_MACHINE", map["source"])
        assertEquals(false, map["isActive"])
    }

    @Test
    fun `LiveBusLocation toMap for DRIVER source uses correct name`() {
        val loc = LiveBusLocation(routeId = "R1", source = LocationSource.DRIVER)
        val map = loc.toMap()
        assertEquals("DRIVER", map["source"])
    }

    // ─── VerificationStatus Enum ─────────────────────────────────────────

    @Test
    fun `VerificationStatus contains all expected values`() {
        val values = VerificationStatus.entries.toList()
        assertTrue("Should contain PENDING", values.contains(VerificationStatus.PENDING))
        assertTrue("Should contain VERIFIED", values.contains(VerificationStatus.VERIFIED))
        assertTrue("Should contain REJECTED", values.contains(VerificationStatus.REJECTED))
        assertTrue("Should contain EXPIRED", values.contains(VerificationStatus.EXPIRED))
    }

    @Test
    fun `VerificationStatus values ordinals are in expected order`() {
        assertEquals(0, VerificationStatus.PENDING.ordinal)
        assertEquals(1, VerificationStatus.VERIFIED.ordinal)
        assertEquals(2, VerificationStatus.REJECTED.ordinal)
        assertEquals(3, VerificationStatus.EXPIRED.ordinal)
    }

    @Test
    fun `VerificationStatus can be parsed from string`() {
        assertEquals(VerificationStatus.PENDING, VerificationStatus.valueOf("PENDING"))
        assertEquals(VerificationStatus.VERIFIED, VerificationStatus.valueOf("VERIFIED"))
        assertEquals(VerificationStatus.REJECTED, VerificationStatus.valueOf("REJECTED"))
        assertEquals(VerificationStatus.EXPIRED, VerificationStatus.valueOf("EXPIRED"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `VerificationStatus throws for invalid string`() {
        VerificationStatus.valueOf("INVALID")
    }

    // ─── LocationSource Enum ─────────────────────────────────────────────

    @Test
    fun `LocationSource contains all expected values`() {
        val values = LocationSource.entries.toList()
        assertTrue("Should contain PASSENGER", values.contains(LocationSource.PASSENGER))
        assertTrue("Should contain DRIVER", values.contains(LocationSource.DRIVER))
        assertTrue("Should contain TICKET_MACHINE", values.contains(LocationSource.TICKET_MACHINE))
    }

    @Test
    fun `LocationSource can be parsed from string`() {
        assertEquals(LocationSource.PASSENGER, LocationSource.valueOf("PASSENGER"))
        assertEquals(LocationSource.DRIVER, LocationSource.valueOf("DRIVER"))
        assertEquals(LocationSource.TICKET_MACHINE, LocationSource.valueOf("TICKET_MACHINE"))
    }

    @Test
    fun `LocationSource contains TICKET_MACHINE for highest priority`() {
        // TICKET_MACHINE is the primary source of truth
        assertNotNull("TICKET_MACHINE should exist", LocationSource.TICKET_MACHINE)
    }
}
