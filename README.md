# TK Studio Android Project

GitHub Actions release APK workflow: `.github/workflows/build-apk.yml`.

- JDK 17
- Gradle 8.13
- Android SDK 36 / Build Tools 36.0.0
- Release APK signed with v1, v2 and v3 schemes (configured in app/build.gradle.kts)
- Artifact: `tk-studio-release-apk`

See `GITHUB_AUTO_BUILD_GUIDE_BN.md` for repository replacement steps and persistent signing secrets.

Note: the workflow has not been executed on a GitHub-hosted runner from this environment. First-run success is not guaranteed until Actions completes.
