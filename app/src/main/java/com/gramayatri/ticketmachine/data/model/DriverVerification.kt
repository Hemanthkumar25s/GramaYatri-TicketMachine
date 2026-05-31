package com.gramayatri.ticketmachine.data.model

/**
 * Mirrors com.gramayatri.data.model.TicketMachineSession in the main app.
 * The Firebase field structure must match so the backend can read these sessions
 * for driver-location verification.
 */
data class TicketMachineSession(
    val routeId: String = "",
    val tripId: String = "",
    val machineId: String = "",
    val verificationToken: String = "",
    val qrPayload: String = "",
    val lat: Double = 0.0,
    val lng: Double = 0.0,
    val createdAt: Long = 0L,
    val expiresAt: Long = 0L,
    val isActive: Boolean = true
)

data class DriverVerification(
    val routeId: String = "",
    val tripId: String = "",
    val driverId: String = "",
    val machineId: String = "",
    val status: VerificationStatus = VerificationStatus.PENDING,
    val distanceFromMachineMeters: Double = 0.0,
    val verifiedAt: Long = 0L,
    val expiresAt: Long = 0L,
    val reason: String = ""
)

enum class VerificationStatus {
    PENDING,
    VERIFIED,
    REJECTED,
    EXPIRED
}

fun TicketMachineSession.toMap(): Map<String, Any> = mapOf(
    "routeId" to routeId,
    "tripId" to tripId,
    "machineId" to machineId,
    "verificationToken" to verificationToken,
    "qrPayload" to qrPayload,
    "lat" to lat,
    "lng" to lng,
    "createdAt" to createdAt,
    "expiresAt" to expiresAt,
    "isActive" to isActive
)
