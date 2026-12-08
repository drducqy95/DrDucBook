package io.legado.app.domain.model

/**
 * Assembles mixed original/translated content as translation progresses.
 * Uses original chunk order and replaces chunks with translations when available.
 */
object PartialTranslationAssembler {

    /**
     * Assemble mixed content from original chunks and translated portions.
     *
     * @param originalChunks The original text chunks in order
     * @param translatedMap Map of chunk index to translated content
     * @return Mixed content string with translated chunks replacing originals
     */
    fun assemble(
        originalChunks: List<TextChunk>,
        translatedMap: Map<Int, String>,
        targetLanguage: String = "",
    ): String {
        if (originalChunks.isEmpty()) return ""

        return buildString {
            for (chunk in originalChunks) {
                val translated = translatedMap[chunk.index]
                TranslationFragmentJoiner.appendFragment(
                    output = this,
                    fragment = translated ?: ContentChunker.sourceWithLayout(chunk),
                    targetLanguage = targetLanguage,
                    insertMissingSeparator = translated != null && chunk.joinTranslatedWithSpaceBefore,
                )
            }
        }
    }

    /** Builds a display-only preview. Partial values are never persisted as translated chunks. */
    fun assembleStreaming(
        originalChunks: List<TextChunk>,
        translatedMap: Map<Int, String>,
        partialMap: Map<Int, String>,
        targetLanguage: String = "",
    ): String {
        if (originalChunks.isEmpty()) return ""
        return buildString {
            originalChunks.forEach { chunk ->
                val translated = translatedMap[chunk.index]
                val partial = partialMap[chunk.index]
                val content = translated
                    ?: partial?.let { ContentChunker.previewWithLayout(chunk, it) }
                    ?: ContentChunker.sourceWithLayout(chunk)
                TranslationFragmentJoiner.appendFragment(
                    output = this,
                    fragment = content,
                    targetLanguage = targetLanguage,
                    insertMissingSeparator = (translated != null || partial != null) &&
                        chunk.joinTranslatedWithSpaceBefore,
                )
            }
        }
    }

    /**
     * Check if we have any translations yet.
     */
    fun hasPartialTranslation(translatedMap: Map<Int, String>): Boolean {
        return translatedMap.isNotEmpty()
    }

    /**
     * Get the count of translated chunks vs total.
     */
    fun progress(translatedMap: Map<Int, String>, totalChunks: Int): Pair<Int, Int> {
        return Pair(translatedMap.size, totalChunks)
    }
}
