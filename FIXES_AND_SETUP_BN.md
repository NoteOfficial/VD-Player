# TK Studio — ফিক্স তালিকা ও সেটআপ গাইড

> গুরুত্বপূর্ণ: এই ফিক্সগুলো কোড পড়ে ও যাচাই করে করা হয়েছে, কিন্তু যে পরিবেশে করা হয়েছে সেখানে ইন্টারনেট ও Kotlin কম্পাইলার ছিল না,
> তাই **এখানে বিল্ড চালানো যায়নি**। প্রথম GitHub push-এর পর Actions ট্যাবে বিল্ড/টেস্ট সবুজ কি না দেখে নিন।
> কিছু লাল হলে Actions-এর error লগ আমাকে পাঠান, ঠিক করে দেব।

## কী কী ফিক্স হয়েছে

### GitHub পুশ ও CI
1. **এক পুশ = এক commit = একটাই CI run।** আগে প্রতি ফাইলে আলাদা commit হতো (৫০ ফাইল = ৫০টা বিল্ড)। এখন Git Data API দিয়ে সব বদল একটাই commit-এ যায়। অপরিবর্তিত ফাইল আপলোড হয় না (blob SHA মিলিয়ে)।
2. ফাইলের নামে স্পেস/বাংলা/বিশেষ চিহ্ন থাকলে এখন ভাঙে না (URL encode)। লোকালি ডিলিট করা ফাইল শুধু GitHub-এ থাকলেই মোছা হয়; error হলে চুপচাপ উপেক্ষা হয় না।
3. রেট-লিমিট (429/403) এলে নিজে অপেক্ষা করে আবার চেষ্টা করে। রিমোট commit-এর আসল সময় দেখায়। শাখার নাম URL-safe। খালি রিপোজিটরিতেও কাজ করে।
4. `android-ci.yml`-এ `concurrency` যোগ হয়েছে: একই branch-এ নতুন push এলে পুরনো রান বাতিল হয়।
5. **স্থায়ী debug সিগনেচার:** `debug.keystore.base64` রিপোতে আছে, তাই প্রতিটি CI APK আগেরটার ওপর **আপডেট** হিসেবে ইনস্টল হবে (আনইনস্টল লাগবে না)। চাইলে নিজের কী `DEBUG_KEYSTORE_BASE64` Secret-এ দিন, সেটা অগ্রাধিকার পাবে।
6. নতুন workflow: `android-pr.yml` (Pull Request চেক, কোনো Secret ছাড়া) ও `android-release.yml` (Signed release APK + AAB, tag `v*` বা হাতে চালিয়ে)।
7. OkHttp-তে write/read timeout বাড়ানো হয়েছে। অব্যবহৃত `logging-interceptor`, `secrets`, `google-services` প্লাগিন সরানো হয়েছে।

### সাইনিং (Signing Wizard)
8. **এখন আসল keystore বানায়:** self-signed X.509 সার্টিফিকেট (আপনার CN/Org/Country/Validity সহ) + পাসওয়ার্ড-সুরক্ষিত **PKCS#12 (`.p12`)** ফাইল। Gradle ও apksigner সরাসরি ব্যবহার করতে পারবে।
9. Fingerprint এখন **সার্টিফিকেটের** SHA-256 (keytool ও Play Console-এর সাথে মেলে)। alias ডুপ্লিকেট আটকানো হয়, key মুছলে এক্সপোর্ট কপিও মোছে।
10. Export চাপলে সিস্টেম Share শিট খোলে (আগে ফাইলটা অ্যাপের ভেতরে আটকে থাকত)। পুরনো `.tkkey` কী আগের মতোই চলবে।

### সিকিউরিটি
11. PBKDF2: ব্যাকআপ ও কী-ভল্ট ১২,০০০ → ৬,০০,০০০; PIN ২৪,০০০ → ১,৫০,০০০। পুরনো ব্যাকআপ/PIN খোলে, PIN সঠিকভাবে দিলে নিজে আপগ্রেড হয়।
12. **App Lock ওভারলে** এখন পুরো অস্বচ্ছ ও টাচ আটকায় (আগে পেছনের UI-তে টাচ যেত)। লক চালু থাকলে `FLAG_SECURE` (স্ক্রিনশট/রিসেন্ট প্রিভিউ বন্ধ)।
13. PIN ভুল-চেষ্টার কাউন্টারে race condition সরানো, ফাইল লেখা atomic।
14. FileProvider আগে পুরো `tkstudio/` ও পুরো cache খুলে রেখেছিল; এখন শুধু শেয়ারযোগ্য ফোল্ডার (vault/keys কখনোই নয়)।
15. Backup/APK/ZIP: zip-bomb সীমা (এন্ট্রি ও সাইজ), `a..b.txt`-এর মতো নাম আর false-positive নয়, পুরনো extract ফোল্ডার নিজে মোছে, বড় ব্যাকআপে OOM-এর বদলে পরিষ্কার error।

### কোড ও স্থিতিশীলতা
16. হাতে লেখা Base64 এখন strict (ভুল/অসম্পূর্ণ ইনপুটে error, চুপচাপ ভুল ডাটা নয়)।
17. Room DB খোলা আর main thread-এ ফাইল কপি করে না; ব্যাকআপ WAL-সহ সম্পূর্ণ ও কনসিস্টেন্ট।
18. APK **Install**: ম্যানিফেস্টে `REQUEST_INSTALL_PACKAGES` যোগ; অনুমতি না থাকলে "Install unknown apps" সেটিংস খোলে।
19. Adaptive আইকন থেকে ভাঙা `monochrome` লেয়ার সরানো। Settings-এর একটি কম্পাইল-ভাঙা স্ট্রিং ঠিক করা হয়েছে।
20. নতুন টেস্ট: `FixesVerificationTest` (সার্টিফিকেট/PKCS12, Base64, PIN, ZIP)।

## GitHub-এ অটো বিল্ড চালু করার ধাপ
1. GitHub-এ রিপোজিটরি বানান, এই প্রজেক্টের সব ফাইল (লুকানো `.github` ফোল্ডারসহ) আপলোড/পুশ করুন।
2. **Actions** ট্যাবে `TK Studio Android CI` চলবে। শেষ হলে রানের নিচে **Artifacts → tk-studio-debug-apk-N** থেকে APK নামান।
3. এরপর থেকে `main`/`master`-এ প্রতিটি push-এ নিজে বিল্ড হবে।

## Signed Release APK (Play Store / নিজের কী)
1. অ্যাপের Signing Wizard-এ কী বানান → Export → `.p12` ফাইল সেভ করুন। (পাসওয়ার্ড কমপক্ষে ১২ অক্ষরের দিন।)
2. টার্মিনালে: `base64 -w0 my-key.p12` → ফলাফল কপি করুন।
3. GitHub → Settings → Secrets and variables → Actions-এ যোগ করুন:
   `RELEASE_KEYSTORE_BASE64` (উপরের base64), `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS` (কী-র alias), `RELEASE_KEY_PASSWORD` (না দিলে store password)।
4. `git tag v0.6.9 && git push --tags` অথবা Actions → **TK Studio Android Release → Run workflow**।
   কীস্টোর কখনো রিপোতে commit করবেন না (`.gitignore` এ `*.jks`/`*.p12` ব্লক করা আছে)।

## লোকালি বিল্ড
- Android Studio-তে প্রজেক্ট Open করুন; Gradle 9.3.1 নিজে নামবে।
- টার্মিনালে `./gradlew` চাইলে একবার চালান: `gradle wrapper --gradle-version 9.3.1` (এর `gradle-wrapper.jar` এখানে বানানো যায়নি)।

## যা এখনও আপনার হাতে
- `assembleRelease` চলতে আপনার নিজস্ব keystore ও Secrets লাগবেই (উপরের ধাপ)।
- সার্টিফিকেট self-signed: Play Store-এ আপলোডের জন্য ঠিক আছে (Play App Signing ব্যবহার করুন)।
- আসল ডিভাইসে একবার পরীক্ষা করুন: App Lock, Install বাটন, Share শিট।
