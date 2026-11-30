# Remote Dialog Library (Java)

এটি নিজের Android অ্যাপে ব্যবহারের জন্য একটি Java Android Library এবং Sample App।

## Build
1. ZIP Extract করে GitHub repository-তে push করুন।
2. GitHub → Actions → **Build Remote Dialog Library** → Run workflow।
3. সফল হলে `remote-dialog-build` artifact-এ `*.aar` এবং sample APK পাবেন।

## নিজের অ্যাপে ব্যবহার
Library AAR-টি আপনার Android project-এর `app/libs/` ফোল্ডারে রাখুন এবং app module-এর dependencies-এ যোগ করুন:

```gradle
dependencies {
    implementation files('libs/remote-dialog-library.aar')
}
```

Manifest-এ Internet permission রাখুন:
```xml
<uses-permission android:name="android.permission.INTERNET" />
```

Java থেকে:
```java
import com.tkofficial.remotedialog.RemoteConfig;
import com.tkofficial.remotedialog.RemoteDialog;

// সরাসরি UI preview
RemoteDialog.show(this, "Update available", "Version 1.2.0",
        "• New features\n• Bug fixes", "https://your-site.example/app");

// HTTPS JSON থেকে remote config
RemoteConfig.fetchAndShow(this, "https://your-domain.example/remote_config.json");
```

## JSON Format
`remote_config.example.json` কপি করে নিজের HTTPS hosting-এ দিন। `enabled` false করলে Dialog দেখাবে না।
`update_url` অবশ্যই নিজের অ্যাপের বৈধ HTTPS download/store URL দিন।

## গুরুত্বপূর্ণ
- এটি **AAR library**, standalone injectible DEX বা Smali hook নয়। Android app build-এর সময় Android Gradle Plugin library code-কে app-এর DEX-এ merge করে।
- Dialog-এ **Not now** আছে; অ্যাপ ব্যবহারকারীর নিয়ন্ত্রণে থাকে।
- Update URL খোলা হয় Android-এর স্বাভাবিক browser/store flow-তে; APK install করার আগে ব্যবহারকারীর সম্মতি লাগে।
- Sample config URL placeholder; বাস্তব URL বসাতে হবে।
- GitHub Actions workflow দেওয়া আছে, তবে এই ZIP তৈরির পরিবেশে Android SDK/Gradle build চালিয়ে যাচাই করা হয়নি। GitHub Actions-এ প্রথম build result দেখে নেবেন।
