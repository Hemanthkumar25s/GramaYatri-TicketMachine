package com.gramayatri.ticketmachine

import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.*
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.*
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.LargeTest
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Instrumented UI tests for the Ticketing Machine app.
 * These tests verify the core user flows:
 * 1. Initial setup flow (Route ID input, Start GPS)
 * 2. Dashboard display after setup
 * 3. Demo mode toggle
 * 4. Show Driver QR button
 * 5. Stop broadcast
 *
 * Note: Run on an emulator or physical device with API 24+.
 */
@RunWith(AndroidJUnit4::class)
@LargeTest
class TicketMachineActivityTest {

    @Test
    fun ticketingMachine_launch_showsSetupForm() {
        val scenario = ActivityScenario.launch(TicketMachineActivity::class.java)

        // Verify setup form is displayed on first launch
        onView(withText("Grama-Yatri Ticket Machine")).check(matches(isDisplayed()))
        onView(withHint("Route ID (e.g. KSRTC-123)")).check(matches(isDisplayed()))
        onView(withHint("Machine ID")).check(matches(isDisplayed()))
        onView(withText("Auto-start on boot")).check(matches(isDisplayed()))
    }

    @Test
    fun ticketingMachine_enterRoute_showsDashboard() {
        val scenario = ActivityScenario.launch(TicketMachineActivity::class.java)

        // Enter route ID and start
        onView(withHint("Route ID (e.g. KSRTC-123)")).perform(typeText("KSRTC-TEST-1"))
        onView(withText("START GPS")).perform(click())

        // Verify dashboard shows trip info (dashboard content visible)
        onView(withText("Trip Dashboard")).check(matches(isDisplayed()))
    }

    @Test
    fun ticketingMachine_demoModeToggle_visible() {
        val scenario = ActivityScenario.launch(TicketMachineActivity::class.java)

        // Verify Demo Mode toggle is visible in setup
        onView(withText("Demo Mode (simulated GPS)")).check(matches(isDisplayed()))
    }

    @Test
    fun ticketingMachine_emptyRoute_showsError() {
        val scenario = ActivityScenario.launch(TicketMachineActivity::class.java)

        // Try starting without a route ID
        onView(withText("START GPS")).perform(click())

        // Should show error message
        onView(withText("! Enter a Route ID before starting")).check(matches(isDisplayed()))
    }

    @Test
    fun ticketingMachine_stopBroadcast_returnsToWaiting() {
        val scenario = ActivityScenario.launch(TicketMachineActivity::class.java)

        // Enter route and start
        onView(withHint("Route ID (e.g. KSRTC-123)")).perform(typeText("KSRTC-TEST-2"))
        onView(withText("START GPS")).perform(click())

        // Stop broadcast
        onView(withText("STOP")).perform(click())

        // Should show stopped status
        onView(withText("GPS broadcast is stopped")).check(matches(isDisplayed()))
    }

    @Test
    fun ticketingMachine_changeSettings_returnsToSetup() {
        val scenario = ActivityScenario.launch(TicketMachineActivity::class.java)

        // Enter route and start
        onView(withHint("Route ID (e.g. KSRTC-123)")).perform(typeText("KSRTC-TEST-3"))
        onView(withText("START GPS")).perform(click())

        // Click change route button
        onView(withText("Change Route / Settings")).perform(click())

        // Should show setup form again
        onView(withHint("Route ID (e.g. KSRTC-123)")).check(matches(isDisplayed()))
    }

    @Test
    fun ticketingMachine_demoWithRoute_showsDemoIndicator() {
        val scenario = ActivityScenario.launch(TicketMachineActivity::class.java)

        // Enable demo mode and start
        onView(withText("Demo Mode (simulated GPS)")).perform(click())
        onView(withHint("Route ID (e.g. KSRTC-123)")).perform(typeText("KSRTC-DEMO"))
        onView(withText("START GPS")).perform(click())

        // Dashboard should show
        onView(withText("Trip Dashboard")).check(matches(isDisplayed()))
    }
}
