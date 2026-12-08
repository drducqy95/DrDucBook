package io.legado.app.domain.usecase

import io.legado.app.domain.model.AiTranslationStoryEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StoryRelationshipExtractorTest {

    private val extractor = StoryRelationshipExtractor()

    @Test
    fun extractTeacherStudentRelationship_correctSourceTargetAndAppellation() {
        val content = "萧炎在乌坦城拜药老为师，修习了云岚宗的不传之秘佛怒火莲。"
        val entities = listOf(
            AiTranslationStoryEntity(raw = "萧炎", target = "Tiêu Viêm", category = "person"),
            AiTranslationStoryEntity(raw = "药老", target = "Dược Lão", category = "person"),
            AiTranslationStoryEntity(raw = "乌坦城", target = "Ô Thản Thành", category = "location"),
        )

        val rels = extractor.extractRelationships(content, entities, chapterIndex = 1)
        assertEquals(1, rels.size)
        val rel = rels.first()
        assertEquals("萧炎", rel.source)
        assertEquals("药老", rel.target)
        assertEquals("Thầy trò", rel.relationship)
        assertTrue(rel.appellation.contains("Sư tôn") || rel.appellation.contains("Sư phụ"))
        assertEquals(1, rel.chapterIndex)
    }

    @Test
    fun extractCoupleRelationship_correctAppellation() {
        val content = "萧炎拉着道侣薰儿的玉手，漫步在后山花海之中。"
        val entities = listOf(
            AiTranslationStoryEntity(raw = "萧炎", target = "Tiêu Viêm", category = "person"),
            AiTranslationStoryEntity(raw = "薰儿", target = "Huân Nhi", category = "person"),
        )

        val rels = extractor.extractRelationships(content, entities, chapterIndex = 5)
        assertEquals(1, rels.size)
        val rel = rels.first()
        assertEquals("Đạo lữ", rel.relationship)
        assertTrue(rel.appellation.contains("Phu quân") || rel.appellation.contains("Nương tử"))
    }

    @Test
    fun extractEnemyRelationship_correctAppellation() {
        val content = "萧炎冷冷注视着宿敌云山，拔出玄重尺，寒声道：今日便是你的死期！"
        val entities = listOf(
            AiTranslationStoryEntity(raw = "萧炎", target = "Tiêu Viêm", category = "person"),
            AiTranslationStoryEntity(raw = "云山", target = "Vân Sơn", category = "person"),
        )

        val rels = extractor.extractRelationships(content, entities, chapterIndex = 30)
        assertEquals(1, rels.size)
        val rel = rels.first()
        assertEquals("Kẻ thù", rel.relationship)
        assertTrue(rel.appellation.contains("Lão tặc") || rel.appellation.contains("Ngươi"))
    }

    @Test
    fun extractModernCorporateRelationship_correctAppellation() {
        val content = "陆总在董事长办公室召见了小李，交代了关于华润集团并购的重要任务。"
        val entities = listOf(
            AiTranslationStoryEntity(raw = "陆总", target = "Lục Tổng", category = "person"),
            AiTranslationStoryEntity(raw = "小李", target = "Tiểu Lý", category = "person"),
        )

        val rels = extractor.extractRelationships(content, entities, chapterIndex = 2)
        assertEquals(1, rels.size)
        val rel = rels.first()
        assertEquals("Cấp trên - Cấp dưới", rel.relationship)
        assertTrue(rel.appellation.contains("Sếp") || rel.appellation.contains("Tổng tài") || rel.appellation.contains("Chủ tịch"))
    }

    @Test
    fun extractWesternLordKnightRelationship_correctAppellation() {
        val content = "克莱恩以领主之名册封莱茵哈特为守誓骑士，两人一同宣誓效忠女神教会。"
        val entities = listOf(
            AiTranslationStoryEntity(raw = "克莱恩", target = "Klein", category = "foreign_name"),
            AiTranslationStoryEntity(raw = "莱茵哈特", target = "Reinhardt", category = "foreign_name"),
        )

        val rels = extractor.extractRelationships(content, entities, chapterIndex = 12)
        assertEquals(1, rels.size)
        val rel = rels.first()
        assertEquals("Lãnh chúa - Thị tùng", rel.relationship)
        assertTrue(rel.appellation.contains("Lãnh chúa") || rel.appellation.contains("Kỵ sĩ") || rel.appellation.contains("Thị tùng"))
    }

    @Test
    fun extractJapaneseSenpaiRelationship_correctAppellation() {
        val content = "乙骨站在高专走廊前，对着先辈五条悟恭敬鞠躬：请多指教！"
        val entities = listOf(
            AiTranslationStoryEntity(raw = "五条悟", target = "Gojo Satoru", category = "person"),
            AiTranslationStoryEntity(raw = "乙骨", target = "Okkotsu", category = "person"),
        )

        val rels = extractor.extractRelationships(content, entities, chapterIndex = 1)
        assertEquals(1, rels.size)
        val rel = rels.first()
        assertEquals("Tiền bối - Hậu bối (Nhật)", rel.relationship)
        assertTrue(rel.appellation.contains("Senpai") || rel.appellation.contains("Tiền bối"))
    }

    @Test
    fun buildCharacterGraph_correctNodesAndEdges() {
        val entities = listOf(
            AiTranslationStoryEntity(raw = "萧炎", target = "Tiêu Viêm", category = "person"),
            AiTranslationStoryEntity(raw = "药老", target = "Dược Lão", category = "person"),
            AiTranslationStoryEntity(raw = "薰儿", target = "Huân Nhi", category = "person"),
        )
        val content = "萧炎在后山拜药老为师。萧炎也十分珍视道侣薰儿。"
        val rels = extractor.extractRelationships(content, entities, chapterIndex = 1)
        val graph = extractor.buildCharacterGraph(entities, rels)

        assertEquals(3, graph.nodes.size)
        assertEquals(2, graph.edges.size)
        val edgeLabels = graph.edges.map { it.relation }
        assertTrue(edgeLabels.any { it.contains("Thầy trò") })
        assertTrue(edgeLabels.any { it.contains("Đạo lữ") })
    }
}
