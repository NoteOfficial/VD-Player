logwar - প্রিমিয়াম গিফট ডায়ালগ (বাংলা গাইড)
==============================================
প্যাকেজ: com.logwar.giftbymrtk.premium     ক্লাস: logwar

ফাইল
----
classes/com/logwar/giftbymrtk/premium/logwar.java   <- পুরো ডায়ালগ (এক ফাইল)
.github/workflows/build.yml                         <- GitHub এ classes.dex বানায়
hook.smali                                          <- MainActivity তে বসানোর এক লাইন
control.json / control.test.json                    <- রিমোট কন্ট্রোল JSON
control-json-ব্যাখ্যা.txt                            <- প্রতিটা ঘরের কাজ

ধাপ ১: লিংক বসানো
-----------------
logwar.java এর উপরে এই লাইন আছে:
    static final String CONTROL_URL = "https://pastebin.com/raw/YOUR_ID";
YOUR_ID এর জায়গায় নিজের JSON এর raw লিংক দিন। শুধু এই এক লাইন বদলাবেন।

ধাপ ২: JSON অনলাইনে রাখা
-------------------------
Pastebin এ control.json পেস্ট করে raw লিংক নিন (https://pastebin.com/raw/আপনার_আইডি)।
GitHub raw বা Firebase (.json) লিংকও চলবে। লিংক https এবং raw হতে হবে।

ধাপ ৩: ফোন থেকে GitHub এ বসানো
-------------------------------
১. নতুন রিপোজিটরি বানান।
২. Add file > Create new file। নাম লিখুন:
       classes/com/logwar/giftbymrtk/premium/logwar.java
   (স্ল্যাশ / লিখলেই ফোল্ডার তৈরি হয়)
৩. logwar.java এর পুরো লেখা পেস্ট করে Commit করুন। (লেখা লম্বা, পুরোটা কপি করবেন)
৪. আবার Create new file। নাম:   .github/workflows/build.yml
   build.yml হুবহু পেস্ট করে Commit করুন। এটা সবার শেষে করবেন।
৫. Actions ট্যাবে সবুজ টিক এলে output/classes.dex তৈরি হয়।

ধাপ ৪: classes.dex ডাউনলোড
---------------------------
output ফোল্ডার > classes.dex > Download raw file।

ধাপ ৫: MT Manager এ APK তে বসানো
--------------------------------
১. APK খুলে দেখুন কোন কোন dex আছে (classes.dex, classes2.dex ...)।
২. পরের ফাঁকা নম্বরে ডাউনলোড করা dex বসান (যেমন classes3.dex)।
৩. MainActivity এর onCreate খুলে এই লাইনের নিচে hook.smali এর লাইনটা বসান:
       invoke-super {p0, p1}, Landroid/app/Activity;->onCreate(Landroid/os/Bundle;)V
       invoke-static {p0}, Lcom/logwar/giftbymrtk/premium/logwar;->show(Landroid/app/Activity;)V
৪. সেভ করে সাইন করে ইনস্টল করুন।
৫. AndroidManifest এ INTERNET পারমিশন আছে কিনা দেখুন:
       <uses-permission android:name="android.permission.INTERNET"/>

ডায়ালগে যা আছে
---------------
- লাল সফট 3D UI, নিয়ন গ্লো, কার্ডের হালকা 3D দোল, সব কিছুতে অ্যানিমেশন।
- শাইনিং গ্লো: বর্ডারে ঘুরন্ত উজ্জ্বল আলো, কার্ডের উপর দিয়ে চকচকে ফিতা, ঝিকমিক তারা,
  শিরোনামে বয়ে যাওয়া আলো, চকচকে ব্যাজ ও বাটন।
- লাইট ও ডার্ক থিম, ফোনের থিমের সাথে নিজে বদলায়।
- উপরের দৃশ্য: সূর্য, পাহাড়, গাছ আর কোড দিয়ে আঁকা 3D ঈগল।
  ঈগল পাহাড়ের পেছন থেকে উড়ে ওঠে, আকাশে চক্কর দেয়, গাছের ডালে সোজা হয়ে পা রেখে বসে
  (ডানা ভাঁজ করে, মাথা ঘোরায়), কিছুক্ষণ পর আবার উড়ে যায়।
  ডানার ডগা থেকে আগুনের ছিটা বের হয়। (আসল ঈগলের ছবি নয়, পুরোটা কোডে আঁকা)
- Claim Gift বাটন লিংক খোলে। Remind me later চাপলে গ্লাস টাইমার স্ক্রিন আসে।

Later / Cancel
--------------
- Later চাপলে প্রথম অপশনের সময় চালু হয় ও টাইমার স্ক্রিন আসে। অন্য সময়ের চিপ চাপলে সেটা চালু হয়।
- Cancel চাপলে ডায়ালগ বন্ধ হয়, ওই সময় পর্যন্ত আর আসে না। সময় শেষে নিজে আবার আসে।
- অ্যাপ বন্ধ করে খুললেও সময় মনে রাখে।

অনলাইন কন্ট্রোল ও অফলাইন
--------------------------
- অনলাইনে ঢুকলে JSON নামে ও ফোনে সেভ হয়। এরপর অফলাইনে খুললেও সেভ করা JSON দিয়ে ডায়ালগ আসে।
- সরাতে চাইলে "enabled": false করুন (বা লিংক মুছে দিন)। অ্যাপ একবার অনলাইনে ঢুকলেই সেভ করা কপি
  ও টাইমার মুছে যায়। এরপর অনলাইন বা অফলাইন কোনোভাবেই ডায়ালগ আসে না।
- যে ফোন একবারও অনলাইনে ঢোকেনি, সেখানে অফলাইনে ডায়ালগ আসে না।

টেস্ট
-----
প্রথমে control.test.json ব্যবহার করুন (সময় 30s/1m/5m)। ডায়ালগ না এলে: লিংক raw কিনা, JSON ঠিক কিনা
(jsonlint.com), INTERNET পারমিশন, hook এর জায়গা আর dex নম্বর দেখুন। টাইমার রিসেট করতে অ্যাপের Data মুছুন।

বিল্ড এরর হলে
--------------
Actions এর এররের লেখা কপি করে আমাকে দিন, আমি শুধু ওই অংশ ঠিক করে দেব।
