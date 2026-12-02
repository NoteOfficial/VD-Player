# TK Studio — GitHub Auto Build (বাংলা)

## কীভাবে অটোমেটিক APK তৈরি হবে

এই প্রজেক্টে GitHub Actions workflow আছে:

`.github/workflows/android-ci.yml`

এখন যেকোনো branch-এ `push` বা Pull Request হলে workflow চলবে। GitHub-এর **Actions** tab থেকে `TK Studio Android CI` চালু হয়েছে কি না দেখা যাবে। চাইলে `Run workflow` দিয়েও ম্যানুয়ালি চালানো যাবে।

## Workflow কী করে

1. JDK 21 সেটআপ করে।
2. Android SDK এবং প্রয়োজনীয় API 36 / 36.1 ও Build Tools 36.0.0 ইনস্টল করে। SDK ইনস্টল ব্যর্থ হলে workflow আর চুপচাপ এগোবে না; স্পষ্টভাবে fail করবে।
3. Gradle 9.3.1 সেটআপ করে।
4. CI-এর জন্য অস্থায়ী debug keystore তৈরি করে (এটি আপনার ব্যক্তিগত release key নয়)।
5. Kotlin compile, JVM/Robolectric unit test এবং Debug APK build চালায়।
6. APK signature ও 4-byte alignment যাচাই করে।
7. `tk-studio-debug-apk` নামে installable APK artifact আপলোড করে। Test report আলাদা artifact-এ থাকবে।

## APK কোথায় পাবেন

Build সফল হলে:

1. GitHub repository → **Actions**
2. সফল `TK Studio Android CI` run খুলুন
3. পেজের নিচে **Artifacts** থেকে `tk-studio-debug-apk` ডাউনলোড করুন
4. ZIP extract করে `app-debug.apk` ফোনে ইনস্টল করুন

## প্রথমবার GitHub-এ আপলোড

প্রজেক্টের ZIP extract করে ফোল্ডারের ভেতরের ফাইলগুলো repository-র root-এ রাখুন। `.github/workflows/android-ci.yml` যেন ঠিক ওই path-এ থাকে; তার আগে আরেকটি অতিরিক্ত parent folder যেন না থাকে।

তারপর `main`, `master` অথবা অন্য যেকোনো branch-এ push করুন। এখন workflow সব branch-এর push-এ trigger হবে।

## Release APK সম্পর্কে

এই workflow স্বয়ংক্রিয়ভাবে **Debug APK** বানায়। Play Store বা production release-এর জন্য নিজের upload keystore এবং GitHub Actions Secrets (`KEYSTORE_PATH`/keystore file, `STORE_PASSWORD`, `KEY_PASSWORD`) আলাদাভাবে নিরাপদে configure করতে হবে। Debug keystore-কে release signing key হিসেবে ব্যবহার করবেন না।

## Build fail হলে

Actions → failed run → লাল চিহ্নযুক্ত step খুলে error log দেখুন। `Compile, run tests and assemble Debug APK` step-এর প্রথম `* What went wrong:` বা `e:` error-টাই সাধারণত মূল কারণ। সেই log কপি করে দিলে নির্দিষ্ট Kotlin/Gradle error ঠিক করা যাবে।

## গুরুত্বপূর্ণ প্রকল্প-তথ্য

বর্তমান ZIP-এ `gradlew` এবং `gradle/wrapper/gradle-wrapper.jar` নেই। তাই workflow ইচ্ছাকৃতভাবে `gradle/actions/setup-gradle` দিয়ে Gradle 9.3.1 ইনস্টল করে `gradle` কমান্ড চালায়; `./gradlew` চালায় না। স্থানীয় কম্পিউটারে wrapper ছাড়া `./gradlew` চালালে কাজ করবে না।
