package com.gramayatri.ticketmachine.data.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.PowerManager
import com.gramayatri.ticketmachine.data.location.BusTrackingService
import com.gramayatri.ticketmachine.data.model.LocationSource
import com.gramayatri.ticketmachine.data.model.TicketMachineConfig
import com.gramayatri.ticketmachine.data.model.TimeUtils

/**
 * Auto-starts the ticketing-machine GPS broadcast on device boot.
 *
 * Reads stored [TicketMachineConfig] from SharedPreferences. If auto-start
 * is enabled and the route ID has been configured, it starts
 * [BusTrackingService] with source TICKET_MACHINE so that verified GPS data
 * flows to Firebase without any manual interaction.
 *
 * A new trip ID and verification token are generated on each boot so
 * that driver-verification sessions are always available.
 */
class TicketMachineBootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED &&
            intent.action != Intent.ACTION_LOCKED_BOOT_COMPLETED
        ) return

        val config = TicketMachineConfig.load(context)
        if (!config.hasCompletedSetup || config.routeId.isBlank()) return
        if (!config.isAutoStartEnabled) return

        val wakeLock = (context.getSystemService(Context.POWER_SERVICE) as PowerManager)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "gramayatri:tm-boot")
            .apply { acquire(10_000L) }

        try {
            val tripId = TimeUtils.generateDateBasedTripId(config.routeId)
            val verificationToken = generateVerificationToken()

            val serviceIntent = Intent(context, BusTrackingService::class.java).apply {
                action = BusTrackingService.ACTION_START
                putExtra(BusTrackingService.EXTRA_ROUTE_ID, config.routeId)
                putExtra(BusTrackingService.EXTRA_USER_NAME, config.machineId)
                putExtra(BusTrackingService.EXTRA_DRIVER_NAME, config.machineId)
                putExtra(BusTrackingService.EXTRA_DRIVER_ID, config.machineId)
                putExtra(BusTrackingService.EXTRA_TRIP_ID, tripId)
                putExtra(BusTrackingService.EXTRA_VERIFICATION_TOKEN, verificationToken)
                putExtra(BusTrackingService.EXTRA_SOURCE, LocationSource.TICKET_MACHINE.name)
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(serviceIntent)
            } else {
                context.startService(serviceIntent)
            }
        } catch (_: Exception) {
            // Boot-time startup can fail if the device isn't fully ready;
            // the operator can open the app manually.
        } finally {
            if (wakeLock.isHeld) {
                wakeLock.release()
            }
        }
    }

    private fun generateVerificationToken(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return (1..10).map { alphabet.random() }.joinToString("")
    }
}
