package io.legado.app.domain.game.core.model

/**
 * 6 Nhóm Tính Cách Utility AI cho Nhân Vật và NPC Chuẩn Quỷ Cốc Bát Hoang
 */
enum class AiArchetype(
    val id: String,
    val displayName: String,
    val description: String
) {
    AMBITIOUS("AMBITIOUS", "Dã Tâm Khát Máu", "Ưu tiên đoạt bảo vật, đột phá bằng mọi giá, dễ kết oán và truy sát kẻ cản đường."),
    RIGHTEOUS("RIGHTEOUS", "Chính Đạo Trượng Nghĩa", "Bênh vực kẻ yếu, giữ chữ tín, trừng trị tà tu ma đạo, ưu tiên cứu trợ đồng môn."),
    CAUTIOUS("CAUTIOUS", "Cẩn Trọng Ẩn Nhẫn (Cẩu Đạo)", "Tránh xa tranh chấp, tích lũy đan dược và công pháp an toàn, chỉ ra tay khi nắm chắc 100% thắng."),
    SOCIABLE("SOCIABLE", "Quảng Giao Duyên Phận", "Thích kết giao đạo hữu, tìm kiếm đạo lữ song tu, gia nhập thương hội, hóa giải thù hận."),
    MARTIAL_MANIAC("MARTIAL_MANIAC", "Võ Si Hiếu Chiến", "Lấy võ nhập đạo, sinh tử ma luyện, tìm kiếm cao thủ luận kiếm và săn yêu thú đỉnh phong."),
    MERCHANT_GREEDY("MERCHANT_GREEDY", "Phú Giáp Thương Nhân", "Thu gom tài nguyên, giao dịch tại phường thị, tích lũy linh thạch, ưu tiên nâng cấp nạp giới.")
}

/**
 * Thực thể Nhân vật (Player hoặc NPC) trong Domain Model
 */
data class GameEntityDomain(
    val entityId: String,
    val universeId: String,
    val name: String,
    val isPlayer: Boolean,
    val powerTier: PowerTier = PowerTier.TIER_0_MORTAL,
    val subLevel: Int = 1, // 1: Sơ Kỳ, 2: Trung Kỳ, 3: Hậu Kỳ, 4: Viên Mãn Đỉnh Phong
    val lifespanMax: Int = 80,
    val currentAge: Int = 16,
    val stamina: Float = 100f,
    val maxStamina: Float = 100f,
    val combatPower: Long = 10L,
    val currentNodeId: String,
    val targetNodeId: String? = null,
    val stats: CultivationStats = CultivationStats(
        hp = 100L,
        maxHp = 100L,
        spiritualPower = 0L,
        maxSpiritualPower = 50L,
        stamina = 100f,
        attack = 10L,
        defense = 5L,
        speed = 10L
    ),
    val aiArchetype: AiArchetype = AiArchetype.CAUTIOUS,
    val isAlive: Boolean = true
) {
    /**
     * Số năm thọ nguyên còn lại trước khi tọa hóa
     */
    val remainingLifespanYears: Int get() = (lifespanMax - currentAge).coerceAtLeast(0)

    /**
     * Đã thọ tận hay chưa
     */
    val isLifespanExhausted: Boolean get() = currentAge >= lifespanMax
}
