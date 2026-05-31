package com.gramayatri.ticketmachine.data.model

import java.text.SimpleDateFormat
import java.util.*

/**
 * Utility functions shared across the ticketing machine app.
 */
object TimeUtils {

    /**
     * Generates a date-based trip ID so that a fresh QR code is produced
     * for each route on every new day.
     *
     * Format: "{routeId}-2026-05-28"
     */
    fun generateDateBasedTripId(routeId: String): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        return "${routeId}-${sdf.format(Date())}"
    }
}
