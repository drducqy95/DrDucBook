package io.legado.app.domain.usecase

import io.legado.app.domain.model.AiTranslationStoryEntity
import io.legado.app.domain.model.AiTranslationStoryRelationship
import io.legado.app.domain.model.EntityCategory
import io.legado.app.domain.model.StoryRelationshipCatalog
import io.legado.app.domain.model.StoryWikiCharacterGraph
import io.legado.app.domain.model.StoryWikiGraphEdge
import io.legado.app.domain.model.StoryWikiGraphNode

/**
 * Engine trích xuất quan hệ nhân vật và tự động gán đồ thị xưng hô đối ứng (Honorifics Graph)
 * cho DrDucBook.
 */
class StoryRelationshipExtractor {

    data class ExtractedRelation(
        val source: String,
        val target: String,
        val relation: String,
        val appellation: String,
        val contextSnippet: String,
        val chapterIndex: Int,
        val confidence: Float,
    )

    /**
     * Bóc tách quan hệ từ nội dung chương và danh sách thực thể nhân vật đã nhận diện.
     */
    fun extractRelationships(
        content: String,
        characters: List<AiTranslationStoryEntity>,
        chapterIndex: Int,
        windowCharRadius: Int = 200,
    ): List<AiTranslationStoryRelationship> {
        if (content.isBlank() || characters.size < 2) return emptyList()

        val charList = characters.filter {
            if (it.raw.isBlank()) return@filter false
            if (it.category.isNotBlank()) {
                EntityCategory.fromRawCategory(it.category).isCharacter
            } else {
                EntityCategory.fromRawCategory(it.type).isCharacter || it.type.equals("character", ignoreCase = true)
            }
        }.distinctBy { it.raw }

        if (charList.size < 2) return emptyList()

        // Tìm tất cả vị trí xuất hiện của từng nhân vật trong content
        val occurrences = mutableListOf<Pair<String, Int>>() // Pair(charRaw, charOffset)
        for (c in charList) {
            var idx = content.indexOf(c.raw)
            while (idx >= 0) {
                occurrences.add(Pair(c.raw, idx))
                idx = content.indexOf(c.raw, idx + c.raw.length)
            }
        }
        occurrences.sortBy { it.second }

        val foundRelations = mutableListOf<ExtractedRelation>()

        // Quét các cặp nhân vật xuất hiện gần nhau trong cùng một cửa sổ ngữ cảnh
        for (i in 0 until occurrences.size) {
            val (c1, pos1) = occurrences[i]
            for (j in i + 1 until occurrences.size) {
                val (c2, pos2) = occurrences[j]
                if (c1 == c2) continue
                if (pos2 < pos1 + c1.length) continue // Bỏ qua nếu 2 thực thể bị đè vị trí lên nhau
                val distance = pos2 - (pos1 + c1.length)
                if (distance > windowCharRadius) break // Vượt quá bán kính cửa sổ

                val betweenText = content.substring(pos1 + c1.length, pos2)
                // Nếu giữa 2 nhân vật bị ngăn cách bởi câu khác và có nhân vật thứ 3 xuất hiện ở giữa thì bỏ qua
                if ((betweenText.contains("。") || betweenText.contains("\n")) &&
                    occurrences.any { it.second in (pos1 + c1.length) until pos2 && it.first != c1 && it.first != c2 }
                ) {
                    continue
                }

                // Giới hạn cửa sổ ngữ cảnh không bị tràn sang câu khác trước hoặc sau (hỗ trợ cả dấu câu tiếng Trung)
                val sentenceBoundaries = charArrayOf('。', '\n', '！', '!', '？', '?', '；', ';')
                val lastBoundaryBefore = sentenceBoundaries.map { content.lastIndexOf(it, pos1) }.filter { it >= 0 }.maxOrNull() ?: -1
                val winStart = if (lastBoundaryBefore >= 0) maxOf(lastBoundaryBefore + 1, pos1 - windowCharRadius) else maxOf(0, pos1 - windowCharRadius)

                val firstBoundaryAfter = sentenceBoundaries.map { content.indexOf(it, pos2 + c2.length) }.filter { it >= 0 }.minOrNull()
                val winEnd = if (firstBoundaryAfter != null) minOf(firstBoundaryAfter + 1, pos2 + c2.length + windowCharRadius) else minOf(content.length, pos2 + c2.length + windowCharRadius)

                val snippet = content.substring(winStart, winEnd)

                // Đối chiếu với danh mục quan hệ
                val matched = matchRelationshipKeywords(snippet)
                if (matched != null) {
                    val (def, kw) = matched
                    // Xác định chiều quan hệ (Subject -> Object)
                    val (source, target) = determineSubjectObject(c1, c2, snippet, kw)
                    val resolvedAppellation = def.defaultAppellation

                    foundRelations.add(
                        ExtractedRelation(
                            source = source,
                            target = target,
                            relation = def.label,
                            appellation = resolvedAppellation,
                            contextSnippet = snippet.trim(),
                            chapterIndex = chapterIndex,
                            confidence = 0.85f,
                        )
                    )
                }
            }
        }

        // Gom nhóm và deduplicate: giữ quan hệ có độ tin cậy cao nhất cho mỗi cặp (A, B)
        return foundRelations
            .groupBy { "${minOf(it.source, it.target)}\u0000${maxOf(it.source, it.target)}\u0000${it.relation}" }
            .values
            .map { group ->
                val best = group.maxByOrNull { it.confidence } ?: group.first()
                AiTranslationStoryRelationship(
                    source = best.source,
                    target = best.target,
                    relationship = best.relation,
                    description = best.contextSnippet,
                    chapterIndex = best.chapterIndex,
                    appellation = best.appellation,
                )
            }
    }

    /**
     * Dựng đồ thị nhân vật StoryWikiCharacterGraph (Nodes + Directed Edges).
     */
    fun buildCharacterGraph(
        entities: List<AiTranslationStoryEntity>,
        relationships: List<AiTranslationStoryRelationship>,
    ): StoryWikiCharacterGraph {
        val nodes = entities.map { entity ->
            StoryWikiGraphNode(
                id = entity.raw,
                raw = entity.raw,
                target = entity.target.ifBlank { entity.raw },
                category = entity.category.ifBlank { "character" },
                imagePath = entity.imagePath.takeIf { it.isNotBlank() },
            )
        }.distinctBy { it.id }

        val edges = relationships.mapIndexed { idx, rel ->
            StoryWikiGraphEdge(
                id = "edge_${idx}_${rel.source}_${rel.target}",
                sourceId = rel.source,
                targetId = rel.target,
                relation = if (rel.appellation.isNotBlank()) "${rel.relationship} (${rel.appellation})" else rel.relationship,
                chapterIndex = rel.chapterIndex.takeIf { it >= 0 },
            )
        }

        return StoryWikiCharacterGraph(
            nodes = nodes,
            edges = edges,
        )
    }

    private fun matchRelationshipKeywords(snippet: String): Pair<StoryRelationshipCatalog.RelationshipDefinition, String>? {
        for (def in StoryRelationshipCatalog.ALL_DEFINITIONS) {
            for (kw in def.rawKeywords) {
                if (snippet.contains(kw, ignoreCase = true)) {
                    return Pair(def, kw)
                }
            }
        }
        return null
    }

    private fun determineSubjectObject(
        c1: String,
        c2: String,
        snippet: String,
        kw: String,
    ): Pair<String, String> {
        // Mẫu: A 拜 B 为师 -> A là đệ tử (source), B là sư phụ (target)
        if (snippet.contains("拜") && snippet.contains("为师")) {
            val pBai = snippet.indexOf("拜")
            val pShi = snippet.indexOf("为师")
            val pC1 = snippet.indexOf(c1)
            val pC2 = snippet.indexOf(c2)
            if (pC1 < pBai && pC2 in (pBai + 1) until pShi) {
                return Pair(c1, c2)
            } else if (pC2 < pBai && pC1 in (pBai + 1) until pShi) {
                return Pair(c2, c1)
            }
        }
        // Mặc định: Nhân vật xuất hiện trước là source, xuất hiện sau là target
        return Pair(c1, c2)
    }
}
