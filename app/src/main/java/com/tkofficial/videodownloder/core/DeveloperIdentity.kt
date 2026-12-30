package com.tkofficial.videodownloder.core

import android.content.Context
import androidx.annotation.DrawableRes
import com.example.R
import java.security.MessageDigest

/**
 * Immutable application and developer identity vault.
 * Values are split into fragments and protected with dual-key salted XOR + bit-rotation + Base64,
 * then continuously checked against per-field and canonical SHA-256 integrity digests.
 * Any modification to the package name or identity fields fails closed with a SecurityException.
 */
object DeveloperIdentity {

    private val k1 = intArrayOf(0x9D, 0x47, 0xE2, 0x1B, 0x6C, 0xA8, 0x35, 0xF1)
    private val k2 = intArrayOf(0x2A, 0x83, 0x5E, 0xC4, 0x71, 0x09, 0xD6, 0x4F)

    private const val CANONICAL_DIGEST = "036634a2dc3ef2ecde7cd957f8ba5bc4a6709198d1efd59e73c48b4ace2a1ea0"

    private const val S_APP_A = "6leaNZ"
    private const val S_APP_B = "JoF/VU"
    private const val H_APP = "768cb33ba9e87e6315b35480e005721ab2580d44d1f62e03791d95c6ace49b2b"

    private const val S_PKG_A = "SXY0uq1pmyDZ27yLMiQa"
    private const val S_PKG_B = "QjhFwGa6L3ycOwZJ7bQ="
    private const val H_PKG = "b5f3165a4635fdf341119c82fc7f921ddd203a825a49e3ed58f4bd8e8ba9fa93"

    private const val S_VER_A = "dLf8"
    private const val S_VER_B = "9wo="
    private const val H_VER = "92521fc3cbd964bdc9f584a991b89fddaa5754ed1cc96d6d42445338669c1305"

    private const val S_VCD_A = "Tg"
    private const val S_VCD_B = "=="
    private const val H_VCD = "6b86b273ff34fce19d6b804eff5a3f5747ada4eaa22f1d49c01e52ddb7875b4b"

    private const val S_DEV_A = "USff"
    private const val S_DEV_B = "4ms="
    private const val H_DEV = "2b098ff8c2c699f1a443747a27f3bd55d60cdf43d40aed8a9d5b62a5adb1914f"

    private const val S_TAG_A = "QgMPyai7OJ4+2pmWXOTrjP"
    private const val S_TAG_B = "oema2pPU+9evYMFZfJXc5z"
    private const val H_TAG = "9daed1cc37c7761b17e146e26da696a9b9ab9e694df6fd43cf1809d3707335c5"

    private const val S_TGH_A = "j8Q1aA"
    private const val S_TGH_B = "6kJeka"
    private const val H_TGH = "1546472a26b88a701c43a3b2fc37051d1a81a69ccdaba13f8f28949682e9f9e0"

    private const val S_TGU_A = "ZT+j4sxtn6ZU7s"
    private const val S_TGU_B = "eRSCZqTK4bK8/o"
    private const val H_TGU = "2e1dea61875b170721242c7cec990b224344839f41e357e339152174ad5ef838"

    private const val S_EML_A = "hF/GiW9UAX9yIVnK"
    private const val S_EML_B = "qMrA+vRVcowgyw=="
    private const val H_EML = "4a546dd68a77a968e8b53405d6ff7cddda8806b5909221e4c165c268c7a0573c"

    val APP_NAME: String by lazy { decodeFragment(S_APP_A, S_APP_B, 3) }
    val PACKAGE_NAME: String by lazy { decodeFragment(S_PKG_A, S_PKG_B, 4) }
    val VERSION_NAME: String by lazy { decodeFragment(S_VER_A, S_VER_B, 5) }
    val VERSION_CODE: Int by lazy { decodeFragment(S_VCD_A, S_VCD_B, 6).toIntOrNull() ?: -1 }

    val DEVELOPER_NAME: String by lazy { decodeFragment(S_DEV_A, S_DEV_B, 7) }
    val DEVELOPER_PROFILE_TAG: String by lazy { decodeFragment(S_TAG_A, S_TAG_B, 8) }
    val TELEGRAM_HANDLE: String by lazy { decodeFragment(S_TGH_A, S_TGH_B, 9) }
    val TELEGRAM_URL: String by lazy { decodeFragment(S_TGU_A, S_TGU_B, 10) }
    val DEVELOPER_EMAIL: String by lazy { decodeFragment(S_EML_A, S_EML_B, 11) }

    /** Legacy resource reference retained for compatibility; UI renders pure code-drawn VdProfileLogo. */
    @DrawableRes
    val DEVELOPER_PHOTO_RES: Int = R.drawable.developer_profile

    fun verifyIdentityIntegrity(): Boolean {
        return runCatching {
            val fieldsOk =
                sha256Matches(APP_NAME, H_APP) &&
                    sha256Matches(PACKAGE_NAME, H_PKG) &&
                    sha256Matches(VERSION_NAME, H_VER) &&
                    sha256Matches(VERSION_CODE.toString(), H_VCD) &&
                    sha256Matches(DEVELOPER_NAME, H_DEV) &&
                    sha256Matches(DEVELOPER_PROFILE_TAG, H_TAG) &&
                    sha256Matches(TELEGRAM_HANDLE, H_TGH) &&
                    sha256Matches(TELEGRAM_URL, H_TGU) &&
                    sha256Matches(DEVELOPER_EMAIL, H_EML)
            if (!fieldsOk) return@runCatching false

            val canonical = listOf(
                APP_NAME,
                PACKAGE_NAME,
                VERSION_NAME,
                VERSION_CODE.toString(),
                DEVELOPER_NAME,
                DEVELOPER_PROFILE_TAG,
                TELEGRAM_HANDLE,
                TELEGRAM_URL,
                DEVELOPER_EMAIL
            ).joinToString("|")
            sha256Matches(canonical, CANONICAL_DIGEST)
        }.getOrDefault(false)
    }

    /**
     * Fails closed immediately if the package name or any protected identity metadata is tampered with.
     */
    fun enforceIntegrityOrCrash(context: Context) {
        val pkgOk = MessageDigest.isEqual(
            context.packageName.toByteArray(Charsets.UTF_8),
            PACKAGE_NAME.toByteArray(Charsets.UTF_8)
        )
        if (!pkgOk || !verifyIdentityIntegrity()) {
            throw SecurityException("Application integrity verification failed.")
        }
    }

    private fun sha256Matches(value: String, expectedHex: String): Boolean {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(value.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(java.util.Locale.US, it) }
        return MessageDigest.isEqual(
            digest.toByteArray(Charsets.UTF_8),
            expectedHex.toByteArray(Charsets.UTF_8)
        )
    }

    private fun rotr8(x: Int, n: Int): Int {
        val v = x and 0xFF
        return ((v ushr n) or (v shl (8 - n))) and 0xFF
    }

    private fun decodeFragment(partA: String, partB: String, salt: Int): String {
        val raw = base64Decode(partA + partB)
        val out = ByteArray(raw.size)
        for (i in raw.indices) {
            val shift = (i + salt) % 7 + 1
            val unrotated = rotr8(raw[i].toInt(), shift)
            val mask = (k1[(i + salt) % k1.size] xor k2[(i * 3 + salt) % k2.size] xor ((i * 29 + salt * 13) and 0xFF)) and 0xFF
            out[i] = (unrotated xor mask).toByte()
        }
        return String(out, Charsets.UTF_8)
    }

    // Pure-Kotlin RFC 4648 Base64 decoder (works across API 24+ and plain JVM unit tests)
    private fun base64Decode(input: String): ByteArray {
        val alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"
        val clean = input.filter { it != '=' && !it.isWhitespace() }
        val out = ArrayList<Byte>((clean.length * 3) / 4)
        var buffer = 0
        var bitsLeft = 0
        for (ch in clean) {
            val valIdx = alphabet.indexOf(ch)
            if (valIdx < 0) continue
            buffer = (buffer shl 6) or valIdx
            bitsLeft += 6
            if (bitsLeft >= 8) {
                bitsLeft -= 8
                out.add(((buffer shr bitsLeft) and 0xFF).toByte())
            }
        }
        return out.toByteArray()
    }
}
