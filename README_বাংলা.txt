TK CORE — আপডেট ডায়ালগ (গ্লাস কার্ড, JSON রিমোট কন্ট্রোল, ২টা হুক)
==================================================================

কিটে যা আছে
------------
classes/com/mrtk/core/TKCore.java    -> ইঞ্জিন + ডায়ালগের পুরো কোড
classes/com/mrtk/core/TKGate.java    -> হুক ১ এর জন্য (Manifest provider)
classes/com/tkofficial/.../gift.java -> খালি ফাইল (আগের gift ডায়ালগ dex থেকে বাদ দিতে)
.github/workflows/build.yml          -> আগের মতোই, বদলানো হয়নি
access/MrtkLogo.png                  -> চ্যানেলের লোগো (নমুনা, নিজেরটা দিন)
config.json                          -> কন্ট্রোল ফাইল (এটা অনলাইনে রাখবেন)
hook/hook_1_manifest.xml             -> হুক ১
hook/hook_2_smali.smali              -> হুক ২

dex এর ভেতরে নাম: com.mrtk.core (ক্লাস TKCore, TKGate)

১) GitHub এ বসানো
-----------------
- ZIP আগের মতোই Upload ZIP -> Extract -> Push করুন।
- রিপোজিটরিতে আগের প্রজেক্টের ফোল্ডার (classes/com/logwar..., classes/com/tk/timertkd...) থাকলে
  একবার মুছে দিন, নাহলে সেগুলোও dex এ ঢুকবে। (পুরনো gift এর জায়গায় খালি ফাইল বসে যাবে, ওটা নিয়ে ভাবতে হবে না।)
- Actions এ সবুজ ✓ এলে output/classes.dex নামান।

২) config.json অনলাইনে রাখা
--------------------------
- config.json ফাইলটা GitHub (raw লিংক), Pastebin (raw লিংক) বা Firebase এ রাখুন।
- লিংক https এর হতে হবে। পরে শুধু এই ফাইল বদলালেই ডায়ালগ বদলে যাবে, APK আবার বানাতে হবে না।
- raw লিংকের উদাহরণ: https://raw.githubusercontent.com/আপনি/রিপো/main/config.json
- লেখার আগে jsonlint.com এ ফাইলটা পরীক্ষা করুন। ভুল JSON হলে ডায়ালগ কিছুই বদলাবে না (আগেরটাই চলবে)।

৩) হুক ১: Manifest (সবচেয়ে সহজ)
--------------------------------
1. MT Manager এ APK খুলুন, classes.dex এর পরের ফাঁকা নম্বরে নামানো dex যোগ করুন (যেমন classes4.dex)।
2. AndroidManifest.xml খুলুন। <application> ট্যাগের ভেতরে hook/hook_1_manifest.xml এর <provider> অংশ বসান।
   - authorities এ আপনার অ্যাপের প্যাকেজ নাম + .mrtkgate লিখুন (সবার আলাদা হতে হবে)।
   - mrtk_src এ config.json এর লিংক দিন।
3. মেনিফেস্টে INTERNET পারমিশন না থাকলে যোগ করুন:
   <uses-permission android:name="android.permission.INTERNET"/>
4. সেভ -> সাইন করে ইনস্টল। অ্যাপ চালু হলে Android নিজেই TKGate চালায়, কোনো smali লাগে না।
   যে স্ক্রিন সামনে আসবে সেখানেই ডায়ালগ আসবে।
   নির্দিষ্ট স্ক্রিনে সীমিত রাখতে config.json এর "screens" ব্যবহার করুন।

৪) হুক ২: Smali (নির্দিষ্ট স্ক্রিনের জন্য)
-----------------------------------------
1. launcher Activity এর smali খুলুন, onCreate মেথড খুঁজুন।
2. "invoke-super ...onCreate" লাইনের ঠিক নিচে hook/hook_2_smali.smali এর ২ লাইন বসান। লিংক নিজেরটা দিন।
3. ⚠ মেথডে ".locals 0" থাকলে ".locals 1" করুন, নাহলে অ্যাপ ক্র্যাশ করবে।
4. ওই Activity খুললে তবেই ডায়ালগ চলে (অন্য স্ক্রিনে না)।
5. হুক ১ আর ২ একসাথে রাখলেও সমস্যা নেই, ডায়ালগ একবারই দেখাবে।
6. এখানেও INTERNET পারমিশন লাগে।

৫) config.json
--------------
key       গোপন চাবি। না মিললে ডায়ালগ এই JSON নেবে না। মুছবেন বা বদলাবেন না।
enabled   true চালু, false বন্ধ
force     true হলে বন্ধ করা বা "পরে" কোনোটাই থাকে না
later     true হলে "Later" বাটন দেখায়, false হলে দেখায় না
time      1M = ১ মিনিট, 1H = ১ ঘণ্টা, 1D = ১ দিন
theme     "dark" (ঘুরন্ত RGB বর্ডার) বা "light"
version   ফাঁকা "" হলে সবসময় দেখাবে। "6.2.0" দিলে শুধু পুরনো ভার্সনে দেখাবে (ভার্সন স্ক্রিনে লেখা হয় না)
title, badge, features (৪টা পর্যন্ত), button, url

দ্রষ্টব্য: force true রেখে version ফাঁকা রাখলে আপডেট করা অ্যাপেও ডায়ালগ আটকে থাকবে।
পুরনো config.json এই dex এ চলবে না, নতুনটা আপলোড করুন।
