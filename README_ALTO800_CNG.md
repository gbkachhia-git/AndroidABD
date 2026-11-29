# AndrOBD Alto 800 + Lovato EXR (Complete Side-by-Side Edition)

Extended standalone fork of AndrOBD engineered for the **Maruti Suzuki Alto 800 (796cc F8D)** fitted with a **Lovato EXR CNG kit** (no Lovato diagnostic cable required).

## Key Highlights
- **Side-by-Side Installation:** Uses `applicationId = "com.custom.androbd.alto800"` and app label `AndrOBD Alto CNG` so it installs cleanly alongside stock AndrOBD.
- **Full Stock AndrOBD Preserved:** ELM327 Bluetooth/BLE/USB/Wi-Fi, standard PID monitoring, freeze frames, charts, and fault code tools remain untouched.
- **Automatic ELM327 Bluetooth Reconnect:** `ReconnectController` automatically retries the last selected Bluetooth adapter with backoff (3s -> 6s -> 12s -> 20s) on unexpected drops.
- **Custom Dashboard Engine (`CustomDashboardActivity`):**
  - 4 templates: **Classic**, **Sport**, **Minimal**, **Digital**.
  - Add/remove gauges, tap any card to toggle Analog/Digital or change its accent color, long-press and drag to reorder.
  - 1-4 configurable columns independently for portrait and landscape modes.
  - Configurable gauge size (`Compact`/`Normal`/`Large`), fonts (`Sans-Serif`/`Monospace`/`Serif`), text scale, theme colors, and multiple named saved profiles.
- **Petrol & CNG Trip Computer (`FuelCalculator`, `TripComputer`, `FuelModeManager`):**
  - 3-tier Alto 800 fuel engine: PID `0x5E` (Fuel Rate) -> PID `0x10` (MAF) -> Speed-Density virtual MAF from MAP (`0x0B`), IAT (`0x0F`), RPM (`0x0C`), and STFT/LTFT fuel trims (`0x06`/`0x07`).
  - Instant & trip average economy (`km/L` Petrol, `km/kg` CNG), separate & combined trip distance, fuel used, INR trip costs, and optional estimated remaining range.
  - All CNG readings are explicitly badged **`(EST)`** until validated via real tank-to-tank refuelling.
  - Warm-engine (>40 °C) reminder banner when in Petrol mode in case Lovato EXR auto-switched to CNG.
- **Trip History & CSV Export (`TripHistoryActivity`, `TripDbHelper`, `TripCsvExporter`):**
  - SQLite trip archive, combined & per-fuel lifetime stats, one-tap CSV export/share, and tank-to-tank calibration dialog.
- **Vehicle Diagnostics & Alerts (`DiagnosticsActivity`, `AlertEvaluator`):**
  - Live Alto 800 sensor view, connection quality & polling rate (Hz), DTC reader/clearer, and configurable coolant/RPM/battery voltage alerts with audible warning.

## Build & Install (Android Studio / Gradle)
1. Extract this ZIP and open the root folder in **Android Studio** (JDK 17 required).
2. The `:plugin` submodule is already populated inside `plugin/`.
3. Build and run unit tests:
   ```bash
   ./gradlew :androbd:testDebugUnitTest :androbd:assembleDebug
   ```
4. Install `androbd/build/outputs/apk/debug/androbd-debug.apk` on your Android device alongside stock AndrOBD.
5. For a signed release APK:
   ```bash
   ./gradlew :androbd:assembleRelease
   ```

## Vehicle Calibration Steps (Phase 6)
1. Pair your ELM327 Bluetooth adapter, connect in **AndrOBD Alto CNG**, and verify live RPM, Speed, Coolant, MAP, IAT, and Voltage in **Alto Diagnostics**.
2. **Petrol Calibration:** Fill petrol to auto-cutoff, drive 50-100 km in Petrol mode, refill to auto-cutoff, then open **Trip History -> Calibrate -> Calibrate Petrol** with the app estimate and pump litres.
3. **CNG Calibration:** Fill CNG fully, switch dashboard toggle to **CNG (EST)**, drive a full cycle, record actual kg filled at the pump, and run **Trip History -> Calibrate -> Calibrate CNG**. The `(EST)` badge clears once calibrated.
