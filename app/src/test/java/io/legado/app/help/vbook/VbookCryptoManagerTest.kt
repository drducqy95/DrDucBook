package io.legado.app.help.vbook

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.math.BigInteger
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

class VbookCryptoManagerTest {

    @Before
    fun setUp() {
        VbookCryptoManager.clearCache()
    }

    @Test
    fun `unObfuscateBase64 replaces custom tokens accurately`() {
        val obfuscated = "abcx0P1Xxdefx0P2Xxz12x0P3Xx"
        val expected = "abc+def/z12="
        assertEquals(expected, VbookCryptoManager.unObfuscateBase64(obfuscated))
    }

    @Test
    fun `obfuscateBase64 replaces standard base64 symbols accurately`() {
        val standard = "abc+def/z12=="
        val expected = "abcx0P1Xxdefx0P2Xxz12x0P3Xxx0P3Xx"
        assertEquals(expected, VbookCryptoManager.obfuscateBase64(standard))
    }

    @Test
    fun `isV2Envelope detects valid magic header and version 2`() {
        val validHeader = byteArrayOf(-89, -28, 29, 2, 10, 20, 30)
        assertTrue(VbookCryptoManager.isV2Envelope(validHeader))

        val invalidMagic = byteArrayOf(0, 1, 2, 2, 10, 20)
        assertFalse(VbookCryptoManager.isV2Envelope(invalidMagic))

        val invalidVersion = byteArrayOf(-89, -28, 29, 1, 10, 20)
        assertFalse(VbookCryptoManager.isV2Envelope(invalidVersion))

        val tooShort = byteArrayOf(-89, -28)
        assertFalse(VbookCryptoManager.isV2Envelope(tooShort))
    }

    @Test
    fun `decrypt passes through plain javascript code`() {
        val plainJs = "// This is plain javascript\nfunction load() { return true; }"
        val result = VbookCryptoManager.decrypt(plainJs, "https://test.com", "Author")
        assertEquals(plainJs, result)
    }

    @Test
    fun `decrypt recovers payload encrypted with fallback AES algorithm`() {
        val source = "https://example.com"
        val author = "TestAuthor"
        val expectedCode = "console.log('vbook decrypted');"

        // Encrypt with fallback AES logic
        val passwordSeed = "com.vbook.app$source$author"
        val md5Hex = BigInteger(
            1,
            MessageDigest.getInstance("MD5").digest(passwordSeed.toByteArray(StandardCharsets.UTF_8))
        ).toString(16)
        val key = MessageDigest.getInstance("SHA-256")
            .digest(md5Hex.toByteArray(StandardCharsets.UTF_8))
        val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
        cipher.init(
            Cipher.ENCRYPT_MODE,
            SecretKeySpec(key, "AES"),
            IvParameterSpec(ByteArray(16))
        )
        val encryptedBytes = cipher.doFinal(expectedCode.toByteArray(StandardCharsets.UTF_8))
        val base64 = Base64.getEncoder().encodeToString(encryptedBytes)
        val obfuscated = VbookCryptoManager.obfuscateBase64(base64)

        // Decrypt via VbookCryptoManager
        val decrypted = VbookCryptoManager.decrypt(obfuscated, source, author)
        assertEquals(expectedCode, decrypted)
    }

    @Test
    fun `decrypt real MTC home_js payload succeeds`() {
        val source = "https://metruyencv.com"
        val author = "vBook"
        val mtcHomeObfuscated = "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"
        val decrypted = VbookCryptoManager.decrypt(mtcHomeObfuscated, source, author)
        assertTrue(decrypted.contains("bookmark.js"))
    }

    @Test
    fun `decrypt hongguo chap_js obfuscation format checks`() {
        val chapObfuscated = "OhGSOBgzdKsTTYvfckisDiXIvZpLbvZPHQRuiVLaguOuMmuACpgCkJOJWG135x0P2Xxq3bHYKeAc93YxPZNEGvcywEiTx0P2XxBN6BExgZCqml5EeE1vYiA8x0P2Xx5Yir9Q0tYCAFVkfdeKFexp67QyOIUMNTCXdXG89XGzXY8kJoouMr492sC6choeP7ldlzNcMMr5T9BpwfZIPy5f6bPKL4I2yWdFx0P2XxclOleMlxgtiW8Y8uE6p3kW7sveoTv79yx0P2XxNXER0rqBx0P1Xxia950gPB7pem2T7TD3zzN0uaXx0P1XxbJJgtx0P1XxAbCqrfjiSqBx0P1XxRlsx0P3Xx"
        val unObfuscated = VbookCryptoManager.unObfuscateBase64(chapObfuscated)
        val rawBytes = java.util.Base64.getDecoder().decode(unObfuscated)
        assertEquals(224, rawBytes.size)
        // 224 bytes is divisible by 16 (AES block size)
        assertEquals(0, rawBytes.size % 16)
    }

    @Test
    fun `decrypt all scripts in mtc_plugin zip succeeds`() {
        val zipFile = java.io.File("mtc_plugin.zip")
        if (!zipFile.exists()) return
        val source = "https://metruyencv.com"
        val author = "vBook"
        java.util.zip.ZipFile(zipFile).use { zip ->
            val entries = zip.entries().asSequence().filter { it.name.endsWith(".js") }.toList()
            assertTrue(entries.isNotEmpty())
            for (entry in entries) {
                val content = zip.getInputStream(entry).bufferedReader().readText()
                val decrypted = VbookCryptoManager.decrypt(content, source, author)
                assertTrue("Script ${entry.name} should not be empty", decrypted.isNotBlank())
            }
        }
    }
}
