১. private.pem বাদে সব ফাইল GitHub রিপোতে দিন (.github ফোল্ডার সহ)।
২. Actions > Build dex > classes-dex ডাউনলোড করুন।
৩. MT Manager: ডাউনলোড করা classes.dex-কে পরের নম্বর দিন (যেমন classes3.dex) ও APK-তে যোগ করুন।
৪. manifest-hook.xml অথবা smali-hook.txt লাগান, APK সাইন করুন।
৫. লেখা/লিংক বদলাতে: data.json এডিট > sh sign.sh > config.json আপলোড।
   (Termux: pkg install openssl-tool)
private.pem কাউকে দেবেন না, হারাবেনও না। হারালে নতুন key দিয়ে আবার বিল্ড করতে হবে।
