# TK Java Android

Created with **TK Studio** as a complete Java Android Material 3 Gradle project.

## Configuration
- **Package ID:** `com.tkofficial.javaandroid`
- **Build DSL:** Kotlin DSL (`.kts`)
- **AGP / Gradle:** `8.7.3` / `8.9`
- **Min / Target SDK:** `24` / `35`
- **Brand Accent:** `#4169FF`
- **Entry Source:** `app/src/main/java/com/tkofficial/javaandroid/MainActivity.java`

## How to Build Real APK & AAB
Because Android OS blocks desktop `javac` / Gradle daemon execution on-device, push this project via **TK Git / GitHub CI** (which runs `.github/workflows/tk_android_ci.yml`) or open it directly in Android Studio on desktop:

```bash
gradle :app:assembleDebug :app:bundleDebug
```

> Note: `gradle-wrapper.jar` is intentionally omitted to avoid bundling unverified binaries. GitHub Actions CI automatically bootstraps Gradle `8.9`.
