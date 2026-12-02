# TK Studio — GitHub Auto Build (বাংলা)

## গুরুত্বপূর্ণ: পুরোনো Workflow সরান

GitHub Actions-এ আগের রান `build-apk.yml` এবং Gradle `9.3.1` দেখাচ্ছিল। এই ZIP-এ একটিমাত্র Workflow রাখা হয়েছে: `.github/workflows/build-apk.yml`; এটি Gradle `8.13` ব্যবহার করে।

1. ZIP Extract করুন।
2. GitHub repository-তে পুরোনো ফাইলগুলোর সঙ্গে merge করবেন না। পুরোনো repository content সরিয়ে এই ZIP-এর সম্পূর্ণ content repository root-এ upload/commit করুন।
3. বিশেষ করে `.github/workflows/`-এ `build-apk.yml` ছাড়া অন্য পুরোনো Android build workflow রাখবেন না। `android-ci.yml` বা অন্য পুরোনো workflow থাকলে delete করুন।
4. Commit & push করুন। Actions-এ `Build TK Studio APK` workflow চলবে।
5. সফল হলে Actions run-এর Artifacts থেকে `tk-studio-release-apk` ডাউনলোড করুন।

## Signing

Secrets configure না থাকলে CI প্রতিবার temporary keystore বানাবে। এতে APK build এবং v1/v2/v3 signature verification হবে, কিন্তু প্রতিবার signing identity আলাদা হবে; আগের APK-এর উপর update ইনস্টল নাও হতে পারে। স্থায়ী update signing-এর জন্য Repository → Settings → Secrets and variables → Actions-এ এই চারটি secret যোগ করুন:

- `ANDROID_KEYSTORE_BASE64`
- `ANDROID_KEYSTORE_PASSWORD`
- `ANDROID_KEY_ALIAS`
- `ANDROID_KEY_PASSWORD`

Keystore তৈরি করে নিরাপদে সংরক্ষণ করুন; হারালে একই signing identity দিয়ে ভবিষ্যৎ update দেওয়া যাবে না।

## Test/Lint

এই workflow-তে release APK build-কে আগে গুরুত্ব দেওয়া হয়েছে। Unit test ও lint APK build gate-এর অংশ নয়; এগুলো আলাদা করে স্থানীয়ভাবে চালানো উচিত। Build ব্যর্থ হলে `tk-studio-gradle-diagnostics` artifact থাকলে সেটি ডাউনলোড করে পরীক্ষা করুন।

## সতর্কতা

Workflow ও Gradle configuration সংশোধন করা হয়েছে; এই পরিবেশে GitHub-hosted runner-এ remote build চালানো হয়নি। তাই GitHub Actions-এ প্রথম run সফল না হওয়া পর্যন্ত APK build নিশ্চিত বলা যাবে না।
