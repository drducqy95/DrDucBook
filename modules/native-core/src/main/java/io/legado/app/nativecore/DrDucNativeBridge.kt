package io.legado.app.nativecore

import androidx.annotation.Keep
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.atomic.AtomicBoolean

@Keep
data class QtNativeMappedResult(
    val text: String,
    val flatSegments: IntArray,
)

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

    fun qtOpenPackFromDirectBuffer(buffer: ByteBuffer?, metadataTsvUtf8: ByteArray): Long {
        if (!ensureLoaded()) return 0L
        return runCatching {
            nativeQtOpenPackFromDirectBuffer(buffer, metadataTsvUtf8)
        }.getOrDefault(0L)
    }

    fun qtOpenPackFromFile(filePath: String?, metadataTsvUtf8: ByteArray): Long {
        if (!ensureLoaded()) return 0L
        return runCatching {
            nativeQtOpenPackFromFile(filePath, metadataTsvUtf8)
        }.getOrDefault(0L)
    }

    fun qtClosePack(packHandle: Long) {
        if (packHandle <= 0L || !ensureLoaded()) return
        runCatching { nativeQtClosePack(packHandle) }
    }

    fun qtCompileProjectOverlay(
        packHandle: Long,
        projectTermsTsvUtf8: ByteArray,
        customPhoneticsTsvUtf8: ByteArray,
    ): Long {
        if (packHandle <= 0L || !ensureLoaded()) return 0L
        return runCatching {
            nativeQtCompileProjectOverlay(packHandle, projectTermsTsvUtf8, customPhoneticsTsvUtf8)
        }.getOrDefault(0L)
    }

    fun qtFreeProjectOverlay(overlayHandle: Long) {
        if (overlayHandle <= 0L || !ensureLoaded()) return
        runCatching { nativeQtFreeProjectOverlay(overlayHandle) }
    }

    fun qtTranslateChapter(
        packHandle: Long,
        overlayHandle: Long,
        rawText: String,
        flags: Int = 0,
    ): String? {
        if (packHandle <= 0L || !ensureLoaded()) return null
        return runCatching {
            val out = nativeQtTranslateChapter(
                packHandle = packHandle,
                overlayHandle = overlayHandle,
                rawTextUtf8 = rawText.toByteArray(Charsets.UTF_8),
                flags = flags,
            ) ?: return@runCatching null
            String(out, Charsets.UTF_8)
        }.getOrNull()
    }

    fun qtTranslateChapterMapped(
        packHandle: Long,
        overlayHandle: Long,
        rawText: String,
        flags: Int = 0,
    ): QtNativeMappedResult? {
        if (packHandle <= 0L || !ensureLoaded()) return null
        return runCatching {
            val packed = nativeQtTranslateChapterMapped(
                packHandle = packHandle,
                overlayHandle = overlayHandle,
                rawTextUtf8 = rawText.toByteArray(Charsets.UTF_8),
                flags = flags,
            ) ?: return@runCatching null
            if (packed.size < 4) return@runCatching null
            val bb = ByteBuffer.wrap(packed).order(ByteOrder.LITTLE_ENDIAN)
            val textByteLen = bb.getInt()
            if (textByteLen < 0 || 4 + textByteLen > packed.size) return@runCatching null
            val text = String(packed, 4, textByteLen, Charsets.UTF_8)
            val remainingInts = (packed.size - 4 - textByteLen) / 4
            val flat = IntArray(remainingInts)
            bb.position(4 + textByteLen)
            bb.asIntBuffer().get(flat)
            QtNativeMappedResult(text = text, flatSegments = flat)
        }.getOrNull()
    }

    fun qtHanViet(
        packHandle: Long,
        overlayHandle: Long,
        rawText: String,
    ): String? {
        if (packHandle <= 0L || !ensureLoaded()) return null
        return runCatching {
            val out = nativeQtHanViet(
                packHandle = packHandle,
                overlayHandle = overlayHandle,
                rawTextUtf8 = rawText.toByteArray(Charsets.UTF_8),
            ) ?: return@runCatching null
            String(out, Charsets.UTF_8)
        }.getOrNull()
    }

    fun qtNormalizeRawChinese(rawText: String): String? {
        if (!ensureLoaded()) return null
        return runCatching {
            val out = nativeQtNormalizeRawChinese(rawText.toByteArray(Charsets.UTF_8)) ?: return@runCatching null
            String(out, Charsets.UTF_8)
        }.getOrNull()
    }

    data class NativeReplaceBatchResult(
        val text: String,
        val matchedIndices: IntArray,
    )

    fun dictZipOpen(path: String): Long {
        if (path.isBlank() || !ensureLoaded()) return 0L
        return runCatching { nativeDictZipOpen(path) }.getOrDefault(0L)
    }

    fun dictZipMeta(handle: Long): IntArray? {
        if (handle <= 0L || !ensureLoaded()) return null
        return runCatching { nativeDictZipMeta(handle) }.getOrNull()?.takeIf { it.size == 2 }
    }

    fun dictZipRead(handle: Long, offset: Long, length: Int): ByteArray? {
        if (handle <= 0L || offset < 0L || length <= 0 || !ensureLoaded()) return null
        return runCatching { nativeDictZipRead(handle, offset, length) }.getOrNull()
    }

    fun dictZipClose(handle: Long) {
        if (handle <= 0L || !ensureLoaded()) return
        runCatching { nativeDictZipClose(handle) }
    }

    fun compileReplacePipeline(rulesBinary: ByteArray): Long {
        if (rulesBinary.isEmpty() || !ensureLoaded()) return 0L
        return runCatching { nativeCompileReplacePipeline(rulesBinary) }.getOrDefault(0L)
    }

    fun applyCompiledReplacePipeline(handle: Long, input: String): NativeReplaceBatchResult? {
        if (handle <= 0L || input.isEmpty() || !ensureLoaded()) return null
        return runCatching {
            val bytes = nativeApplyCompiledReplacePipeline(handle, input.toByteArray(Charsets.UTF_8))
                ?: return@runCatching null
            decodeReplaceApplyResultBinary(bytes)
        }.getOrNull()
    }

    fun freeReplacePipeline(handle: Long) {
        if (handle <= 0L || !ensureLoaded()) return
        runCatching { nativeFreeReplacePipeline(handle) }
    }

    fun decodeReplaceApplyResultBinary(bytes: ByteArray): NativeReplaceBatchResult? {
        if (bytes.size < 4) return null
        fun readLe32(off: Int): Int =
            (bytes[off].toInt() and 0xFF) or
                ((bytes[off + 1].toInt() and 0xFF) shl 8) or
                ((bytes[off + 2].toInt() and 0xFF) shl 16) or
                ((bytes[off + 3].toInt() and 0xFF) shl 24)
        val count = readLe32(0)
        if (count < 0 || count > (bytes.size - 4) / 4) return null
        val indices = IntArray(count) { i -> readLe32(4 + i * 4) }
        val textOffset = 4 + count * 4
        val text = String(bytes, textOffset, bytes.size - textOffset, Charsets.UTF_8)
        return NativeReplaceBatchResult(text = text, matchedIndices = indices)
    }

    /**
     * Executes a binary-encoded batch of ReplaceRules using Rust Aho-Corasick + linear-time DFA.
     * Returns `null` when native is unavailable or any rule requires Java `Pattern` / Rhino `@js:`.
     */
    fun applyReplaceRulesBatch(input: String, rulesBinary: ByteArray): String? {
        if (input.isEmpty() || rulesBinary.isEmpty() || !ensureLoaded()) return null
        return runCatching {
            val out = nativeApplyReplaceRulesBatch(input.toByteArray(Charsets.UTF_8), rulesBinary)
                ?: return@runCatching null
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

    @Keep
    @JvmStatic
    external fun nativeQtOpenPackFromDirectBuffer(buffer: ByteBuffer?, metadataTsvUtf8: ByteArray): Long

    @Keep
    @JvmStatic
    external fun nativeQtOpenPackFromFile(filePath: String?, metadataTsvUtf8: ByteArray): Long

    @Keep
    @JvmStatic
    external fun nativeQtClosePack(packHandle: Long)

    @Keep
    @JvmStatic
    external fun nativeQtCompileProjectOverlay(
        packHandle: Long,
        projectTermsTsvUtf8: ByteArray,
        customPhoneticsTsvUtf8: ByteArray,
    ): Long

    @Keep
    @JvmStatic
    external fun nativeQtFreeProjectOverlay(overlayHandle: Long)

    @Keep
    @JvmStatic
    external fun nativeQtTranslateChapter(
        packHandle: Long,
        overlayHandle: Long,
        rawTextUtf8: ByteArray,
        flags: Int,
    ): ByteArray?

    @Keep
    @JvmStatic
    external fun nativeQtTranslateChapterMapped(
        packHandle: Long,
        overlayHandle: Long,
        rawTextUtf8: ByteArray,
        flags: Int,
    ): ByteArray?

    @Keep
    @JvmStatic
    external fun nativeQtHanViet(
        packHandle: Long,
        overlayHandle: Long,
        rawTextUtf8: ByteArray,
    ): ByteArray?

    @Keep
    @JvmStatic
    external fun nativeQtNormalizeRawChinese(rawTextUtf8: ByteArray): ByteArray?

    @Keep
    @JvmStatic
    external fun nativeDictZipOpen(path: String): Long

    @Keep
    @JvmStatic
    external fun nativeDictZipMeta(handle: Long): IntArray?

    @Keep
    @JvmStatic
    external fun nativeDictZipRead(handle: Long, offset: Long, length: Int): ByteArray?

    @Keep
    @JvmStatic
    external fun nativeDictZipClose(handle: Long)

    @Keep
    @JvmStatic
    external fun nativeApplyReplaceRulesBatch(
        inputUtf8: ByteArray,
        rulesBinary: ByteArray,
    ): ByteArray?

    @Keep
    @JvmStatic
    external fun nativeCompileReplacePipeline(rulesBinary: ByteArray): Long

    @Keep
    @JvmStatic
    external fun nativeApplyCompiledReplacePipeline(
        handle: Long,
        inputUtf8: ByteArray,
    ): ByteArray?

    @Keep
    @JvmStatic
    external fun nativeFreeReplacePipeline(handle: Long)
}
