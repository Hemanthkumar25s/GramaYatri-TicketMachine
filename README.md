# 🎫 GramaYatri Ticket Machine — Verified GPS Source

[![Kotlin](https://img.shields.io/badge/Kotlin-2.0+-7F52FF.svg?logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Firebase](https://img.shields.io/badge/Firebase-Realtime%20DB-FFCA28.svg?logo=firebase&logoColor=black)](https://firebase.google.com)
[![API](https://img.shields.io/badge/API-24%2B-brightgreen.svg?logo=android&logoColor=white)](https://developer.android.com/studio/releases/platforms)
[![License](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

Android software for electrical ticketing machines (ETMs) on buses. This is the **primary GPS source** for the GramaYatri real-time bus tracking system — it automatically broadcasts verified location data to Firebase the moment the bus turns on.

> **Part of the GramaYatri ecosystem:** [Passenger App](https://github.com/Hemanthkumar25s/GramaYatri) · [Driver App](https://github.com/Hemanthkumar25s/GramaYatri-Driver) · [Ticket Machine](https://github.com/Hemanthkumar25s/GramaYatri-TicketMachine)

---

## ✨ Features

- **📡 Automatic GPS Broadcasting** — Starts sending location immediately on boot
- **🔄 Boot Auto-Start** — Registers a `BOOT_COMPLETED` receiver; no manual launch needed
- **🆔 QR Session Creation** — Generates a verification QR for drivers to scan
- **📱 Simple Setup UI** — Enter route ID once, then it's fully automatic
- **🔋 Foreground Service** — Reliable, battery-aware GPS streaming
- **🏆 Primary Source** — Passenger app prefers ticketing machine data over all other sources

## 🔄 How It Works

```
┌──────────────────────┐     GPS data (every 5s)     ┌──────────────┐
│  Ticket Machine      │  ──────────────────────────► │   Firebase   │
│  (This App)          │                              │              │
│                      │  live_locations/{routeId}/   │ TICKET_MACHINE│
│  - Auto-starts on    │    TICKET_MACHINE            │ GPS data     │
│    device boot       │                              │ is preferred │
│  - Shows QR for      │  ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ► │  over        │
│    driver verify     │  ticket_machine_sessions/    │ DRIVER or    │
│  - Minimal UI        │    {tripId}/                 │ PASSENGER    │
└──────────────────────┘                              └──────────────┘
```

## 🛠 Tech Stack

| Category | Technology |
|----------|-----------|
| **UI** | Jetpack Compose + Material 3 |
| **Language** | Kotlin |
| **Architecture** | Simple direct-injection (no DI framework) |
| **Database** | Firebase Realtime Database |
| **Background** | Foreground Service + Boot Receiver |
| **Storage** | SharedPreferences for config |

## 🚀 Getting Started

### Prerequisites
- Android Studio Hedgehog (2023.1+) or newer
- JDK 17+
- A Firebase project with Realtime Database (same as GramaYatri main app)

### Setup

```bash
git clone https://github.com/Hemanthkumar25s/GramaYatri-TicketMachine.git
cd GramaYatri-TicketMachine
```

1. Place `google-services.json` (same Firebase project) in `app/`
2. Build: `./gradlew assembleDebug`
3. Install on the ticketing machine: `adb install -r app/build/outputs/apk/debug/app-debug.apk`

### First-Time Setup

1. App launches automatically as the device launcher activity
2. Enter the **Route ID** (e.g., `KSRTC-123`)
3. Optionally change the **Machine ID** (auto-generated)
4. Enable **Auto-start on boot** (recommended)
5. Tap **START GPS**
6. ✅ Done — GPS data flows to Firebase automatically

### Subsequent Boots (Fully Automatic)

1. Device powers on → `TicketMachineBootReceiver` fires
2. Reads saved config from SharedPreferences
3. Starts `BusTrackingService` as a foreground service
4. GPS data streams to Firebase under `TICKET_MACHINE` source
5. No user interaction needed

## 📁 Project Structure

```
GramaYatri-TicketMachine/
├── app/
│   ├── src/main/java/com/gramayatri/ticketmachine/
│   │   ├── TicketMachineActivity.kt           # Setup UI + dashboard
│   │   ├── TicketMachineApp.kt                # Application class
│   │   └── data/
│   │       ├── location/
│   │       │   └── BusTrackingService.kt      # Foreground GPS service
│   │       ├── receiver/
│   │       │   └── TicketMachineBootReceiver.kt  # Boot auto-starter
│   │       ├── model/
│   │       │   ├── LiveBusLocation.kt         # Location data model
│   │       │   ├── DriverVerification.kt      # Session model
│   │       │   └── TicketMachinePreferences.kt # Config storage
│   │       └── repository/
│   │           └── FirebaseRepository.kt      # Firebase writes
│   └── build.gradle.kts
└── gradle/
    └── libs.versions.toml                     # Dependency versions
```

## 🔑 Key Design Decisions

| Decision | Rationale |
|----------|-----------|
| **No Hilt/DI** | Standalone project — avoids framework complexity |
| **SharedPreferences** | Simple key-value config, no database needed for 2-3 values |
| **Same Firebase paths** | Models use identical field names as main app for seamless reading |
| **Foreground service** | Ensures GPS continues even if app is backgrounded |

## 📄 License

This project is licensed under the **MIT License** — see the [LICENSE](LICENSE) file.

---

<p align="center">Developed with ❤️ by <a href="https://github.com/Hemanthkumar25s">Hemanth Kumar S</a></p>
