# PowerRescue

A lightweight, 100% offline Android utility built with Kotlin and Jetpack Compose (Material 3) to replace a broken hardware power button on Xiaomi / Redmi 10 devices (MIUI 12.5–14).

## Download APK

A pre-compiled, debug-signed APK is included in this repository at:

- `releases/PowerRescue-debug.apk`

You can also trigger or download fresh builds from the **Actions** tab (`.github/workflows/build-apk.yml`).

## Features

- **Accessibility Service (`PowerKeyAccessibilityService`)**: Intercepts hardware volume button presses globally using `FLAG_REQUEST_FILTER_KEY_EVENTS`.
  - **Double-Press Volume Down** → Lock Screen (`GLOBAL_ACTION_LOCK_SCREEN`, preserving MIUI fingerprint unlock). Adjustable window: `250 ms – 550 ms`.
  - **Long-Press Volume Down** → System Power Menu (`GLOBAL_ACTION_POWER_DIALOG`). Adjustable hold: `450 ms – 1000 ms`.
  - **Zero-Delay Combo Mode** → Volume Up + Volume Down together locks immediately.
  - **Smart Single-Press Pass-Through** → Single short Volume Down presses smoothly adjust volume via `AudioManager`.
  - **Haptic Confirmation** → Crisp `25 ms` vibration feedback (toggleable).
- **Backup Controls**:
  - **Quick Settings Tile** (`PowerTileService`) for MIUI Control Center (Lock Screen or Power Menu mode).
  - **Persistent Silent Notification** with direct **Lock** and **Power Menu** actions.
  - **Floating Power Pill** (`SYSTEM_ALERT_WINDOW`) — edge-snapping, draggable, programmatic overlay with adjustable opacity (`20%–90%`) and size.
- **Boot Resilience**: `BOOT_COMPLETED` receiver restores notification and floating pill automatically after reboot.
- **MIUI 14 Anti-Kill Checklist**: One-tap deep links (with safe fallbacks) for Accessibility (including Android 13 "Restricted setting" tip), Autostart, Battery Saver, Lock in Recents, and Wake / Scheduled Power On safeguards.

## Install on Redmi 10 (MIUI 12.5–14)

1. Download and install `releases/PowerRescue-debug.apk`.
2. On Android 13, if the Accessibility toggle is greyed out ("Restricted setting"), open **App Info → ⋮ (top right) → Allow restricted settings**.
3. Open **PowerRescue → MIUI Setup** and complete the 5-step checklist so MIUI doesn't kill the service in the background.
