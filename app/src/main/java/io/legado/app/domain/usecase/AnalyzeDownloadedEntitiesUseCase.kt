package io.legado.app.domain.usecase

import io.legado.app.data.entities.Book
import io.legado.app.domain.gateway.CachedChapterGateway
import io.legado.app.domain.gateway.QuickDictionaryGateway
import io.legado.app.domain.gateway.QuickTranslationGateway
import io.legado.app.domain.model.AiTranslationStoryEntity
import io.legado.app.domain.model.AiTranslationWorldEntry
import io.legado.app.domain.model.ChineseStopWords
import io.legado.app.domain.model.EntityAnalysisCandidate
import io.legado.app.domain.model.EntityAnalysisProgress
import io.legado.app.domain.model.EntityAnalysisRange
import io.legado.app.domain.model.EntityAnalysisRangeType
import io.legado.app.domain.model.EntityAnalysisResult
import io.legado.app.domain.model.EntityCategory
import io.legado.app.domain.model.MultiOriginNameReconstructionEngine
import io.legado.app.domain.model.QuickDictionaryEntry
import io.legado.app.domain.model.QuickDictionaryScope
import io.legado.app.domain.model.QuickDictionaryType
import io.legado.app.domain.model.AiTranslationStoryRelationship
import io.legado.app.domain.model.StoryRelationshipCatalog
import io.legado.app.model.nlp.DrDucNerOnnxEngine
import io.legado.app.model.nlp.ExtractedSpan
import io.legado.app.model.nlp.NlpModelRegistry
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.collect
import kotlin.coroutines.coroutineContext

private const val NER_MIN_CANDIDATE_CONFIDENCE = 0.65f
private const val NER_MIN_CATEGORY_CONFIDENCE = 0.50f
private const val NER_SINGLE_CHAPTER_CONFIDENCE = 0.75f

class AnalyzeDownloadedEntitiesUseCase(
    private val cachedChapterGateway: CachedChapterGateway,
    private val dictionaryGateway: QuickDictionaryGateway,
    private val translationGateway: QuickTranslationGateway,
    private val nlpModelRegistry: NlpModelRegistry? = null,
    private val storyRelationshipExtractor: StoryRelationshipExtractor = StoryRelationshipExtractor(),
) {

    suspend operator fun invoke(
        bookUrl: String,
        range: EntityAnalysisRange = EntityAnalysisRange.DEFAULT,
        minimumOccurrences: Int = DEFAULT_MINIMUM_OCCURRENCES,
        resultLimit: Int = DEFAULT_RESULT_LIMIT,
        onProgress: (EntityAnalysisProgress) -> Unit = {},
    ): EntityAnalysisResult {
        val book = requireNotNull(cachedChapterGateway.getBook(bookUrl)) {
            "Book not found"
        }
        val totalChapters = cachedChapterGateway.getChapterCount(bookUrl)
        val existingSources = dictionaryGateway.getEffectiveEntries(book)
            .asSequence()
            .map { it.raw.trim() }
            .filter(String::isNotEmpty)
            .toHashSet()

        val startIndex = when (range.type) {
            EntityAnalysisRangeType.CURRENT -> book.durChapterIndex.coerceIn(0, (totalChapters - 1).coerceAtLeast(0))
            EntityAnalysisRangeType.CHAPTERS_10,
            EntityAnalysisRangeType.CHAPTERS_20,
            EntityAnalysisRangeType.CHAPTERS_50,
            EntityAnalysisRangeType.CHAPTERS_100 -> book.durChapterIndex.coerceIn(0, (totalChapters - 1).coerceAtLeast(0))
            EntityAnalysisRangeType.ALL -> 0
            EntityAnalysisRangeType.CUSTOM -> range.startIndex.coerceIn(0, (totalChapters - 1).coerceAtLeast(0))
        }

        val scanCount = when (range.type) {
            EntityAnalysisRangeType.CURRENT -> 1
            EntityAnalysisRangeType.CHAPTERS_10 -> 10
            EntityAnalysisRangeType.CHAPTERS_20 -> 20
            EntityAnalysisRangeType.CHAPTERS_50 -> 50
            EntityAnalysisRangeType.CHAPTERS_100 -> 100
            EntityAnalysisRangeType.ALL -> Int.MAX_VALUE
            EntityAnalysisRangeType.CUSTOM -> range.chapterCount.coerceAtLeast(1)
        }

        val targetCount = if (scanCount == Int.MAX_VALUE) totalChapters else scanCount.coerceAtMost((totalChapters - startIndex).coerceAtLeast(1))

        val accumulator = EntityCandidateAccumulator()
        var scannedChapters = 0
        var downloadedChapters = 0

        val registry = nlpModelRegistry
        val drducNerEngine = if (registry != null && registry.isInstalled(NlpModelRegistry.MINIRBT_H288_ID)) {
            runCatching {
                DrDucNerOnnxEngine(registry.installedDirectory(NlpModelRegistry.MINIRBT_H288_ID))
            }.getOrNull()
        } else null

        val nerCandidates = NerEntityCandidateAccumulator()
        val nerRelationships = mutableListOf<AiTranslationStoryRelationship>()
        val downloadedChapterContents = mutableListOf<Pair<Int, String>>()

        try {
            cachedChapterGateway.streamChapterCache(book, startIndex = startIndex, count = scanCount).collect { chapter ->
                coroutineContext.ensureActive()
                scannedChapters += 1

                chapter.content?.takeIf(String::isNotBlank)?.let { content ->
                    downloadedChapters += 1
                    if (downloadedChapterContents.size < 100) {
                        downloadedChapterContents.add(Pair(chapter.index, content))
                    }
                    accumulator.addChapter(
                        chapterIndex = chapter.index,
                        chapterTitle = chapter.title,
                        content = content,
                    )

                    drducNerEngine?.let { engine ->
                        runCatching {
                            coroutineContext.ensureActive()
                            val entities = engine.extractEntities(content, chapterIndex = chapter.index)
                            entities.forEach { entity ->
                                nerCandidates.add(
                                    raw = entity.raw,
                                    category = entity.category.ifBlank { entity.type },
                                    probability = 0.85f,
                                    chapterIndex = chapter.index,
                                    chapterTitle = chapter.title,
                                    chapterContent = content,
                                )
                            }
                            val rels = storyRelationshipExtractor.extractRelationships(
                                content = content,
                                characters = entities,
                                chapterIndex = chapter.index,
                            )
                            if (rels.isNotEmpty()) {
                                nerRelationships.addAll(rels)
                            }
                        }.onFailure { error ->
                            if (error is kotlinx.coroutines.CancellationException) throw error
                            android.util.Log.w("AnalyzeEntities", "DrDuc NER analyze chapter ${chapter.index} failed", error)
                        }
                    }
                }
                onProgress(
                    EntityAnalysisProgress(
                        scannedChapters = scannedChapters,
                        totalChapters = totalChapters,
                        downloadedChapters = downloadedChapters,
                        trackedCandidates = accumulator.size + nerCandidates.size,
                        currentChapterTitle = chapter.title,
                        targetChapterCount = targetCount,
                    )
                )
            }

            val rankedCandidates = linkedMapOf<String, RankedEntityCandidate>()
            accumulator.ranked(
                minimumOccurrences = minimumOccurrences.coerceAtLeast(2),
                limit = MAX_RESULT_LIMIT,
                excludedSources = existingSources,
            ).forEach { rankedCandidates[it.raw] = it }
            nerCandidates.ranked(
                minimumConfidence = NER_MIN_CANDIDATE_CONFIDENCE,
                limit = MAX_RESULT_LIMIT,
                excludedSources = existingSources,
            ).forEach { nerCandidate ->
                val ngramCandidate = rankedCandidates[nerCandidate.raw]
                rankedCandidates[nerCandidate.raw] = if (ngramCandidate == null) {
                    nerCandidate
                } else {
                    ngramCandidate.copy(
                        chapterCount = maxOf(ngramCandidate.chapterCount, nerCandidate.chapterCount),
                        occurrences = maxOf(ngramCandidate.occurrences, nerCandidate.occurrences),
                        nerCategory = nerCandidate.nerCategory,
                        nerCategoryConfidence = nerCandidate.nerCategoryConfidence,
                        nerConfidence = nerCandidate.nerConfidence,
                        categoryAlternatives = nerCandidate.categoryAlternatives,
                        detectionSources = ngramCandidate.detectionSources + "minirbt_ner",
                    )
                }
            }
            val candidates = rankedCandidates.values
                .sortedWith(
                    compareByDescending<RankedEntityCandidate>(RankedEntityCandidate::rankScore)
                        .thenByDescending(RankedEntityCandidate::chapterCount)
                        .thenByDescending(RankedEntityCandidate::occurrences)
                        .thenBy(RankedEntityCandidate::raw)
                )
                .take(resultLimit.coerceIn(1, MAX_RESULT_LIMIT))
                .map { candidate ->
                coroutineContext.ensureActive()
                val hanViet = translationGateway.hanViet(candidate.raw).trim()
                val translated = translationGateway.translate(candidate.raw).trim()
                val classification = classify(
                    raw = candidate.raw,
                    hanViet = hanViet,
                    translated = translated,
                    nerType = candidate.nerCategory
                        ?.takeIf { candidate.nerCategoryConfidence >= NER_MIN_CATEGORY_CONFIDENCE }
                        ?.code,
                )

                val target = classification.suggestedTarget ?: when (classification.type) {
                    QuickDictionaryType.NAME -> translated.ifBlank { hanViet }.toVietnameseNameCase()
                    else -> translated.ifBlank { hanViet }.replaceFirstChar { it.lowercase() }
                }

                EntityAnalysisCandidate(
                    raw = candidate.raw,
                    hanViet = hanViet,
                    target = target,
                    type = classification.type,
                    occurrences = candidate.occurrences,
                    chapterCount = candidate.chapterCount,
                    firstChapterTitle = candidate.firstChapterTitle,
                    context = candidate.context,
                    category = classification.category,
                    origin = classification.origin,
                    namingStyle = classification.namingStyle,
                )
            }

            // Trích xuất quan hệ đồng xuất hiện đa tầng dựa trên StoryRelationshipExtractor
            val characterEntities = candidates
                .filter { it.category.isCharacter }
                .map { candidate ->
                    AiTranslationStoryEntity(
                        raw = candidate.raw,
                        target = candidate.target,
                        category = candidate.category.code,
                        type = "character",
                    )
                }

            val crossRelationships = if (nerRelationships.isEmpty() && characterEntities.size >= 2) {
                downloadedChapterContents.flatMap { (chapterIdx, chapterText) ->
                    storyRelationshipExtractor.extractRelationships(
                        content = chapterText,
                        characters = characterEntities,
                        chapterIndex = chapterIdx,
                    )
                }
            } else {
                emptyList()
            }

            val allRelationships = (nerRelationships + crossRelationships)
                .distinctBy { "${it.source}\u0000${it.target}\u0000${it.relationship}".lowercase() }

            return EntityAnalysisResult(
                bookName = book.name,
                totalChapters = totalChapters,
                downloadedChapters = downloadedChapters,
                candidates = candidates,
                scannedRange = range,
                relationships = allRelationships,
            )
        } finally {
            drducNerEngine?.close()
        }
    }

    private fun classify(raw: String, hanViet: String, translated: String, nerType: String? = null): RawClassification {
        // 0. DrDuc MiniRBT-h288 NER Deep Semantic Extraction Prior
        if (nerType != null) {
            val category = EntityCategory.fromRawCategory(nerType)
            val type = category.defaultTargetDict
            return RawClassification(
                category = category,
                type = type,
                origin = if (category == EntityCategory.FOREIGN_NAME) "foreign" else "han",
                namingStyle = if (type == QuickDictionaryType.NAME) "traditional_han" else "literal_term",
                suggestedTarget = if (type == QuickDictionaryType.NAME) translated.ifBlank { hanViet }.toVietnameseNameCase() else translated.ifBlank { hanViet },
            )
        }
        // 1. Check Multi-Origin Name Reconstruction (Japanese, Korean, Western)
        val reconstructed = MultiOriginNameReconstructionEngine.tryReconstruct(raw)
        if (reconstructed != null) {
            return RawClassification(
                category = EntityCategory.FOREIGN_NAME,
                type = QuickDictionaryType.NAME,
                origin = reconstructed.origin,
                namingStyle = reconstructed.namingStyle,
                suggestedTarget = reconstructed.reconstructedName,
            )
        }

        // 2. Realm (Cảnh giới / Tu vi)
        if (raw.endsWith("期") || raw.endsWith("境") || raw.endsWith("重天") ||
            raw.endsWith("阶") || raw.endsWith("劫") || (raw.endsWith("段") && raw.length <= 4)
        ) {
            return RawClassification(
                category = EntityCategory.REALM,
                type = QuickDictionaryType.TERM,
                origin = "han",
                namingStyle = "literal_term",
                suggestedTarget = translated.ifBlank { hanViet }.toVietnameseNameCase(),
            )
        }

        // 3. Skill (Công pháp / Chiêu thức / Thần thông)
        if (raw.endsWith("功") || raw.endsWith("法") || raw.endsWith("诀") || raw.endsWith("经") ||
            raw.endsWith("掌") || raw.endsWith("拳") || raw.endsWith("指") || raw.endsWith("阵") ||
            raw.endsWith("术") || raw.endsWith("步") || raw.endsWith("神通")
        ) {
            return RawClassification(
                category = EntityCategory.SKILL,
                type = QuickDictionaryType.TERM,
                origin = "han",
                namingStyle = "literal_term",
                suggestedTarget = translated.ifBlank { hanViet }.toVietnameseNameCase(),
            )
        }

        // 4. Weapon / Artifact (Pháp bảo / Binh khí)
        if (raw.endsWith("鼎") || raw.endsWith("瓶") || raw.endsWith("塔") || raw.endsWith("钟") ||
            raw.endsWith("镜") || raw.endsWith("旗") || raw.endsWith("幡") || raw.endsWith("珠") ||
            raw.endsWith("图") || raw.endsWith("扇") || raw.endsWith("炉") || raw.endsWith("尺") ||
            raw.endsWith("琴") || raw.endsWith("枪") || raw.endsWith("戟") || raw.endsWith("弓") ||
            (raw.endsWith("印") && raw.length >= 3)
        ) {
            return RawClassification(
                category = EntityCategory.WEAPON_ARTIFACT,
                type = QuickDictionaryType.TERM,
                origin = "han",
                namingStyle = "literal_term",
                suggestedTarget = translated.ifBlank { hanViet }.toVietnameseNameCase(),
            )
        }

        // 5. Item / Resource (Vật phẩm / Đan dược / Linh thảo)
        if (raw.endsWith("丹") || raw.endsWith("草") || raw.endsWith("花") || raw.endsWith("果") ||
            raw.endsWith("药") || raw.endsWith("晶") || raw.endsWith("石") || raw.endsWith("髓") ||
            raw.endsWith("液") || raw.endsWith("乳") || raw.endsWith("令") || raw.endsWith("符")
        ) {
            return RawClassification(
                category = EntityCategory.ITEM_RESOURCE,
                type = QuickDictionaryType.TERM,
                origin = "han",
                namingStyle = "literal_term",
                suggestedTarget = translated.ifBlank { hanViet }.toVietnameseNameCase(),
            )
        }

        // 6. Faction (Thế lực / Môn phái / Gia tộc)
        if (raw.endsWith("宗") || raw.endsWith("门") || raw.endsWith("派") || raw.endsWith("阁") ||
            raw.endsWith("殿") || raw.endsWith("帮") || raw.endsWith("庄") || raw.endsWith("教") ||
            raw.endsWith("院") || raw.endsWith("堂") || raw.endsWith("宫") || raw.endsWith("帝国") ||
            raw.endsWith("王朝") || (raw.endsWith("族") && raw.length >= 3) || (raw.endsWith("家") && raw.length in 2..3)
        ) {
            return RawClassification(
                category = EntityCategory.FACTION,
                type = QuickDictionaryType.NAME,
                origin = "han",
                namingStyle = "literal_term",
                suggestedTarget = translated.ifBlank { hanViet }.toVietnameseNameCase(),
            )
        }

        // 7. Location (Địa danh / Bản đồ / Vị diện)
        if (raw.endsWith("城") || raw.endsWith("山") || raw.endsWith("海") || raw.endsWith("域") ||
            raw.endsWith("界") || raw.endsWith("洲") || raw.endsWith("府") || raw.endsWith("村") ||
            raw.endsWith("森林") || raw.endsWith("渊") || raw.endsWith("洞") || raw.endsWith("岛") ||
            raw.endsWith("谷")
        ) {
            return RawClassification(
                category = EntityCategory.LOCATION,
                type = QuickDictionaryType.NAME,
                origin = "han",
                namingStyle = "literal_term",
                suggestedTarget = translated.ifBlank { hanViet }.toVietnameseNameCase(),
            )
        }

        // 8. General Term (Thuật ngữ chung / Khái niệm / Chủng tộc)
        if (raw.endsWith("兽") || raw.endsWith("气") || raw.endsWith("体") || raw.endsWith("脉") ||
            raw.endsWith("眼") || raw.endsWith("魂") || raw.endsWith("心") ||
            (raw.endsWith("族") && raw.length == 2)
        ) {
            return RawClassification(
                category = EntityCategory.GENERAL_TERM,
                type = QuickDictionaryType.TERM,
                origin = "han",
                namingStyle = "literal_term",
                suggestedTarget = translated.ifBlank { hanViet }.toVietnameseNameCase(),
            )
        }

        // 9. Person (Nhân vật) or general fallback
        val isPerson = ChineseStopWords.isLikelyChinesePersonName(raw)
        val category = if (isPerson) EntityCategory.PERSON else EntityCategory.GENERAL_TERM
        val type = if (isPerson) QuickDictionaryType.NAME else QuickDictionaryType.TERM
        return RawClassification(
            category = category,
            type = type,
            origin = "han",
            namingStyle = if (isPerson) "traditional_han" else "literal_term",
            suggestedTarget = if (type == QuickDictionaryType.NAME) translated.ifBlank { hanViet }.toVietnameseNameCase() else translated.ifBlank { hanViet },
        )
    }

    private data class RawClassification(
        val category: EntityCategory,
        val type: QuickDictionaryType,
        val origin: String,
        val namingStyle: String,
        val suggestedTarget: String? = null,
    )

    private fun String.toVietnameseNameCase(): String {
        return split(WHITESPACE)
            .filter(String::isNotBlank)
            .joinToString(" ") { word ->
                word.lowercase().replaceFirstChar { it.titlecase() }
            }
    }

    private companion object {
        const val DEFAULT_MINIMUM_OCCURRENCES = 2
        const val DEFAULT_RESULT_LIMIT = 500
        const val MAX_RESULT_LIMIT = 2_000
        val WHITESPACE = Regex("\\s+")
    }
}

internal class NerEntityCandidateAccumulator {

    private val candidates = linkedMapOf<String, MutableNerEntityEvidence>()
    val size: Int get() = candidates.size

    fun add(
        span: ExtractedSpan,
        chapterIndex: Int,
        chapterTitle: String,
        chapterContent: String,
    ) = add(
        raw = span.text,
        category = span.label,
        probability = span.probability,
        chapterIndex = chapterIndex,
        chapterTitle = chapterTitle,
        chapterContent = chapterContent,
    )

    fun add(
        raw: String,
        category: String,
        probability: Float,
        chapterIndex: Int,
        chapterTitle: String,
        chapterContent: String,
    ) {
        val normalized = raw.trim()
        val codePointLength = normalized.codePointCount(0, normalized.length)
        if (codePointLength !in 2..15 || probability !in 0.5f..1f) return
        if (normalized.any { !it.isLetter() && it !in "·・- " }) return
        val containsHan = normalized.codePoints().anyMatch { it in 0x3400..0x9FFF || it in 0xF900..0xFAFF }
        if (containsHan && (ChineseStopWords.isStopWord(normalized) || ChineseStopWords.hasBoundaryParticle(normalized))) {
            return
        }

        val entityCategory = EntityCategory.fromRawCategory(category)
        if (normalized !in candidates && candidates.size >= MAX_TRACKED_CANDIDATES) return
        val evidence = candidates.getOrPut(normalized) {
            MutableNerEntityEvidence(
                firstChapterTitle = chapterTitle,
                context = contextFor(chapterContent, normalized),
            )
        }
        val chapterVotes = evidence.categoryConfidenceByChapter.getOrPut(chapterIndex) { mutableMapOf() }
        chapterVotes[entityCategory] = maxOf(chapterVotes[entityCategory] ?: 0f, probability)
    }

    fun ranked(
        minimumConfidence: Float,
        limit: Int,
        excludedSources: Set<String> = emptySet(),
    ): List<RankedEntityCandidate> = candidates.asSequence()
        .filter { (raw, _) -> raw !in excludedSources }
        .mapNotNull { (raw, evidence) ->
            val categoryScores = evidence.categoryConfidenceByChapter.values
                .flatMap { it.entries }
                .groupBy({ it.key }, { it.value })
                .mapValues { (_, values) -> values.sum() }
            val rankedCategories = categoryScores.entries.sortedByDescending { it.value }
            val best = rankedCategories.firstOrNull() ?: return@mapNotNull null
            val totalCategoryScore = categoryScores.values.sum().coerceAtLeast(0.001f)
            val categoryConfidence = best.value / totalCategoryScore
            val confidence = evidence.categoryConfidenceByChapter.values
                .mapNotNull { votes -> votes.values.maxOrNull() }
                .average()
                .toFloat()
            val chapterCount = evidence.categoryConfidenceByChapter.size
            if (confidence < minimumConfidence ||
                (chapterCount < 2 && confidence < NER_SINGLE_CHAPTER_CONFIDENCE) ||
                categoryConfidence < NER_MIN_CATEGORY_CONFIDENCE
            ) {
                return@mapNotNull null
            }
            RankedEntityCandidate(
                raw = raw,
                codePointLength = raw.codePointCount(0, raw.length),
                occurrences = chapterCount,
                chapterCount = chapterCount,
                firstChapterTitle = evidence.firstChapterTitle,
                context = evidence.context,
                nerCategory = best.key,
                nerCategoryConfidence = categoryConfidence,
                nerConfidence = confidence,
                categoryAlternatives = rankedCategories.drop(1).map { it.key },
                detectionSources = setOf("minirbt_ner"),
            )
        }
        .sortedWith(
            compareByDescending<RankedEntityCandidate>(RankedEntityCandidate::rankScore)
                .thenByDescending(RankedEntityCandidate::chapterCount)
                .thenByDescending(RankedEntityCandidate::occurrences)
                .thenBy(RankedEntityCandidate::raw)
        )
        .take(limit)
        .toList()

    private fun contextFor(content: String, raw: String): String {
        val start = content.indexOf(raw).takeIf { it >= 0 } ?: 0
        val from = (start - 48).coerceAtLeast(0)
        val to = (start + raw.length + 96).coerceAtMost(content.length)
        return content.substring(from, to).replace(Regex("\\s+"), " ").take(180)
    }

    private data class MutableNerEntityEvidence(
        val firstChapterTitle: String,
        val context: String,
        val categoryConfidenceByChapter: MutableMap<Int, MutableMap<EntityCategory, Float>> = mutableMapOf(),
    )

    private companion object {
        const val MAX_TRACKED_CANDIDATES = 40_000
    }
}

class ImportEntityCandidatesUseCase(
    private val dictionaryGateway: QuickDictionaryGateway,
    private val storyMemoryUseCase: TranslationStoryMemoryUseCase? = null,
    private val cachedChapterGateway: CachedChapterGateway? = null,
) {
    suspend operator fun invoke(
        bookUrl: String,
        candidates: List<EntityAnalysisCandidate>,
    ): Int {
        if (candidates.isEmpty()) return 0

        // 1. Destination 1: Save to QuickDictionary (Names.txt / VietPhrase.txt)
        val dictCount = dictionaryGateway.saveAll(
            candidates.map { candidate ->
                QuickDictionaryEntry(
                    raw = candidate.raw,
                    hanViet = candidate.hanViet,
                    target = candidate.target,
                    type = candidate.category.defaultTargetDict,
                    scope = QuickDictionaryScope.PROJECT,
                    scopeKey = bookUrl,
                )
            }
        )

        // 2. Destination 2: Save to Translation Story Memory (Story Memory & World Building Graph)
        val memory = storyMemoryUseCase
        if (memory != null) {
            candidates.forEach { candidate ->
                runCatching {
                    if (candidate.category.isCharacter) {
                        memory.upsertEntity(
                            bookUrl = bookUrl,
                            entity = AiTranslationStoryEntity(
                                raw = candidate.raw,
                                target = candidate.target,
                                type = "character",
                                category = "character",
                                origin = candidate.origin,
                                namingStyle = candidate.namingStyle,
                                userEdited = true,
                                source = "USER",
                                description = candidate.context,
                            ),
                        )
                    } else {
                        memory.upsertWorldEntry(
                            bookUrl = bookUrl,
                            entry = AiTranslationWorldEntry(
                                raw = candidate.raw,
                                target = candidate.target,
                                category = candidate.category.memoryCategory,
                                origin = candidate.origin,
                                namingStyle = candidate.namingStyle,
                                userEdited = true,
                                source = "USER",
                                description = candidate.context,
                            ),
                        )
                    }
                }
            }
        }

        return dictCount
    }
}

internal class EntityCandidateAccumulator(
    private val minLength: Int = 2,
    private val maxLength: Int = 6,
    private val maxTrackedCandidates: Int = 40_000,
) {
    private val stats = HashMap<String, MutableEntityStats>()

    val size: Int
        get() = stats.size

    fun addChapter(
        chapterIndex: Int,
        chapterTitle: String,
        content: String,
    ) {
        val seenInChapter = HashSet<String>()
        content.lineSequence().forEach { line ->
            addLine(
                chapterIndex = chapterIndex,
                chapterTitle = chapterTitle,
                line = line,
                seenInChapter = seenInChapter,
            )
        }
        if (stats.size > maxTrackedCandidates) {
            prune(chapterIndex)
        }
    }

    fun ranked(
        minimumOccurrences: Int,
        limit: Int,
        excludedSources: Set<String> = emptySet(),
    ): List<RankedEntityCandidate> {
        return stats.asSequence()
            .filter { (raw, value) ->
                value.occurrences >= minimumOccurrences &&
                    raw !in excludedSources &&
                    raw.codePoints().distinct().count() > 1
            }
            .map { (raw, value) ->
                RankedEntityCandidate(
                    raw = raw,
                    codePointLength = raw.codePointCount(0, raw.length),
                    occurrences = value.occurrences,
                    chapterCount = value.chapterCount,
                    firstChapterTitle = value.firstChapterTitle,
                    context = value.context,
                )
            }
            .sortedWith(
                compareByDescending<RankedEntityCandidate>(RankedEntityCandidate::rankScore)
                    .thenByDescending(RankedEntityCandidate::chapterCount)
                    .thenByDescending(RankedEntityCandidate::occurrences)
                    .thenByDescending(RankedEntityCandidate::codePointLength)
                    .thenBy { it.raw }
            )
            .take(limit)
            .toList()
    }

    private fun addLine(
        chapterIndex: Int,
        chapterTitle: String,
        line: String,
        seenInChapter: MutableSet<String>,
    ) {
        var offset = 0
        var runStart = -1
        while (offset < line.length) {
            val codePoint = line.codePointAt(offset)
            if (isHan(codePoint) || codePoint == 0x00B7) { // 0x00B7 is middle dot '·'
                if (runStart < 0) runStart = offset
            } else if (runStart >= 0) {
                addRun(
                    run = line.substring(runStart, offset),
                    chapterIndex = chapterIndex,
                    chapterTitle = chapterTitle,
                    context = excerpt(line, runStart, offset),
                    seenInChapter = seenInChapter,
                )
                runStart = -1
            }
            offset += Character.charCount(codePoint)
        }
        if (runStart >= 0) {
            addRun(
                run = line.substring(runStart),
                chapterIndex = chapterIndex,
                chapterTitle = chapterTitle,
                context = excerpt(line, runStart, line.length),
                seenInChapter = seenInChapter,
            )
        }
    }

    private fun addRun(
        run: String,
        chapterIndex: Int,
        chapterTitle: String,
        context: String,
        seenInChapter: MutableSet<String>,
    ) {
        val codePointCount = run.codePointCount(0, run.length)
        if (codePointCount < minLength) return
        val boundaries = IntArray(codePointCount + 1)
        var charOffset = 0
        var codePointOffset = 0
        while (charOffset < run.length) {
            boundaries[codePointOffset++] = charOffset
            charOffset += Character.charCount(run.codePointAt(charOffset))
        }
        boundaries[codePointCount] = run.length

        for (start in 0 until codePointCount) {
            val maximumEnd = (start + maxLength).coerceAtMost(codePointCount)
            for (end in (start + minLength)..maximumEnd) {
                val raw = run.substring(boundaries[start], boundaries[end])
                if (!ChineseStopWords.isValidEntityCandidate(raw)) continue
                var value = stats[raw]
                if (value == null) {
                    if (stats.size >= maxTrackedCandidates) {
                        prune(chapterIndex)
                    }
                    if (stats.size >= maxTrackedCandidates) continue
                    value = MutableEntityStats(
                        firstChapterTitle = chapterTitle,
                        context = context,
                    )
                    stats[raw] = value
                }
                value.occurrences += 1
                value.lastSeenChapter = chapterIndex
                if (seenInChapter.add(raw)) {
                    value.chapterCount += 1
                }
            }
        }
    }

    private fun prune(currentChapterIndex: Int) {
        val targetSize = (maxTrackedCandidates * 3 / 4).coerceAtLeast(1)
        val iterator = stats.entries.iterator()
        while (iterator.hasNext() && stats.size > targetSize) {
            val value = iterator.next().value
            if (value.occurrences == 1 && value.lastSeenChapter < currentChapterIndex) {
                iterator.remove()
            }
        }
        if (stats.size <= maxTrackedCandidates) return
        val retained = stats.entries
            .sortedByDescending { (_, value) ->
                value.occurrences * 4 + value.chapterCount * 6
            }
            .take(targetSize)
            .map { (raw, value) -> raw to value }
        stats.clear()
        retained.forEach { (raw, value) -> stats[raw] = value }
    }

    private fun excerpt(line: String, start: Int, end: Int): String {
        val from = (start - 48).coerceAtLeast(0)
        val to = (end + 96).coerceAtMost(line.length)
        return line.substring(from, to)
            .trim()
            .replace(WHITESPACE, " ")
            .take(MAX_CONTEXT_LENGTH)
    }

    private fun isHan(codePoint: Int): Boolean {
        return codePoint in 0x3400..0x4DBF ||
            codePoint in 0x4E00..0x9FFF ||
            codePoint in 0xF900..0xFAFF ||
            codePoint in 0x20000..0x2FA1F
    }

    private data class MutableEntityStats(
        var occurrences: Int = 0,
        var chapterCount: Int = 0,
        var lastSeenChapter: Int = -1,
        val firstChapterTitle: String,
        val context: String,
    )

    private companion object {
        const val MAX_CONTEXT_LENGTH = 180
        val WHITESPACE = Regex("\\s+")
    }
}

internal data class RankedEntityCandidate(
    val raw: String,
    val codePointLength: Int,
    val occurrences: Int,
    val chapterCount: Int,
    val firstChapterTitle: String,
    val context: String,
    val nerCategory: EntityCategory? = null,
    val nerCategoryConfidence: Float = 0f,
    val nerConfidence: Float = 0f,
    val categoryAlternatives: List<EntityCategory> = emptyList(),
    val detectionSources: Set<String> = setOf("ngram"),
) {
    val rankScore: Float
        get() = occurrences * 4f + chapterCount * 8f + codePointLength * 2f +
            nerConfidence * 20f + nerCategoryConfidence * 10f
}
