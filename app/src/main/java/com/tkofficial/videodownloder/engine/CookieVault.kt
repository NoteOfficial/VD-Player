package com.tkofficial.videodownloder.engine

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Hardware-backed Android Keystore AES-256-GCM Cookie Vault stored exclusively inside
 * noBackupFilesDir (never included in cloud/device backups).
 */
class CookieVault(private val context: Context) {

    private val vaultLock = Any()

    private val vaultDir: File by lazy {
        File(context.noBackupFilesDir, "cookie_vault").apply { if (!exists()) mkdirs() }
    }
    private val tempDir: File by lazy {
        File(vaultDir, "vault_tmp").apply { if (!exists()) mkdirs() }
    }
    private val encryptedFile: File by lazy { File(vaultDir, "cookies.enc") }
    private val prefs by lazy {
        context.getSharedPreferences("vd_cookie_vault_meta", Context.MODE_PRIVATE)
    }

    var profileLabel: String
        get() = prefs.getString(KEY_LABEL, DEFAULT_PROFILE_LABEL).orEmpty().ifBlank { DEFAULT_PROFILE_LABEL }
        set(value) {
            prefs.edit().putString(KEY_LABEL, value.trim().ifBlank { DEFAULT_PROFILE_LABEL }.take(40)).apply()
        }

    private fun getOrCreateKey(): SecretKey {
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = ks.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        gen.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return gen.generateKey()
    }

    private fun encryptAndStore(plaintext: String): Boolean {
        return try {
            val cipher = Cipher.getInstance(AES_GCM_TRANSFORM)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
            val iv = cipher.iv
            val ct = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
            val out = ByteArray(1 + iv.size + ct.size)
            out[0] = iv.size.toByte()
            System.arraycopy(iv, 0, out, 1, iv.size)
            System.arraycopy(ct, 0, out, 1 + iv.size, ct.size)
            vaultDir.mkdirs()
            encryptedFile.writeBytes(out)
            applyOwnerOnlyPermissions(encryptedFile)
            true
        } catch (_: Throwable) {
            false
        }
    }

    private fun readDecrypted(): String {
        if (!encryptedFile.exists() || encryptedFile.length() < 14L) return ""
        return try {
            val raw = encryptedFile.readBytes()
            val ivLen = raw[0].toInt() and 0xFF
            if (ivLen <= 0 || raw.size <= 1 + ivLen) return ""
            val iv = raw.copyOfRange(1, 1 + ivLen)
            val ct = raw.copyOfRange(1 + ivLen, raw.size)
            val cipher = Cipher.getInstance(AES_GCM_TRANSFORM)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(ct), Charsets.UTF_8)
        } catch (_: Throwable) {
            ""
        }
    }

    fun getCookies(): List<ParsedCookie> = synchronized(vaultLock) {
        val raw = readDecrypted()
        if (raw.isBlank()) emptyList() else CookieFormatter.parseAndNormalize(raw)
    }

    fun mergeFromRaw(rawInput: String, defaultDomain: String = ""): CookieHealthReport = synchronized(vaultLock) {
        val incoming = CookieFormatter.parseAndNormalize(rawInput, defaultDomain)
        val existingRaw = readDecrypted()
        val existing = if (existingRaw.isBlank()) emptyList() else CookieFormatter.parseAndNormalize(existingRaw)
        val merged = CookieFormatter.mergeCookies(existing, incoming)
        encryptAndStore(CookieFormatter.toNetscapeString(merged))
        CookieFormatter.buildHealthReport(merged)
    }

    fun getHealthReport(): CookieHealthReport = CookieFormatter.buildHealthReport(getCookies())

    fun buildCookieHeaderForUrl(url: String): String? =
        CookieFormatter.buildCookieHeaderForUrl(url, getCookies())

    /**
     * Materializes a short-lived owner-only Netscape cookies.txt for Python/yt-dlp calls
     * and guarantees deletion in finally {}.
     */
    fun <T> withTempCookieFile(block: (File?) -> T): T {
        val cookies = getCookies()
        if (cookies.isEmpty()) return block(null)
        val tmp: File = synchronized(vaultLock) {
            tempDir.mkdirs()
            val f = File(tempDir, "c_${System.nanoTime()}.txt")
            try {
                f.writeText(CookieFormatter.toNetscapeString(cookies), Charsets.UTF_8)
                applyOwnerOnlyPermissions(f)
            } catch (_: Throwable) {
                runCatching { f.delete() }
                return block(null)
            }
            f
        }
        return try {
            block(tmp)
        } finally {
            runCatching {
                if (tmp.exists()) {
                    tmp.writeBytes(ByteArray(0))
                    tmp.delete()
                }
            }
        }
    }

    fun clear() = synchronized(vaultLock) {
        runCatching {
            if (encryptedFile.exists()) encryptedFile.delete()
        }
        runCatching {
            tempDir.listFiles()?.forEach { it.delete() }
            tempDir.delete()
        }
    }

    private fun applyOwnerOnlyPermissions(file: File) {
        runCatching {
            file.setReadable(false, false)
            file.setWritable(false, false)
            file.setExecutable(false, false)
            file.setReadable(true, true)
            file.setWritable(true, true)
        }
    }

    companion object {
        const val DEFAULT_PROFILE_LABEL = "Fu X Eren"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "vd_player_cookie_vault_aes256"
        private const val AES_GCM_TRANSFORM = "AES/GCM/NoPadding"
        private const val KEY_LABEL = "vault_profile_label"
    }
}
