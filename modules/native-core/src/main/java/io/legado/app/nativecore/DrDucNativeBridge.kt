package io.legado.app.nativecore

import androidx.annotation.Keep
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Coarse-grained JNI bridge to the unified Rust native core (`libdrduc_native.so`).
 *
 * All public and `external` entrypoints are protected by `@Keep` and consumer ProGuard rules so
 * R8 release shrinking never renames or strips native bindings (`ERR_0006`).
 *
 * When running inside pure JVM unit tests or environments where native binaries have not been
 * built yet, [isAvailable] safely evaluates to `false` so callers fall back to pure Kotlin.
 */
@Keep
object DrDucNativeBridge {

    private val loadAttempted = AtomicBoolean(false)

    @Volatile
    private var loaded: Boolean = false

    @Volatile
    private var loadError: Throwable? = null

    val isAvailable: Boolean
        get() = ensureLoaded()

    fun lastLoadError(): Throwable? = loadError

    fun ensureLoaded(): Boolean {
        if (loaded) return true
        if (loadAttempted.compareAndSet(false, true)) {
            loaded = try {
                System.loadLibrary("drduc_native")
                loadError = null
                true
            } catch (t: UnsatisfiedLinkError) {
                loadError = t
                false
            } catch (t: SecurityException) {
                loadError = t
                false
            }
        }
        return loaded
    }

    fun pingVersionOrNull(): String? {
        if (!ensureLoaded()) return null
        return runCatching { nativePingVersion() }.getOrNull()
    }

    fun decryptCencMp4File(
        inputPath: String,
        outputPath: String,
        drmKeysSpec: String,
    ): Boolean {
        if (!ensureLoaded()) return false
        return runCatching { nativeDecryptCencMp4File(inputPath, outputPath, drmKeysSpec) }
            .getOrDefault(false)
    }

    fun solveDeepSeekPow(
        challengeHex: String,
        salt: String,
        expireAt: Long,
        difficulty: Int,
    ): Long {
        if (!ensureLoaded()) return -1L
        return runCatching { nativeSolveDeepSeekPow(challengeHex, salt, expireAt, difficulty) }
            .getOrDefault(-1L)
    }

    fun computeMelSpectrogram(samples: FloatArray, sampleRate: Int): FloatArray? {
        if (!ensureLoaded()) return null
        return runCatching { nativeComputeMelSpectrogram(samples, sampleRate) }.getOrNull()
    }

    fun normalizePcmToShorts(samples: FloatArray): ShortArray? {
        if (!ensureLoaded()) return null
        return runCatching { nativeNormalizePcmToShorts(samples) }.getOrNull()
    }

    fun normalizePcmToLeBytes(samples: FloatArray): ByteArray? {
        if (!ensureLoaded()) return null
        return runCatching { nativeNormalizePcmToLeBytes(samples) }.getOrNull()
    }

    fun zeroTtsCreateTokenizer(packedBlob: ByteArray, unkId: Int): Long {
        if (!ensureLoaded()) return 0L
        return runCatching { nativeZeroTtsCreateTokenizer(packedBlob, unkId) }.getOrDefault(0L)
    }

    fun zeroTtsEncode(handle: Long, nfcTextUtf8: ByteArray, maxLength: Int): LongArray? {
        if (handle <= 0L || !ensureLoaded()) return null
        return runCatching { nativeZeroTtsEncode(handle, nfcTextUtf8, maxLength) }.getOrNull()
    }

    fun zeroTtsFreeTokenizer(handle: Long) {
        if (handle <= 0L || !ensureLoaded()) return
        runCatching { nativeZeroTtsFreeTokenizer(handle) }
    }

    fun bertCreateTokenizer(vocabTxtUtf8: ByteArray): Long {
        if (!ensureLoaded()) return 0L
        return runCatching { nativeBertCreateTokenizer(vocabTxtUtf8) }.getOrDefault(0L)
    }

    fun bertEncode(handle: Long, promptUtf8: ByteArray?, textUtf8: ByteArray, maxSeqLen: Int): LongArray? {
        if (handle <= 0L || !ensureLoaded()) return null
        return runCatching { nativeBertEncode(handle, promptUtf8, textUtf8, maxSeqLen) }.getOrNull()
    }

    fun bertFreeTokenizer(handle: Long) {
        if (handle <= 0L || !ensureLoaded()) return
        runCatching { nativeBertFreeTokenizer(handle) }
    }

    fun vieNeuPhonemizeRuleBased(text: String): String? {
        if (!ensureLoaded()) return null
        return runCatching {
            val out = nativeVieNeuPhonemizeRuleBased(text.toByteArray(Charsets.UTF_8)) ?: return@runCatching null
            String(out, Charsets.UTF_8)
        }.getOrNull()
    }

    @Keep
    @JvmStatic
    external fun nativePingVersion(): String?

    @Keep
    @JvmStatic
    external fun nativeDecryptCencMp4File(
        inputPath: String,
        outputPath: String,
        drmKeysSpec: String,
    ): Boolean

    @Keep
    @JvmStatic
    external fun nativeSolveDeepSeekPow(
        challengeHex: String,
        salt: String,
        expireAt: Long,
        difficulty: Int,
    ): Long

    @Keep
    @JvmStatic
    external fun nativeComputeMelSpectrogram(samples: FloatArray, sampleRate: Int): FloatArray?

    @Keep
    @JvmStatic
    external fun nativeNormalizePcmToShorts(samples: FloatArray): ShortArray?

    @Keep
    @JvmStatic
    external fun nativeNormalizePcmToLeBytes(samples: FloatArray): ByteArray?

    @Keep
    @JvmStatic
    external fun nativeZeroTtsCreateTokenizer(packedBlob: ByteArray, unkId: Int): Long

    @Keep
    @JvmStatic
    external fun nativeZeroTtsEncode(handle: Long, nfcTextUtf8: ByteArray, maxLength: Int): LongArray?

    @Keep
    @JvmStatic
    external fun nativeZeroTtsFreeTokenizer(handle: Long)

    @Keep
    @JvmStatic
    external fun nativeBertCreateTokenizer(vocabTxtUtf8: ByteArray): Long

    @Keep
    @JvmStatic
    external fun nativeBertEncode(handle: Long, promptUtf8: ByteArray?, textUtf8: ByteArray, maxSeqLen: Int): LongArray?

    @Keep
    @JvmStatic
    external fun nativeBertFreeTokenizer(handle: Long)

    @Keep
    @JvmStatic
    external fun nativeVieNeuPhonemizeRuleBased(textUtf8: ByteArray): ByteArray?
}
