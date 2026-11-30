# Remote Update Dialog Kit (Java)

This is a transparent starter Android project for integrating a remote-configured update notice into **your own app**.

## Build
- Use JDK 17.
- Push the repository to GitHub.
- Actions runs the Android build and uploads `app-debug.apk` as an artifact.
- This starter intentionally outputs an APK, not a standalone injected DEX.

## Config
Edit `app/src/main/assets/remote_config.json` or host a JSON document over HTTPS. Keep `enabled` false until you configure a valid URL and update package behavior.

## Integration notes
Use a normal app/library integration in your own app. This starter does not include a stealth hook, code injection, or standalone DEX injector. Android's package installer requires user confirmation for ordinary apps.

## GitHub Actions
Workflow: `.github/workflows/android-build.yml`.
