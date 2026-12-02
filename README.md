# TK Studio Android Project

Kotlin + Jetpack Compose Android application.

## GitHub CI
The `.github/workflows/android-ci.yml` workflow automatically runs tests, lint, Debug APK build, Release APK build, APK signature verification, and uploads the APK artifacts. See `GITHUB_AUTO_BUILD_GUIDE_BN.md` for Bengali setup instructions and persistent release-signing secrets.

Toolchain pinned for CI: JDK 17, Gradle 8.13, Android Gradle Plugin 8.13.2, Kotlin 2.2.21, KSP 2.2.21-2.0.4, Android SDK 36.
