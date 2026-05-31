package com.gramayatri.ticketmachine.data.model

/**
 * Mirrors com.gramayatri.data.model.LiveBusLocation in the main app.
 * The Firebase field structure must match exactly so the passenger
 * app can read it correctly.
 */
data class LiveBusLocation(
    val routeId: String = "",
    val lat: Double = 0.0,
    val lng: Double = 0.0,
    val speed: Float = 0f,
    val bearing: Float = 0f,
    val accuracy: Float = 0f,
    val timestamp: Long = 0L,
    val reporterName: String = "",
    val driverName: String = "",
    val driverId: String = "",
    val isActive: Boolean = false,
    val tripId: String = "",
    val source: LocationSource = LocationSource.PASSENGER
)

enum class LocationSource {
    PASSENGER,
    DRIVER,
    TICKET_MACHINE
}

fun LiveBusLocation.toMap(): Map<String, Any> = mapOf(
    "routeId" to routeId,
    "lat" to lat,
    "lng" to lng,
    "speed" to speed,
    "bearing" to bearing,
    "accuracy" to accuracy,
    "timestamp" to timestamp,
    "reporterName" to reporterName,
    "driverName" to driverName,
    "driverId" to driverId,
    "isActive" to isActive,
    "tripId" to tripId,
    "source" to source.name
)
