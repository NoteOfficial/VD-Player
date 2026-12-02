# TK Studio

Android Studio / GitHub Actions project for TK Studio.

## GitHub Actions — automatic APK build

The workflow is located at `.github/workflows/android-ci.yml`. It runs on pushes to any branch, pull requests, and manual dispatch.

It installs JDK 21, Android SDK API 36/36.1, Build Tools 36.0.0 and Gradle 9.3.1, then compiles Kotlin, runs JVM/Robolectric tests, builds and verifies a Debug APK.

After a successful run, download `tk-studio-debug-apk` from the run's **Artifacts** section in GitHub Actions. Extract it to get `app-debug.apk`.

See [GITHUB_AUTO_BUILD_GUIDE_BN.md](GITHUB_AUTO_BUILD_GUIDE_BN.md) for Bengali setup instructions.

## Important

This ZIP does not include `gradlew` or `gradle/wrapper/gradle-wrapper.jar`. The GitHub workflow therefore installs Gradle 9.3.1 directly and runs `gradle ...`; do not use `./gradlew` unless a valid Gradle Wrapper is added.

The workflow builds a debug APK. A production release APK requires your own signing keystore and GitHub Actions secrets; never commit a private keystore or passwords.

## Open locally

Open the extracted project root in Android Studio. The project uses Kotlin and Jetpack Compose.
