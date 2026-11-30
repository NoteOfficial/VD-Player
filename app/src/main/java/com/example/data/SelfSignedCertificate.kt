package com.example.data

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.math.BigInteger
import java.security.KeyPair
import java.security.KeyStore
import java.security.MessageDigest
import java.security.PrivateKey
import java.security.SecureRandom
import java.security.Signature
import java.security.cert.Certificate
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import javax.security.auth.x500.X500Principal

/**
 * Dependency-free, pure-JVM generator for REAL Android signing material:
 *  - self-signed X.509 v3 certificate (SHA-256 with RSA / ECDSA) with the requested subject and validity
 *  - password-protected PKCS#12 keystore (.p12) usable directly by Gradle (`storeType = "pkcs12"`) and apksigner.
 * Works on Android (API 24+) and on a plain JVM, so it is covered by unit tests.
 */
object SelfSignedCertificate {

    private fun b(vararg v: Int): ByteArray = ByteArray(v.size) { i -> v[i].toByte() }

    private fun concat(vararg parts: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        parts.forEach { out.write(it, 0, it.size) }
        return out.toByteArray()
    }

    private fun derLength(len: Int): ByteArray {
        if (len < 128) return b(len)
        val n = when {
            len < 256 -> 1
            len < 65536 -> 2
            len < 16777216 -> 3
            else -> 4
        }
        val out = ByteArray(n + 1)
        out[0] = (0x80 or n).toByte()
        for (i in 0 until n) {
            out[n - i] = ((len ushr (8 * i)) and 0xFF).toByte()
        }
        return out
    }

    private fun tlv(tag: Int, content: ByteArray): ByteArray = concat(b(tag), derLength(content.size), content)

    private fun derSequence(vararg parts: ByteArray): ByteArray = tlv(0x30, concat(*parts))

    private fun derTime(millis: Long): ByteArray {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        cal.timeInMillis = millis
        val useUtcTime = cal.get(Calendar.YEAR) < 2050
        val fmt = SimpleDateFormat(if (useUtcTime) "yyMMddHHmmss'Z'" else "yyyyMMddHHmmss'Z'", Locale.US)
        fmt.timeZone = TimeZone.getTimeZone("UTC")
        val text = fmt.format(Date(millis)).toByteArray(Charsets.US_ASCII)
        return tlv(if (useUtcTime) 0x17 else 0x18, text)
    }

    // AlgorithmIdentifier: sha256WithRSAEncryption (1.2.840.113549.1.1.11) with NULL params
    private fun rsaSha256AlgorithmId(): ByteArray =
        derSequence(b(0x06, 0x09, 0x2A, 0x86, 0x48, 0x86, 0xF7, 0x0D, 0x01, 0x01, 0x0B), b(0x05, 0x00))

    // AlgorithmIdentifier: ecdsa-with-SHA256 (1.2.840.10045.4.3.2), no params
    private fun ecdsaSha256AlgorithmId(): ByteArray =
        derSequence(b(0x06, 0x08, 0x2A, 0x86, 0x48, 0xCE, 0x3D, 0x04, 0x03, 0x02))

    private fun escapeDnValue(raw: String): String {
        val sb = StringBuilder()
        raw.trim().replace(Regex("[\\r\\n\\t]+"), " ").forEach { c ->
            if (",+\"\\<>;=#".indexOf(c) >= 0) sb.append('\\')
            sb.append(c)
        }
        return sb.toString()
    }

    /** Builds an RFC 2253 distinguished name; blank parts are omitted, special characters are escaped. */
    fun buildDistinguishedName(
        commonName: String,
        orgUnit: String,
        organization: String,
        locality: String,
        state: String,
        country: String
    ): String {
        val parts = ArrayList<String>()
        parts.add("CN=" + escapeDnValue(commonName.ifBlank { "TK Studio" }))
        if (orgUnit.isNotBlank()) parts.add("OU=" + escapeDnValue(orgUnit))
        if (organization.isNotBlank()) parts.add("O=" + escapeDnValue(organization))
        if (locality.isNotBlank()) parts.add("L=" + escapeDnValue(locality))
        if (state.isNotBlank()) parts.add("ST=" + escapeDnValue(state))
        val cc = country.filter { it.isLetter() && it.code < 128 }.take(2).uppercase(Locale.US)
        if (cc.length == 2) parts.add("C=$cc")
        return parts.joinToString(", ")
    }

    /**
     * Creates a self-signed X.509 v3 certificate for [keyPair].
     * [algorithm] is "EC" or "RSA". Validity is [validityYears] (1..100) from [nowMillis].
     */
    fun create(
        keyPair: KeyPair,
        algorithm: String,
        subjectDn: String,
        validityYears: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): X509Certificate {
        val isEc = algorithm.equals("EC", ignoreCase = true)
        val sigAlgId = if (isEc) ecdsaSha256AlgorithmId() else rsaSha256AlgorithmId()
        val name = X500Principal(subjectDn).encoded
        val end = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        end.timeInMillis = nowMillis
        end.add(Calendar.YEAR, validityYears.coerceIn(1, 100))
        val serial = BigInteger(63, SecureRandom()).add(BigInteger.ONE)

        val tbs = derSequence(
            b(0xA0, 0x03, 0x02, 0x01, 0x02), // version: v3
            tlv(0x02, serial.toByteArray()),
            sigAlgId,
            name, // issuer == subject (self-signed)
            derSequence(derTime(nowMillis - 24L * 3600L * 1000L), derTime(end.timeInMillis)),
            name,
            keyPair.public.encoded // SubjectPublicKeyInfo
        )
        val signer = Signature.getInstance(if (isEc) "SHA256withECDSA" else "SHA256withRSA")
        signer.initSign(keyPair.private)
        signer.update(tbs)
        val signature = signer.sign()
        val der = derSequence(tbs, sigAlgId, tlv(0x03, concat(b(0x00), signature)))

        val cert = CertificateFactory.getInstance("X.509")
            .generateCertificate(ByteArrayInputStream(der)) as X509Certificate
        cert.verify(keyPair.public)
        return cert
    }

    /** Builds a password-protected PKCS#12 keystore (key password == store password). */
    fun buildPkcs12(alias: String, privateKey: PrivateKey, certificate: X509Certificate, password: CharArray): ByteArray {
        val ks = KeyStore.getInstance("PKCS12")
        ks.load(null, null)
        ks.setKeyEntry(alias, privateKey, password, arrayOf<Certificate>(certificate))
        val out = ByteArrayOutputStream()
        ks.store(out, password)
        return out.toByteArray()
    }

    class LoadedKeystore(val alias: String, val privateKey: PrivateKey, val certificate: X509Certificate)

    /** Opens a PKCS#12 keystore; throws on wrong password or corrupt data. */
    fun loadPkcs12(bytes: ByteArray, password: CharArray): LoadedKeystore {
        val ks = KeyStore.getInstance("PKCS12")
        ks.load(ByteArrayInputStream(bytes), password)
        val alias = ks.aliases().toList().firstOrNull()
            ?: throw IllegalStateException("Keystore contains no key entry.")
        val key = ks.getKey(alias, password) as? PrivateKey
            ?: throw IllegalStateException("Keystore entry '$alias' has no private key.")
        val cert = ks.getCertificate(alias) as? X509Certificate
            ?: throw IllegalStateException("Keystore entry '$alias' has no X.509 certificate.")
        return LoadedKeystore(alias, key, cert)
    }

    /** SHA-256 fingerprint of the CERTIFICATE (same value as keytool / Play Console show). */
    fun sha256Fingerprint(certificate: X509Certificate): String =
        MessageDigest.getInstance("SHA-256").digest(certificate.encoded).joinToString(":") { "%02X".format(it) }
}
