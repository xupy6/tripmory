# Changelog

All notable changes to TripMory are documented here. The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/); versions use [Semantic Versioning](https://semver.org/).

## [Unreleased]

- Roadmap: English UI, manual Moments photo selection, 3×3 collage export, data export/restore, production signing.

## [0.1.0-beta.1] — 2026-12-18

First public beta. Debug-signed; see the release notes and README for limitations.

### Added
- Automatic trip detection from gallery photos, staggered trip cards, DAY navigation, place groups, timeline, hide/restore;
- Footprint map with real GPS routes/photo markers, year filter, place focus, fixed back button; optional AMap key with local fallback sketch;
- Free BigDataCloud reverse geocoding by default; optional AMap POI names;
- On-device ML Kit collections in nine travel categories;
- Offline monthly/yearly travel summaries; optional DeepSeek summaries requiring a user-provided key (encrypted on-device);
- Photo viewer with rounded photo, pinch zoom/pan, blurred thumbnail theme background, top AI caption with copy, time/place below the photo;
- Five-page Wrapped-style Year in Review with auto-play, swipe, page transitions and replay;
- Moments nine-grid: curated nine photos (skip screenshots, quality/day balance), square corners, three natural copy styles, AI polish, copy/share, save to `Pictures/TripMory`, share multiple photos;
- New TripMory brand name and user-provided app icon (adaptive + density fallbacks);
- Liquid-glass floating navigation, monochrome selected/unselected icons; fixed back button and home-tab return fix;
- Bilingual Chinese/English README, promo artwork, high-fidelity UI preview screenshots (demo data, no private info), contributing guide, code of conduct, security policy, issue and PR templates.

### Changed
- App/launcher name changed to English **TripMory**; brand on home is TripMory + MOMENTS;
- Home trip cards use shorter cover collages and move the photo/place note next to the title without repeating day count;
- Top day navigation labels use `DAY N` and show about three days at a time;
- AI provider replaced with DeepSeek; unreliable anonymous provider removed;
- Photo viewer uses a single bounded image request; tiny 96px blur background avoids the earlier large-bitmap crash;
- Navigation transitions disabled for immediate tap response.

### Fixed
- Photo viewer crash when opening large images;
- AI summary infinite loading;
- Photo classification expanded from four to nine categories with automatic reclassification;
- Home tab could not return from map/focus stack; map now has a fixed back button;
- AI caption and photo time were clipped off-screen;
- Gallery save/share for Moments photos; image orientation metadata included in trip detail queries.

### Security & privacy
- High-resolution photos never uploaded; network features optional and user-triggered;
- AMap and DeepSeek keys stored with Android Keystore AES-256-GCM, never logged;
- GitHub security reporting and code of conduct added.

## Earlier development milestones

Pre-release milestones M0–M3.9 are documented in [docs/adr/](docs/adr/) and the release branch history; they are not public releases.
