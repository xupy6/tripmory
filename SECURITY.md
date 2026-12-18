# Security Policy

TripMory is a local-first app that can hold **personal location data** (photo coordinates and place history) and, optionally, your **DeepSeek / AMap API keys**. We take reports seriously.

## Supported versions

| Version | Status |
| --- | --- |
| `v0.1.0-beta.1` and later beta builds | Supported for security fixes |
| Older local development builds (`m3.x`) | Not supported |

## Reporting a vulnerability

**Do not open a public issue** for a security or privacy problem. Use GitHub's private vulnerability reporting:

1. Go to the repository's **Security** tab → **Advisories** → **Report a vulnerability**;
2. Or use this direct link: <https://github.com/xupy6/tripmory/security/advisories/new>;
3. Include: affected version, device/Android version, reproduction steps, impact and any relevant redacted logs. Do **not** send real API keys or personal photos; use dummy values where possible.

Please give us a reasonable window to investigate and release a fix before public disclosure. We will credit reporters in the advisory unless you prefer to remain anonymous.

## Scope

In scope:

- Leakage of encrypted API keys or secret storage contents;
- Unauthorized collection or transmission of photos, GPS data or location history;
- Bypass of consent/opt-in network gating for AMap or DeepSeek;
- Remote code execution via imported files, intents or deep links;
- Vulnerabilities in our own code or dependency configuration that affect users.

Out of scope:

- Security problems that exist only in third-party services (AMap, DeepSeek, BigDataCloud, Google ML Kit, GitHub) — report those to the respective provider;
- Attacks requiring a rooted device, a malicious accessibility service, or physical access with unlocked bootloader/ADB;
- Spam or social engineering not involving credentials or user data;
- Issues in unsupported/outdated builds.

## Safe disclosure & no secrets

- Never paste real DeepSeek or AMap keys into issues, PRs, discussions, commit messages or screenshots;
- Public data in a bug report should be redacted (locations, faces, timestamps, account names);
- The app is a public beta; there is no bug bounty at this time. We still appreciate responsible reports and will acknowledge them.

## Release signing

The public beta is debug-signed. Production signing will be introduced before v1.0; the key will never be committed to this repository.
