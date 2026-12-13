# Qix Android Suite (`Launcher v5.1` · `Desk Clock v3.0` · `Focus v1.0`)

<p align="center">
  <img src="assets/qix-suite-showcase.svg" alt="Qix Android Suite — Square-Matrix Mandala UI" width="100%" />
</p>

Ultra-lightweight, zero-dependency Android suite crafted in pure Java and Android SDK 35 (verified on **crDroid 13.2 / Android 17**) using the **Square-Matrix Mandala & Registration Dot-Grid (`WVA-11`)** design language: pure `#000000` OLED void, `40dp` registration dot-grid, `0–2dp` zero-card hairlines, SVG `<vector>` controls, and symmetric 4-quadrant pixel mandalas.

---

## 1. Qix Launcher (`v5.1` · ~54 KB)

- **Modular Architecture:** Refactored from a single 886-line activity into [`LauncherStore.java`](src/vn/id/qisngx/launcher/LauncherStore.java) (fail-safe JSON persistence), [`AppRepository.java`](src/vn/id/qisngx/launcher/AppRepository.java) (monotonic off-thread package loader), [`SheetController.java`](src/vn/id/qisngx/launcher/SheetController.java) (animated bottom sheets), and sleek `MainActivity.java`.
- **Smart Frecency Ranking:** Tracks launch frequency + 7-day recency decay so frequently opened apps bubble naturally to the top inside `Pinned` and custom groups while `All` stays alphabetical for `WaveIndexView`.
- **Native Biometric / PIN App Lock (`BiometricPrompt`):** Long-press any app to toggle `Lock app (PIN/Bio)` — requires fingerprint or device PIN to launch or remove the lock (`0` background service, `0` battery drain).
- **Hidden Unused Apps (`Hidden`):** Long-press any app to hide unused apps cleanly; the `Hidden` tab only appears when at least one app is hidden.
- **Square-Matrix Ergonomics:** Pure `#000000` dot-grid, horizontal swipe across groups, `44dp` right-edge Gaussian `WaveIndexView`, semantic battery badge (`#6EE7B7` charging, `#EF4444` `<= 20%`, `#A1A1AA` normal), and `4`-column compact grid toggle.

## 2. Qix Desk Clock (`v3.0` · ~29 KB · [`qix-clock/`](qix-clock/))

- **Persistent Preferences ([`ClockPrefs.java`](qix-clock/src/vn/id/qisngx/clock/ClockPrefs.java)):** Remembers active display mode (`FLIP` / `SQUARE` / `MANDALA`), night dim state (`12%`), and optional `80%` charging alert toggle (tap top-right battery pill to toggle).
- **Android 17 Lifecycle & UX Upgrades:** Midnight-safe date refresh (`ACTION_DATE_CHANGED` + `ACTION_TIME_TICK`), directional left/right swipe with `160ms` crossfade, modern `WindowInsetsController` immersive fullscreen, and semantic battery badge colors.
- **3 Display Modes:** `3D Mechanical Flip` (with burn-in shift), `5×7 Square Dot-Matrix`, and full-screen `16×16 Pixel Mandala`. Registered as an Android `DreamService` screensaver for docked charging.

## 3. Qix Focus (`v1.0` · ~21 KB · [`qix-pomodoro/`](qix-pomodoro/))

- **Zero-Asset Procedural Audio ([`RainSynthEngine.java`](qix-pomodoro/src/vn/id/qisngx/focus/RainSynthEngine.java)):** Pure Java 16-bit PCM `AudioTrack` synthesizer (`OFF` / `RAIN` with random droplet transients / `BROWN` noise) — **0 MP3/WAV files bundled**.
- **Square-Matrix Pomodoro (`15/3` · `25/5` · `50/10`):** Discrete `16`-block progress bar (crimson Focus / emerald Break), `FLAG_KEEP_SCREEN_ON`, haptic completion cue, and tap-to-dim (`12%`).

## 4. Pure SVG Lockscreen Wallpaper (`1080×2400`)

- Source vector: [`assets/qix-lockscreen-wallpaper.svg`](assets/qix-lockscreen-wallpaper.svg) (`12.8 KB`, `0` text collisions).
- Built with `<pattern>` registration dot-grid, `<mask>` microgrid aperture, radial volumetric glow (zero blur filters), and `96` mirrored square-pixel mandala blocks positioned below the lockscreen clock zone.

## Build from Source (Windows + Android SDK)

Requires **JDK 11+** and **Android SDK Build-Tools 35.0.0** (`aapt2`, `d8`, `zipalign`, `apksigner`) at `C:\Android\Sdk`.

```powershell
# Build Qix Launcher v5.1
powershell -ExecutionPolicy Bypass -File .\build.ps1

# Build Qix Desk Clock v3.0
powershell -ExecutionPolicy Bypass -File .\qix-clock\build.ps1

# Build Qix Focus v1.0
powershell -ExecutionPolicy Bypass -File .\qix-pomodoro\build.ps1
```

## Author

Built by **Nguyễn Cao Quí (QuiNC)** — [qisngx.id.vn](https://qisngx.id.vn)
