# Dropora

A modern Android parcel drop and live delivery tracker built with **Kotlin**, **Jetpack Compose**, and **Material 3**.

## Design System

Dropora uses a modern **Blue, White & Orange** Material 3 palette:
- **Primary**: Royal Blue (`#1D4ED8`), Cobalt (`#2563EB`), Deep Navy (`#0B1F4B`)
- **Surfaces**: Crisp Pure White (`#FFFFFF`) cards on a cool Ice canvas (`#F5F8FC`)
- **Accent / CTAs**: Sunset Orange (`#F97316`) for FAB, primary action buttons, live alerts, price badges, and active tracking progress
- **Dark Mode**: Deep Navy surfaces (`#071226` / `#0F1E3A`) with Sky Blue (`#60A5FA`) and Orange (`#FDBA74`) accents

## Features

- **Animated Splash Screen**: Branded Deep Navy → Royal Blue launch screen with a bouncing Dropora parcel logo, falling orange drop arrow, impact pulse ring, two-tone wordmark reveal, progress indicator, and tap-to-skip crossfade (plus matching Android 12+ system splash background to prevent white flash).
- **Welcome Page**: Modern Blue, White & Orange onboarding page with an animated route & parcel illustration, floating badges, key feature highlights, Skip button, and a prominent Sunset Orange **Get Started** CTA persisted across launches (and replayable from Profile).
- **Separate Login Page**: Dedicated Blue, White & Orange sign-in screen with an overlapping white form card, email/password validation, password visibility toggle, Remember Me, Forgot Password reset dialog, Google & Guest quick sign-in, link to Sign Up, animated loading state, and Sign Out from Profile.
- **Separate Sign Up Page**: Dedicated account creation screen with full name, email, optional phone, password with live strength meter, confirm password check, Terms & Privacy checkbox, animated Sunset Orange **Create Account** button, and smooth slide transition back to Login.
- **Forgot Password Flow**: Full 3-step recovery screen (**Email → 6-Digit OTP Verification with 30s resend timer & demo OTP hint → New Password with strength bar → Success**), persisting the updated SHA-256 password hash locally and showing a confirmation banner on Login.
- **Home Dashboard**: Greeting header, quick Track-by-ID lookup, hero active delivery card with animated progress bar, quick actions, and recent drops feed.
- **Create Drop**: Interactive parcel booking form with package size cards, weight slider, Eco / Standard / Express delivery speeds, fragile & insurance protection toggles, live fare breakdown, validation, and instant `DRP-XXXXXX` tracking ID generation.
- **Live Tracking & Drop Details**: Copyable tracking code, route summary, package specifications, full vertical tracking timeline, one-tap status progression (`Order Placed` → `Picked Up` → `In Transit` → `Out for Delivery` → `Delivered`), and cancel/delete confirmation dialogs.
- **Drops History**: Searchable shipments list with status filter chips (`All`, `Active`, `In Transit`, `Delivered`, `Cancelled`) and sorting (`Newest`, `Highest Fare`, `Progress`).
- **Smart Locker Hubs**: Nearby Dropora hub directory with search, "Open now" filter, locker availability bars, service tags, and quick "Set Pickup" / "Set Drop" handoff to the booking form.
- **Role-Based Access (Sender, Volunteer & Admin)**:
  - **Sender (`USER`)**: Home dashboard, create drops, track shipments, browse hubs.
  - **Volunteer (`VOLUNTEER`)**: Dedicated **Volunteer Dashboard** (`Tasks` tab) with a daily goal ring gauge, streak & rank progress bar, priority Express pickup spotlight, **Pool / My Tasks / Stats** tabs, weekly deliveries chart, claim/release pickups, and status progression.
  - **Admin (`ADMIN`)**: Dedicated **Admin Dashboard** (`Admin` tab) with a command center banner, 4-KPI grid, animated **Donut Order Distribution** chart, **Weekly Drop Volume** bar chart, volunteer roster & workload bars, searchable Orders tab with Unassigned filter, and live Hubs Open/Closed & locker controls.
  - Selectable on **Login** & **Sign Up**, and instantly switchable from **Profile → Account Role**.
- **Relief Request Form & Management**: Full-screen community aid request form (`Food`, `Water`, `Medical`, `Shelter`, `Clothing`, `Other`, urgency selector, people-affected stepper, hub quick-fill chips, `RLF-XXXXXX` code) paired with a dedicated **Relief Management** screen featuring KPIs, search, status & Urgent filters, sorting, 4-step status progress tracker, Admin volunteer assignment & delete controls, and Volunteer claim/release/fulfill workflows.
- **Relief Resource Management**: Full inventory screen tracking emergency supply stock (`SKU`, hub location, capacity bars, `In Stock` / `Low Stock` / `Out of Stock` alerts), search, category & low-stock filters, `-10 / -1 / +1 / +10` stock adjustments, Add Resource dialog, Admin delete controls, and local JSON persistence.
- **Volunteer Management**: Dedicated Admin roster screen with KPIs (`Total`, `On Duty`, `Ready`, `Verified`), search, status & Verified filters, live active task counts across parcels and relief requests, inline status switching (`Available` / `On Delivery` / `Off Duty`), verification toggle, Add Volunteer dialog, remove confirmation, and local JSON persistence.
- **Relief Material Allocation**: Links inventory resources directly to open relief requests and volunteer couriers (`ALC-XXXXXX`), automatically deducts stock upon allocation, shows live remaining-stock preview, tracks 3-step delivery status (`Allocated → Dispatched → Delivered`), refunds stock automatically if deleted before dispatch, and persists to `SharedPreferences` JSON.
- **Google Maps & Live GPS**: Integrated `maps-compose`, `play-services-maps`, and `play-services-location` (`FusedLocationProviderClient`) with runtime permissions, live GPS coordinate tracking, Haversine distance calculations to Dropora hubs, interactive **Live Map & GPS** screen (real Google Maps tiles when `MAPS_API_KEY` is configured, interactive vector GPS preview fallback otherwise), one-tap Google Maps navigation intents, and **Use My GPS Location** in Create Drop.
- **Multi-Stop Route Planning**: Nearest-neighbor route optimizer (`RouteOptimizer`) with live route preview map (`GoogleMap` with markers & polyline when `MAPS_API_KEY` is configured, interactive vector route preview otherwise), leg distances & ETA summary, stop reordering (up/down), completion check-offs, Add Stop dialog (from Dropora hubs or custom), multi-waypoint Google Maps navigation handoff, and local JSON persistence.
- **Smart Relief Delivery Route Sheet & PDF Export**: Branded A4 PDF generator (`PdfDocument`) with **Download PDF** (`MediaStore.Downloads/Dropora` on Android 10+) and **Share PDF** (`FileProvider`), plus copy/share plain-text manifest (`SHT-YYYYMMDD`), interactive **Cargo Load Checklist**, stop-by-stop check-offs with **Call** & **Navigate**, dispatch notes, and coordinator sign-off verification.
- **Live Delivery Status Tracking**: Real-time animated delivery tracking screen (`LIVE` pulsing beacon, moving courier marker on `GoogleMap` or animated vector live map fallback, live ETA/distance/speed telemetry strip, **Pause / Resume Live** simulation auto-advancing parcel milestones, courier **Call** & **Directions** buttons, and timestamped timeline) launched directly via **Track Live** inside Drop Details.
- **Disaster Safety Guides & Emergency Contacts**: Offline-ready **Before / During / After** guides for 6 emergencies (`Flood`, `Cyclone`, `Earthquake`, `Fire`, `Heatwave`, `Medical`), interactive **Emergency Go-Bag Checklist**, urgent **Call 112** & **Share SOS Location** banner, official 24/7 helplines (`112`, `108`, `101`, `100`, `1070`, `1077`, `1098`, Dropora Relief Desk), and persisted **Personal Emergency Contacts**.
- **Delivery History & Reports**: Executive report screen (`RPT-YYYYMMDD`) with live success rate, revenue, average fare, people helped, fulfillment donut chart, delivery tier bars, weekly completed bar chart, searchable chronological history ledger, **Save/Share CSV** spreadsheet export (`MediaStore.Downloads/Dropora` & `FileProvider`), and summary text copy.
- **Firebase Integration (Auth, Cloud Firestore & Analytics)**: Connects all 9 Dropora feature domains (`users`, `drops`, `hubs`, `relief_requests`, `relief_resources`, `volunteers`, `allocations`, `route_stops`, `users/{uid}/emergency_contacts`, plus `reports_logs`) with offline-first caching, real-time Firestore listeners, write-through sync, Firebase Auth email/guest/reset hooks, Analytics event logging, `FirebaseSyncCard` status banners in Admin & Profile, and `firestore.rules`. Automatically runs in Local Mode until `app/google-services.json` is added.
- **Profile, Edit Profile & Settings**: Blue gradient user hero card with custom avatar badge color, bio, member-since badge, shipment stats grid, Account Details card, dedicated full-screen **Edit Profile** page (avatar color picker, validation, unsaved-changes guard), Light / Dark / System theme switcher, delivery alerts toggle, Welcome replay, demo data reset, and Sign Out.
- **Local Persistence**: Shipments and user settings are stored locally with `SharedPreferences` + `kotlinx.serialization.json`.

## Tech Stack

- **Language**: Kotlin 2.3.21
- **UI**: Jetpack Compose + Material 3 (Compose BOM `2026.06.01`)
- **Navigation**: Navigation Compose `2.9.7`
- **State & Architecture**: MVVM with `ViewModel`, `StateFlow`, and `collectAsStateWithLifecycle`
- **Persistence & Cloud**: `SharedPreferences` + `kotlinx-serialization-json` `1.11.0`, Firebase BoM `35.3.0` (`firebase-auth`, `firebase-firestore`, `firebase-analytics`)
- **Build**: Gradle 9.5.0, Android Gradle Plugin 9.0.1, `compileSdk = 36`, `minSdk = 24`, JVM 17

## Project Structure

```text
app/src/main/kotlin/com/dropora/app/
├── MainActivity.kt
├── data/
│   ├── Models.kt             # DropItem, DropStatus, DropHub, AppSettings, enums
│   ├── AuthValidator.kt      # Login email/password validation & display name helper
│   ├── LocationHelper.kt     # Fused GPS, Haversine distance & Google Maps intent helpers
│   ├── RouteOptimizer.kt     # Nearest-neighbor multi-stop optimizer & waypoint URL builder
│   ├── RouteSheetFormatter.kt # Printable/shareable delivery manifest text builder
│   ├── RouteSheetPdfGenerator.kt # A4 PDF renderer, Downloads saver & FileProvider sharer
│   ├── LiveTrackingEngine.kt # Courier GPS interpolation, ETA telemetry & milestone engine
│   ├── SafetyData.kt         # Offline disaster safety guides, go-bag & emergency helplines
│   ├── ReportsExporter.kt    # Report metrics aggregation, CSV generator & Downloads/Share export
│   ├── FirebaseMapper.kt     # Pure-Kotlin Firestore collection constants & JSON↔Map mappers
│   ├── FirebaseService.kt    # Safe Auth, Cloud Firestore real-time sync & Analytics wrapper
│   ├── FareCalculator.kt     # Fare breakdown, tracking code generator, event templates
│   ├── SampleData.kt         # Pre-seeded demo shipments and smart locker hubs
│   └── DroporaRepository.kt  # StateFlow + SharedPreferences JSON persistence
└── ui/
    ├── DroporaApp.kt         # Scaffold, Bottom NavigationBar, FAB, NavHost
    ├── components/
    │   ├── DroporaComponents.kt
    │   ├── DashboardCharts.kt
    │   └── FirebaseSyncCard.kt
    ├── screens/
    │   ├── SplashScreen.kt
    │   ├── WelcomeScreen.kt
    │   ├── LoginScreen.kt
    │   ├── SignUpScreen.kt
    │   ├── ForgotPasswordScreen.kt
    │   ├── HomeScreen.kt
    │   ├── DropsScreen.kt
    │   ├── CreateDropScreen.kt
    │   ├── DropDetailScreen.kt
    │   ├── HubsScreen.kt
    │   ├── VolunteerScreen.kt
    │   ├── AdminScreen.kt
    │   ├── ProfileScreen.kt
    │   ├── EditProfileScreen.kt
    │   ├── ReliefRequestScreen.kt
    │   ├── ReliefManagementScreen.kt
    │   ├── ReliefResourceScreen.kt
    │   ├── VolunteerManagementScreen.kt
    │   ├── MaterialAllocationScreen.kt
    │   ├── DropMapScreen.kt
    │   ├── RoutePlannerScreen.kt
    │   ├── ReliefRouteSheetScreen.kt
    │   ├── LiveTrackingScreen.kt
    │   ├── SafetyGuidesScreen.kt
    │   └── DeliveryReportsScreen.kt
    ├── theme/
    │   ├── Color.kt
    │   ├── Theme.kt
    │   └── Type.kt
    └── viewmodel/
        └── DroporaViewModel.kt
```

## Build & Run

```powershell
# Run unit tests
.\gradlew.bat testDebugUnitTest

# Build debug APK and export as dropora.apk in the project root
.\gradlew.bat exportDroporaApk

# Or build debug APK directly
.\gradlew.bat assembleDebug
```

The exported working APK is generated at `dropora.apk` (and `app/build/outputs/apk/debug/app-debug.apk`).
Open the folder in **Android Studio** to run directly on an emulator or physical device.

### Google Maps API Key Setup (Optional for Live Tiles)

Add your key to `local.properties` (git-ignored) or set the `MAPS_API_KEY` environment variable:

```properties
MAPS_API_KEY=your_google_maps_android_api_key
```

Without a key, the app still builds cleanly and renders the interactive Dropora GPS hub map preview with live coordinates, Haversine distances, and one-tap **Navigate / Maps App** handoff.

### Firebase Setup (Optional for Live Cloud Sync)

The project uses conditional `com.google.gms.google-services` application so it builds and runs in **Local Mode** out of the box. To connect your Firebase project:

1. Create a project in [Firebase Console](https://console.firebase.google.com/) and register an Android app with package name `com.dropora.app`.
2. Enable **Authentication** (Email/Password & Anonymous), **Cloud Firestore**, and **Google Analytics**.
3. Download `google-services.json` and place it at `app/google-services.json` (git-ignored; see `app/google-services.json.template` for structure).
4. Deploy the included security rules:
   ```powershell
   firebase deploy --only firestore:rules
   ```
5. Rebuild the app — `FirebaseSyncCard` in **Profile** and **Admin Dashboard** will automatically switch from `Local Mode` to real-time `Cloud Synced`.
