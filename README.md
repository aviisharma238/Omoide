<div align="center">
  <img src="docs/assets/omoide-logo.svg" alt="Omoide Logo" width="84" height="84" />
  <h1>OMOIDE</h1>
  <p><strong>Monochrome Android Photo Museum, Swipe Curator &amp; Daily Memory Board</strong></p>
  <p>
    Built with Kotlin, Jetpack Compose, Room (FTS4), Coil 3, CameraX &amp; Media3.<br />
    Zero cloud lock-in. Pure OLED black &amp; crisp white surfaces. Two-phase fast MediaStore indexing.
  </p>

  <p>
    <img src="https://img.shields.io/badge/Kotlin-2.3.20-000000?style=flat-square&logo=kotlin&logoColor=white" alt="Kotlin 2.3.20" />
    <img src="https://img.shields.io/badge/Jetpack%20Compose-BOM%202026.03.01-000000?style=flat-square&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose" />
    <img src="https://img.shields.io/badge/minSdk-26-141414?style=flat-square" alt="minSdk 26" />
    <img src="https://img.shields.io/badge/targetSdk-36-141414?style=flat-square" alt="targetSdk 36" />
    <img src="https://img.shields.io/badge/R8%20Release-4.3%20MiB-FFFFFF?style=flat-square&color=141414" alt="4.3 MiB R8 APK" />
  </p>

  <br />
  <img src="docs/assets/omoide-banner.png" alt="Omoide Monochrome Android Photo Museum Banner" width="100%" />
</div>

---

## Screen Showcase

Omoide organizes your device camera roll into a quiet, fast monochrome museum across three primary spaces anchored by a floating bottom dock (`Home` / `Calendar` / `Profile`):

<table>
  <tr>
    <td align="center" width="25%">
      <img src="docs/assets/screen-home.png" alt="Omoide Home Spotlight" width="220" /><br />
      <strong>Home Spotlight</strong><br />
      <sub>On This Day, Everything deck, Recents &amp; Utilities</sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/assets/screen-calendar.png" alt="Omoide Postage Stamp Calendar" width="220" /><br />
      <strong>Memory Board</strong><br />
      <sub>Postage-stamp calendar &amp; Todays Board panel</sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/assets/screen-triage.png" alt="Omoide Swipe Triage" width="220" /><br />
      <strong>Swipe Curation</strong><br />
      <sub>Gesture deck to Keep or Queue for Deletion</sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/assets/screen-profile.png" alt="Omoide Profile Archive and Streaks" width="220" /><br />
      <strong>Streaks &amp; Archive</strong><br />
      <sub>Sorted ratio, reclaimable storage &amp; trash queue</sub>
    </td>
  </tr>
</table>

<details>
<summary>View Multi-Month Calendar Overview (scrollable 2026 grid)</summary>
<br />
<div align="center">
  <img src="docs/assets/screen-calendar-grid.png" alt="Omoide Multi-Month Calendar Grid" width="240" />
</div>
</details>

---

## Key Capabilities

- **Monochrome Editorial UI (`#000000` / `#FFFFFF`)**: Strict OLED-black background, `#141414` elevated surfaces, `1px` crisp dividers, and high-contrast inverted white primary actions with bundled `Plus Jakarta Sans`, `Caveat`, and `JetBrains Mono` typography.
- **Home Discovery & Real MediaStore Stats**: Live `On This Day` flashback comparisons, `Everything` resume deck, `Today / Yesterday / Last 7 days` buckets, and one-tap utilities (`Screenshots`, `Videos`, `Albums`) built purely from on-device MediaStore metadata without demo seed data.
- **Interactive Museum & Postage-Stamp Calendar**: Toggle between a scrollable Multi-Month Grid showing completion percentages and daily thumbnail ticks, and the Postage-Stamp Month View paired with an expandable `Todays Board` split pane (photo cluster, locked voice memo slot, ambient soundtrack player, handwritten note card).
- **Zero-Lag Gesture Swipe Triage**: Full-screen swipe deck with dynamic Keep/Delete stamps, undo history, trash-bin staging (`Archive` count + reclaimable bytes), and daily curation streak tracking.
- **Exportable Postage-Stamp Cards**: Render and share physical-style postage stamp cards (`StampCardExporter`) directly from any memory day, plus private Biometric vault protection (`BiometricHelper`).

---

## Performance & Media Engine

Omoide is tuned for smooth scrolling across thousands of local photos and clips:

- **Two-Phase MediaStore Scan (`DeviceGalleryScanner`)**: Phase 1 indexes the most recent items immediately so the first frame renders without blocking; Phase 2 streams remaining history into Room v3 in chunks (`limit`/`offset`).
- **Tuned Coil 3 Pipeline (`OmoideApplication`)**: Global `SingletonImageLoader` configured with a `25%` memory cache, `128 MB` disk cache, `Precision.INEXACT`, `RGB_565` hardware-friendly decoding, and `crossfade(0)` to eliminate grid frame drops.
- **Room v3 + FTS4 Full-Text Search**: Indexed queries with FTS4 caption/location/tag search (`SearchScreen`) and instant Room reactive flows (`OmoideRepository`).
- **R8 Shrunk Release Build**: Code shrinking and resource shrinking enabled on release builds (`4,542,541` bytes / ~`4.3 MiB` `app-release-unsigned.apk`).

---

## Architecture

```mermaid
flowchart LR
  MS["Android MediaStore\n& CameraX"] -->|"Two-Phase Chunked Scan"| SCAN["DeviceGalleryScanner"]
  SCAN -->|"Upsert Chunks"| DB["OmoideDatabase (Room v3 + FTS4)"]
  PREF["DataStore Preferences"] --> REPO["OmoideRepository"]
  DB --> REPO
  APP["OmoideApplication\nCoil 3 SingletonImageLoader\n(25% RAM / 128 MB Disk / RGB_565)"] --> UI
  REPO -->|"StateFlow / FTS4 Queries"| UI["Jetpack Compose UI (Navigation3)"]
  UI --> H["HomeScreen\nSpotlights & Recents"]
  UI --> M["MuseumScreen\nMulti-Month & Stamp Board"]
  UI --> T["SwipeTriageScreen\nKeep / Trash Gesture Deck"]
  UI --> P["ProfileScreen\nStreaks & Trash Queue"]
  MEDIA["Media3 ExoPlayer &\nOmoideAudioRecorder"] --> M
  BIO["BiometricHelper &\nStampCardExporter"] --> UI
```

---

## Tech Stack

| Layer | Libraries & Versions |
| --- | --- |
| **Language & Build** | Kotlin `2.3.20`, Android Gradle Plugin `9.0.1`, Gradle Kotlin DSL (`minSdk 26`, `targetSdk 36`, `compileSdk 36`) |
| **UI & Navigation** | Jetpack Compose BOM `2026.03.01`, Material 3, AndroidX Navigation3 `1.0.1` |
| **Persistence & Prefs** | Room `2.8.5` (with FTS4 schema v3), DataStore Preferences `1.3.0`, `kotlinx-serialization-json` `1.13.0` |
| **Imaging & Capture** | Coil `3.4.0` (`coil-compose`, `coil-video`), CameraX `1.7.0` |
| **Audio & Background** | Media3 `1.11.1`, WorkManager `2.12.0`, Biometric `1.4.0` |

---

## Local Development & Verification

### Android App

```bash
# Clone the repository
git clone https://github.com/aviisharma238/Omoide.git
cd Omoide

# Run unit tests (Windows PowerShell: .\gradlew.bat)
./gradlew testDebugUnitTest --console=plain

# Build debug and R8-minified release APKs
./gradlew assembleDebug assembleRelease --console=plain

# Install directly to a connected device via ADB
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

### Showcase Landing Page (`web/`)

A standalone monochrome Next.js (App Router, static export) + Tailwind CSS showcase site lives in [`web/`](web/package.json) and deploys cleanly to Vercel.

```bash
cd web
npm install
npm run dev      # http://localhost:3000
npm run build    # Static export to web/out/
```

**Vercel Setup**: Import `aviisharma238/Omoide` on Vercel and set **Root Directory** to `web` (static export via `next.config.ts` and `web/vercel.json`).

---

## Project Structure

```text
Omoide/
├── app/                      # Kotlin + Jetpack Compose Android application
│   ├── schemas/              # Room schema JSON exports (v1..v3)
│   └── src/main/res/font/    # Plus Jakarta Sans, Caveat, JetBrains Mono
├── docs/assets/              # Vector emblem & monochrome screen showcase PNGs
├── web/                      # Next.js + Tailwind monochrome showcase for Vercel
├── gradle/libs.versions.toml # Version catalog
└── README.md
```
