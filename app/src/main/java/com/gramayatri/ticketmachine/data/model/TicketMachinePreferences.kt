package com.gramayatri.ticketmachine.data.model

import android.content.Context
import android.provider.Settings

/**
 * Persistent storage for ticket machine configuration.
 * Used by both TicketMachineActivity and TicketMachineBootReceiver to
 * auto-start GPS broadcasting without manual intervention.
 */
data class TicketMachineConfig(
    val routeId: String = "",
    val machineId: String = "",
    val isAutoStartEnabled: Boolean = true,
    val isDemoMode: Boolean = false,
    val hasCompletedSetup: Boolean = false
) {
    companion object {
        private const val PREFS_NAME = "ticket_machine_prefs"
        private const val KEY_ROUTE_ID = "route_id"
        private const val KEY_MACHINE_ID = "machine_id"
        private const val KEY_AUTO_START = "auto_start"
        private const val KEY_DEMO_MODE = "demo_mode"
        private const val KEY_SETUP_DONE = "setup_done"

        fun load(context: Context): TicketMachineConfig {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            return TicketMachineConfig(
                routeId = prefs.getString(KEY_ROUTE_ID, "") ?: "",
                machineId = prefs.getString(KEY_MACHINE_ID, "") ?: defaultMachineId(context),
                isAutoStartEnabled = prefs.getBoolean(KEY_AUTO_START, true),
                isDemoMode = prefs.getBoolean(KEY_DEMO_MODE, false),
                hasCompletedSetup = prefs.getBoolean(KEY_SETUP_DONE, false)
            )
        }

        fun save(context: Context, config: TicketMachineConfig) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_ROUTE_ID, config.routeId)
                .putString(KEY_MACHINE_ID, config.machineId)
                .putBoolean(KEY_AUTO_START, config.isAutoStartEnabled)
                .putBoolean(KEY_DEMO_MODE, config.isDemoMode)
                .putBoolean(KEY_SETUP_DONE, config.hasCompletedSetup)
                .apply()
        }

        fun defaultMachineId(context: Context): String {
            val androidId = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ANDROID_ID
            )
            return "ETM-${(androidId ?: "000000").takeLast(6)}"
        }
    }
}
