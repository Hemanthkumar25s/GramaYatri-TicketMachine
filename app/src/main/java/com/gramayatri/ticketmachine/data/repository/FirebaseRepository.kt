package com.gramayatri.ticketmachine.data.repository

import com.google.firebase.database.FirebaseDatabase
import com.gramayatri.ticketmachine.data.model.LiveBusLocation
import com.gramayatri.ticketmachine.data.model.LocationSource
import com.gramayatri.ticketmachine.data.model.TicketMachineSession
import com.gramayatri.ticketmachine.data.model.toMap
import kotlinx.coroutines.tasks.await

/**
 * Minimal Firebase repository for the ticketing machine.
 * Only exposes the write operations needed to broadcast
 * verified GPS data and publish ticket-machine sessions
 * (used for driver-location verification).
 *
 * No Hilt — initialized manually by [BusTrackingService].
 */
class FirebaseRepository {

    private val database = FirebaseDatabase.getInstance()
    private val liveLocationsRef get() = database.getReference("live_locations")
    private val ticketMachineSessionsRef get() = database.getReference("ticket_machine_sessions")

    /**
     * Write the current GPS fix to
     *   /live_locations/{routeId}/TICKET_MACHINE
     */
    suspend fun updateLiveLocation(location: LiveBusLocation) {
        try {
            liveLocationsRef
                .child(location.routeId)
                .child(location.source.name)
                .setValue(location.toMap())
                .await()
        } catch (_: Exception) {
            // Non-critical — GPS data will be sent on the next interval
        }
    }

    /**
     * Mark the location as inactive when the broadcast stops.
     */
    suspend fun deactivateLiveLocation(routeId: String, source: LocationSource) {
        try {
            liveLocationsRef.child(routeId).child(source.name).updateChildren(
                mapOf(
                    "isActive" to false,
                    "timestamp" to System.currentTimeMillis()
                )
            ).await()
        } catch (_: Exception) {
            // Non-critical
        }
    }

    /**
     * Publish a ticket-machine session so the backend can verify
     * driver GPS fallback data against this machine's location.
     * Stored at  /ticket_machine_sessions/{tripId}
     */
    suspend fun publishTicketMachineSession(session: TicketMachineSession) {
        try {
            ticketMachineSessionsRef.child(session.tripId).setValue(session.toMap()).await()
        } catch (_: Exception) {
            // Non-critical; GPS broadcast can continue and retry on next update.
        }
    }

    /**
     * Clean up the session when the trip ends.
     */
    suspend fun deactivateTicketMachineSession(tripId: String) {
        try {
            ticketMachineSessionsRef.child(tripId).updateChildren(
                mapOf("isActive" to false)
            ).await()
        } catch (_: Exception) {
            // Non-critical
        }
    }
}
