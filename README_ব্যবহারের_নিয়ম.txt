TK Mod Dialog Kit - ব্যবহারের নিয়ম
====================================

ফোল্ডারে কী কী আছে
-------------------
assets/logo.png                      -> আপনার লোগো (এখন একটা TK প্লেসহোল্ডার আছে, নিজেরটা দিয়ে বদলান)
classes/com/tk/dialog/ModDialog.java -> ডায়ালগের মূল কোড (এটা থেকেই dex হবে)
hook/hook.smali                      -> MainActivity তে বসানোর এক লাইনের hook

ধাপ ১: নিজের তথ্য বদলান
-----------------------
ModDialog.java ফাইলের উপরে "এখানে শুধু নিজের তথ্য বদলান" অংশে:
  TITLE        -> উপরের বড় নাম
  SUBTITLE     -> সবুজ ছোট লেখা (modded by ...)
  CARD_TITLE / CARD_SUB -> MODS / PREMIUM FEATURES
  CONTACT_URL  -> Contact Admin চাপলে যে লিংক খুলবে (Telegram/YouTube)
  FEATURES     -> কার্ডে চাপ দিলে যে লিস্ট খুলবে
  (FEATURES খালি রাখলে ({}) কার্ড খুলবে না)

ধাপ ২: ModDialog.java থেকে dex বানান (যেকোনো একটা উপায়)
-----------------------------------------------------
উপায় ক) ফোনে AIDE দিয়ে
  1. AIDE তে নতুন Android App প্রজেক্ট খুলুন (Java)।
  2. প্রজেক্টে com/tk/dialog নামে package বানিয়ে ModDialog.java পেস্ট করুন।
  3. Build করুন, তারপর বানানো APK টা zip হিসেবে খুলে classes.dex বের করুন।

উপায় খ) Android Studio দিয়ে
  1. যেকোনো খালি প্রজেক্টে ModDialog.java বসিয়ে Build > Build APK।
  2. APK খুলে classes.dex বের করুন।

বের করা classes.dex এর নাম বদলে দিন (নিচে ধাপ ৩ দেখুন)।

ধাপ ৩: আপনার টার্গেট APK তে যোগ করুন (MT Manager / APK Editor)
------------------------------------------------------------
1. logo.png কে টার্গেট APK এর assets/ ফোল্ডারে কপি করুন।
   (চাইলে banner.png ও দিতে পারেন, না দিলে ব্যানার দেখাবে না।)
2. dex টা APK এর রুটে কপি করুন। APK তে যদি classes.dex, classes2.dex থাকে
   তাহলে নতুনটার নাম দিন classes3.dex (মানে পরের ফাঁকা নম্বর)।
3. MainActivity.smali খুলুন (AndroidManifest এ launcher activity কোনটা দেখে নিন)।
4. onCreate মেথডে invoke-super লাইনের নিচে hook.smali এর এই লাইনটা বসান:

   invoke-static {p0}, Lcom/tk/dialog/ModDialog;->show(Landroid/app/Activity;)V

5. সেভ করে APK রি-সাইন (sign) করে ইনস্টল করুন।

সমস্যা হলে
-----------
- ডায়ালগ আসছে না: MainActivity ঠিক আছে কিনা দেখুন (manifest এ যেটা LAUNCHER সেটা)।
- লোগো আসছে না: assets/logo.png নামটা ছোট হাতের অক্ষরে ঠিক আছে কিনা দেখুন।
- অ্যাপ ক্র্যাশ: dex এর নাম আগের কোনো dex এর সাথে মিলে গেছে কিনা দেখুন।
- ডায়ালগের কোড নিজে থেকেই try/catch এ মোড়ানো, তাই ডায়ালগে সমস্যা হলেও মূল অ্যাপ ক্র্যাশ করবে না।

"Don't show again" টগল অন করলে ওই ফোনে ডায়ালগ আর আসবে না। আবার দেখতে অ্যাপের data clear করুন।
