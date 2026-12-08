package io.legado.app.help.media.subtitle

import android.content.Context
import io.legado.app.constant.AppLog
import io.legado.app.domain.gateway.MlKitTranslationGateway
import io.legado.app.domain.gateway.QuickTranslationGateway
import io.legado.app.domain.model.TranslationConstants
import io.legado.app.domain.usecase.TranslateChapterUseCase
import io.legado.app.utils.GSON
import io.legado.app.utils.fromJsonArray
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest

/**
 * Translates subtitle cues with intelligent batching, fast offline CJK translation via
 * QuickTranslationGateway (< 50ms), multi-language translation via ML Kit / TranslateChapterUseCase,
 * support for dedicated subtitle prompt, custom AI model routing, and persistent SHA-256 caching.
 */
class VideoSubtitleTranslator(
    private val context: Context,
    private val quickTranslationGateway: QuickTranslationGateway,
    private val translateChapterUseCase: TranslateChapterUseCase,
    private val mlKitTranslationGateway: MlKitTranslationGateway,
) {

    companion object {
        private const val BATCH_SIZE = 15
        private const val CACHE_DIR_NAME = "subtitles/cache"

        private val NUMBERED_LINE_REGEX = Regex("""^\s*(\d+)[\.\:\-\)\s]+(.*)$""")

        fun hasCjkCharacters(text: String): Boolean {
            for (char in text) {
                val block = Character.UnicodeBlock.of(char)
                if (block == Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS ||
                    block == Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS_EXTENSION_A ||
                    block == Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS_EXTENSION_B ||
                    block == Character.UnicodeBlock.CJK_COMPATIBILITY_IDEOGRAPHS ||
                    block == Character.UnicodeBlock.CJK_SYMBOLS_AND_PUNCTUATION
                ) {
                    return true
                }
            }
            return false
        }

        fun computeSubtitleHash(
            cues: List<SubtitleCue>,
            targetLanguage: String,
            provider: String = "",
            aiModelId: String? = null,
            customPrompt: String? = null,
        ): String {
            val md = MessageDigest.getInstance("SHA-256")
            val combined = buildString {
                append(targetLanguage)
                append(":")
                append(provider)
                append(":")
                append(aiModelId.orEmpty())
                append(":")
                append(customPrompt?.hashCode()?.toString().orEmpty())
                append(":")
                for (cue in cues) {
                    append(cue.startTimeMs)
                    append("-")
                    append(cue.endTimeMs)
                    append(":")
                    append(cue.originalText)
                    append("\n")
                }
            }
            val digest = md.digest(combined.toByteArray(Charsets.UTF_8))
            return digest.joinToString("") { "%02x".format(it) }
        }
    }

    private data class CachedCueEntry(
        val index: Int,
        val startTimeMs: Long,
        val endTimeMs: Long,
        val originalText: String,
        val translatedText: String?,
    )

    private val cacheDirectory: File by lazy {
        File(context.cacheDir, CACHE_DIR_NAME).apply { mkdirs() }
    }

    /**
     * Attempts to read previously cached translations for the given cues.
     */
    fun getCachedTranslation(
        cues: List<SubtitleCue>,
        targetLanguage: String = "vi",
        provider: String = "",
        aiModelId: String? = null,
        customPrompt: String? = null,
    ): List<SubtitleCue>? {
        if (cues.isEmpty()) return cues
        val hash = computeSubtitleHash(cues, targetLanguage, provider, aiModelId, customPrompt)
        val file = File(cacheDirectory, "$hash.json")
        if (!file.exists()) return null

        return try {
            val json = file.readText(Charsets.UTF_8)
            val entries = GSON.fromJsonArray<CachedCueEntry>(json).getOrNull() ?: return null
            if (entries.size != cues.size) return null

            val map = entries.associateBy { it.index }
            cues.map { cue ->
                val cached = map[cue.index]
                if (cached != null && !cached.translatedText.isNullOrBlank()) {
                    cue.copy(translatedText = cached.translatedText)
                } else {
                    cue
                }
            }
        } catch (e: Exception) {
            AppLog.put("Failed to read subtitle cache: ${e.message}", e)
            null
        }
    }

    /**
     * Persists translated cues into the SHA-256 disk cache.
     */
    fun saveTranslationToCache(
        cues: List<SubtitleCue>,
        targetLanguage: String = "vi",
        provider: String = "",
        aiModelId: String? = null,
        customPrompt: String? = null,
    ) {
        if (cues.isEmpty()) return
        try {
            val hash = computeSubtitleHash(cues, targetLanguage, provider, aiModelId, customPrompt)
            val file = File(cacheDirectory, "$hash.json")
            val entries = cues.map { cue ->
                CachedCueEntry(
                    index = cue.index,
                    startTimeMs = cue.startTimeMs,
                    endTimeMs = cue.endTimeMs,
                    originalText = cue.originalText,
                    translatedText = cue.translatedText,
                )
            }
            file.writeText(GSON.toJson(entries), Charsets.UTF_8)
        } catch (e: Exception) {
            AppLog.put("Failed to save subtitle cache: ${e.message}", e)
        }
    }

    /**
     * Translates a list of subtitle cues to [targetLanguage] with specified [provider].
     *
     * - Fast path (< 50ms): If Quick Translator is requested (or CJK -> vi default), uses [QuickTranslationGateway].
     * - Batch path: Batches cues using AI, NMT, ML Kit, or TranslateChapterUseCase.
     */
    suspend fun translate(
        cues: List<SubtitleCue>,
        sourceLanguage: String = "auto",
        targetLanguage: String = "vi",
        provider: String = TranslationConstants.PROVIDER_QUICK_TRANSLATOR,
        aiModelId: String? = null,
        customPrompt: String? = null,
        onProgress: (Float) -> Unit = {},
    ): List<SubtitleCue> = withContext(Dispatchers.IO) {
        if (cues.isEmpty()) {
            onProgress(1f)
            return@withContext cues
        }

        // 1. Check persistent cache
        val cached = getCachedTranslation(cues, targetLanguage, provider, aiModelId, customPrompt)
        if (cached != null && cached.any { !it.translatedText.isNullOrBlank() }) {
            onProgress(1f)
            return@withContext cached
        }

        val totalCues = cues.size
        var completedCues = 0

        // 2. Fast path for Quick Translator if requested or CJK -> vi
        val isCjk = cues.any { hasCjkCharacters(it.originalText) }
        val useFastQt = (provider == TranslationConstants.PROVIDER_QUICK_TRANSLATOR || (provider == "auto" && isCjk)) && targetLanguage == "vi"

        val resultCues = if (useFastQt) {
            quickTranslationGateway.warmUp()
            cues.mapIndexed { idx, cue ->
                val translated = if (cue.originalText.isNotBlank()) {
                    quickTranslationGateway.translate(cue.originalText).trim()
                } else {
                    ""
                }
                completedCues++
                if (idx % 10 == 0 || idx == totalCues - 1) {
                    onProgress(completedCues.toFloat() / totalCues)
                }
                cue.copy(translatedText = translated)
            }
        } else {
            // 3. Batch translation for other providers
            val chunks = cues.chunked(BATCH_SIZE)
            val translatedCues = mutableListOf<SubtitleCue>()

            for (chunk in chunks) {
                val batchTranslations = translateBatch(
                    chunk = chunk,
                    sourceLanguage = sourceLanguage,
                    targetLanguage = targetLanguage,
                    provider = provider,
                    aiModelId = aiModelId,
                    customPrompt = customPrompt,
                )
                for (i in chunk.indices) {
                    val originalCue = chunk[i]
                    val trans = batchTranslations[i]?.ifBlank { null }
                    translatedCues.add(originalCue.copy(translatedText = trans))
                }
                completedCues += chunk.size
                onProgress((completedCues.toFloat() / totalCues).coerceAtMost(1f))
            }
            translatedCues
        }

        // 4. Save to cache
        saveTranslationToCache(resultCues, targetLanguage, provider, aiModelId, customPrompt)
        onProgress(1f)
        resultCues
    }

    /**
     * Translates a batch of cues together using numbered lines to preserve structure.
     */
    private suspend fun translateBatch(
        chunk: List<SubtitleCue>,
        sourceLanguage: String,
        targetLanguage: String,
        provider: String = TranslationConstants.PROVIDER_APP_AI,
        aiModelId: String? = null,
        customPrompt: String? = null,
    ): Map<Int, String> {
        val batchInput = buildString {
            chunk.forEachIndexed { i, cue ->
                append("${i + 1}. ${cue.originalText.replace("\n", " ").trim()}\n")
            }
        }.trimEnd()

        val rawTranslation = tryTranslateText(
            text = batchInput,
            sourceLanguage = sourceLanguage,
            targetLanguage = targetLanguage,
            provider = provider,
            aiModelId = aiModelId,
            customPrompt = customPrompt,
        )

        val resultMap = mutableMapOf<Int, String>()
        if (rawTranslation != null) {
            val lines = rawTranslation.lines()
            for (line in lines) {
                val match = NUMBERED_LINE_REGEX.find(line.trim())
                if (match != null) {
                    val num = match.groupValues[1].toIntOrNull()
                    val text = match.groupValues[2].trim()
                    if (num != null && num in 1..chunk.size) {
                        resultMap[num - 1] = text
                    }
                }
            }
        }

        // Fallback for any lines missed by numbered formatting
        for (i in chunk.indices) {
            if (!resultMap.containsKey(i) || resultMap[i].isNullOrBlank()) {
                val singleText = chunk[i].originalText.trim()
                if (singleText.isNotBlank()) {
                    val singleTrans = tryTranslateText(
                        text = singleText,
                        sourceLanguage = sourceLanguage,
                        targetLanguage = targetLanguage,
                        provider = provider,
                        aiModelId = aiModelId,
                        customPrompt = customPrompt,
                    )
                    if (!singleTrans.isNullOrBlank()) {
                        resultMap[i] = singleTrans.trim()
                    }
                }
            }
        }

        return resultMap
    }

    private suspend fun tryTranslateText(
        text: String,
        sourceLanguage: String,
        targetLanguage: String,
        provider: String = TranslationConstants.PROVIDER_APP_AI,
        aiModelId: String? = null,
        customPrompt: String? = null,
    ): String? {
        if (text.isBlank()) return ""

        val effectivePrompt = customPrompt?.takeIf { it.isNotBlank() } ?: TranslationConstants.DEFAULT_SUBTITLE_PROMPT

        when (provider) {
            TranslationConstants.PROVIDER_QUICK_TRANSLATOR -> {
                if (targetLanguage == "vi") {
                    try {
                        quickTranslationGateway.warmUp()
                        val result = quickTranslationGateway.translate(text).trim()
                        if (result.isNotBlank()) return result
                    } catch (_: Exception) {}
                }
            }
            TranslationConstants.PROVIDER_ML_KIT -> {
                try {
                    val mlKitSource = if (sourceLanguage == "auto") null else sourceLanguage
                    val result = mlKitTranslationGateway.translate(
                        text = text,
                        targetLanguage = targetLanguage,
                        sourceLanguage = mlKitSource,
                    )
                    if (result.isNotBlank()) return result
                } catch (_: Exception) {}
            }
            TranslationConstants.PROVIDER_APP_AI,
            TranslationConstants.PROVIDER_LOCAL_AI,
            TranslationConstants.PROVIDER_NMT,
            TranslationConstants.PROVIDER_GOOGLE -> {
                try {
                    val res = translateChapterUseCase.executeSuggestion(
                        text = text,
                        provider = provider,
                        targetLanguage = targetLanguage,
                        sourceLanguage = if (sourceLanguage == "auto") null else sourceLanguage,
                        customAiModelId = aiModelId,
                        customPrompt = effectivePrompt,
                    )
                    val translated = res.getOrNull()
                    if (!translated.isNullOrBlank()) return translated
                } catch (_: Exception) {}
            }
        }

        // Fallback cascade: Try ML Kit if not already tried
        if (provider != TranslationConstants.PROVIDER_ML_KIT) {
            try {
                val mlKitSource = if (sourceLanguage == "auto") null else sourceLanguage
                val result = mlKitTranslationGateway.translate(
                    text = text,
                    targetLanguage = targetLanguage,
                    sourceLanguage = mlKitSource,
                )
                if (result.isNotBlank()) return result
            } catch (_: Exception) {}
        }

        // Fallback cascade: Try Google Translate / suggestion
        if (provider != TranslationConstants.PROVIDER_GOOGLE) {
            try {
                val googleResult = translateChapterUseCase.executeSuggestion(
                    text = text,
                    provider = TranslationConstants.PROVIDER_GOOGLE,
                    targetLanguage = targetLanguage,
                    sourceLanguage = if (sourceLanguage == "auto") null else sourceLanguage,
                    customAiModelId = aiModelId,
                    customPrompt = effectivePrompt,
                )
                val translated = googleResult.getOrNull()
                if (!translated.isNullOrBlank()) return translated
            } catch (_: Exception) {}
        }

        return null
    }
}
