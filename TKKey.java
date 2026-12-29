package com.mrtk.core;

import java.security.MessageDigest;

/**
 * আপনার গোপন key এখানে প্লেইন টেক্সটে নেই — সংখ্যার array থেকে প্রতিবার
 * রানটাইমে জোড়া লাগিয়ে বানানো হয়, decompile করলে সরাসরি string হিসেবে দেখা যাবে না।
 * JSON-এর "sig" মান অবশ্যই stamp(v) এর সাথে মিলতে হবে, নাহলে ডায়ালগ একদমই দেখাবে না।
 */
final class TKKey {
    // "MRTK-9471-LOCK" কে char-code আকারে ভেঙে রাখা হলো
    private static final int[] A = {77, 82, 84, 75, 45, 57, 52, 55, 49, 45, 76, 79, 67, 75};

    private static String secret() {
        StringBuilder s = new StringBuilder(A.length);
        for (int i = 0; i < A.length; i++) s.append((char) (A[i] ^ 0));
        return s.toString();
    }

    static String stamp(String version) {
        try {
            MessageDigest d = MessageDigest.getInstance("SHA-256");
            byte[] h = d.digest((secret() + "::" + version).getBytes("UTF-8"));
            StringBuilder s = new StringBuilder(16);
            for (int i = 0; i < 8; i++) s.append(Integer.toHexString((h[i] & 0xF0) >> 4)).append(Integer.toHexString(h[i] & 0x0F));
            return s.toString();
        } catch (Throwable e) { return ""; }
    }
}
