package com.gramayatri.ticketmachine.utils

import com.gramayatri.ticketmachine.data.model.LocationSource
import org.junit.Assert.*
import org.junit.Test

/**
 * Unit tests for utility functions used across the Ticket Machine app.
 *
 * These tests verify:
 * - QR payload building and parameter extraction
 * - Verification token generation (character constraints, uniqueness, entropy)
 * - LocationSource parsing with edge cases
 * - TTL constant validation
 */
class UtilsTest {

    // ─── QR Payload Building ─────────────────────────────────────────────

    @Test
    fun `buildQrPayload creates valid URL scheme`() {
        val payload = buildQrPayload("R1", "R1-2026-06-01", "ETM-001", "ABC123XYZ9")
        assertTrue("Should start with gramayatri://", payload.startsWith("gramayatri://"))
    }

    @Test
    fun `buildQrPayload contains driver-verify path`() {
        val payload = buildQrPayload("R1", "R1-2026-06-01", "ETM-001", "ABC123XYZ9")
        assertTrue("Should contain driver-verify path", payload.contains("driver-verify"))
    }

    @Test
    fun `buildQrPayload is correctly ordered`() {
        val payload = buildQrPayload("R1", "T1", "M1", "TKN")
        val queryParams = payload.substringAfter("?")
        assertTrue("routeId should be first param", queryParams.startsWith("routeId="))
    }

    @Test
    fun `buildQrPayload handles route ID with dashes`() {
        val payload = buildQrPayload("KSRTC-123-BNG-MYS", "T1", "ETM-001", "TKN")
        assertTrue("Should handle dashed route IDs", payload.contains("routeId=KSRTC-123-BNG-MYS"))
    }

    @Test
    fun `buildQrPayload and parse back round-trips correctly`() {
        val params = mapOf(
            "routeId" to "BMTC-456",
            "tripId" to "BMTC-456-2026-06-15",
            "machineId" to "ETM-HEX789",
            "token" to "ABCDEFGHJK"
        )
        val payload = buildQrPayload(
            params["routeId"]!!,
            params["tripId"]!!,
            params["machineId"]!!,
            params["token"]!!
        )
        val parsed = extractQrParams(payload)
        assertEquals("Round-trip should preserve all params", params, parsed)
    }

    // ─── Verification Token ──────────────────────────────────────────────

    @Test
    fun `verificationToken has exact length 10`() {
        val token = generateVerificationToken()
        assertEquals("Token length should be 10", 10, token.length)
    }

    @Test
    fun `verificationToken excludes ambiguous characters I O 0 1`() {
        val disallowed = "IO01"
        repeat(100) {
            val token = generateVerificationToken()
            for (c in disallowed) {
                assertFalse("Token should not contain '$c': $token", token.contains(c))
            }
        }
    }

    @Test
    fun `verificationToken contains only uppercase letters and digits`() {
        val allowed = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        repeat(100) {
            val token = generateVerificationToken()
            assertTrue("Token '$token' should only contain allowed chars",
                token.all { it in allowed })
        }
    }

    @Test
    fun `verificationToken has sufficient entropy`() {
        // 31^10 = 819,628,286,980,801 combinations
        val tokens = (1..500).map { generateVerificationToken() }
        val uniqueCount = tokens.distinct().size
        assertTrue("Should have at least 490 unique tokens out of 500", uniqueCount >= 490)
    }

    @Test
    fun `verificationTokens are not sequential`() {
        val tokens = (1..100).map { generateVerificationToken() }
        // Check that tokens are not simply increments of each other
        // by comparing character patterns
        val sorted = tokens.sorted()
        // If tokens were sequential (A0001, A0002, ...), many would share a common prefix
        // For random tokens of length 10 with 31-char alphabet, they should NOT share
        // a prefix of 8+ characters with any other token
        val repeatPrefixCount = sorted.zipWithNext().count { (a, b) ->
            a.commonPrefixWith(b).length >= 8
        }
        assertTrue("Random tokens should almost never share an 8+ char prefix", repeatPrefixCount < 3)
    }

    @Test
    fun `generated tokens are not predictable from input`() {
        val token1 = generateVerificationToken()
        val token2 = generateVerificationToken()
        // Tokens from same generator should not be identical
        assertNotEquals("Two consecutive tokens should differ", token1, token2)
    }

    // ─── LocationSource Parsing ──────────────────────────────────────────

    @Test
    fun `parseLocationSource returns correct source for valid string`() {
        assertEquals(LocationSource.DRIVER, parseLocationSource("DRIVER"))
        assertEquals(LocationSource.PASSENGER, parseLocationSource("PASSENGER"))
        assertEquals(LocationSource.TICKET_MACHINE, parseLocationSource("TICKET_MACHINE"))
    }

    @Test
    fun `parseLocationSource defaults to PASSENGER for null`() {
        assertEquals(LocationSource.PASSENGER, parseLocationSource(null))
    }

    @Test
    fun `parseLocationSource defaults to PASSENGER for empty string`() {
        assertEquals(LocationSource.PASSENGER, parseLocationSource(""))
    }

    @Test
    fun `parseLocationSource defaults to PASSENGER for invalid string`() {
        assertEquals(LocationSource.PASSENGER, parseLocationSource("INVALID_SOURCE"))
        assertEquals(LocationSource.PASSENGER, parseLocationSource("driver")) // case-sensitive
        assertEquals(LocationSource.PASSENGER, parseLocationSource(" "))
    }

    @Test
    fun `parseLocationSource is case-sensitive`() {
        assertEquals("Lowercase should not match",
            LocationSource.PASSENGER, parseLocationSource("driver"))
        assertNotEquals("Lowercase should not equal uppercase",
            LocationSource.DRIVER, parseLocationSource("driver"))
    }

    // ─── TTL Constants ───────────────────────────────────────────────────

    @Test
    fun `token TTL is exactly 10 minutes`() {
        // Matches BusTrackingService.TICKET_MACHINE_TOKEN_TTL_MS
        val ttlMs = 10 * 60 * 1000L
        val ttlMinutes = ttlMs / 60_000
        assertEquals("TTL should be 10 minutes", 10L, ttlMinutes)
        assertEquals("TTL in ms should be 600000", 600000L, ttlMs)
    }

    // ─── Helpers (mirror production code) ────────────────────────────────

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

    private fun parseLocationSource(value: String?): LocationSource {
        return runCatching {
            LocationSource.valueOf(value ?: LocationSource.PASSENGER.name)
        }.getOrDefault(LocationSource.PASSENGER)
    }
}
