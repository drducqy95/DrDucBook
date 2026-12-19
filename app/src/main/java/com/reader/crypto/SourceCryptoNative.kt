package com.reader.crypto

import androidx.annotation.Keep
import io.legado.app.constant.AppLog

/**
 * JNI bridge class for VBook DRM native decryption library (libvbcrypto.so).
 *
 * Package name and class name must strictly match `com.reader.crypto.SourceCryptoNative`
 * for the native symbols to resolve correctly.
 */
@Keep
class SourceCryptoNative {

    companion object {
        @Volatile
        var isLoaded = false
            private set

        init {
            try {
                System.loadLibrary("vbcrypto")
                isLoaded = true
                runCatching { AppLog.put("libvbcrypto loaded successfully") }
            } catch (t: Throwable) {
                runCatching { AppLog.put("Failed to load libvbcrypto: ${t.message}", t) }
                isLoaded = false
            }
        }
    }

    external fun v1Decrypt(source: String, author: String, ciphertext: ByteArray): ByteArray?

    external fun v1Encrypt(source: String, author: String, plaintext: ByteArray): ByteArray?

    external fun v2Decrypt(source: String, author: String, envelope: ByteArray): ByteArray?

    external fun v2Encrypt(source: String, author: String, salt: ByteArray, plaintext: ByteArray): ByteArray?
}
