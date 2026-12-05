# Qix Launcher

Ultra-lightweight (~46 KB), zero-dependency Android Home Launcher crafted in pure Java and Android SDK 35 with a **Nothing OS Dot-Matrix** aesthetic, custom **App Grouping**, **Compact 4-Column Grid** toggle, and a **60fps Gaussian Wave Alphabet Scroller**.

## Features

- **Zero-Drawer Ergonomics:** Built around Steven Hoober's Thumb Zone & Fitts's Law — no extra swipe-up drawer needed.
- **Wave Alphabet Scroller (`WaveIndexView`):** Slide along the `44dp` right-edge strip to trigger a 60fps Gaussian wave curve with haptic `CLOCK_TICK` feedback and instant A–Z jumping.
- **Custom App Groups:** Scrollable group pills (`Pinned`, `Social`, `Tools`, `All`, `+ Group`). Long-press any app to assign/toggle groups via an animated Bottom Sheet; long-press any group pill to rename or delete.
- **List & Compact Grid Modes:** Instant 1-tap toggle between Nothing-style card rows and a compact 4-column squircle grid.
- **60fps Mini Orbital Ring (`MiniOrbitView`):** Live battery arc + rotating orbital dial in the header (tap to launch `ScreenClock` / `Flipqlo` if installed).
- **Default Home Prompt:** Uses `RoleManager.ROLE_HOME` (with fallback to `Settings.ACTION_HOME_SETTINGS`) when not yet set as default.

## Build from Source (Windows + Android SDK)

Requires **JDK 11+** and **Android SDK Build-Tools 35.0.0** (`aapt2`, `d8`, `zipalign`, `apksigner`) at `C:\Android\Sdk`.

```powershell
powershell -ExecutionPolicy Bypass -File .\build.ps1
```

The signed APK is output to `build\qix-launcher.apk` (~46 KB).

## Author

Built by **Nguyễn Cao Quí (QuiNC)** — [qisngx.id.vn](https://qisngx.id.vn)
