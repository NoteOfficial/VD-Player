package com.example

import com.example.data.KeyVaultCrypto
import com.example.data.PinVaultCrypto
import com.example.data.SelfSignedCertificate
import com.example.data.UtilityToolsEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.security.KeyPairGenerator
import java.security.SecureRandom
import java.security.spec.ECGenParameterSpec
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Pure-JVM tests for the hardening / correctness fixes (real signing material, strict Base64,
 * PIN iteration upgrade, safe ZIP inspection).
 */
class FixesVerificationTest {

    @Test
    fun rsaSelfSignedCertificateAndPkcs12RoundTrip() {
        val pair = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair()
        val dn = SelfSignedCertificate.buildDistinguishedName("TK Test", "Mobile", "TK Studio", "Dhaka", "Dhaka", "bd")
        val cert = SelfSignedCertificate.create(pair, "RSA", dn, 25)
        assertTrue(cert.subjectX500Principal.name.contains("CN=TK Test"))
        assertTrue(cert.subjectX500Principal.name.contains("C=BD"))
        assertEquals(cert.subjectX500Principal, cert.issuerX500Principal)
        // 25 years of validity must be honoured (not just stored as metadata)
        val years = (cert.notAfter.time - cert.notBefore.time) / (365.25 * 24 * 3600 * 1000)
        assertTrue("validity was $years years", years in 24.9..25.1)

        val fingerprint = SelfSignedCertificate.sha256Fingerprint(cert)
        assertTrue(Regex("([0-9A-F]{2}:){31}[0-9A-F]{2}").matches(fingerprint))

        val p12 = SelfSignedCertificate.buildPkcs12("upload", pair.private, cert, "secret123".toCharArray())
        val loaded = SelfSignedCertificate.loadPkcs12(p12, "secret123".toCharArray())
        assertEquals("upload", loaded.alias)
        assertEquals(fingerprint, SelfSignedCertificate.sha256Fingerprint(loaded.certificate))
        try {
            SelfSignedCertificate.loadPkcs12(p12, "wrong-password".toCharArray())
            fail("Wrong password must be rejected")
        } catch (_: Exception) {
            // expected
        }
    }

    @Test
    fun ecSelfSignedCertificateIsValid() {
        val pair = KeyPairGenerator.getInstance("EC").apply { initialize(ECGenParameterSpec("secp256r1")) }.generateKeyPair()
        val dn = SelfSignedCertificate.buildDistinguishedName("EC Key, Inc.", "", "Org", "", "", "US")
        val cert = SelfSignedCertificate.create(pair, "EC", dn, 30)
        cert.verify(pair.public)
        assertTrue(cert.sigAlgName.contains("ECDSA", ignoreCase = true))
        // comma in the common name must be escaped, not split into a second RDN
        assertTrue(cert.subjectX500Principal.name.contains("CN=EC Key\\, Inc."))
    }

    @Test
    fun certificateWithValidityBeyond2049UsesGeneralizedTime() {
        val pair = KeyPairGenerator.getInstance("EC").apply { initialize(ECGenParameterSpec("secp256r1")) }.generateKeyPair()
        val cert = SelfSignedCertificate.create(pair, "EC", "CN=Long Lived", 40)
        cert.verify(pair.public)
        assertTrue(cert.notAfter.time > System.currentTimeMillis() + 39L * 365L * 24L * 3600L * 1000L)
    }

    @Test
    fun base64IsStrictAndRoundTrips() {
        val rnd = SecureRandom()
        for (len in 0..40) {
            val data = ByteArray(len).also { rnd.nextBytes(it) }
            val enc = KeyVaultCrypto.encodeBase64(data)
            assertTrue(KeyVaultCrypto.decodeBase64(enc).contentEquals(data))
            // unpadded input must decode to the same bytes (it used to lose the tail silently)
            assertTrue(KeyVaultCrypto.decodeBase64(enc.trimEnd('=')).contentEquals(data))
        }
        assertEquals("Zm9vYmFy", KeyVaultCrypto.encodeBase64("foobar".toByteArray()))
        assertEquals("foobar", String(KeyVaultCrypto.decodeBase64("Zm9v\nYmFy")))
        for (bad in listOf("Zm9v!mFy", "Z", "Zm9vY===")) {
            try {
                KeyVaultCrypto.decodeBase64(bad)
                fail("Expected IllegalArgumentException for '$bad'")
            } catch (_: IllegalArgumentException) {
                // expected
            }
        }
    }

    @Test
    fun legacyPinHashesStillVerifyAndNewOnesUseStrongerIterations() {
        val (legacySalt, legacyHash) = PinVaultCrypto.hashPin("2468", PinVaultCrypto.LEGACY_PIN_ITERATIONS)
        assertTrue(PinVaultCrypto.verifyPin("2468", legacySalt, legacyHash, PinVaultCrypto.LEGACY_PIN_ITERATIONS))
        assertFalse(PinVaultCrypto.verifyPin("2468", legacySalt, legacyHash, PinVaultCrypto.PIN_ITERATIONS))

        val (salt, hash) = PinVaultCrypto.hashPin("2468")
        assertTrue(PinVaultCrypto.verifyPin("2468", salt, hash))
        assertFalse(PinVaultCrypto.verifyPin("1357", salt, hash))
        assertTrue(PinVaultCrypto.PIN_ITERATIONS > PinVaultCrypto.LEGACY_PIN_ITERATIONS)
    }

    @Test
    fun vaultPayloadUsesStrongIterationsAndDecryptsWithPassword() {
        val pair = KeyPairGenerator.getInstance("EC").apply { initialize(ECGenParameterSpec("secp256r1")) }.generateKeyPair()
        val payload = KeyVaultCrypto.encryptPrivateKeyPayload(pair.private, pair.public, "secret123")
        val text = String(payload, Charsets.UTF_8)
        assertTrue(text.contains("\"it\":${KeyVaultCrypto.PBKDF2_ITERATIONS}"))
        assertTrue(KeyVaultCrypto.decryptPrivateKeyPayload(payload, "secret123").contentEquals(pair.private.encoded))
        assertNotEquals(KeyVaultCrypto.LEGACY_PBKDF2_ITERATIONS, KeyVaultCrypto.PBKDF2_ITERATIONS)
    }

    @Test
    fun zipInspectionFlagsRealTraversalButNotDoubleDotsInFileNames() {
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            for (name in listOf("notes..backup.txt", "src/ok.kt", "../evil.txt", "a/../../evil2.txt", "/abs.txt")) {
                zos.putNextEntry(ZipEntry(name))
                zos.write("x".toByteArray())
                zos.closeEntry()
            }
        }
        val summary = UtilityToolsEngine.inspectZipStream(ByteArrayInputStream(baos.toByteArray())).getOrThrow()
        assertEquals(5, summary.entryCount)
        assertEquals(setOf("../evil.txt", "a/../../evil2.txt", "/abs.txt"), summary.unsafeEntries.toSet())
        assertFalse(summary.truncated)
    }
}
