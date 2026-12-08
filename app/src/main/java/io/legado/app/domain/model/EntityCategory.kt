package io.legado.app.domain.model

enum class EntityCategory(
    val code: String,
    val label: String,
    val badgeColor: Long,
    val defaultTargetDict: QuickDictionaryType,
    val memoryCategory: String,
    val isCharacter: Boolean = false,
) {
    // 1. Tên Nhân vật (Trung / Cổ trang)
    PERSON(
        code = "person",
        label = "Nhân vật",
        badgeColor = 0xFF6750A4, // Tím
        defaultTargetDict = QuickDictionaryType.NAME,
        memoryCategory = "character",
        isCharacter = true,
    ),
    // 2. Thế lực / Môn phái / Gia tộc / Tổ chức
    FACTION(
        code = "faction",
        label = "Thế lực",
        badgeColor = 0xFF006874, // Xanh mòng két
        defaultTargetDict = QuickDictionaryType.NAME,
        memoryCategory = "organization",
    ),
    // 3. Địa danh / Bản đồ / Thế giới / Vị diện
    LOCATION(
        code = "location",
        label = "Địa danh",
        badgeColor = 0xFF7D5260, // Đỏ mận
        defaultTargetDict = QuickDictionaryType.NAME,
        memoryCategory = "location",
    ),
    // 4. Cảnh giới / Cấp bậc tu vi / Nấc thang sức mạnh
    REALM(
        code = "realm",
        label = "Cảnh giới",
        badgeColor = 0xFF9C4146, // Đỏ gạch
        defaultTargetDict = QuickDictionaryType.TERM,
        memoryCategory = "realm",
    ),
    // 5. Công pháp / Kỹ năng / Chiêu thức / Thần thông
    SKILL(
        code = "skill",
        label = "Công pháp",
        badgeColor = 0xFFB3261E, // Đỏ tươi
        defaultTargetDict = QuickDictionaryType.TERM,
        memoryCategory = "technique",
    ),
    // 6. Pháp bảo / Binh khí / Vũ khí chiến đấu
    WEAPON_ARTIFACT(
        code = "artifact",
        label = "Pháp bảo",
        badgeColor = 0xFFE06D53, // Cam san hô
        defaultTargetDict = QuickDictionaryType.TERM,
        memoryCategory = "artifact",
    ),
    // 7. Vật phẩm / Đan dược / Linh thảo / Khoáng thạch
    ITEM_RESOURCE(
        code = "item",
        label = "Vật phẩm",
        badgeColor = 0xFFD97706, // Vàng hổ phách
        defaultTargetDict = QuickDictionaryType.TERM,
        memoryCategory = "item",
    ),
    // 8. Tên ngoại quốc (Phương Tây, Nhật Bản, Hàn Quốc)
    FOREIGN_NAME(
        code = "foreign_name",
        label = "Tên Ngoại",
        badgeColor = 0xFF386A20, // Xanh lục đậm
        defaultTargetDict = QuickDictionaryType.NAME,
        memoryCategory = "character",
        isCharacter = true,
    ),
    // 9. Thuật ngữ chung / Khái niệm thế giới quan / Chủng tộc
    GENERAL_TERM(
        code = "general_term",
        label = "Thuật ngữ",
        badgeColor = 0xFF4A6572, // Xám lam
        defaultTargetDict = QuickDictionaryType.TERM,
        memoryCategory = "term",
    );

    companion object {
        fun fromCode(code: String?): EntityCategory =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: GENERAL_TERM

        fun fromRawCategory(value: String?): EntityCategory {
            if (value.isNullOrBlank()) return GENERAL_TERM
            val normalized = value.trim().lowercase()
            return when {
                normalized in setOf("person", "character", "人物", "人名", "nhân vật", "tên người") -> PERSON
                normalized in setOf("foreign_name", "ngoại", "tên ngoại", "外国人名", "外文名") -> FOREIGN_NAME
                normalized in setOf("faction", "organization", "sect", "thế lực", "môn phái", "tông môn", "gia tộc", "tổ chức", "势力", "门派", "宗门", "家族", "组织") -> FACTION
                normalized in setOf("location", "place", "địa danh", "bản đồ", "vị diện", "thế giới", "地点", "地理", "地名") -> LOCATION
                normalized in setOf("realm", "cảnh giới", "tu vi", "cấp bậc", "境界", "修为") -> REALM
                normalized in setOf("skill", "technique", "công pháp", "kỹ năng", "chiêu thức", "thần thông", "功法", "技能", "神通") -> SKILL
                normalized in setOf("artifact", "weapon", "weapon_artifact", "equipment", "pháp bảo", "binh khí", "vũ khí", "trang bị", "法宝", "神兵", "武器", "装备") -> WEAPON_ARTIFACT
                normalized in setOf("item", "item_resource", "vật phẩm", "đan dược", "linh thảo", "khoáng thạch", "tài nguyên", "物品", "丹药", "灵草", "矿石") -> ITEM_RESOURCE
                normalized in setOf("general_term", "term", "concept", "race", "thuật ngữ", "khái niệm", "chủng tộc", "术语", "概念", "种族") -> GENERAL_TERM
                else -> fromCode(normalized)
            }
        }
    }
}
