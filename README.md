# TK OFFICIAL — Premium Cyber Dialog

Standalone Kotlin Android showcase for a custom cyber-themed dialog UI. This project provides a real Android build pipeline and GitHub Actions packaging workflow.

## Features
- Black/crimson premium cyber styling
- Custom dialog entrance animation
- ACCESS, CLASSES.DEX, and HOOK cards
- File picker demonstration
- Expandable integration points can be extended in source
- Cancel and Contact UI actions
- Automated release build and DEX packaging on GitHub Actions

## Safety scope
The HOOK section is informational/configuration-only. The generated `hook` file is documentation metadata; it does not perform code injection, hooking, bypasses, or modify third-party applications. `access` is package metadata. The generated `classes.dex` is compiled from this Android project, not a renamed APK.

## GitHub automatic build
1. Create a repository on GitHub (recommended name: `TK-OFFICIAL-CYBER-DIALOG`).
2. Upload the contents of this project to the repository root.
3. Push to `main` or `master`. The Actions workflow also supports manual dispatch.
4. Open **Actions** and select the latest successful workflow run.
5. Download the artifact named **TK_OFFICIAL_CYBER_DIALOG**. It contains `TK_OFFICIAL_CYBER_DIALOG.zip`.
6. The output ZIP contains exactly three root files: `access`, `classes.dex`, and `hook`.

## Local build (requires Android SDK)
With JDK 17, Android SDK platform 35/build-tools 35.0.0, and Gradle 8.9 installed:

```bash
gradle clean assembleRelease
bash scripts/package-dex.sh dist
```

The release DEX is extracted from the Android Gradle build intermediates and validated for DEX magic before packaging.

## Limitations
- Contact URL is not configured; the Contact button displays a setup note.
- This is a standalone UI showcase app, not a ready-made patch for a specific third-party APK or mod framework.
- Build was not executed in the creation environment; GitHub Actions is configured to perform the build and fail on errors.
