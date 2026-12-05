# Paulino Companion (`:companion`)

**Paulino Companion** (`com.paulinotech.paulinocompanion`) is an optional companion APK built alongside Paulino Desktop (`:app`). Keeping it as a separate opt-in module preserves Paulino Desktop's zero-overlay, zero-accessibility footprint while unlocking three laptop-replacement superpowers when you want them:

1. **Phone Touchpad Mode (`TouchpadActivity`):** Runs on your phone screen (`Display 0`) while Paulino Desktop runs on an external monitor. Provides a multi-touch trackpad surface (1-finger move/tap, 2-finger scroll/right-click), physical-style Left/Right/Back buttons, speed slider, media volume controls, and one-tap buttons for Commands, Files Window, Notes Window, and Desktop.
2. **Global Hotkeys (`GlobalShortcutService`):** An opt-in, privacy-first `AccessibilityService` (`canRetrieveWindowContent="false"` — never reads screen text or passwords) that intercepts hardware keyboard shortcuts even while Chrome, Docs, or another app has focus:
   - `Ctrl+Space` → Open Command Palette
   - `Alt+Tab` → Open Session App Switcher
   - `Meta+E` → Open standalone Paulino Files window
   - `Meta+N` → Open standalone Paulino Notes window
   - `Meta+D` → Return to Paulino Desktop
3. **Floating Edge Dock & Remote Cursor (`QuickDockService`):** An opt-in `SYSTEM_ALERT_WINDOW` pill on the external monitor (`PD` handle) that expands into one-click shortcuts (`Commands`, `Files`, `Notes`, `Desktop`) and renders a live pointer reticle on the monitor when using Phone Touchpad mode.

## Building & installing both apps

Open the root project in Android Studio (or run via Gradle):

```bash
./gradlew :app:assembleDebug :companion:assembleDebug
./gradlew :app:testDebugUnitTest :companion:testDebugUnitTest
```

Install both APKs on your phone (`app-debug.apk` and `companion-debug.apk`). Paulino Desktop automatically detects Paulino Companion in **Settings** and the **Laptop Setup Guide**, and adds **Open Phone Touchpad** to the `Ctrl+Space` Command Palette.
