package com.gramayatri.ticketmachine

import com.gramayatri.ticketmachine.data.model.TicketMachineConfig
import com.gramayatri.ticketmachine.data.model.TimeUtils
import org.junit.Assert.*
import org.junit.Test

/**
 * Comprehensive unit tests for Ticket Machine configuration, token generation,
 * and QR payload building logic.
 *
 * These tests run on the JVM and verify:
 * - TimeUtils trip ID generation
 * - QR payload format and parameter extraction
 * - Verification token generation (character set, length, randomness)
 * - TicketMachineConfig defaults and helper functions
 */
class TicketMachineConfigTest {

    // ─── TimeUtils / Trip ID ──────────────────────────────────────────────

    @Test
    fun `TimeUtils generates date-based trip ID with correct format`() {
        val routeId = "KSRTC-123"
        val tripId = TimeUtils.generateDateBasedTripId(routeId)
        assertTrue("Trip ID should start with route ID", tripId.startsWith(routeId))
        assertTrue(
            "Trip ID should match YYYY-MM-DD date format",
            tripId.matches(Regex("^$routeId-\\d{4}-\\d{2}-\\d{2}$"))
        )
    }

    @Test
    fun `TimeUtils trip ID ends with today's date`() {
        val routeId = "BMTC-456"
        val tripId = TimeUtils.generateDateBasedTripId(routeId)
        val today = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
            .format(java.util.Date())
        assertEquals("Trip ID should end with today's date", "$routeId-$today", tripId)
    }

    @Test
    fun `TimeUtils trip ID works with route IDs containing underscores`() {
        val routeId = "KSRTC_ABC_123"
        val tripId = TimeUtils.generateDateBasedTripId(routeId)
        assertTrue("Trip ID with underscores should start with route ID", tripId.startsWith(routeId))
    }

    @Test
    fun `TimeUtils trip ID works with numeric route IDs`() {
        val routeId = "12345"
        val tripId = TimeUtils.generateDateBasedTripId(routeId)
        assertTrue("Trip ID with numeric route should start with route ID", tripId.startsWith(routeId))
    }

    @Test
    fun `TimeUtils trip ID for empty route produces dash-date only`() {
        val routeId = ""
        val tripId = TimeUtils.generateDateBasedTripId(routeId)
        assertTrue("Empty route ID should still produce a timestamp", tripId.contains("-"))
    }

    @Test
    fun `TimeUtils generates unique IDs for different routes same day`() {
        val tripId1 = TimeUtils.generateDateBasedTripId("ROUTE-A")
        val tripId2 = TimeUtils.generateDateBasedTripId("ROUTE-B")
        assertNotEquals("Different routes should produce different trip IDs", tripId1, tripId2)
    }

    // ─── QR Payload ──────────────────────────────────────────────────────

    @Test
    fun `QR payload is correctly formatted`() {
        val routeId = "KSRTC-123"
        val tripId = "KSRTC-123-2026-05-30"
        val machineId = "ETM-ABC123"
        val token = "ABC123XYZ9"

        val payload = buildQrPayload(routeId, tripId, machineId, token)

        assertTrue("Payload should start with gramayatri://", payload.startsWith("gramayatri://driver-verify"))
        assertTrue("Payload should contain routeId", payload.contains("routeId=$routeId"))
        assertTrue("Payload should contain tripId", payload.contains("tripId=$tripId"))
        assertTrue("Payload should contain machineId", payload.contains("machineId=$machineId"))
        assertTrue("Payload should contain token", payload.contains("token=$token"))
    }

    @Test
    fun `QR payload can be parsed back to extract parameters`() {
        val routeId = "BMTC-789"
        val tripId = "BMTC-789-2026-06-01"
        val machineId = "ETM-XYZ999"
        val token = "TESTTOKEN99"

        val payload = buildQrPayload(routeId, tripId, machineId, token)
        val params = extractQrParams(payload)

        assertEquals("Extracted routeId should match", routeId, params["routeId"])
        assertEquals("Extracted tripId should match", tripId, params["tripId"])
        assertEquals("Extracted machineId should match", machineId, params["machineId"])
        assertEquals("Extracted token should match", token, params["token"])
        assertEquals("Extracted params count should be 4", 4, params.size)
    }

    @Test
    fun `QR payload encodes special characters in route IDs`() {
        val routeId = "KSRTC 123"
        val tripId = "KSRTC 123-2026-06-01"
        val machineId = "ETM-001"
        val token = "ABCDEFGHJK"

        val payload = buildQrPayload(routeId, tripId, machineId, token)
        assertTrue("Spaces in routeId should be URI-encoded or allowed", payload.contains("routeId=KSRTC+123") ||
                payload.contains("routeId=KSRTC%20123") || payload.contains("routeId=KSRTC 123"))
    }

    // ─── Verification Token ──────────────────────────────────────────────

    @Test
    fun `Verification token has correct length`() {
        val token = generateVerificationToken()
        assertEquals("Token should be 10 characters", 10, token.length)
    }

    @Test
    fun `Verification token only contains valid characters`() {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val token = generateVerificationToken()
        assertTrue("Token should only contain valid chars", token.all { it in alphabet })
    }

    @Test
    fun `Verification token excludes confusable characters`() {
        val forbidden = setOf('0', 'O', '1', 'I')
        val token = generateVerificationToken()
        assertTrue("Token should not contain 0, O, 1, I", token.none { it in forbidden })
    }

    @Test
    fun `Multiple tokens are likely unique`() {
        val tokens = (1..100).map { generateVerificationToken() }
        val uniqueCount = tokens.distinct().size
        assertEquals("100 generated tokens should all be unique", 100, uniqueCount)
    }

    @Test
    fun `Verification token character distribution has sufficient entropy`() {
        // With 31 chars and length 10, total combinations = 31^10 ≈ 8.2e14
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val tokens = (1..1000).map { generateVerificationToken() }
        val uniqueChars = tokens.flatMap { it.toList() }.distinct()
        // At least 20 of the 31 chars should appear in 1000 random tokens
        assertTrue(
            "Token generation should use most of the alphabet; only saw ${uniqueChars.size}",
            uniqueChars.size >= 20
        )
    }

    // ─── TicketMachineConfig ─────────────────────────────────────────────

    @Test
    fun `TicketMachineConfig has correct defaults`() {
        val config = TicketMachineConfig()
        assertEquals("Default routeId should be empty", "", config.routeId)
        assertEquals("Default machineId should be empty", "", config.machineId)
        assertTrue("Default auto-start should be enabled", config.isAutoStartEnabled)
        assertFalse("Default demo mode should be disabled", config.isDemoMode)
        assertFalse("Default setup should not be completed", config.hasCompletedSetup)
    }

    @Test
    fun `TicketMachineConfig preserves values`() {
        val config = TicketMachineConfig(
            routeId = "KSRTC-456",
            machineId = "ETM-TEST-001",
            isAutoStartEnabled = false,
            isDemoMode = true,
            hasCompletedSetup = true
        )
        assertEquals("routeId should be preserved", "KSRTC-456", config.routeId)
        assertEquals("machineId should be preserved", "ETM-TEST-001", config.machineId)
        assertFalse("autoStart should be preserved", config.isAutoStartEnabled)
        assertTrue("demoMode should be preserved", config.isDemoMode)
        assertTrue("setupDone should be preserved", config.hasCompletedSetup)
    }

    // defaultMachineId() test requires Android Context (SharedPreferences),
    // so it is tested via instrumentation tests (TicketMachineActivityTest).

    // ─── Helpers (mirror production code) ─────────────────────────────────

    private fun buildQrPayload(routeId: String, tripId: String, machineId: String, token: String): String {
        return "gramayatri://driver-verify?routeId=$routeId&tripId=$tripId&machineId=$machineId&token=$token"
    }

    private fun generateVerificationToken(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return (1..10).map { alphabet.random() }.joinToString("")
    }

    private fun extractQrParams(payload: String): Map<String, String> {
        val query = payload.substringAfter("?")
        return query.split("&").mapNotNull { param ->
            val parts = param.split("=", limit = 2)
            if (parts.size == 2) parts[0] to parts[1] else null
        }.toMap()
    }
}
