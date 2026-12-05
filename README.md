# Qix Android Suite (`Qix Launcher` & `Qix Desk Clock`)

Ultra-lightweight, zero-dependency Android apps crafted in pure Java and Android SDK 35 with a **Nothing OS Dot-Matrix** aesthetic.

## 1. Qix Launcher (`v3.12` · ~46 KB)

- **Zero-Drawer Ergonomics:** Built around Steven Hoober's Thumb Zone & Fitts's Law — no extra swipe-up drawer needed.
- **Horizontal Group Swipe:** Swipe left/right anywhere on the app list/grid to cycle smoothly between `Pinned`, `Social`, `Tools`, `All`, or custom groups.
- **Wave Alphabet Scroller (`WaveIndexView`):** Slide along the `44dp` right-edge strip to trigger a 60fps Gaussian wave curve with haptic `CLOCK_TICK` feedback and instant A–Z jumping (synced to active group).
- **Custom App Groups & Compact Grid:** Long-press any app to assign/toggle groups via an animated Bottom Sheet; tap `GRID / LIST` to toggle between card rows and a 4-column compact squircle grid.
- **60fps Mini Orbital Ring (`MiniOrbitView`):** Live battery & charging (`CHG`) arc in the header (pauses automatically when hidden to save battery; tap to open `ScreenClock` / `Flipqlo`).

## 2. Qix Desk Clock (`v1.2` · ~25 KB · [`qix-clock/`](qix-clock/))

- **3D Mechanical Flip Clock (`FlipClockView`):** Hardware-accelerated `Canvas` + `Camera` 3D split-flap animation with crimson seconds bar and subtle minute pixel-shift burn-in protection.
- **Nothing Dot-Matrix (`DotMatrixClockView`):** 5×7 LED dot-matrix digits with blinking crimson colon.
- **Auto-Rotate & Night Mode:** Uses `screenOrientation="sensor"` so it rotates to landscape automatically even when system Auto-Rotate is off; tap screen to dim (`12%`) for nightstand use, swipe horizontally to switch modes.
- **Charging Screensaver (`DeskDreamService`):** Registered as an Android `DreamService` so it auto-launches when docked/charging.

## Build from Source (Windows + Android SDK)

Requires **JDK 11+** and **Android SDK Build-Tools 35.0.0** (`aapt2`, `d8`, `zipalign`, `apksigner`) at `C:\Android\Sdk`.

```powershell
# Build Qix Launcher
powershell -ExecutionPolicy Bypass -File .\build.ps1

# Build Qix Desk Clock
powershell -ExecutionPolicy Bypass -File .\qix-clock\build.ps1
```

## Author

Built by **Nguyễn Cao Quí (QuiNC)** — [qisngx.id.vn](https://qisngx.id.vn)
