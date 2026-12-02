# TK Studio — GitHub Auto Build Guide (বাংলা)

## কীভাবে কাজ করবে
- `push`, Pull Request এবং `workflow_dispatch`—তিন ক্ষেত্রেই GitHub Actions চলবে।
- JDK 17 + Gradle 8.13 + Android SDK 36 ব্যবহার হবে।
- প্রথমে Unit Test ও Lint, তারপর Debug এবং Release APK তৈরি হবে।
- APK-তে Android signing scheme v1, v2 এবং v3 enable করা আছে। এগুলো APK-এর signing scheme; v1/v2/v3 নামে আলাদা APK version নয়।
- সফল হলে Actions → Artifacts থেকে `tk-studio-apks` ডাউনলোড করা যাবে।

## স্থায়ী Release signing (গুরুত্বপূর্ণ)
GitHub Repository → Settings → Secrets and variables → Actions → New repository secret-এ নিচের চারটি Secret যোগ করুন:

1. `ANDROID_KEYSTORE_BASE64` — আপনার release `.jks` ফাইলের Base64 text
2. `ANDROID_KEYSTORE_PASSWORD` — keystore password
3. `ANDROID_KEY_ALIAS` — key alias
4. `ANDROID_KEY_PASSWORD` — key password

Secret না থাকলে Workflow সাময়িক CI key তৈরি করে Release APK sign করবে। ওই সাময়িক key দিয়ে তৈরি APK ভবিষ্যতের Release APK দিয়ে update করা যাবে না। Play Store/production update-এর জন্য স্থায়ী একই keystore ব্যবহার আবশ্যক। Keystore এবং password কখনো GitHub repository-তে commit করবেন না।

## Build চালানো
1. ZIP Extract করে সব ফাইল repository root-এ রাখুন।
2. Commit ও Push করুন।
3. GitHub → Actions → `TK Studio Android Auto Build` খুলুন।
4. সব ধাপ সবুজ হলে run-এর Artifacts থেকে `tk-studio-apks` ডাউনলোড করুন।

## ব্যর্থ হলে
Actions run খুলে `Run unit tests and lint` বা `Build Debug and Release APKs` ধাপের প্রথম `What went wrong` অংশ কপি করুন। শুধু শেষের `BUILD FAILED` লাইন যথেষ্ট নয়।
