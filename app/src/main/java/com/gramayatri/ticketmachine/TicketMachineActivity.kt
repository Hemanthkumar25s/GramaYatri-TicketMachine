package com.gramayatri.ticketmachine

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import com.gramayatri.ticketmachine.data.location.BusTrackingService
import com.gramayatri.ticketmachine.data.model.LocationSource
import com.gramayatri.ticketmachine.data.model.TicketMachineConfig
import com.gramayatri.ticketmachine.data.model.TimeUtils

/**
 * Main Activity for the standalone ticketing-machine APK.
 *
 * Behaviour:
 *  1. FIRST LAUNCH — shows a setup form (Route ID, Machine ID, Auto-start, Demo Mode toggles).
 *     On "Save & Start" it stores config and begins GPS broadcast.
 *  2. SUBSEQUENT LAUNCHES — auto-starts GPS immediately using stored config.
 *  3. BOOT — [TicketMachineBootReceiver] auto-starts the service without UI.
 *
 * Features:
 *  - "Show Driver QR" button: generates a QR code from the trip payload for driver app to scan
 *  - Demo Mode: simulates GPS location for testing without real GPS
 */
class TicketMachineActivity : Activity() {

    // ─── UI ───────────────────────────────────────────────────────────────
    private lateinit var statusText: TextView
    private lateinit var tripIdText: TextView
    private lateinit var qrPayloadText: TextView
    private lateinit var routeInput: EditText
    private lateinit var machineInput: EditText
    private lateinit var autoStartSwitch: Switch
    private lateinit var demoSide: Switch
    private lateinit var setupContent: LinearLayout
    private lateinit var dashboardContent: LinearLayout
    private lateinit var showQrButton: Button

    private var isBroadcasting = false
    private var currentQrPayload: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val config = TicketMachineConfig.load(this)
        showDashboard(config)

        if (config.hasCompletedSetup && config.routeId.isNotBlank() && config.isAutoStartEnabled) {
            routeInput.setText(config.routeId)
            machineInput.setText(config.machineId)
            autoStartSwitch.isChecked = config.isAutoStartEnabled
            demoSide.isChecked = config.isDemoMode
            startBroadcast()
        }
    }

    // ═════════════════════════════════════════════════════════════════════
    //  UI
    // ═════════════════════════════════════════════════════════════════════

    private fun showDashboard(config: TicketMachineConfig) {
        val lpMM = LinearLayout.LayoutParams.MATCH_PARENT
        val lpWC = LinearLayout.LayoutParams.WRAP_CONTENT

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 36, 32, 32)
            setBackgroundColor(Color.rgb(11, 26, 43))
        }

        // ── Header ────────────────────────────────────────────────────
        root.addView(TextView(this).apply {
            text = "Grama-Yatri Ticket Machine"
            textSize = 26f
            setTextColor(Color.WHITE)
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        })
        root.addView(TextView(this).apply {
            text = "Auto-boot verified GPS broadcaster"
            textSize = 14f
            setTextColor(Color.argb(220, 255, 255, 255))
            setPadding(0, 8, 0, 24)
        })

        // ── Status ─────────────────────────────────────────────────────
        statusText = TextView(this).apply {
            text = "○ GPS broadcast is stopped"
            textSize = 20f
            setTextColor(Color.rgb(255, 214, 102))
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            setPadding(0, 0, 0, 8)
        }
        root.addView(statusText)

        tripIdText = TextView(this).apply {
            textSize = 13f
            setTextColor(Color.argb(200, 255, 255, 255))
            setPadding(0, 0, 0, 4)
        }
        root.addView(tripIdText)

        qrPayloadText = TextView(this).apply {
            text = "Waiting for GPS..."
            textSize = 13f
            setTextColor(Color.argb(180, 255, 255, 255))
            setPadding(0, 0, 0, 24)
        }
        root.addView(qrPayloadText)

        // ── Setup form ─────────────────────────────────────────────────
        setupContent = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        setupContent.addView(sectionLabel("Machine Configuration"))

        routeInput = inputField("Route ID (e.g. KSRTC-123)", lpMM, lpWC)
        machineInput = inputField("Machine ID", lpMM, lpWC).apply { setText(config.machineId) }
        setupContent.addView(routeInput)
        setupContent.addView(machineInput)

        // Auto-start toggle
        val autoStartRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 4, 0, 16)
        }
        autoStartRow.addView(TextView(this).apply {
            text = "Auto-start on boot"
            textSize = 16f
            setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(0, lpWC, 1f)
        })
        autoStartSwitch = Switch(this).apply {
            isChecked = config.isAutoStartEnabled
            setTextColor(Color.WHITE)
        }
        autoStartRow.addView(autoStartSwitch)
        setupContent.addView(autoStartRow)

        // Demo mode toggle
        val demoRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 4, 0, 16)
        }
        demoRow.addView(TextView(this).apply {
            text = "Demo Mode (simulated GPS)"
            textSize = 16f
            setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(0, lpWC, 1f)
        })
        demoSide = Switch(this).apply {
            isChecked = config.isDemoMode
            setTextColor(Color.WHITE)
        }
        demoRow.addView(demoSide)
        setupContent.addView(demoRow)

        root.addView(setupContent)

        // ── Dashboard ──────────────────────────────────────────────────
        dashboardContent = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        dashboardContent.addView(sectionLabel("Trip Dashboard"))

        dashboardContent.addView(Button(this).apply {
            text = "Change Route / Settings"
            setTextColor(Color.argb(200, 255, 255, 255))
            setBackgroundColor(Color.rgb(33, 55, 77))
            textSize = 13f
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(lpMM, 48).apply { bottomMargin = 16 }
            setOnClickListener {
                stopBroadcast()
                dashboardContent.visibility = View.GONE
                setupContent.visibility = View.VISIBLE
                showQrButton.visibility = View.GONE
            }
        })

        // Show Driver QR button
        showQrButton = Button(this).apply {
            text = "SHOW DRIVER QR"
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.rgb(255, 111, 0))
            textSize = 14f
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(lpMM, 56).apply { bottomMargin = 16 }
            visibility = View.GONE // Hidden until broadcast starts
            setOnClickListener { showQrCodeDialog() }
        }
        dashboardContent.addView(showQrButton)

        // Button row
        val btnRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(lpMM, lpWC)
        }
        btnRow.addView(actionButton("START GPS", Color.rgb(24, 128, 76)).apply {
            layoutParams = LinearLayout.LayoutParams(0, 72, 1f).apply { rightMargin = 8 }
            setOnClickListener { startBroadcast() }
        })
        btnRow.addView(actionButton("STOP", Color.rgb(190, 46, 46)).apply {
            layoutParams = LinearLayout.LayoutParams(0, 72, 1f).apply { leftMargin = 8 }
            setOnClickListener { stopBroadcast() }
        })
        dashboardContent.addView(btnRow)
        root.addView(dashboardContent)

        // ── Footer ─────────────────────────────────────────────────────
        root.addView(TextView(this).apply {
            text = "Primary source of truth — overrides driver / passenger data"
            textSize = 11f
            setTextColor(Color.argb(120, 255, 255, 255))
            gravity = Gravity.CENTER
            setPadding(0, 24, 0, 8)
        })

        val scroll = ScrollView(this).apply { addView(root) }
        setContentView(scroll)

        val isConfigured = config.hasCompletedSetup && config.routeId.isNotBlank()
        setupContent.visibility = if (isConfigured) View.GONE else View.VISIBLE
        dashboardContent.visibility = if (isConfigured) View.VISIBLE else View.GONE
    }

    // ── QR Code Dialog ────────────────────────────────────────────────────

    private fun showQrCodeDialog() {
        if (currentQrPayload.isBlank()) {
            Toast.makeText(this, "Start GPS broadcast first to generate QR", Toast.LENGTH_SHORT).show()
            return
        }

        try {
            val writer = QRCodeWriter()
            val bitMatrix = writer.encode(currentQrPayload, BarcodeFormat.QR_CODE, 512, 512)
            val bitmap = Bitmap.createBitmap(512, 512, Bitmap.Config.RGB_565)
            for (x in 0 until 512) {
                for (y in 0 until 512) {
                    bitmap.setPixel(x, y, if (bitMatrix[x, y]) Color.BLACK else Color.WHITE)
                }
            }

            val imageView = ImageView(this).apply {
                setImageBitmap(bitmap)
                setPadding(32, 32, 32, 32)
            }

            AlertDialog.Builder(this)
                .setTitle("Driver QR Code")
                .setMessage("Driver app can scan this QR to verify this bus")
                .setView(imageView)
                .setPositiveButton("Close", null)
                .show()
        } catch (e: Exception) {
            Toast.makeText(this, "Failed to generate QR: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    // ── Helpers ─────────────────────────────────────────────────────────

    private fun sectionLabel(text: String) = TextView(this).apply {
        this.text = text
        textSize = 16f
        setTextColor(Color.argb(200, 100, 200, 255))
        typeface = android.graphics.Typeface.DEFAULT_BOLD
        setPadding(0, 16, 0, 12)
    }

    private fun inputField(hintText: String, matchParent: Int, wrapContent: Int): EditText {
        return EditText(this).apply {
            hint = hintText
            setSingleLine(true)
            textSize = 18f
            setTextColor(Color.WHITE)
            setHintTextColor(Color.argb(160, 255, 255, 255))
            setPadding(20, 12, 20, 12)
            layoutParams = LinearLayout.LayoutParams(matchParent, wrapContent).apply {
                bottomMargin = 14
            }
        }
    }

    private fun actionButton(label: String, color: Int): Button {
        return Button(this).apply {
            text = label
            textSize = 16f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setBackgroundColor(color)
        }
    }

    // ═════════════════════════════════════════════════════════════════════
    //  GPS CONTROL
    // ═════════════════════════════════════════════════════════════════════

    private fun startBroadcast() {
        val routeId = routeInput.text.toString().trim()
        if (routeId.isBlank()) {
            statusText.text = "! Enter a Route ID before starting"
            statusText.setTextColor(Color.rgb(255, 69, 58))
            return
        }

        if (!hasLocationPermission() && !demoSide.isChecked) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
                LOCATION_PERMISSION_REQUEST
            )
            return
        }

        val machineId = machineInput.text.toString().trim().ifBlank {
            TicketMachineConfig.load(this).machineId
        }
        val tripId = TimeUtils.generateDateBasedTripId(routeId)
        val verificationToken = generateVerificationToken()
        val qrPayload = buildQrPayload(routeId, tripId, machineId, verificationToken)
        currentQrPayload = qrPayload
        val isDemo = demoSide.isChecked

        // Persist config
        TicketMachineConfig.save(this, TicketMachineConfig(
            routeId = routeId,
            machineId = machineId,
            isAutoStartEnabled = autoStartSwitch.isChecked,
            isDemoMode = isDemo,
            hasCompletedSetup = true
        ))

        // Start foreground service
        val intent = Intent(this, BusTrackingService::class.java).apply {
            action = BusTrackingService.ACTION_START
            putExtra(BusTrackingService.EXTRA_ROUTE_ID, routeId)
            putExtra(BusTrackingService.EXTRA_USER_NAME, machineId)
            putExtra(BusTrackingService.EXTRA_DRIVER_NAME, machineId)
            putExtra(BusTrackingService.EXTRA_DRIVER_ID, machineId)
            putExtra(BusTrackingService.EXTRA_TRIP_ID, tripId)
            putExtra(BusTrackingService.EXTRA_SOURCE, LocationSource.TICKET_MACHINE.name)
            putExtra(BusTrackingService.EXTRA_VERIFICATION_TOKEN, verificationToken)
            putExtra(BusTrackingService.EXTRA_DEMO_MODE, isDemo)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }

        isBroadcasting = true
        val modeText = if (isDemo) " [DEMO]" else ""
        statusText.text = "✓ Verified GPS is LIVE$modeText"
        statusText.setTextColor(Color.rgb(76, 217, 100))
        tripIdText.text = "Trip: $tripId"
        qrPayloadText.text = "Driver QR payload:\n$qrPayload"
        setupContent.visibility = View.GONE
        dashboardContent.visibility = View.VISIBLE
        showQrButton.visibility = View.VISIBLE
    }

    private fun stopBroadcast() {
        startService(Intent(this, BusTrackingService::class.java).apply {
            action = BusTrackingService.ACTION_STOP
        })
        isBroadcasting = false
        currentQrPayload = ""
        statusText.text = "○ GPS broadcast is stopped"
        statusText.setTextColor(Color.rgb(255, 214, 102))
        tripIdText.text = ""
        qrPayloadText.text = "Waiting for GPS..."
        showQrButton.visibility = View.GONE
    }

    // ═════════════════════════════════════════════════════════════════════
    //  PERMISSIONS
    // ═════════════════════════════════════════════════════════════════════

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == LOCATION_PERMISSION_REQUEST) {
            if (grantResults.isNotEmpty() && grantResults.all { it == PackageManager.PERMISSION_GRANTED }) {
                startBroadcast()
            } else {
                statusText.text = "! Location permission required. Grant in Settings > Apps > Grama-Yatri Ticket Machine"
                statusText.setTextColor(Color.rgb(255, 69, 58))
            }
        }
    }

    private fun hasLocationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    }

    // ═════════════════════════════════════════════════════════════════════
    //  HELPERS
    // ═════════════════════════════════════════════════════════════════════

    private fun generateVerificationToken(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return (1..10).map { alphabet.random() }.joinToString("")
    }

    private fun buildQrPayload(routeId: String, tripId: String, machineId: String, token: String): String {
        return "gramayatri://driver-verify?routeId=$routeId&tripId=$tripId&machineId=$machineId&token=$token"
    }

    companion object {
        private const val LOCATION_PERMISSION_REQUEST = 7001
    }
}
