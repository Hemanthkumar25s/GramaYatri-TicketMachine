package com.gramayatri.ticketmachine.data.location

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.location.Location
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.gramayatri.ticketmachine.data.model.LiveBusLocation
import com.gramayatri.ticketmachine.data.model.LocationSource
import com.gramayatri.ticketmachine.data.model.TicketMachineConfig
import com.gramayatri.ticketmachine.data.model.TicketMachineSession
import com.gramayatri.ticketmachine.data.repository.FirebaseRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Foreground service that broadcasts ticketing-machine GPS to Firebase.
 *
 * No Hilt — the [FirebaseRepository] is created directly.
 * Extras are passed via the start Intent (same contract as
 * the main app's BusTrackingService).
 */
class BusTrackingService : Service() {

    private val firebaseRepository = FirebaseRepository()
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var locationCallback: LocationCallback

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mainHandler = Handler(Looper.getMainLooper())

    private var routeId: String? = null
    private var userName: String? = null
    private var driverName: String? = null
    private var driverId: String? = null
    private var tripId: String? = null
    private var verificationToken: String? = null
    private var source: LocationSource = LocationSource.PASSENGER
    private var isDemoMode: Boolean = false

    // Demo location simulation
    private val demoBaseLat = 12.9716
    private val demoBaseLng = 77.5946
    private var demoStep = 0
    private val demoLocationUpdater = object : Runnable {
        override fun run() {
            if (!isDemoMode) return
            val simulatedLat = demoBaseLat + (demoStep % 100) * 0.0005
            val simulatedLng = demoBaseLng + (demoStep % 100) * 0.0005
            demoStep++

            val location = Location("demo").apply {
                latitude = simulatedLat
                longitude = simulatedLng
                speed = 5f
                bearing = (demoStep * 3.6f) % 360
                accuracy = 8f
                time = System.currentTimeMillis()
            }
            updateFirebaseLocation(location)
            if (isDemoMode) {
                mainHandler.postDelayed(this, 3000L)
            }
        }
    }

    companion object {
        const val CHANNEL_ID = "bus_tracking_channel"
        const val NOTIFICATION_ID = 1001
        const val ACTION_START = "ACTION_START"
        const val ACTION_STOP = "ACTION_STOP"
        const val EXTRA_ROUTE_ID = "EXTRA_ROUTE_ID"
        const val EXTRA_USER_NAME = "EXTRA_USER_NAME"
        const val EXTRA_DRIVER_NAME = "EXTRA_DRIVER_NAME"
        const val EXTRA_DRIVER_ID = "EXTRA_DRIVER_ID"
        const val EXTRA_TRIP_ID = "EXTRA_TRIP_ID"
        const val EXTRA_SOURCE = "EXTRA_SOURCE"
        const val EXTRA_VERIFICATION_TOKEN = "EXTRA_VERIFICATION_TOKEN"
        const val EXTRA_DEMO_MODE = "EXTRA_DEMO_MODE"
        private const val TICKET_MACHINE_TOKEN_TTL_MS = 10 * 60 * 1000L
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        locationCallback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                if (isDemoMode) return // Don't use real GPS in demo mode
                result.lastLocation?.let { location ->
                    updateFirebaseLocation(location)
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                routeId = intent.getStringExtra(EXTRA_ROUTE_ID)
                userName = intent.getStringExtra(EXTRA_USER_NAME)
                driverName = intent.getStringExtra(EXTRA_DRIVER_NAME)
                driverId = intent.getStringExtra(EXTRA_DRIVER_ID)
                tripId = intent.getStringExtra(EXTRA_TRIP_ID)
                verificationToken = intent.getStringExtra(EXTRA_VERIFICATION_TOKEN)
                source = parseLocationSource(intent.getStringExtra(EXTRA_SOURCE))
                isDemoMode = intent.getBooleanExtra(EXTRA_DEMO_MODE, false)
                startForegroundService()
                if (isDemoMode) {
                    startDemoLocationUpdates()
                } else {
                    startLocationUpdates()
                }
            }
            ACTION_STOP -> {
                stopBroadcasting()
            }
        }
        return START_NOT_STICKY
    }

    private fun startForegroundService() {
        val stopIntent = Intent(this, BusTrackingService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPendingIntent = PendingIntent.getService(
            this, 0, stopIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Broadcasting Bus Location")
            .setContentText(notificationText())
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setOngoing(true)
            .addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                "Stop Broadcasting",
                stopPendingIntent
            )
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()

        startForeground(NOTIFICATION_ID, notification)
    }

    private fun startLocationUpdates() {
        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 15000)
            .setMinUpdateIntervalMillis(10000)
            .build()

        try {
            fusedLocationClient.requestLocationUpdates(
                request,
                locationCallback,
                Looper.getMainLooper()
            )
        } catch (_: SecurityException) {
            stopSelf()
        }
    }

    private fun startDemoLocationUpdates() {
        demoStep = 0
        // Start demo location simulation (self-scheduling via demoLocationUpdater)
        mainHandler.postDelayed(demoLocationUpdater, 1000L)
    }

    private fun updateFirebaseLocation(location: Location) {
        val rid = routeId ?: return
        val liveLocation = LiveBusLocation(
            routeId = rid,
            lat = location.latitude,
            lng = location.longitude,
            speed = location.speed,
            bearing = location.bearing,
            accuracy = location.accuracy,
            timestamp = System.currentTimeMillis(),
            reporterName = userName ?: driverName ?: "Ticket Machine",
            driverName = driverName.orEmpty(),
            driverId = driverId.orEmpty(),
            isActive = true,
            tripId = tripId.orEmpty(),
            source = source
        )

        serviceScope.launch {
            firebaseRepository.updateLiveLocation(liveLocation)
            publishTicketMachineSessionIfNeeded(location)
        }
    }

    private suspend fun publishTicketMachineSessionIfNeeded(location: Location) {
        if (source != LocationSource.TICKET_MACHINE) return
        val rid = routeId ?: return
        val tid = tripId ?: return
        val token = verificationToken ?: return
        val machineId = driverId ?: driverName ?: "ticket-machine"
        val now = System.currentTimeMillis()

        firebaseRepository.publishTicketMachineSession(
            TicketMachineSession(
                routeId = rid,
                tripId = tid,
                machineId = machineId,
                verificationToken = token,
                qrPayload = buildQrPayload(rid, tid, machineId, token),
                lat = location.latitude,
                lng = location.longitude,
                createdAt = now,
                expiresAt = now + TICKET_MACHINE_TOKEN_TTL_MS,
                isActive = true
            )
        )
    }

    private fun buildQrPayload(
        routeId: String,
        tripId: String,
        machineId: String,
        token: String
    ): String {
        return "gramayatri://driver-verify?routeId=$routeId&tripId=$tripId&machineId=$machineId&token=$token"
    }

    private fun stopBroadcasting() {
        isDemoMode = false
        val rid = routeId
        if (rid == null) {
            stopSelf()
            return
        }
        val tid = tripId
        serviceScope.launch {
            firebaseRepository.deactivateLiveLocation(rid, source)
            if (tid != null) {
                firebaseRepository.deactivateTicketMachineSession(tid)
            }
            withContext(Dispatchers.Main) {
                stopSelf()
            }
        }
    }

    private fun notificationText(): String {
        val mode = if (isDemoMode) " [DEMO]" else ""
        return when (source) {
            LocationSource.DRIVER -> "Driver mode is sharing verified GPS for this bus.$mode"
            LocationSource.TICKET_MACHINE -> "Ticket machine GPS is sharing verified live bus data.$mode"
            LocationSource.PASSENGER -> "You are helping others track this bus. Thank you!$mode"
        }
    }

    private fun parseLocationSource(value: String?): LocationSource {
        return runCatching {
            LocationSource.valueOf(value ?: LocationSource.PASSENGER.name)
        }.getOrDefault(LocationSource.PASSENGER)
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Bus Tracking",
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        isDemoMode = false
        mainHandler.removeCallbacks(demoLocationUpdater)
        fusedLocationClient.removeLocationUpdates(locationCallback)
        serviceScope.cancel()
    }
}
