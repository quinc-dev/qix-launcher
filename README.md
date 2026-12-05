# Qix Android Suite (`Qix Launcher v4.0` & `Qix Desk Clock v2.0`)

<p align="center">
  <img src="assets/qix-suite-showcase.svg" alt="Qix Launcher v4.0 and Qix Desk Clock v2.0 Square-Matrix UI" width="100%" />
</p>

Ultra-lightweight, zero-dependency Android apps crafted in pure Java and Android SDK 35 using the **Square-Matrix Mandala & Registration Dot-Grid (`WVA-11`)** design language: pure `#000000` OLED void, `40dp` registration dot-grid, `0–2dp` zero-card hairlines, SVG `<vector>` controls, and symmetric 4-quadrant pixel mandalas.

## 1. Qix Launcher (`v4.0` · ~46 KB)

- **Square-Matrix & Zero-Radius UI:** Pure `#000000` canvas with `RegistrationDotGridView`, `1px` structural hairlines (`#1F1F24`), and unboxed app rows/grids directly over the dot-grid.
- **Pixel Mandala Header (`PixelMandalaView`):** 60fps symmetric 4-quadrant square-pixel mandala reacting to battery level and charging state (pauses automatically when hidden to save 100% background CPU/battery; tap to launch `Qix Clock`).
- **Zero-Drawer Ergonomics & Horizontal Swipe:** Swipe left/right anywhere on the app list/grid to switch smoothly between `Pinned`, `Social`, `Tools`, `All`, or custom groups.
- **Wave Alphabet Scroller (`WaveIndexView`):** Slide along the `44dp` right-edge strip to trigger a 60fps Gaussian wave curve with `CLOCK_TICK` haptic feedback and instant A–Z jumping (synced to active group).
- **Custom App Groups & Compact Grid:** Long-press any app to assign/toggle groups via an animated flat Bottom Sheet; tap the SVG grid/list toggle to switch between `1px`-divided rows and a 4-column compact grid.

## 2. Qix Desk Clock (`v2.0` · ~29 KB · [`qix-clock/`](qix-clock/))

- **3 Display Modes (Swipe horizontally or tap top-right SVG icon):**
  1. **3D Mechanical Flip (`FlipClockView`):** Sharp `4dp` split-flap cards with `Camera` 3D rotation, crimson seconds bar, and minute anti-burn-in pixel shift.
  2. **Square Dot-Matrix (`DotMatrixClockView`):** Crisp `5×7` square LED pixel digits (`drawRect`) with blinking crimson square colon.
  3. **Pixel Mandala (`MandalaClockView`):** Full-screen symmetric `16×16` square-pixel mandala above tabular `HH:MM:SS`.
- **Auto-Rotate & Night Standby:** Uses `screenOrientation="sensor"` so it rotates to landscape automatically even when system Auto-Rotate is off; tap screen to dim (`12%`) for nightstand use.
- **Charging Screensaver (`DeskDreamService`):** Registered as an Android `DreamService` to auto-launch when docked/charging; all tick/animation loops pause immediately when `windowVisibility != VISIBLE`.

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
