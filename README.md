# TK OFFICIAL Cyber Dialog — Java edition

A standalone Android showcase app for the custom Cyber Dialog UI, written in Java (no Kotlin plugin/source). The GitHub Actions workflow builds the Android app and packages the compiled DEX plus two inert configuration files into a ZIP containing exactly `access`, `classes.dex`, and `hook`.

## Build automatically on GitHub
1. Upload all project contents to a repository root (keep `.github/workflows/build.yml`).
2. Push to `main` or `master`, or open Actions and run the workflow manually.
3. Download the `TK_OFFICIAL_CYBER_DIALOG` artifact from the completed run.

## Local build
Requires JDK 17, Android SDK platform 35, Build Tools 35.0.0, and Gradle 8.9:
```bash
gradle clean assembleRelease
bash scripts/package-dex.sh dist
```

## Contact link
Set `contactUrl` in `MainActivity.java` before building to configure the Contact Admin button. It is intentionally blank by default.

## Scope
The HOOK item is UI/configuration only and is not an executable hook or injector. The generated DEX is a real build output of the showcase app's Java classes. It is not a standalone drop-in dialog for every third-party APK; integration requires an authorized host app and compatible resources/context.
