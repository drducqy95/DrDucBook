package io.legado.app.domain.usecase

import io.legado.app.data.entities.Book
import io.legado.app.domain.gateway.CachedChapterGateway
import io.legado.app.domain.gateway.QuickDictionaryGateway
import io.legado.app.domain.gateway.QuickTranslationGateway
import io.legado.app.domain.model.CachedChapterSnapshot
import io.legado.app.domain.model.DictPair
import io.legado.app.domain.model.EntityAnalysisCandidate
import io.legado.app.domain.model.EntityAnalysisRange
import io.legado.app.domain.model.EntityAnalysisRangeType
import io.legado.app.domain.model.EntityCategory
import io.legado.app.domain.model.QuickDictionaryCatalog
import io.legado.app.domain.model.QuickDictionaryCatalogEntry
import io.legado.app.domain.model.QuickDictionaryEntry
import io.legado.app.domain.model.QuickDictionaryImportProgress
import io.legado.app.domain.model.QuickDictionaryImportResult
import io.legado.app.domain.model.QuickDictionaryPack
import io.legado.app.domain.model.QuickDictionaryScope
import io.legado.app.domain.model.QuickDictionaryType
import io.legado.app.domain.model.QuickDictionaryUniverse
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AnalyzeDownloadedEntitiesUseCaseTest {

    @Test
    fun accumulatorCountsOccurrencesAndDistinctChapters() {
        val accumulator = EntityCandidateAccumulator()
        accumulator.addChapter(
            chapterIndex = 0,
            chapterTitle = "Chương 1",
            content = "叶长生来到学院。叶长生开始修炼。",
        )
        accumulator.addChapter(
            chapterIndex = 1,
            chapterTitle = "Chương 2",
            content = "众人看见叶长生归来。",
        )

        val candidate = accumulator.ranked(
            minimumOccurrences = 2,
            limit = 500,
        ).firstOrNull { it.raw == "叶长生" }

        assertNotNull(candidate)
        assertEquals(3, candidate?.occurrences)
        assertEquals(2, candidate?.chapterCount)
        assertEquals("Chương 1", candidate?.firstChapterTitle)
    }

    @Test
    fun rankedPrioritizesRepeatedEntitiesAndChapterCoverageBeforeLength() {
        val accumulator = EntityCandidateAccumulator()
        accumulator.addChapter(
            chapterIndex = 0,
            chapterTitle = "Chương 1",
            content = "宇智波佐助来到木叶村。宇智波佐助看着叶长生。叶长生看着学院。学院很多人。学院很美丽。学院非常好。",
        )
        accumulator.addChapter(
            chapterIndex = 1,
            chapterTitle = "Chương 2",
            content = "宇智波佐助与叶长生相遇。叶长生在学院修炼。学院很大。学院很好。",
        )

        val ranked = accumulator.ranked(
            minimumOccurrences = 2,
            limit = 50,
        )
        val itemSasuke = ranked.firstOrNull { it.raw == "宇智波佐助" }
        val itemChangSheng = ranked.firstOrNull { it.raw == "叶长生" }
        val itemAcademy = ranked.firstOrNull { it.raw == "学院" }

        assertNotNull(itemSasuke)
        assertNotNull(itemChangSheng)
        assertNotNull(itemAcademy)

        val indexSasuke = ranked.indexOf(itemSasuke)
        val indexChangSheng = ranked.indexOf(itemChangSheng)
        val indexAcademy = ranked.indexOf(itemAcademy)

        assertTrue(indexAcademy < indexChangSheng)
        assertTrue(indexChangSheng < indexSasuke)
    }

    @Test
    fun nerCandidatesCanAddRareLongEntitiesAndKeepCategoryConflicts() {
        val accumulator = NerEntityCandidateAccumulator()
        accumulator.add(
            raw = "宇智波佐助",
            category = "person",
            probability = 0.95f,
            chapterIndex = 1,
            chapterTitle = "Chương 1",
            chapterContent = "宇智波佐助 xuất hiện.",
        )
        accumulator.add(
            raw = "宇智波佐助",
            category = "faction",
            probability = 0.51f,
            chapterIndex = 1,
            chapterTitle = "Chương 1",
            chapterContent = "宇智波佐助 xuất hiện.",
        )
        accumulator.add(
            raw = "天地玄黄宇宙洪荒日月盈昃辰宿",
            category = "general_term",
            probability = 0.91f,
            chapterIndex = 2,
            chapterTitle = "Chương 2",
            chapterContent = "天地玄黄宇宙洪荒日月盈昃辰宿 xuất hiện.",
        )

        val ranked = accumulator.ranked(minimumConfidence = 0.72f, limit = 10)
        val sasuke = ranked.first { it.raw == "宇智波佐助" }

        assertTrue(ranked.any { it.raw == "天地玄黄宇宙洪荒日月盈昃辰宿" })
        assertEquals(EntityCategory.PERSON, sasuke.nerCategory)
        assertTrue(sasuke.categoryAlternatives.contains(EntityCategory.FACTION))
        assertEquals(setOf("minirbt_ner"), sasuke.detectionSources)
    }

    @Test
    fun accumulatorNeverRetainsMoreThanConfiguredCandidateLimit() {
        val accumulator = EntityCandidateAccumulator(maxTrackedCandidates = 20)

        accumulator.addChapter(
            chapterIndex = 0,
            chapterTitle = "Chương dài",
            content = "天地玄黄宇宙洪荒日月盈昃辰宿列张寒来暑往秋收冬藏闰余成岁律吕调阳云腾致雨露结为霜",
        )

        assertTrue(accumulator.size <= 20)
    }

    @Test
    fun analysisUsesOnlyCachedContentAndExcludesExistingDictionaryRows() = runBlocking {
        val book = Book(bookUrl = "book://one", name = "Test book")
        val chapterGateway = FakeCachedChapterGateway(
            book = book,
            chapters = listOf(
                CachedChapterSnapshot(0, "Chương 1", "叶长生来到学院。"),
                CachedChapterSnapshot(1, "Chương 2", null),
                CachedChapterSnapshot(2, "Chương 3", "叶长生离开学院。"),
            ),
        )
        val dictionary = FakeQuickDictionaryGateway(
            effectiveEntries = listOf(
                QuickDictionaryEntry(
                    raw = "学院",
                    target = "học viện",
                    scope = QuickDictionaryScope.PROJECT,
                    scopeKey = book.bookUrl,
                )
            )
        )
        val progress = mutableListOf<Int>()

        val result = AnalyzeDownloadedEntitiesUseCase(
            cachedChapterGateway = chapterGateway,
            dictionaryGateway = dictionary,
            translationGateway = FakeQuickTranslationGateway(),
        )(
            bookUrl = book.bookUrl,
            onProgress = { progress += it.scannedChapters },
        )

        assertEquals(3, result.totalChapters)
        assertEquals(2, result.downloadedChapters)
        assertEquals(listOf(1, 2, 3), progress)
        assertNotNull(result.candidates.firstOrNull { it.raw == "叶长生" })
        assertFalse(result.candidates.any { it.raw == "学院" })
    }

    @Test
    fun classifiesEntitiesInto9CategoriesProperly() = runBlocking {
        val book = Book(bookUrl = "book://two", name = "Ontology Book")
        val content = """
            叶长生进入青云宗，来到乌坦城。
            他在青云宗修炼玄天功，手握掌天瓶，服下筑基丹。
            终于突破到筑基期，觉醒了荒古圣体。
            突然宇智波佐助出现，与叶长生对视。
            叶长生进入青云宗，来到乌坦城。
            他在青云宗修炼玄天功，手握掌天瓶，服下筑基丹。
            终于突破到筑基期，觉醒了荒古圣体。
            突然宇智波佐助出现，与叶长生对视。
        """.trimIndent()

        val chapterGateway = FakeCachedChapterGateway(
            book = book,
            chapters = listOf(
                CachedChapterSnapshot(0, "Chương 1", content),
            ),
        )

        val result = AnalyzeDownloadedEntitiesUseCase(
            cachedChapterGateway = chapterGateway,
            dictionaryGateway = FakeQuickDictionaryGateway(),
            translationGateway = FakeQuickTranslationGateway(),
        )(bookUrl = book.bookUrl)

        val candidateMap = result.candidates.associateBy { it.raw }

        // REALM: 筑基期
        assertEquals(EntityCategory.REALM, candidateMap["筑基期"]?.category)
        // SKILL: 玄天功
        assertEquals(EntityCategory.SKILL, candidateMap["玄天功"]?.category)
        // WEAPON_ARTIFACT: 掌天瓶
        assertEquals(EntityCategory.WEAPON_ARTIFACT, candidateMap["掌天瓶"]?.category)
        // ITEM_RESOURCE: 筑基丹
        assertEquals(EntityCategory.ITEM_RESOURCE, candidateMap["筑基丹"]?.category)
        // FACTION: 青云宗
        assertEquals(EntityCategory.FACTION, candidateMap["青云宗"]?.category)
        // LOCATION: 乌坦城
        assertEquals(EntityCategory.LOCATION, candidateMap["乌坦城"]?.category)
        // GENERAL_TERM: 荒古圣体
        assertEquals(EntityCategory.GENERAL_TERM, candidateMap["荒古圣体"]?.category)
        // FOREIGN_NAME: 宇智波佐助
        assertEquals(EntityCategory.FOREIGN_NAME, candidateMap["宇智波佐助"]?.category)
        assertEquals("Uchiha Sasuke", candidateMap["宇智波佐助"]?.target)
        // PERSON: 叶长生
        assertEquals(EntityCategory.PERSON, candidateMap["叶长生"]?.category)
    }

    @Test
    fun scanRespectsChapterRange() = runBlocking {
        val book = Book(bookUrl = "book://range", name = "Range Book", durChapterIndex = 10)
        val chapters = (0 until 30).map { i ->
            CachedChapterSnapshot(i, "Chương $i", "叶长生第 $i 章修炼。叶长生出现。")
        }
        val chapterGateway = FakeCachedChapterGateway(book = book, chapters = chapters)

        val result = AnalyzeDownloadedEntitiesUseCase(
            cachedChapterGateway = chapterGateway,
            dictionaryGateway = FakeQuickDictionaryGateway(),
            translationGateway = FakeQuickTranslationGateway(),
        )(
            bookUrl = book.bookUrl,
            range = EntityAnalysisRange(
                type = EntityAnalysisRangeType.CHAPTERS_10,
                chapterCount = 10,
            ),
        )

        assertEquals(30, result.totalChapters)
        // Should have scanned 10 chapters starting from index 10
        assertEquals(10, result.downloadedChapters)
    }

    @Test
    fun importWritesOnlyApprovedCandidatesToProjectScope() = runBlocking {
        val dictionary = FakeQuickDictionaryGateway()
        val selected = listOf(
            EntityAnalysisCandidate(
                raw = "叶长生",
                hanViet = "Diệp Trường Sinh",
                target = "Diệp Trường Sinh",
                type = QuickDictionaryType.NAME,
                occurrences = 3,
                chapterCount = 2,
                firstChapterTitle = "Chương 1",
                context = "叶长生来到学院",
                category = EntityCategory.PERSON,
            )
        )

        val imported = ImportEntityCandidatesUseCase(dictionary)(
            bookUrl = "book://one",
            candidates = selected,
        )

        assertEquals(1, imported)
        assertEquals(1, dictionary.savedEntries.size)
        assertEquals(QuickDictionaryScope.PROJECT, dictionary.savedEntries.single().scope)
        assertEquals("book://one", dictionary.savedEntries.single().scopeKey)
    }

    @Test
    fun extractsRelationshipsAndHonorificAppellationsProperly() = runBlocking {
        val book = Book(bookUrl = "book://rel", name = "Relationship Book")
        val content = """
            叶长生看着林月，微微一笑。
            林月恭敬对叶长生说道：“徒儿林月拜见师尊。”
            叶长生与李逍遥意气相投，两人义结金兰互称兄弟。
            魔天老祖看着叶长生，怒喝道：“小辈，今日便是你的死期，我等死敌势不两立！”
            叶长生看着林月，微微一笑。
            林月恭敬对叶长生说道：“徒儿林月拜见师尊。”
            叶长生与李逍遥意气相投，两人义结金兰互称兄弟。
            魔天老祖看着叶长生，怒喝道：“小辈，今日便是你的死期，我等死敌势不两立！”
        """.trimIndent()

        val chapterGateway = FakeCachedChapterGateway(
            book = book,
            chapters = listOf(
                CachedChapterSnapshot(0, "Chương 1", content),
            ),
        )

        val result = AnalyzeDownloadedEntitiesUseCase(
            cachedChapterGateway = chapterGateway,
            dictionaryGateway = FakeQuickDictionaryGateway(),
            translationGateway = FakeQuickTranslationGateway(),
        )(bookUrl = book.bookUrl)

        val rels = result.relationships
        assertTrue("Should extract relationships", rels.isNotEmpty())

        val masterDisciple = rels.firstOrNull {
            (it.source == "叶长生" && it.target == "林月") || (it.source == "林月" && it.target == "叶长生")
        }
        assertNotNull("Master-disciple relationship between 叶长生 and 林月 should be detected", masterDisciple)
        assertEquals("Thầy trò", masterDisciple?.relationship)
        assertTrue("Appellation should include Sư tôn or Đồ nhi", masterDisciple?.appellation?.contains("Sư tôn") == true)

        val brother = rels.firstOrNull {
            (it.source == "叶长生" && it.target == "李逍遥") || (it.source == "李逍遥" && it.target == "叶长生")
        }
        assertNotNull("Brother relationship between 叶长生 and 李逍遥 should be detected", brother)
        assertEquals("Anh em", brother?.relationship)
        assertTrue("Appellation should include Huynh or Đệ", brother?.appellation?.contains("Huynh") == true)

        val enemy = rels.firstOrNull {
            (it.source == "叶长生" && it.target == "魔天老祖") || (it.source == "魔天老祖" && it.target == "叶长生")
        }
        assertNotNull("Enemy relationship should be detected", enemy)
        assertEquals("Kẻ thù", enemy?.relationship)
        assertTrue("Appellation should be set for enemies", enemy?.appellation?.isNotBlank() == true)
    }
}

private class FakeCachedChapterGateway(
    private val book: Book,
    private val chapters: List<CachedChapterSnapshot>,
) : CachedChapterGateway {
    override suspend fun getBook(bookUrl: String): Book? = book.takeIf { it.bookUrl == bookUrl }

    override suspend fun getChapterCount(bookUrl: String): Int = chapters.size

    override fun streamChapterCache(book: Book): Flow<CachedChapterSnapshot> = flowOf(*chapters.toTypedArray())

    override fun streamChapterCache(
        book: Book,
        startIndex: Int,
        count: Int,
    ): Flow<CachedChapterSnapshot> {
        val filtered = chapters.asSequence()
            .filter { it.index >= startIndex }
            .take(count)
            .toList()
        return flowOf(*filtered.toTypedArray())
    }
}

private class FakeQuickTranslationGateway : QuickTranslationGateway {
    override val packVersion: String = "test"

    override fun translate(
        text: String,
        projectTerms: List<DictPair>,
        customPhonetics: List<DictPair>,
    ): String = "bản dịch $text"

    override fun hanViet(text: String, customPhonetics: List<DictPair>): String = "hán việt $text"

    override fun getBuiltInCatalogs(): List<QuickDictionaryCatalog> = emptyList()

    override fun searchBuiltInEntries(
        type: QuickDictionaryType,
        query: String,
        limit: Int,
        catalogId: String?,
    ): List<QuickDictionaryCatalogEntry> = emptyList()
}

private class FakeQuickDictionaryGateway(
    private val effectiveEntries: List<QuickDictionaryEntry> = emptyList(),
) : QuickDictionaryGateway {
    val savedEntries = mutableListOf<QuickDictionaryEntry>()

    override val currentRevision: Long = 0

    override fun observeEntries(): Flow<List<QuickDictionaryEntry>> = emptyFlow()

    override fun observePacks(): Flow<List<QuickDictionaryPack>> = emptyFlow()

    override suspend fun getEffectiveEntries(
        book: Book,
        context: String,
    ): List<QuickDictionaryEntry> = effectiveEntries

    override suspend fun getUniverses(): List<QuickDictionaryUniverse> = emptyList()

    override suspend fun saveUniverse(universe: QuickDictionaryUniverse) = Unit

    override suspend fun save(entry: QuickDictionaryEntry) {
        savedEntries += entry
    }

    override suspend fun saveAll(entries: List<QuickDictionaryEntry>): Int {
        savedEntries += entries
        return entries.size
    }

    override suspend fun importPack(
        localPath: String,
        displayName: String,
        type: QuickDictionaryType,
        scope: QuickDictionaryScope,
        scopeKey: String,
        skipBuiltInDedup: Boolean,
        onProgress: (QuickDictionaryImportProgress) -> Unit,
    ): QuickDictionaryImportResult = error("Not used")

    override suspend fun deletePack(id: String) = Unit

    override suspend fun deleteEntry(id: Long) = Unit

    override suspend fun deleteUniverse(key: String) = Unit
}
