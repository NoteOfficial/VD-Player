# Remote Update Dialog (Java)

A transparent, app-integrated Android update-notice module. It reads a JSON configuration from any HTTPS Raw endpoint (GitHub Raw, Pastebin Raw, Firebase-hosted endpoint, or your own server). This project uses Java only.

## Build on GitHub Actions
1. Extract the ZIP.
2. Upload all files and folders to a GitHub repository (root must contain `settings.gradle`, `app/`, `updater/`, and `.github/`).
3. Push to `main` or `master`, or use Actions → Android Java Build → Run workflow.
4. Download the artifact `remote-update-dialog-java-build` containing `demo-app-debug.apk` and `classes.dex`.

The workflow uses JDK 17 and Gradle 8.9. It builds only `assembleDebug`; no test-report path is required.

## Integration in your own app
Copy the `updater/` module into your project and include it in settings:
```gradle
include ':updater'
```
In your app module:
```gradle
dependencies {
    implementation project(':updater')
}
```
Call from your Activity (Java):
```java
import com.premium.tkofficial.update.RemoteUpdateDialog;

RemoteUpdateDialog.mrtk(this, "https://YOUR-HOST/remote_config.json");
```
Use an HTTPS JSON URL. The library ignores config when `enabled` is false and safely ignores fetch errors. If `forceUpdate` is true, the dialog is non-cancelable; only use that setting for a valid, supported update flow. This module opens the APK URL with Android's system handler; it does not silently install APKs.

## Config schema example
```json
{
  "enabled": true,
  "forceUpdate": false,
  "versionName": "2.0.0",
  "title": "Update Available",
  "buttonText": "UPDATE NOW",
  "updateUrl": "https://example.com/app.apk",
  "content": [
    { "type": "heading", "text": "WHAT'S NEW" },
    { "type": "bullet", "text": "Performance improvements" },
    { "type": "highlight", "text": "New design" },
    { "type": "normal", "text": "Thanks for using the app." },
    { "type": "separator", "text": "" }
  ]
}
```
Line types: `heading`, `normal`, `bullet`, `highlight`, `warning`, `success`, `separator`.

## Notes
- This is a Java implementation, not Kotlin.
- Package: `com.premium.tkofficial.update` (readable module namespace, not a stealth hook).
- No hook/injection into third-party apps. Integrate with your own app source.
- GitHub Actions build has not been executed in this environment; first CI run will confirm Android SDK/Gradle build compatibility.
