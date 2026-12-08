package io.legado.app.model.nlp

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import io.legado.app.domain.model.AiTranslationStoryEntity
import io.legado.app.domain.model.EntityCategory
import java.io.File
import java.nio.LongBuffer
import kotlin.math.exp

/**
 * Nhãn span thực thể được bóc tách từ mô hình NER kèm xác suất và vị trí ký tự.
 */
data class ExtractedSpan(
    val text: String,
    val label: String,
    val probability: Float,
    val startChar: Int = 0,
    val endChar: Int = 0,
)

/**
 * Mobile-First NER Engine sử dụng mô hình MiniRBT-h288 ONNX INT8 của DrDucBook.
 * Bóc tách 9 danh mục thực thể tiểu thuyết với 19 nhãn BIO:
 * [PERSON, FACTION, LOCATION, REALM, SKILL, WEAPON_ARTIFACT, ITEM_RESOURCE, FOREIGN_NAME, GENERAL_TERM]
 */
class DrDucNerOnnxEngine(
    private val modelDirectory: File,
) : AutoCloseable {

    private val environment: OrtEnvironment = OrtEnvironment.getEnvironment()
    private val session: OrtSession
    private val tokenizer: BertWordPieceTokenizer

    init {
        val modelFile = listOf(
            File(modelDirectory, "drduc_minirbt_ner_int8.onnx"),
            File(modelDirectory, "model_int8.onnx"),
            File(modelDirectory, "drduc_minirbt_ner_fp32.onnx"),
            File(modelDirectory, "model.onnx")
        ).firstOrNull { it.isFile }

        requireNotNull(modelFile) {
            "Không tìm thấy mô hình ONNX trong thư mục: ${modelDirectory.absolutePath}"
        }

        val vocabFile = File(modelDirectory, "vocab.txt")
        require(vocabFile.isFile) {
            "Không tìm thấy vocab.txt trong thư mục: ${modelDirectory.absolutePath}"
        }

        val options = OrtSession.SessionOptions().apply {
            setIntraOpNumThreads(2)
            setInterOpNumThreads(2)
            setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT)
        }
        session = environment.createSession(modelFile.absolutePath, options)
        options.close()

        tokenizer = BertWordPieceTokenizer.load(vocabFile)
    }

    /**
     * Bóc tách thực thể từ đoạn văn bản và chuyển đổi thành danh sách AiTranslationStoryEntity chuẩn.
     */
    fun extractEntities(
        text: String,
        chapterIndex: Int = -1,
        thresholdName: Float = DEFAULT_THRESHOLD_NAME,
        thresholdTerm: Float = DEFAULT_THRESHOLD_TERM,
        minFrequency: Int = 1,
    ): List<AiTranslationStoryEntity> {
        val spans = extractSpans(text, thresholdName, thresholdTerm)
        if (spans.isEmpty()) return emptyList()

        return spans
            .groupBy { it.text.trim() }
            .filter { (_, spanGroup) -> spanGroup.size >= minFrequency }
            .mapNotNull { (raw, spanGroup) ->
                if (raw.isBlank() || isStopWord(raw)) return@mapNotNull null
                val bestSpan = spanGroup.maxByOrNull { it.probability } ?: spanGroup.first()
                val category = mapLabelToCategory(bestSpan.label)

                AiTranslationStoryEntity(
                    raw = raw,
                    target = "",
                    category = category.code,
                    type = if (category.isCharacter) "character" else "term",
                    description = "DrDucBook MiniRBT NER (prob: ${"%.2f".format(bestSpan.probability)}, count: ${spanGroup.size})",
                    firstChapterIndex = chapterIndex,
                    lastChapterIndex = chapterIndex,
                )
            }
    }

    /**
     * Bóc tách các nhãn span chi tiết (ExtractedSpan) kèm tọa độ char offset và xác suất.
     */
    fun extractSpans(
        text: String,
        thresholdName: Float = DEFAULT_THRESHOLD_NAME,
        thresholdTerm: Float = DEFAULT_THRESHOLD_TERM,
    ): List<ExtractedSpan> {
        if (text.isBlank()) return emptyList()

        // Phân tách sliding window nếu văn bản dài hơn giới hạn mô hình
        val windows = createSlidingWindows(text, windowCharSize = 160, stepCharSize = 130)
        val allSpans = mutableListOf<ExtractedSpan>()

        for (window in windows) {
            val spansInWindow = runInferenceOnWindow(
                windowText = window.text,
                globalOffset = window.startChar,
                thresholdName = thresholdName,
                thresholdTerm = thresholdTerm
            )
            allSpans.addAll(spansInWindow)
        }

        // Deduplicate spans trùng lặp giữa các window
        return allSpans.distinctBy { "${it.text}\u0000${it.startChar}\u0000${it.label}" }
    }

    private fun runInferenceOnWindow(
        windowText: String,
        globalOffset: Int,
        thresholdName: Float,
        thresholdTerm: Float,
    ): List<ExtractedSpan> {
        // Mã hóa văn bản thành input_ids và attention_mask qua tokenizer
        val encoded = tokenizer.encode(text = windowText, maxSeqLen = MAX_SEQ_LEN)
        val seqLen = encoded.inputIds.size.toLong()
        if (seqLen <= 2) return emptyList()

        val shape = longArrayOf(1L, seqLen)
        val inputIdsTensor = OnnxTensor.createTensor(environment, LongBuffer.wrap(encoded.inputIds), shape)
        val attentionMaskTensor = OnnxTensor.createTensor(environment, LongBuffer.wrap(encoded.attentionMask), shape)

        val inputs = mutableMapOf<String, OnnxTensor>()
        inputs["input_ids"] = inputIdsTensor
        inputs["attention_mask"] = attentionMaskTensor

        val results = mutableListOf<ExtractedSpan>()

        try {
            session.run(inputs).use { sessionResult ->
                val logitsTensor = sessionResult.get(0).value as Array<Array<FloatArray>>
                val logits = logitsTensor[0] // shape: [seqLen, numLabels]

                var currentEntity: MutableEntitySpan? = null

                // Bỏ qua token 0 ([CLS]) và token cuối ([SEP])
                val tokenOffsets = encoded.textTokenOffsets
                val maxTokensToCheck = minOf(tokenOffsets.size, logits.size - 2)

                for (tokenIdx in 0 until maxTokensToCheck) {
                    val logitRow = logits[tokenIdx + 1] // Offset 1 vì có [CLS]
                    val probs = softmax(logitRow)

                    var bestLabelId = 0
                    var maxProb = probs[0]
                    for (c in 1 until probs.size) {
                        if (probs[c] > maxProb) {
                            maxProb = probs[c]
                            bestLabelId = c
                        }
                    }

                    val label = LABELS.getOrElse(bestLabelId) { "O" }
                    val threshold = if (isNameLabel(label)) thresholdName else thresholdTerm
                    val effectiveLabel = if (maxProb >= threshold) label else "O"

                    val (tokenStart, tokenEnd) = tokenOffsets[tokenIdx]
                    val absStart = globalOffset + tokenStart
                    val absEnd = globalOffset + tokenEnd

                    if (effectiveLabel.startsWith("B-")) {
                        currentEntity?.let { results.add(it.toExtractedSpan(windowText, globalOffset)) }
                        val categoryTag = effectiveLabel.substring(2)
                        currentEntity = MutableEntitySpan(
                            start = absStart,
                            end = absEnd,
                            label = categoryTag,
                            probability = maxProb
                        )
                    } else if (effectiveLabel.startsWith("I-") && currentEntity != null) {
                        val categoryTag = effectiveLabel.substring(2)
                        if (categoryTag == currentEntity.label) {
                            currentEntity.end = absEnd
                            currentEntity.probability = minOf(currentEntity.probability, maxProb)
                        } else {
                            results.add(currentEntity.toExtractedSpan(windowText, globalOffset))
                            currentEntity = null
                        }
                    } else {
                        currentEntity?.let { results.add(it.toExtractedSpan(windowText, globalOffset)) }
                        currentEntity = null
                    }
                }
                currentEntity?.let { results.add(it.toExtractedSpan(windowText, globalOffset)) }
            }
        } finally {
            inputIdsTensor.close()
            attentionMaskTensor.close()
        }

        return results.filter { it.text.isNotBlank() && !isStopWord(it.text) }
    }

    private fun softmax(logits: FloatArray): FloatArray {
        var max = Float.NEGATIVE_INFINITY
        for (v in logits) {
            if (v > max) max = v
        }
        var sum = 0.0f
        val expValues = FloatArray(logits.size)
        for (i in logits.indices) {
            val e = exp(logits[i] - max)
            expValues[i] = e
            sum += e
        }
        if (sum > 0.0f) {
            for (i in expValues.indices) {
                expValues[i] /= sum
            }
        }
        return expValues
    }

    private fun isNameLabel(label: String): Boolean =
        label.endsWith("-PER") || label.endsWith("-FAC") || label.endsWith("-LOC") || label.endsWith("-FOR")

    private fun mapLabelToCategory(label: String): EntityCategory = when (label.uppercase()) {
        "PER" -> EntityCategory.PERSON
        "FOR" -> EntityCategory.FOREIGN_NAME
        "FAC" -> EntityCategory.FACTION
        "LOC" -> EntityCategory.LOCATION
        "RLM" -> EntityCategory.REALM
        "SKI" -> EntityCategory.SKILL
        "ART" -> EntityCategory.WEAPON_ARTIFACT
        "ITM" -> EntityCategory.ITEM_RESOURCE
        "TRM" -> EntityCategory.GENERAL_TERM
        else -> EntityCategory.GENERAL_TERM
    }

    private fun isStopWord(text: String): Boolean {
        if (text.length <= 1) return true
        return text in STOP_WORDS
    }

    private data class MutableEntitySpan(
        val start: Int,
        var end: Int,
        val label: String,
        var probability: Float,
    ) {
        fun toExtractedSpan(fullText: String, globalOffset: Int): ExtractedSpan {
            val localStart = (start - globalOffset).coerceIn(0, fullText.length)
            val localEnd = (end - globalOffset).coerceIn(localStart, fullText.length)
            val snippet = fullText.substring(localStart, localEnd)
            return ExtractedSpan(
                text = snippet,
                label = label,
                probability = probability,
                startChar = start,
                endChar = end
            )
        }
    }

    private data class TextWindow(
        val text: String,
        val startChar: Int,
        val endChar: Int,
    )

    private fun createSlidingWindows(text: String, windowCharSize: Int, stepCharSize: Int): List<TextWindow> {
        if (text.length <= windowCharSize) {
            return listOf(TextWindow(text, 0, text.length))
        }
        val windows = mutableListOf<TextWindow>()
        var start = 0
        while (start < text.length) {
            val end = minOf(start + windowCharSize, text.length)
            windows.add(TextWindow(text.substring(start, end), start, end))
            if (end == text.length) break
            start += stepCharSize
        }
        return windows
    }

    override fun close() {
        runCatching { tokenizer.close() }
        session.close()
    }

    companion object {
        val LABELS = arrayOf(
            "O",
            "B-PER", "I-PER",
            "B-FOR", "I-FOR",
            "B-FAC", "I-FAC",
            "B-LOC", "I-LOC",
            "B-RLM", "I-RLM",
            "B-SKI", "I-SKI",
            "B-ART", "I-ART",
            "B-ITM", "I-ITM",
            "B-TRM", "I-TRM"
        )

        const val MAX_SEQ_LEN = 192
        const val DEFAULT_THRESHOLD_NAME = 0.70f
        const val DEFAULT_THRESHOLD_TERM = 0.50f

        private val STOP_WORDS = setOf(
            "我们", "他们", "你们", "她们", "它们", "自己", "什么", "此时", "此时此刻", "然而", "随后",
            "不过", "虽然", "但是", "因为", "所以", "如果", "若是", "突然", "蓦然",
            "只见", "只听", "一时间", "眨眼间", "刹那间", "片刻", "不久", "片刻之后", "与此同时",
            "太阳", "大山", "密林", "汗水", "林中", "山中", "树林", "地上", "空中", "前方", "后方"
        )

        fun isModelReady(dir: File): Boolean {
            if (!dir.isDirectory) return false
            val hasModel = listOf(
                File(dir, "drduc_minirbt_ner_int8.onnx"),
                File(dir, "model_int8.onnx"),
                File(dir, "drduc_minirbt_ner_fp32.onnx"),
                File(dir, "model.onnx")
            ).any { it.isFile }
            val hasVocab = File(dir, "vocab.txt").isFile
            return hasModel && hasVocab
        }
    }
}
