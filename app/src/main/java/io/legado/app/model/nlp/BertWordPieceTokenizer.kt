package io.legado.app.model.nlp

import io.legado.app.constant.FeatureFlags
import io.legado.app.nativecore.DrDucNativeBridge
import java.io.File
import java.io.InputStream
import java.util.concurrent.atomic.AtomicLong

data class BertEncodedInput(
    val inputIds: LongArray,
    val tokenTypeIds: LongArray,
    val attentionMask: LongArray,
    val textTokenOffsets: List<Pair<Int, Int>>, // Map từ vị trí token văn bản sang (startChar, endChar) trong text gốc
    val promptLength: Int = 0,
    val prompt: String = "",
    val text: String = "",
)

/**
 * Mobile-First BERT WordPiece Tokenizer tối ưu hóa cho Hán tự (CJK), Latin, Pinyin và ký tự số.
 * Sử dụng cho các mô hình BERT / MiniRBT / RoBERTa trên ONNX Runtime Android.
 */
class BertWordPieceTokenizer private constructor(
    private val vocab: Map<String, Long>,
    private val invVocab: Map<Long, String>,
    nativeHandle: Long = 0L,
) : AutoCloseable {

    private val nativeHandleRef = AtomicLong(nativeHandle)

    val padId: Long = vocab["[PAD]"] ?: 0L
    val unkId: Long = vocab["[UNK]"] ?: 100L
    val clsId: Long = vocab["[CLS]"] ?: 101L
    val sepId: Long = vocab["[SEP]"] ?: 102L
    val maskId: Long = vocab["[MASK]"] ?: 103L

    /**
     * Mã hóa văn bản đơn lẻ cho tác vụ NER:
     * [CLS] text [SEP]
     */
    fun encode(text: String, maxSeqLen: Int = 512): BertEncodedInput {
        val handle = nativeHandleRef.get()
        if (handle > 0L && FeatureFlags.isRustNativeActive()) {
            DrDucNativeBridge.bertEncode(
                handle = handle,
                promptUtf8 = null,
                textUtf8 = text.toByteArray(Charsets.UTF_8),
                maxSeqLen = maxSeqLen,
            )?.let { packed ->
                unpackNativeEncoded(packed, prompt = "", text = text)?.let { return it }
            }
        }
        return encodeKotlin(text, maxSeqLen)
    }

    internal fun encodeKotlin(text: String, maxSeqLen: Int = 512): BertEncodedInput {
        val textTokensWithOffsets = tokenizeStringWithOffsets(text)
        val maxTextTokens = (maxSeqLen - 2).coerceAtLeast(0) // Dành chỗ cho [CLS] và [SEP]
        val truncated = if (textTokensWithOffsets.size > maxTextTokens) {
            textTokensWithOffsets.take(maxTextTokens)
        } else {
            textTokensWithOffsets
        }

        val inputIds = LongArray(truncated.size + 2)
        val tokenTypeIds = LongArray(truncated.size + 2)
        val attentionMask = LongArray(truncated.size + 2) { 1L }
        val textOffsets = ArrayList<Pair<Int, Int>>(truncated.size)

        inputIds[0] = clsId
        tokenTypeIds[0] = 0L

        var i = 0
        while (i < truncated.size) {
            val (token, offset) = truncated[i]
            inputIds[i + 1] = vocab[token] ?: unkId
            tokenTypeIds[i + 1] = 0L
            textOffsets.add(offset)
            i++
        }

        inputIds[truncated.size + 1] = sepId
        tokenTypeIds[truncated.size + 1] = 0L

        return BertEncodedInput(
            inputIds = inputIds,
            tokenTypeIds = tokenTypeIds,
            attentionMask = attentionMask,
            textTokenOffsets = textOffsets,
            promptLength = 0,
            prompt = "",
            text = text,
        )
    }

    /**
     * Mã hóa một cặp (prompt, text) cho tác vụ prompt-based (nếu cần):
     * [CLS] prompt [SEP] text [SEP]
     */
    fun encodePair(prompt: String, text: String, maxSeqLen: Int = 512): BertEncodedInput {
        val handle = nativeHandleRef.get()
        if (handle > 0L && FeatureFlags.isRustNativeActive()) {
            DrDucNativeBridge.bertEncode(
                handle = handle,
                promptUtf8 = prompt.toByteArray(Charsets.UTF_8),
                textUtf8 = text.toByteArray(Charsets.UTF_8),
                maxSeqLen = maxSeqLen,
            )?.let { packed ->
                unpackNativeEncoded(packed, prompt = prompt, text = text)?.let { return it }
            }
        }
        return encodePairKotlin(prompt, text, maxSeqLen)
    }

    internal fun encodePairKotlin(prompt: String, text: String, maxSeqLen: Int = 512): BertEncodedInput {
        val promptTokens = tokenizeString(prompt)
        val textTokensWithOffsets = tokenizeStringWithOffsets(text)

        val maxTextTokens = maxSeqLen - promptTokens.size - 3
        val truncatedTextTokens = if (textTokensWithOffsets.size > maxTextTokens) {
            textTokensWithOffsets.take(maxTextTokens.coerceAtLeast(0))
        } else {
            textTokensWithOffsets
        }

        val inputIds = mutableListOf<Long>()
        val tokenTypeIds = mutableListOf<Long>()

        // 1. [CLS]
        inputIds.add(clsId)
        tokenTypeIds.add(0L)

        // 2. Prompt
        for (token in promptTokens) {
            inputIds.add(vocab[token] ?: unkId)
            tokenTypeIds.add(0L)
        }

        // 3. [SEP]
        inputIds.add(sepId)
        tokenTypeIds.add(0L)

        val promptLen = inputIds.size

        // 4. Text
        val textOffsets = mutableListOf<Pair<Int, Int>>()
        for ((token, offset) in truncatedTextTokens) {
            inputIds.add(vocab[token] ?: unkId)
            tokenTypeIds.add(1L)
            textOffsets.add(offset)
        }

        // 5. [SEP]
        inputIds.add(sepId)
        tokenTypeIds.add(1L)

        val seqLen = inputIds.size
        val attentionMask = LongArray(seqLen) { 1L }

        return BertEncodedInput(
            inputIds = inputIds.toLongArray(),
            tokenTypeIds = tokenTypeIds.toLongArray(),
            attentionMask = attentionMask,
            promptLength = promptLen,
            textTokenOffsets = textOffsets,
            prompt = prompt,
            text = text,
        )
    }

    fun tokenizeString(text: String): List<String> =
        tokenizeStringWithOffsets(text).map { it.first }

    fun tokenizeStringWithOffsets(text: String): List<Pair<String, Pair<Int, Int>>> {
        val result = mutableListOf<Pair<String, Pair<Int, Int>>>()
        var i = 0
        while (i < text.length) {
            val codePoint = text.codePointAt(i)
            val charCount = Character.charCount(codePoint)
            val sub = text.substring(i, i + charCount)

            // Bỏ qua whitespace
            if (Character.isWhitespace(codePoint)) {
                i += charCount
                continue
            }

            // Ký tự CJK / Hán tự xử lý theo từng ký tự
            if (isCjk(codePoint)) {
                result.add(Pair(sub, Pair(i, i + charCount)))
                i += charCount
            } else {
                // Gom từ Latin / số / ký hiệu
                val start = i
                while (i < text.length) {
                    val nextCp = text.codePointAt(i)
                    if (Character.isWhitespace(nextCp) || isCjk(nextCp)) break
                    i += Character.charCount(nextCp)
                }
                val word = text.substring(start, i).lowercase()
                if (vocab.containsKey(word)) {
                    result.add(Pair(word, Pair(start, i)))
                } else {
                    var subStart = start
                    for (charIndex in word.indices) {
                        val singleChar = word[charIndex].toString()
                        result.add(Pair(singleChar, Pair(subStart, subStart + 1)))
                        subStart++
                    }
                }
            }
        }
        return result
    }

    private fun isCjk(codePoint: Int): Boolean {
        val ub = Character.UnicodeBlock.of(codePoint)
        return ub == Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS ||
            ub == Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS_EXTENSION_A ||
            ub == Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS_EXTENSION_B ||
            ub == Character.UnicodeBlock.CJK_COMPATIBILITY_IDEOGRAPHS ||
            ub == Character.UnicodeBlock.CJK_SYMBOLS_AND_PUNCTUATION ||
            ub == Character.UnicodeBlock.GENERAL_PUNCTUATION ||
            ub == Character.UnicodeBlock.HALFWIDTH_AND_FULLWIDTH_FORMS
    }

    private fun unpackNativeEncoded(
        packed: LongArray,
        prompt: String,
        text: String,
    ): BertEncodedInput? {
        if (packed.size < 3) return null
        val promptLen = packed[0].toInt()
        val seqLen = packed[1].toInt()
        if (seqLen < 0 || packed.size < 3 + seqLen * 2) return null
        val inputIds = packed.copyOfRange(2, 2 + seqLen)
        val tokenTypeIds = packed.copyOfRange(2 + seqLen, 2 + seqLen * 2)
        val offsetCount = packed[2 + seqLen * 2].toInt()
        val offBase = 3 + seqLen * 2
        if (offsetCount < 0 || packed.size < offBase + offsetCount * 2) return null
        val textOffsets = ArrayList<Pair<Int, Int>>(offsetCount)
        for (idx in 0 until offsetCount) {
            val s = packed[offBase + idx * 2].toInt()
            val e = packed[offBase + idx * 2 + 1].toInt()
            textOffsets.add(Pair(s, e))
        }
        val attentionMask = LongArray(seqLen) { 1L }
        return BertEncodedInput(
            inputIds = inputIds,
            tokenTypeIds = tokenTypeIds,
            attentionMask = attentionMask,
            textTokenOffsets = textOffsets,
            promptLength = promptLen,
            prompt = prompt,
            text = text,
        )
    }

    override fun close() {
        val handle = nativeHandleRef.getAndSet(0L)
        if (handle > 0L) {
            DrDucNativeBridge.bertFreeTokenizer(handle)
        }
    }

    companion object {
        fun load(vocabFile: File): BertWordPieceTokenizer {
            require(vocabFile.isFile) { "Vocab file not found: ${vocabFile.absolutePath}" }
            return vocabFile.inputStream().use { load(it) }
        }

        fun load(inputStream: InputStream): BertWordPieceTokenizer {
            val vocabBytes = inputStream.readBytes()
            val vocabMap = mutableMapOf<String, Long>()
            val invMap = mutableMapOf<Long, String>()
            vocabBytes.inputStream().bufferedReader().useLines { lines ->
                var index = 0L
                for (line in lines) {
                    val token = line.trim()
                    if (token.isNotEmpty()) {
                        vocabMap[token] = index
                        invMap[index] = token
                    }
                    index++
                }
            }
            val handle = if (FeatureFlags.isRustNativeActive()) {
                DrDucNativeBridge.bertCreateTokenizer(vocabBytes)
            } else {
                0L
            }
            return BertWordPieceTokenizer(vocabMap, invMap, handle)
        }
    }
}
