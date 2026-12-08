package io.legado.app.data.repository

import io.legado.app.data.entities.Book
import io.legado.app.domain.gateway.MangaTextTranslationGateway
import io.legado.app.domain.gateway.QuickTranslationGateway
import io.legado.app.domain.model.TranslationConstants
import io.legado.app.domain.usecase.TranslateChapterUseCase
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

class MangaTextTranslationRepository(
    private val translateChapterUseCase: TranslateChapterUseCase,
    private val quickTranslationGateway: QuickTranslationGateway,
) : MangaTextTranslationGateway {
    override suspend fun translate(
        text: String,
        provider: String,
        targetLanguage: String,
        book: Book?,
        aiModelId: String?,
        customPrompt: String?,
    ): String {
        val effectiveTarget = if (targetLanguage.isBlank() || targetLanguage == "zh") {
            TranslationConstants.TARGET_VIETNAMESE
        } else {
            targetLanguage
        }

        if (provider == TranslationConstants.PROVIDER_QUICK_TRANSLATOR ||
            provider == "quick_translator"
        ) {
            val quick = quickTranslationGateway.translate(text).trim()
            if (quick.isNotEmpty()) return quick
        }

        if (provider == TranslationConstants.PROVIDER_HAN_VIET) {
            val hanViet = quickTranslationGateway.hanViet(text).trim()
            if (hanViet.isNotEmpty()) return hanViet
        }

        val effectivePrompt = customPrompt?.takeIf { it.isNotBlank() } ?: TranslationConstants.DEFAULT_MANGA_PROMPT

        val result = runCatching {
            translateChapterUseCase.executeSuggestion(
                text = text,
                provider = provider,
                book = book,
                targetLanguage = effectiveTarget,
                customAiModelId = aiModelId,
                customPrompt = effectivePrompt,
            ).getOrThrow()
        }

        val translated = result.getOrNull()?.trim()
        val hasCjk = text.any { it.code in 0x4e00..0x9fa5 }
        val hasTranslatableLetters = hasCjk || text.any {
            it.code in 0x3040..0x30ff || it.code in 0xac00..0xd7af
        } || text.count { it.isLetter() } >= 2

        val isIdentical = translated != null &&
            effectiveTarget == TranslationConstants.TARGET_VIETNAMESE &&
            hasTranslatableLetters &&
            translated.trim().equals(text.trim(), ignoreCase = true)

        if (!translated.isNullOrEmpty() && !isIdentical) {
            return translated
        }

        // Tier 1 Fallback: For CJK -> Quick Translation (Offline)
        if (effectiveTarget == TranslationConstants.TARGET_VIETNAMESE && hasCjk) {
            val fallback = quickTranslationGateway.translate(text).trim()
            if (fallback.isNotEmpty()) return fallback
        }

        // Tier 2 Fallback: If provider was not Google, try Google
        if (provider != TranslationConstants.PROVIDER_GOOGLE &&
            provider != "google"
        ) {
            val googleResult = runCatching {
                translateChapterUseCase.executeSuggestion(
                    text = text,
                    provider = TranslationConstants.PROVIDER_GOOGLE,
                    book = book,
                    targetLanguage = effectiveTarget,
                    customPrompt = effectivePrompt,
                ).getOrThrow()
            }.getOrNull()?.trim()
            if (!googleResult.isNullOrEmpty() &&
                (!hasTranslatableLetters || !googleResult.equals(text.trim(), ignoreCase = true))
            ) {
                return googleResult
            }
        }

        // Tier 3 Fallback: Try ML Kit offline
        if (provider != TranslationConstants.PROVIDER_ML_KIT) {
            val mlKitResult = runCatching {
                translateChapterUseCase.executeSuggestion(
                    text = text,
                    provider = TranslationConstants.PROVIDER_ML_KIT,
                    book = book,
                    targetLanguage = effectiveTarget,
                    customPrompt = effectivePrompt,
                ).getOrThrow()
            }.getOrNull()?.trim()
            if (!mlKitResult.isNullOrEmpty() &&
                (!hasTranslatableLetters || !mlKitResult.equals(text.trim(), ignoreCase = true))
            ) {
                return mlKitResult
            }
        }

        // If non-translatable text (e.g. symbols, punctuation, pure numbers), returning text is safe
        if (!hasTranslatableLetters) {
            return translated ?: text.trim()
        }

        // If a translation result was produced (even if identical to source text, e.g. sound effect or proper name),
        // return it rather than aborting the pipeline.
        if (!translated.isNullOrEmpty()) {
            return translated
        }

        return result.getOrThrow()
    }

    override suspend fun translateBatch(
        texts: List<String>,
        provider: String,
        targetLanguage: String,
        book: Book?,
        aiModelId: String?,
        customPrompt: String?,
    ): List<String> = coroutineScope {
        val effectiveTarget = if (targetLanguage.isBlank() || targetLanguage == "zh") {
            TranslationConstants.TARGET_VIETNAMESE
        } else {
            targetLanguage
        }

        if (provider == TranslationConstants.PROVIDER_QUICK_TRANSLATOR ||
            provider == "quick_translator"
        ) {
            texts.map { text ->
                val quick = quickTranslationGateway.translate(text).trim()
                if (quick.isNotEmpty()) quick else text
            }
        } else if (provider == TranslationConstants.PROVIDER_HAN_VIET) {
            texts.map { text ->
                val hanViet = quickTranslationGateway.hanViet(text).trim()
                if (hanViet.isNotEmpty()) hanViet else text
            }
        } else {
            texts.map { text ->
                async {
                    runCatching {
                        translate(text, provider, effectiveTarget, book, aiModelId, customPrompt)
                    }.getOrElse { error ->
                        val hasCjk = text.any { c -> c.code in 0x4e00..0x9fa5 }
                        val hasTranslatableLetters = hasCjk || text.any {
                            it.code in 0x3040..0x30ff || it.code in 0xac00..0xd7af
                        } || text.count { it.isLetter() } >= 2

                        if (effectiveTarget == TranslationConstants.TARGET_VIETNAMESE && hasCjk) {
                            quickTranslationGateway.translate(text).trim().takeIf { it.isNotEmpty() } ?: text
                        } else if (!hasTranslatableLetters) {
                            text
                        } else {
                            throw error
                        }
                    }
                }
            }.awaitAll()
        }
    }

    override suspend fun dependencyHash(text: String, provider: String, book: Book?): String =
        translateChapterUseCase.computeSuggestionDependencyHash(text, provider, book)
}
