package com.gramayatri.ticketmachine.data.model

import org.junit.Assert.*
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.*

/**
 * Comprehensive unit tests for TimeUtils.
 *
 * These tests run on the JVM and verify:
 * - Trip ID format and date correctness
 * - Edge cases with various route ID formats
 * - Consistency across multiple calls
 * - Date boundary behavior
 */
class TimeUtilsTest {

    @Test
    fun `generateDateBasedTripId has correct structure`() {
        val routeId = "KSRTC-123"
        val tripId = TimeUtils.generateDateBasedTripId(routeId)
        val parts = tripId.split("-")
        assertTrue("Trip ID should have at least 4 parts (route + YYYY + MM + DD)", parts.size >= 4)
        assertEquals("First part should be routeId prefix", "KSRTC", parts[0])
    }

    @Test
    fun `generateDateBasedTripId produces valid date`() {
        val tripId = TimeUtils.generateDateBasedTripId("TEST")
        val dateStr = tripId.removePrefix("TEST-")
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        sdf.isLenient = false
        val date = sdf.parse(dateStr)
        assertNotNull("Date portion should be valid", date)
    }

    @Test
    fun `generateDateBasedTripId uses today's date`() {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val tripId = TimeUtils.generateDateBasedTripId("ROUTE")
        assertEquals("Should end with today's date", "ROUTE-$today", tripId)
    }

    @Test
    fun `multiple calls on same route produce same date`() {
        val id1 = TimeUtils.generateDateBasedTripId("SAME")
        val id2 = TimeUtils.generateDateBasedTripId("SAME")
        assertEquals("Same route on same day should produce same trip ID", id1, id2)
    }

    @Test
    fun `generateDateBasedTripId handles route with special characters`() {
        val routeId = "ROUTE_123_ABC"
        val tripId = TimeUtils.generateDateBasedTripId(routeId)
        assertTrue("Should start with route ID", tripId.startsWith(routeId))
    }

    @Test
    fun `generateDateBasedTripId handles single character route`() {
        val routeId = "A"
        val tripId = TimeUtils.generateDateBasedTripId(routeId)
        assertTrue("Should start with 'A'", tripId.startsWith("A-"))
    }

    @Test
    fun `generateDateBasedTripId handles long route ID`() {
        val routeId = "KSRTC-KALASAPALYA-MAJESTIC-101"
        val tripId = TimeUtils.generateDateBasedTripId(routeId)
        assertTrue("Should start with long route ID", tripId.startsWith(routeId))
    }

    @Test
    fun `generateDateBasedTripId year is current year`() {
        val currentYear = Calendar.getInstance().get(Calendar.YEAR).toString()
        val tripId = TimeUtils.generateDateBasedTripId("TEST")
        assertTrue("Trip ID should contain current year", tripId.contains("-$currentYear-"))
    }

    @Test
    fun `generateDateBasedTripId date format uses leading zeros`() {
        val tripId = TimeUtils.generateDateBasedTripId("TEST")
        val datePart = tripId.removePrefix("TEST-")
        // Format: YYYY-MM-DD → month and day should be 2 digits
        val parts = datePart.split("-")
        assertEquals("Month should be 2 digits", 2, parts[1].length)
        assertEquals("Day should be 2 digits", 2, parts[2].length)
    }
}
