package io.legado.app.domain.game.core.model

/**
 * Loại mối quan hệ xã hội trong mạng lưới nhân quả
 */
enum class RelationType(val displayName: String) {
    MASTER_DISCIPLE("Sư Đồ Chi Nghĩa"),
    TAOIST_PARTNER("Đạo Lữ Song Tu"),
    VENDETTA("Huyết Hải Thâm Cừu (Truy Sát)"),
    FRIEND("Chí Hữu Sinh Tử"),
    RIVAL("Đối Thủ Tranh Đấu"),
    CLAN_MEMBER("Tộc Nhân / Đồng Môn")
}

/**
 * Mối quan hệ giữa hai thực thể
 */
data class RelationshipDomain(
    val relationId: String,
    val universeId: String,
    val fromEntityId: String,
    val toEntityId: String,
    val relationType: RelationType,
    val favorability: Int = 0,    // Độ hảo cảm [-100..100]
    val grudgeLevel: Int = 0      // Mức độ hận thù [0..100]. Khi >= 70 kích hoạt Vendetta
) {
    val isVendettaActive: Boolean get() = grudgeLevel >= 70 || relationType == RelationType.VENDETTA
}
