timertkD - আপডেট ডায়ালগ কিট (সম্পূর্ণ বাংলা গাইড)
====================================================

কিটের ফাইল
----------
classes/com/tk/timertkd/TimerTkD.java   <- পুরো ডায়ালগের কোড (এক ফাইল)
.github/workflows/build.yml             <- GitHub এ নিজে নিজে classes.dex বানায়
hook.smali                              <- MainActivity তে বসানোর এক লাইন
control.json                            <- আপনার রিমোট কন্ট্রোল JSON (নমুনা)
control.test.json                       <- টেস্টের জন্য ছোট সময়ের JSON
control-json-ব্যাখ্যা.txt                <- প্রতিটা ঘরের কাজ

ধাপ ১: JSON লিংক বসানো
-----------------------
TimerTkD.java এর উপরের দিকে এই লাইন আছে:
    static final String CONTROL_URL = "https://pastebin.com/raw/YOUR_ID";
YOUR_ID এর জায়গায় নিজের JSON এর raw লিংক দিন। শুধু এই এক লাইনই বদলাবেন।

ধাপ ২: JSON অনলাইনে রাখা
-------------------------
(ক) Pastebin: control.json এর লেখা পেস্ট করে Create করুন। তারপর raw লিংক নিন:
    https://pastebin.com/raw/আপনার_আইডি
(খ) GitHub: আলাদা একটা রিপোজিটরিতে control.json রাখুন, ফাইল খুলে Raw চাপুন, ওই লিংক নিন।
(গ) Firebase: Realtime Database এ JSON বসিয়ে লিংকের শেষে .json লিখুন।
লিংক অবশ্যই https এবং raw (সাধারণ লেখা) হতে হবে। পরে JSON বদলালেই ডায়ালগ বদলে যাবে,
আবার APK বানাতে হবে না।

ধাপ ৩: ফোন থেকে GitHub এ ফাইল বসানো
-------------------------------------
১. GitHub এ নতুন রিপোজিটরি বানান (Add a README ফাইল ছাড়া হলেও চলে)।
২. Add file > Create new file চাপুন।
৩. ফাইলের নামের ঘরে লিখুন:   classes/com/tk/timertkd/TimerTkD.java
   (স্ল্যাশ / লিখলেই ফোল্ডার নিজে তৈরি হয়)
৪. TimerTkD.java এর পুরো লেখা কপি করে পেস্ট করুন, Commit changes চাপুন।
৫. আবার Create new file চাপুন, নাম লিখুন:   .github/workflows/build.yml
   build.yml এর লেখা হুবহু পেস্ট করে Commit করুন। (এটা সবার শেষে করবেন)
৬. Actions ট্যাবে গিয়ে দেখুন বিল্ড চলছে। সবুজ টিক এলে সফল।
৭. রিপোজিটরিতে output/classes.dex নামে ফাইল তৈরি হবে।

ধাপ ৪: classes.dex ডাউনলোড
---------------------------
রিপোজিটরিতে output ফোল্ডার > classes.dex খুলুন > Download raw file (বা Download) চাপুন।
(অথবা Actions > ওই রান > নিচে Artifacts এ classes-dex ডাউনলোড করুন, ZIP খুলে নিন।)

ধাপ ৫: MT Manager এ APK তে বসানো
---------------------------------
১. MT Manager এ APK খুলুন (ট্যাপ করে View)।
২. APK তে যেসব dex আছে দেখুন (classes.dex, classes2.dex ...)। পরের ফাঁকা নম্বর ঠিক করুন।
   যেমন classes.dex আর classes2.dex আছে, তাহলে আপনারটা classes3.dex নামে বসাবেন।
৩. ডাউনলোড করা classes.dex কে নাম বদলে (যেমন classes3.dex) APK এর ভেতরে কপি/পেস্ট করুন।
৪. MainActivity এর ক্লাস খুলুন (DEX Editor++), onCreate মেথড খুঁজুন।
৫. এই লাইনের ঠিক নিচে hook.smali এর লাইনটা বসান:
       invoke-super {p0, p1}, Landroid/app/Activity;->onCreate(Landroid/os/Bundle;)V
       invoke-static {p0}, Lcom/tk/timertkd/TimerTkD;->show(Landroid/app/Activity;)V
৬. সেভ করুন, বের হয়ে APK সাইন করে ইনস্টল করুন।

ধাপ ৬: INTERNET পারমিশন দেখা
-----------------------------
AndroidManifest.xml খুলে দেখুন এই লাইন আছে কিনা:
    <uses-permission android:name="android.permission.INTERNET"/>
না থাকলে <manifest ...> এর ঠিক নিচে বসান।

ধাপ ৭: টেস্ট করা
-----------------
১. প্রথমে control.test.json ব্যবহার করুন (সময় 30s/1m/5m)। নিজের JSON এর জায়গায় বসান।
২. অ্যাপ খুলুন। ডায়ালগ আসবে: রকেট, লোগো, বাটন সব চলবে।
৩. Remind me later চাপুন। গ্লাস টাইমার স্ক্রিন আসবে, উপরে বাকি সময় কমতে থাকবে।
   চাইলে অন্য সময়ের চিপ চাপুন। Cancel চাপলে ডায়ালগ বন্ধ হবে।
৪. সময় শেষ হলে (অ্যাপ খোলা থাকলে) ডায়ালগ নিজে আবার আসবে।
   অ্যাপ বন্ধ করে খুললেও সময় না ফুরোলে আসবে না, ফুরোলে আসবে।
৫. টেস্ট শেষে আবার আসল সময়ের JSON দিন। টেস্টে আটকে গেলে অ্যাপের Data মুছলে টাইমার রিসেট হয়।

Later/Cancel এর নিয়ম
--------------------
- Later চাপলেই প্রথম অপশনের সময় চালু হয় এবং টাইমার স্ক্রিন আসে।
- অন্য সময়ের চিপ চাপলে ওই সময় চালু হয়।
- Cancel চাপলে স্ক্রিন বন্ধ হয়, নির্বাচিত সময় পর্যন্ত ডায়ালগ আর আসে না।
- সময় শেষে ডায়ালগ নিজে সামনে আসে।
- later_enabled: false করলে Later বাটন থাকে না, শুধু Update থাকে।

থিম
---
"theme": "auto" দিলে ফোনের Dark/Light মোড অনুযায়ী নিজে বদলায়।
"dark" বা "light" দিলে সবসময় ওটাই থাকে।

সাধারণ সমস্যা ও সমাধান
------------------------
- GitHub Actions এ লাল ✗: বিল্ডের এররের লেখা কপি করে AI কে দিন, বলুন
  "এই বিল্ড এরর ঠিক করো, শুধু যেটুকু ভুল সেটুকুই বদলাবে"।
- ডায়ালগ আসছে না:
  ১) CONTROL_URL ঠিক আছে কিনা (https, raw লিংক)। লিংকটা ব্রাউজারে খুলে শুধু JSON দেখা যায় কিনা দেখুন।
  ২) JSON এ "enabled": true আছে কিনা, JSON এর কমা/কোটেশন ঠিক আছে কিনা (jsonlint.com এ দেখুন)।
  ৩) INTERNET পারমিশন আছে কিনা।
  ৪) hook সঠিক জায়গায় (MainActivity এর onCreate) বসেছে কিনা এবং dex এর নম্বর ঠিক কিনা।
  ৫) আগে Later চেপে থাকলে সময় এখনো বাকি থাকতে পারে। অ্যাপ Data মুছুন বা সময় শেষ হওয়া পর্যন্ত অপেক্ষা করুন।
- অ্যাপ ক্র্যাশ করবে না: সব কোড try/catch এ আছে, ব্যর্থ হলে ডায়ালগ শুধু দেখাবে না।
- লোগো দেখাচ্ছে না: অ্যাপের আইকন পড়া না গেলে ডায়ালগ শুধু রকেট দিয়ে চলবে।
