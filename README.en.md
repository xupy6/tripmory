<div align="center">
  <img src="docs/assets/icon.png" width="112" alt="TripMory app icon" />
  <h1>TripMory</h1>
  <p><strong>Turn your camera roll into trips worth revisiting.</strong></p>
  <p>
    <a href="README.md">简体中文</a> ·
    <a href="https://github.com/xupy6/tripmory/releases/tag/v0.1.0-beta.1">Download Public Beta</a> ·
    <a href="https://github.com/xupy6/tripmory/issues/new/choose">Report an issue</a> ·
    <a href="https://github.com/xupy6/tripmory/discussions">Join discussions</a>
  </p>
  <p>
    <a href="https://github.com/xupy6/tripmory/releases/tag/v0.1.0-beta.1"><img src="https://img.shields.io/github/v/release/xupy6/tripmory?include_prereleases&style=flat-square&label=release" alt="Release" /></a>
    <a href="LICENSE"><img src="https://img.shields.io/github/license/xupy6/tripmory?style=flat-square" alt="License" /></a>
    <img src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=flat-square&logo=android&logoColor=white" alt="Android 8.0+" />
    <img src="https://img.shields.io/badge/Kotlin-2.0-7F52FF?style=flat-square&logo=kotlin&logoColor=white" alt="Kotlin" />
    <img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose" />
    <a href="CONTRIBUTING.md"><img src="https://img.shields.io/badge/PRs-welcome-brightgreen?style=flat-square" alt="PRs welcome" /></a>
    <img src="https://img.shields.io/badge/status-public%20beta-orange?style=flat-square" alt="Public beta" />
  </p>
</div>

![TripMory hero artwork](docs/assets/promo-hero.png)

## What is TripMory?

**TripMory** is a local-first, open-source Android app that turns your camera roll into travel memories. It automatically detects trips from your photos, regroups them by day and place, and adds maps, content collections, AI writing, and a Wrapped-style year review — so scattered photos become stories again.

- **No account, no album setup**: photos stay in your system gallery; TripMory only keeps an index and capture metadata;
- **Your photos are never uploaded**: detection, classification, maps and year review run on-device; every network feature is optional;
- **Built for revisiting**: not another gallery app, but a "what happens after the trip" experience;
- **Open source**: MIT licensed. PRs, issues and discussions are welcome.

> This is the **v0.1.0-beta.1 public beta**. The app UI is currently Simplified Chinese; an English UI is on the roadmap. App icon and promo artwork are provided/created by the project author.

## Download & install

**Latest public beta: v0.1.0-beta.1** → [GitHub Releases](https://github.com/xupy6/tripmory/releases/tag/v0.1.0-beta.1)

| Item | Details |
| --- | --- |
| Package | `TripMory-v0.1.0-beta.1.apk` (~124 MB) |
| Requirements | Android 8.0 or later (API 26+) |
| Install | Allow "install unknown apps" for your browser/file manager, or use `adb install` |
| Signing | The public beta is **debug-signed**; existing test builds can update in place and keep their data |
| SHA-256 | `7d7397a01fdf949d2d55c7a18714872edc4fa56ec50aca385bc62fbabaca6008` |

> **About the beta**: this is a public build for testing and feedback, not a production-signed release. Production signing is planned before v1.0 and will require a one-time uninstall/reinstall. There is no data export/restore yet, and uninstalling clears local app data. Your original photos remain in the system gallery and are never deleted.

## Screens

> These are **high-fidelity UI previews** created from the current interface with demo data and sample photography (Unsplash via Lorem Picsum). **No real user data is shown**; they are not device captures. Real device screenshots will be added later.

<div align="center">
  <a href="docs/assets/screens/01-home.jpg"><img src="docs/assets/screens/01-home.jpg" width="23%" alt="Home: trip cards" /></a>
  <a href="docs/assets/screens/02-trip-day.jpg"><img src="docs/assets/screens/02-trip-day.jpg" width="23%" alt="Trip detail: DAY 1, places and photos" /></a>
  <a href="docs/assets/screens/03-photo-viewer.jpg"><img src="docs/assets/screens/03-photo-viewer.jpg" width="23%" alt="Photo viewer: rounded photo, blurred theme background, AI caption" /></a>
  <a href="docs/assets/screens/04-collections.jpg"><img src="docs/assets/screens/04-collections.jpg" width="23%" alt="Collections: on-device content categories" /></a>
</div>
<div align="center">
  <a href="docs/assets/screens/05-summary.jpg"><img src="docs/assets/screens/05-summary.jpg" width="23%" alt="Summary: monthly/yearly and Year in Review entry" /></a>
  <a href="docs/assets/screens/06-moments-nine.jpg"><img src="docs/assets/screens/06-moments-nine.jpg" width="23%" alt="Moments nine-grid: curated square photos and save/share" /></a>
  <a href="docs/assets/screens/07-year-review-cover.jpg"><img src="docs/assets/screens/07-year-review-cover.jpg" width="23%" alt="Year in Review: cover" /></a>
  <a href="docs/assets/screens/08-year-review-journey.jpg"><img src="docs/assets/screens/08-year-review-journey.jpg" width="23%" alt="Year in Review: journey page" /></a>
</div>

*Sample photography via Unsplash / Lorem Picsum, used only for UI previews. The app does not bundle these images and never uploads user photos.*

## Features

### Trips that emerge from your gallery
- Scans a chosen date range and detects trips from capture time and GPS;
- Trip cards with a staggered photo collage, day count and place count;
- Trip detail with **DAY 1 / DAY 2** navigation, place groups, timeline and photo grid;
- Hide misdetected trips and restore them later.

### Footprint map
- Real GPS routes and photo map; filter by year and focus on a place;
- For real map tiles, add your own AMap Android key and consent to network access in Settings. Without a key, TripMory falls back to a local footprint sketch — no fake basemap or invented place names;
- Place names default to free BigDataCloud reverse geocoding; no AMap key is required for names.

### Content collections
- On-device ML Kit classification into nine travel themes: food, sea/lake, snow, night, city, nature, plants, animals and people;
- One best category per photo to reduce mistakes; background batches resume after interruptions;
- Works offline with no key.

### Moments nine-grid
- Open **Moments copy** from the top-right of a trip detail;
- Picks up to nine share-ready photos: screenshots skipped, ranked by resolution/place/GPS, balanced across days;
- Three natural copy styles (gentle, concise, daily), one-tap copy and system share;
- Optional AI polish with your own DeepSeek key;
- Square-cornered grid; save photos to `Pictures/TripMory` or share multiple images, ready for posting.

### AI summaries and Year in Review
- The Summary tab aggregates trips, photos, places and content categories by year/month; defaults to deterministic offline copy that only uses real data;
- Add your own **DeepSeek API key** in Settings to generate more natural summaries and Moments copy;
- In year mode, "Play Year in Review" opens five full-screen card-style pages with photos, photo strips and text, auto-playing and swipeable;
- Everything offline remains available without a DeepSeek key.

### Photo viewer
- Rounded photo, pinch-to-zoom and pan;
- Background uses a tiny blurred copy of the photo plus its theme color as fallback;
- AI caption button pinned at the top; generated captions can be copied;
- Time and place sit directly below the photo and are no longer clipped off-screen.

![TripMory feature overview](docs/assets/promo-features.png)

## Privacy & permissions

TripMory's rule is simple: **if it can be done on-device, it is; if a photo isn't needed, it isn't sent.**

- No real-time location permission; only GPS metadata embedded in photos (you can decline during the first scan and still get time-based trips);
- No account, no analytics or ad SDKs;
- Photos and originals are not uploaded. Optional network features send only the minimum data below, and only when you trigger them:
  - **BigDataCloud**: reverse-geocodes place coordinates into city/district/street labels; sends coordinates, no key required;
  - **AMap (optional)**: map tiles and POI names; requires your own Android key and consent;
  - **DeepSeek (optional)**: AI summaries/captions; requires your API key; sends trip title, days, place names, photo counts or categories as text — never original photos;
- AMap and DeepSeek keys are encrypted with Android Keystore on-device and never written to logs or the repository;
- No cloud sync, no server-side database.

Third-party services are governed by their own terms and privacy policies. See [docs/adr/0009-deepseek-ai.md](docs/adr/0009-deepseek-ai.md) and [docs/02-architecture.md](docs/02-architecture.md) (Chinese).

## Tech stack

- Kotlin 2.0 · Jetpack Compose · Material 3
- Hilt · Room (auto-migrations) · WorkManager · Coil
- AMap Android SDK (optional maps) · ML Kit Image Labeling (offline) · AndroidX Palette
- Single `:app` module; compile/target SDK 35; minSdk 26; JDK 17
- GitHub Actions: lint, unit tests, debug build

## Build from source

Requires JDK 17, Android SDK Platform 35 and Build-Tools 35.0.0. The Gradle wrapper is included.

```bash
git clone https://github.com/xupy6/tripmory.git
cd tripmory
./gradlew lintDebug testDebugUnitTest assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. Point to your SDK with `ANDROID_HOME` or an untracked `local.properties`. Never commit API keys, signing files or local SDK paths.

```bash
# unit tests only
./gradlew testDebugUnitTest
```

> On ARM64 Linux, if AAPT2 is unavailable, override it with `-Pandroid.aapt2FromMavenOverride=/path/to/aapt2`. Release APKs are built and signed locally by the maintainer; no production signing key lives in this repository.

## Project layout

```text
app/src/main/java/dev/tripmory/
├── core/            # data, scanning/trip algorithms, classification, AI, DB, secret storage
├── feature/         # trips, map, collections, insights, moments, review, settings
├── ui/              # theme, glass components, navigation, global overlays
└── ...
app/src/main/res/    # icons, strings, themes
design/              # app icon source and promo-image generator
docs/                # architecture, algorithms, test plan, ADRs, release docs
```

More design notes live in [docs/](docs/): architecture, algorithms, test plan and ADRs (Chinese).

## Roadmap

- **v0.1.x (beta)**: bug fixes, real-device compatibility, docs and tests; accessibility and English UI;
- **v0.2**: manual nine-photo selection/reordering, 3×3 collage export, data export/restore and backup;
- **v1.0**: production release signing, stable data migration, release process and community governance.

The roadmap follows user feedback. Open a [Feature Request](https://github.com/xupy6/tripmory/issues/new/choose) or start a [Discussion](https://github.com/xupy6/tripmory/discussions).

## Contributing

All contributions are welcome: code, translations, design, docs, testing and bug reports.

- Search existing issues before filing; read [CONTRIBUTING.md](CONTRIBUTING.md);
- Keep changes focused and include tests or a clear verification note;
- By participating you agree to the [Code of Conduct](CODE_OF_CONDUCT.md);
- Report vulnerabilities privately as described in [SECURITY.md](SECURITY.md); never paste keys, personal photos or private locations in public issues;
- Questions and ideas are welcome in [Discussions](https://github.com/xupy6/tripmory/discussions).

## Acknowledgements

Thanks to the open-source projects and data providers that make TripMory possible: Jetpack Compose, Hilt, Room, WorkManager, Coil, Haze, AndroidX Palette, ML Kit, AMap and DeepSeek. App icon artwork is provided by the project author; sample photos in the UI previews are from Unsplash via Lorem Picsum and are used for illustration only.

TripMory is an independent open-source project and is not affiliated with, endorsed by, or acting on behalf of Xiaohongshu, AMap, DeepSeek or Google.

## License

[MIT](LICENSE) © 2026 xupy6

If TripMory helps you revisit a trip, consider a Star — or share it with someone who loves organizing photos.
