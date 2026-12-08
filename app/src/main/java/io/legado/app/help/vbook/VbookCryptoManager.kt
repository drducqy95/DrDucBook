package io.legado.app.help.vbook

import android.util.Base64
import com.reader.crypto.SourceCryptoNative
import io.legado.app.constant.AppLog
import java.io.IOException
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import java.text.Normalizer
import java.util.concurrent.ConcurrentHashMap
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * High-performance coordinator for VBook DRM decryption and encryption.
 * Integrates with native library libvbcrypto.so (via [SourceCryptoNative])
 * with in-memory caching and fallback compatibility.
 */
object VbookCryptoManager {

    /**
     * Magic header bytes of VBook DRM Envelope V2: 0xA7, 0xE4, 0x1D
     */
    val MAGIC_HEADER = byteArrayOf(-89, -28, 29) // 0xA7, 0xE4, 0x1D
    const val VERSION_V2: Byte = 2

    private val nativeInstance by lazy { SourceCryptoNative() }
    private val zeroIv = ByteArray(16)
    private val secureRandom = SecureRandom()

    // RAM-only cache to avoid repetitive decryption of the same script payload
    private val decryptionCache = ConcurrentHashMap<String, String>()

    /**
     * Un-obfuscates VBook custom Base64 character substitutions:
     * - "x0P1Xx" -> "+"
     * - "x0P2Xx" -> "/"
     * - "x0P3Xx" -> "="
     */
    fun unObfuscateBase64(input: String): String {
        return input.trim()
            .replace("x0P1Xx", "+")
            .replace("x0P2Xx", "/")
            .replace("x0P3Xx", "=")
    }

    /**
     * Obfuscates standard Base64 characters to VBook custom substitutions:
     * - "+" -> "x0P1Xx"
     * - "/" -> "x0P2Xx"
     * - "=" -> "x0P3Xx"
     */
    fun obfuscateBase64(input: String): String {
        return input.trim()
            .replace("+", "x0P1Xx")
            .replace("/", "x0P2Xx")
            .replace("=", "x0P3Xx")
    }

    /**
     * Checks if the payload starts with VBook DRM V2 magic header.
     */
    fun isV2Envelope(bytes: ByteArray): Boolean {
        if (bytes.size < 4) return false
        return bytes[0] == MAGIC_HEADER[0] &&
            bytes[1] == MAGIC_HEADER[1] &&
            bytes[2] == MAGIC_HEADER[2] &&
            bytes[3] == VERSION_V2
    }

    /**
     * Decrypts an encrypted VBook JavaScript script or manifest payload.
     *
     * @param encrypted The encrypted payload (raw Base64 or obfuscated with x0P*Xx)
     * @param source The `source` identifier from metadata (e.g., domain or source URL)
     * @param author The `author` identifier from metadata
     * @return Decrypted plaintext JavaScript string
     */
    fun decrypt(encrypted: String, source: String, author: String): String {
        val trimmed = encrypted.trim()
        if (trimmed.isEmpty()) return ""

        val cacheKey = computeCacheKey(trimmed, source, author)
        decryptionCache[cacheKey]?.let { return it }

        val unObfuscated = unObfuscateBase64(trimmed)
        val rawBytes = try {
            decodeBase64(unObfuscated)
        } catch (e: Throwable) {
            // If it's already plain text or invalid base64, check if it looks like plain JS
            if (trimmed.startsWith("//") || trimmed.startsWith("/" + "*") || trimmed.contains("function")) {
                return trimmed
            }
            throw IOException("Invalid base64 payload in encrypted VBook script", e)
        }

        var decrypted: String? = null
        val sourceCandidates = buildList {
            val s = source.trim()
            add(s)
            if (s.endsWith("/")) {
                add(s.removeSuffix("/"))
            } else {
                add("$s/")
            }
            if (s.contains("://")) {
                val hostPart = s.substringAfter("://")
                add(hostPart)
                add(hostPart.removeSuffix("/"))
                add("$hostPart/")
            }
        }.distinct()

        val authorCandidates = buildList {
            val a = author.trim()
            add(a)
            add(Normalizer.normalize(a, Normalizer.Form.NFC))
            add(Normalizer.normalize(a, Normalizer.Form.NFD))
        }.distinct()

        outerLoop@ for (candidateSource in sourceCandidates) {
            for (candidateAuthor in authorCandidates) {
                // Attempt 1: Native libvbcrypto decryption
                if (SourceCryptoNative.isLoaded) {
                    try {
                        if (isV2Envelope(rawBytes)) {
                            val decryptedBytes = nativeInstance.v2Decrypt(candidateSource, candidateAuthor, rawBytes)
                            if (decryptedBytes != null) {
                                decrypted = String(decryptedBytes, StandardCharsets.UTF_8)
                                break@outerLoop
                            } else {
                                runCatching { AppLog.put("VBook native v2Decrypt returned null for source: $candidateSource, author: $candidateAuthor") }
                            }
                        } else {
                            val decryptedBytes = nativeInstance.v1Decrypt(candidateSource, candidateAuthor, rawBytes)
                            if (decryptedBytes != null) {
                                decrypted = String(decryptedBytes, StandardCharsets.UTF_8)
                                break@outerLoop
                            } else {
                                runCatching { AppLog.put("VBook native v1Decrypt returned null for source: $candidateSource, author: $candidateAuthor") }
                            }
                        }
                    } catch (t: Throwable) {
                        runCatching { AppLog.put("VBook native decryption error: ${t.message}", t) }
                    }
                }

                // Attempt 2: Fallback to Java AES compatibility (for legacy or mocked test plugins)
                if (decrypted == null) {
                    try {
                        decrypted = decryptFallbackAes(rawBytes, candidateSource, candidateAuthor)
                        if (decrypted != null) break@outerLoop
                    } catch (t: Throwable) {
                        // ignore trial error in loop
                    }
                }
            }
        }

        if (decrypted != null) {
            decryptionCache[cacheKey] = decrypted
            return decrypted
        }

        throw IOException("Failed to decrypt VBook script for source: $source, author: $author")
    }

    /**
     * Encrypts plaintext JavaScript for VBook extension packaging.
     *
     * @param plaintext The JavaScript code to encrypt
     * @param source The `source` identifier from metadata
     * @param author The `author` identifier from metadata
     * @param version 1 for V1 crypto, 2 for V2 envelope crypto
     * @return Obfuscated Base64 encrypted string ready to save into script files
     */
    fun encrypt(plaintext: String, source: String, author: String, version: Int = 2): String {
        if (!SourceCryptoNative.isLoaded) {
            throw IllegalStateException("libvbcrypto is not available for encryption")
        }

        val plaintextBytes = plaintext.toByteArray(StandardCharsets.UTF_8)
        val encryptedBytes: ByteArray = when (version) {
            1 -> {
                nativeInstance.v1Encrypt(source, author, plaintextBytes)
                    ?: throw IOException("v1Encrypt failed")
            }
            2 -> {
                val salt = ByteArray(16)
                secureRandom.nextBytes(salt)
                nativeInstance.v2Encrypt(source, author, salt, plaintextBytes)
                    ?: throw IOException("v2Encrypt failed")
            }
            else -> throw IllegalArgumentException("Unsupported crypto version: $version")
        }

        val base64 = encodeBase64(encryptedBytes)
        return obfuscateBase64(base64)
    }

    /**
     * Clear the in-memory decryption cache.
     */
    fun clearCache() {
        decryptionCache.clear()
    }

    private fun decodeBase64(input: String): ByteArray {
        return try {
            Base64.decode(input, Base64.DEFAULT)
        } catch (e: Throwable) {
            java.util.Base64.getDecoder().decode(input)
        }
    }

    private fun encodeBase64(bytes: ByteArray): String {
        return try {
            Base64.encodeToString(bytes, Base64.NO_WRAP)
        } catch (e: Throwable) {
            java.util.Base64.getEncoder().encodeToString(bytes)
        }
    }

    private fun decryptFallbackAes(rawBytes: ByteArray, source: String, author: String): String {
        val passwordSeed = "com.vbook.app$source$author"
        val md5Bytes = MessageDigest.getInstance("MD5").digest(passwordSeed.toByteArray(StandardCharsets.UTF_8))
        val md5Hex = md5Bytes.joinToString("") { "%02x".format(it) }
        val key = MessageDigest.getInstance("SHA-256")
            .digest(md5Hex.toByteArray(StandardCharsets.UTF_8))
        val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
        cipher.init(
            Cipher.DECRYPT_MODE,
            SecretKeySpec(key, "AES"),
            IvParameterSpec(zeroIv)
        )
        return String(cipher.doFinal(rawBytes), StandardCharsets.UTF_8)
    }

    private fun computeCacheKey(encrypted: String, source: String, author: String): String {
        val raw = "$source\u0000$author\u0000$encrypted"
        val hash = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(StandardCharsets.UTF_8))
        return hash.joinToString("") { "%02x".format(it) }
    }
}
