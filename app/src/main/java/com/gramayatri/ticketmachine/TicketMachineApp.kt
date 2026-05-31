package com.gramayatri.ticketmachine

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class TicketMachineApp : Application() {

    private val backgroundScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()

        // Initialize anonymous Firebase Auth for database security rules
        backgroundScope.launch {
            try {
                FirebaseAuth.getInstance().signInAnonymously()
                    .addOnCompleteListener { task ->
                        if (task.isSuccessful) {
                            Log.d(TAG, "Anonymous auth successful")
                        } else {
                            Log.w(TAG, "Anonymous auth failed", task.exception)
                        }
                    }
            } catch (e: Exception) {
                Log.w(TAG, "Auth init failed", e)
            }
        }
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Bus GPS Broadcast",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows when the ticketing machine is broadcasting GPS"
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    companion object {
        private const val TAG = "TicketMachineApp"
        const val CHANNEL_ID = "bus_tracking_channel"
    }
}
