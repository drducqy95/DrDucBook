package io.legado.app.domain.model

data class CachedChapterSnapshot(
    val index: Int,
    val title: String,
    val content: String?,
)

enum class EntityAnalysisRangeType {
    CURRENT,
    CHAPTERS_10,
    CHAPTERS_20,
    CHAPTERS_50,
    CHAPTERS_100,
    ALL,
    CUSTOM,
}

data class EntityAnalysisRange(
    val type: EntityAnalysisRangeType = EntityAnalysisRangeType.CHAPTERS_50,
    val startIndex: Int = 0,
    val chapterCount: Int = 50,
) {
    companion object {
        val DEFAULT = EntityAnalysisRange(
            type = EntityAnalysisRangeType.CHAPTERS_50,
            startIndex = 0,
            chapterCount = 50,
        )
    }
}

data class EntityAnalysisProgress(
    val scannedChapters: Int,
    val totalChapters: Int,
    val downloadedChapters: Int,
    val trackedCandidates: Int,
    val currentChapterTitle: String = "",
    val targetChapterCount: Int = totalChapters,
)

data class EntityAnalysisCandidate(
    val raw: String,
    val hanViet: String,
    val target: String,
    val type: QuickDictionaryType,
    val occurrences: Int,
    val chapterCount: Int,
    val firstChapterTitle: String,
    val context: String,
    val category: EntityCategory = EntityCategory.PERSON,
    val origin: String = "unknown",
    val namingStyle: String = "traditional_han",
)

data class EntityAnalysisResult(
    val bookName: String,
    val totalChapters: Int,
    val downloadedChapters: Int,
    val candidates: List<EntityAnalysisCandidate>,
    val scannedRange: EntityAnalysisRange = EntityAnalysisRange.DEFAULT,
    val relationships: List<AiTranslationStoryRelationship> = emptyList(),
)
