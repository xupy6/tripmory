# Contributing to TripMory

Thanks for considering a contribution! TripMory is an early-stage, local-first Android app, and feedback from real trips is exactly how it gets better. This guide covers the practical bits; be kind, be specific, and you'll fit right in.

> 欢迎贡献！中文 issue / PR 完全可以；下面用英文写是为了方便更多贡献者阅读。

## Before you start

- Read the [Code of Conduct](CODE_OF_CONDUCT.md) and [Security Policy](SECURITY.md).
- For bugs, search existing [issues](https://github.com/xupy6/tripmory/issues) first. For open-ended ideas, start a [Discussion](https://github.com/xupy6/tripmory/discussions).
- Never paste API keys, personal photos, home locations or account details into an issue, PR, commit or screenshot. Redact them first.
- For security problems, do **not** open a public issue; follow [SECURITY.md](SECURITY.md).

## Ways to help

- **Bug reports** — include app version, Android version/device, exact steps, expected vs actual behaviour and whether it reproduces after a reinstall.
- **Feature requests** — explain the trip/photo workflow you are trying to improve; mockups and examples help.
- **Code** — bug fixes, tests, accessibility, performance, English UI strings and reliability improvements are all valuable.
- **Design & docs** — promo art, icons, translations, README/ADR improvements.
- **Testing** — install the public beta and tell us what breaks on your device.

## Development setup

Requirements:

- JDK 17
- Android SDK Platform 35 and Build-Tools 35.0.0
- Git and the Gradle wrapper included in this repository

```bash
git clone https://github.com/xupy6/tripmory.git
cd tripmory
./gradlew lintDebug testDebugUnitTest assembleDebug
```

- Debug APK: `app/build/outputs/apk/debug/app-debug.apk`
- On ARM64 Linux, if AAPT2 cannot run, add `-Pandroid.aapt2FromMavenOverride=/path/to/aapt2`.
- Do not commit `local.properties`, API keys, keystores or build outputs. They are ignored by default; keep it that way.

## Pull request process

1. Fork and branch from `main` (e.g. `fix/map-back`, `feat/moments-selection`).
2. Keep the change focused; separate unrelated refactors into another PR.
3. Add or update JVM tests where behaviour changes. UI changes should include a short description or a non-private screenshot/recording.
4. Run `./gradlew lintDebug testDebugUnitTest assembleDebug` before opening the PR.
5. Fill in the PR template: what changed, why, how it was verified, and what remains.
6. Be responsive to review comments. Small follow-up commits are fine; we prefer clarity over cleverness.

### Code conventions

- Kotlin/Compose style as used in the repo; small composables, state hoisting, and existing design components (`IosCard`, `IosPill`, `GlassPanel`, etc.) where appropriate.
- Keep the glass/monochrome navigation language: selected = black/ink, unselected = muted gray; no blue navigation chrome.
- Preserve local-first behaviour: new network calls must be optional, user-triggered, documented and covered by explicit consent where applicable.
- Do not log secrets, photo coordinates or personal paths. Use the encrypted secret store for keys.
- Database changes require a Room schema file and an auto-migration; never ship destructive migrations.
- New features should work without any API key unless a key is explicitly required and explained (AI features are the current exception).

## Issue quality

A great bug report includes:

- TripMory version (Settings or release tag) and Android/device model;
- Steps to reproduce, with the screen/entry point;
- Expected vs actual result;
- Whether it happens with a fresh install / different trip / no DeepSeek or AMap key;
- Redacted logs or screenshots if available.

AI/network bugs: please say whether a DeepSeek key is configured, and never include the key or its contents.

## Licensing

By submitting a contribution you agree that it is licensed under the project's [MIT License](LICENSE), and that you have the right to submit it. No separate CLA is required.

## Recognition

Contributors are credited through Git history and, for notable contributions, in release notes. Thank you for helping make TripMory better.
