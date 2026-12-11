TK WELCOME DIALOG — ব্যবহারের নিয়ম
=====================================

এই কিটটা আপনার নিজের অ্যাপের জন্য। এটা কোনো classes.dex / hook দিয়ে অন্য কারো
APK-তে বসানোর জন্য না — আপনি নিজের Android Studio প্রজেক্টে এটা যোগ করে কম্পাইল করবেন।

১) ফাইল কোথায় রাখবেন
   app_src/com/tk/welcomedialog/WelcomeDialog.java
   এই পুরো পাথ আপনার প্রজেক্টের মধ্যে কপি করুন:
   app/src/main/java/com/tk/welcomedialog/WelcomeDialog.java

   (ফোন থেকে GitHub-এ করলে: নতুন ফাইল বানানোর সময় নামের জায়গায় পুরো পাথটা
    "com/tk/welcomedialog/WelcomeDialog.java" লিখে দিলেই GitHub নিজে ফোল্ডার বানিয়ে নেবে।)

২) নিজের তথ্য বদলান
   WelcomeDialog.java ফাইলের উপরের দিকে CONFIG অংশে আছে:
   - CHANNEL_NAME   → আপনার চ্যানেলের নাম
   - CHANNEL_URL    → আপনার টেলিগ্রাম চ্যানেলের লিংক
   - FEATURE_TEXTS  → ৪ লাইনের ফিচার লিস্ট

৩) চালু করার নিয়ম
   আপনার MainActivity এর onCreate() এর মধ্যে লিখুন:

       import com.tk.welcomedialog.WelcomeDialog;
       ...
       WelcomeDialog.show(this);

৪) এটা কী এবং কী না
   - এটা অফলাইন ডায়ালগ, কোনো JSON/ইন্টারনেট লাগে না।
   - এটা আপনার নিজের অ্যাপের ভেতরে স্বাভাবিকভাবে কাজ করে, আলাদা classes.dex বানিয়ে
     অন্য APK-তে hook দেওয়ার দরকার নেই, তাই এর জন্য আলাদা GitHub Actions build.yml
     লাগবে না — আপনার অ্যাপের সাধারণ বিল্ড প্রসেসেই এটা কম্পাইল হবে।
   - "Creator By Mr TK" লেখাটা কোডের মধ্যেই আঁকা (hardcoded), এটার জন্য কোনো
     পাবলিক সেটার নেই।

৫) যা এই কিটে নেই
   - কোনো app-crash-on-tamper মেকানিজম নেই।
   - কোনো cross-APK injection hook (smali) নেই।
   এই দুইটা আমি যোগ করতে পারি না, কারণ এগুলো অন্য ডেভেলপারের অ্যাপে না জানিয়ে
   বসানো কোড হিসেবে ব্যবহার হতে পারে।
