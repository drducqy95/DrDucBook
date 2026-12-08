package io.legado.app.model.tts

import com.google.gson.JsonParser
import io.legado.app.constant.FeatureFlags
import io.legado.app.nativecore.DrDucNativeBridge
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.text.Normalizer
import java.util.concurrent.atomic.AtomicLong

/**
 * Native BPE (Byte Pair Encoding) tokenizer for ZeroTTS backed by Rust when available.
 * Parses HuggingFace `tokenizer.json` and implements exact pre-tokenization and BPE merge
 * semantics with zero-alloc integer merges in `libdrduc_native.so`, with pure Kotlin fallback.
 */
internal class ZeroTtsBpeTokenizer private constructor(
    private val vocab: Map<String, Int>,
    private val mergeRanks: Map<Pair<String, String>, Int>,
    private val unkId: Int,
    nativeHandle: Long = 0L,
) : AutoCloseable {

    private val nativeHandleRef = AtomicLong(nativeHandle)

    /**
     * Encodes raw text into token IDs wrapped with <bos> (1) and <eot> (2).
     */
    fun encode(text: String, maxLength: Int = 512): LongArray {
        val handle = nativeHandleRef.get()
        if (handle > 0L && FeatureFlags.isRustNativeActive()) {
            val normalizedNfc = if (Normalizer.isNormalized(text, Normalizer.Form.NFC)) {
                text
            } else {
                Normalizer.normalize(text, Normalizer.Form.NFC)
            }
            DrDucNativeBridge.zeroTtsEncode(
                handle = handle,
                nfcTextUtf8 = normalizedNfc.toByteArray(Charsets.UTF_8),
                maxLength = maxLength,
            )?.let { return it }
        }
        return encodeKotlin(text, maxLength)
    }

    internal fun encodeKotlin(text: String, maxLength: Int = 512): LongArray {
        val normalized = normalizeText(text)
        if (normalized.isBlank()) {
            return longArrayOf(BOS_ID.toLong(), EOT_ID.toLong())
        }
        val preTokens = preTokenize(normalized)
        val bodyIds = ArrayList<Long>(preTokens.size * 2)
        for (token in preTokens) {
            val subwords = bpe(token)
            for (subword in subwords) {
                val id = vocab[subword] ?: unkId
                bodyIds.add(id.toLong())
                if (bodyIds.size >= maxLength) break
            }
            if (bodyIds.size >= maxLength) break
        }
        val result = LongArray(bodyIds.size + 2)
        result[0] = BOS_ID.toLong()
        for (i in bodyIds.indices) {
            result[i + 1] = bodyIds[i]
        }
        result[result.size - 1] = EOT_ID.toLong()
        return result
    }

    private fun bpe(token: String): List<String> {
        if (token.length <= 1) return listOf(token)
        var symbols = ArrayList<String>(token.length)
        for (i in 0 until token.length) {
            symbols.add(token[i].toString())
        }
        while (symbols.size >= 2) {
            var minRank = Int.MAX_VALUE
            var bestPair: Pair<String, String>? = null
            for (i in 0 until symbols.size - 1) {
                val pair = Pair(symbols[i], symbols[i + 1])
                val rank = mergeRanks[pair]
                if (rank != null && rank < minRank) {
                    minRank = rank
                    bestPair = pair
                }
            }
            if (bestPair == null) break
            val first = bestPair.first
            val second = bestPair.second
            val merged = ArrayList<String>(symbols.size)
            var i = 0
            while (i < symbols.size) {
                if (i < symbols.size - 1 && symbols[i] == first && symbols[i + 1] == second) {
                    merged.add(first + second)
                    i += 2
                } else {
                    merged.add(symbols[i])
                    i++
                }
            }
            symbols = merged
        }
        return symbols
    }

    private fun preTokenize(text: String): List<String> {
        val tokens = ArrayList<String>()
        val currentWord = StringBuilder()
        for (i in 0 until text.length) {
            val ch = text[i]
            val type = Character.getType(ch).toByte()
            val isPunctOrSymbol = isPunctuationOrSymbol(type)
            if (Character.isWhitespace(ch)) {
                if (currentWord.isNotEmpty()) {
                    tokens.add(currentWord.toString())
                    currentWord.setLength(0)
                }
                tokens.add(ch.toString())
            } else if (Character.isDigit(ch)) {
                if (currentWord.isNotEmpty()) {
                    tokens.add(currentWord.toString())
                    currentWord.setLength(0)
                }
                tokens.add(ch.toString())
            } else if (isPunctOrSymbol) {
                if (currentWord.isNotEmpty()) {
                    tokens.add(currentWord.toString())
                    currentWord.setLength(0)
                }
                tokens.add(ch.toString())
            } else {
                currentWord.append(ch)
            }
        }
        if (currentWord.isNotEmpty()) {
            tokens.add(currentWord.toString())
        }
        return tokens
    }

    private fun isPunctuationOrSymbol(type: Byte): Boolean = when (type) {
        Character.CONNECTOR_PUNCTUATION,
        Character.DASH_PUNCTUATION,
        Character.START_PUNCTUATION,
        Character.END_PUNCTUATION,
        Character.INITIAL_QUOTE_PUNCTUATION,
        Character.FINAL_QUOTE_PUNCTUATION,
        Character.OTHER_PUNCTUATION,
        Character.MATH_SYMBOL,
        Character.CURRENCY_SYMBOL,
        Character.MODIFIER_SYMBOL,
        Character.OTHER_SYMBOL -> true
        else -> false
    }

    private fun normalizeText(text: String): String =
        Normalizer.normalize(text, Normalizer.Form.NFC)
            .replace(WS_REGEX, " ")
            .trim()

    override fun close() {
        val handle = nativeHandleRef.getAndSet(0L)
        if (handle > 0L) {
            DrDucNativeBridge.zeroTtsFreeTokenizer(handle)
        }
    }

    companion object {
        const val PAD_ID = 0
        const val BOS_ID = 1
        const val EOT_ID = 2
        const val SOA_ID = 3
        const val SLOT_ID = 4
        const val EOA_ID = 5
        const val EN_ID = 6
        const val VI_ID = 7
        const val DEFAULT_UNK_ID = 8

        private val WS_REGEX = Regex("\\s+")

        fun fromFile(file: File): ZeroTtsBpeTokenizer =
            fromJsonString(file.readText(Charsets.UTF_8))

        internal fun fromJsonString(jsonContent: String): ZeroTtsBpeTokenizer {
            val json = JsonParser.parseString(jsonContent).asJsonObject
            val modelObj = json.getAsJsonObject("model")
            val vocabObj = modelObj.getAsJsonObject("vocab")
            val vocab = HashMap<String, Int>(vocabObj.size())
            for ((key, value) in vocabObj.entrySet()) {
                vocab[key] = value.asInt
            }
            val mergesArr = modelObj.getAsJsonArray("merges")
            val mergePairs = ArrayList<Pair<String, String>>(mergesArr.size())
            val mergeRanks = HashMap<Pair<String, String>, Int>(mergesArr.size())
            for (item in mergesArr) {
                val pair: Pair<String, String> = if (item.isJsonArray) {
                    val arr = item.asJsonArray
                    Pair(arr.get(0).asString, arr.get(1).asString)
                } else {
                    val str = item.asString
                    val space = str.indexOf(' ')
                    if (space >= 0) {
                        Pair(str.substring(0, space), str.substring(space + 1))
                    } else {
                        continue
                    }
                }
                mergePairs.add(pair)
                mergeRanks[pair] = mergePairs.size - 1
            }
            val unkId = vocab["<unk>"] ?: DEFAULT_UNK_ID
            val handle = if (FeatureFlags.isRustNativeActive()) {
                val blob = packBinaryBlob(vocab, mergePairs)
                DrDucNativeBridge.zeroTtsCreateTokenizer(blob, unkId)
            } else {
                0L
            }
            return ZeroTtsBpeTokenizer(vocab, mergeRanks, unkId, handle)
        }

        private fun packBinaryBlob(
            vocab: Map<String, Int>,
            merges: List<Pair<String, String>>,
        ): ByteArray {
            val out = ByteArrayOutputStream(vocab.size * 16 + merges.size * 16 + 16)
            val scratch4 = ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN)

            fun writeIntLe(value: Int) {
                scratch4.clear()
                scratch4.putInt(value)
                out.write(scratch4.array())
            }

            fun writeUtf8Str(value: String) {
                val bytes = value.toByteArray(Charsets.UTF_8)
                writeIntLe(bytes.size)
                out.write(bytes)
            }

            writeIntLe(vocab.size)
            for ((token, id) in vocab) {
                writeUtf8Str(token)
                writeIntLe(id)
            }
            writeIntLe(merges.size)
            for ((left, right) in merges) {
                writeUtf8Str(left)
                writeUtf8Str(right)
            }
            return out.toByteArray()
        }
    }
}
