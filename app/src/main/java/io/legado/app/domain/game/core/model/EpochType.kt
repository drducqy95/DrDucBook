package io.legado.app.domain.game.core.model

/**
 * Các loại Kỷ Nguyên Dao Động Tuyến Tính (Epoch Cycles)
 * Chu kỳ kéo dài 60 - 120 năm, làm biến đổi hoàn toàn linh khí và cán cân sức mạnh.
 */
enum class EpochType(
    val id: String,
    val displayName: String,
    val description: String,
    val spiritualModifier: Float,
    val cultivationSpeedModifiers: Map<UniverseType, Float>,
    val combatModifiers: Map<UniverseType, Float>
) {
    NORMAL_BALANCE(
        id = "NORMAL_BALANCE",
        displayName = "Kỷ Nguyên Thái Bình Cân Bằng",
        description = "Trật tự tự nhiên và năng lượng các cõi đạt trạng thái cân bằng ổn định. Mọi pháp môn phát triển bình ổn.",
        spiritualModifier = 1.0f,
        cultivationSpeedModifiers = mapOf(
            UniverseType.EASTERN_ANCIENT to 1.0f,
            UniverseType.WESTERN_ANCIENT to 1.0f,
            UniverseType.SCIFI_SPACE to 1.0f,
            UniverseType.PRIMORDIAL_HONG_HOANG to 1.0f,
            UniverseType.CTHULHU_HORROR to 1.0f,
            UniverseType.WARHAMMER_DARK to 1.0f
        ),
        combatModifiers = mapOf(
            UniverseType.EASTERN_ANCIENT to 1.0f,
            UniverseType.WESTERN_ANCIENT to 1.0f,
            UniverseType.SCIFI_SPACE to 1.0f,
            UniverseType.PRIMORDIAL_HONG_HOANG to 1.0f,
            UniverseType.CTHULHU_HORROR to 1.0f,
            UniverseType.WARHAMMER_DARK to 1.0f
        )
    ),
    QI_DROUGHT(
        id = "QI_DROUGHT",
        displayName = "Thời Kỳ Mạt Pháp (Linh Khí Suy Thoái)",
        description = "Linh khí trời đất tiêu giảm 80%. Tiên Đạo suy vi, đan dược khan hiếm, đột phá muôn vàn trắc trở (-70% tốc độ tu luyện). Ngược lại, Võ Đạo tôi luyện thể phách và Thần Đạo tụng niệm hương hỏa ít phụ thuộc linh khí, quật khởi thống trị.",
        spiritualModifier = 0.2f,
        cultivationSpeedModifiers = mapOf(
            UniverseType.EASTERN_ANCIENT to 0.3f, // -70% tu luyện tiên đạo
            UniverseType.WESTERN_ANCIENT to 0.6f, // Ma pháp suy giảm, hiệp sĩ đấu khí trụ vững
            UniverseType.SCIFI_SPACE to 1.2f,     // Công nghệ bùng nổ thay thế siêu nhiên
            UniverseType.PRIMORDIAL_HONG_HOANG to 0.5f,
            UniverseType.CTHULHU_HORROR to 0.8f,
            UniverseType.WARHAMMER_DARK to 1.0f
        ),
        combatModifiers = mapOf(
            UniverseType.EASTERN_ANCIENT to 0.5f,
            UniverseType.WESTERN_ANCIENT to 0.8f,
            UniverseType.SCIFI_SPACE to 1.3f,
            UniverseType.PRIMORDIAL_HONG_HOANG to 0.7f,
            UniverseType.CTHULHU_HORROR to 0.9f,
            UniverseType.WARHAMMER_DARK to 1.1f
        )
    ),
    MANA_SURGE(
        id = "MANA_SURGE",
        displayName = "Kỷ Nguyên Linh Bộc & Ma Triều Khởi Sắc",
        description = "Linh khí và nguyên tố ma pháp bùng nổ gấp 300%. Tu sĩ tiên đạo và ma pháp sư đột phá ầm ầm, thiên tài xuất hiện lớp lớp, đồng thời kích hoạt đại họa thú triều cuồng bạo biến dị.",
        spiritualModifier = 3.0f,
        cultivationSpeedModifiers = mapOf(
            UniverseType.EASTERN_ANCIENT to 2.2f, // +120% tốc độ tu luyện
            UniverseType.WESTERN_ANCIENT to 2.0f, // Ma pháp cực thịnh
            UniverseType.SCIFI_SPACE to 0.8f,     // Dị năng phát triển nhưng thiết bị dễ quá tải
            UniverseType.PRIMORDIAL_HONG_HOANG to 2.5f,
            UniverseType.CTHULHU_HORROR to 1.5f,
            UniverseType.WARHAMMER_DARK to 1.4f
        ),
        combatModifiers = mapOf(
            UniverseType.EASTERN_ANCIENT to 1.5f,
            UniverseType.WESTERN_ANCIENT to 1.4f,
            UniverseType.SCIFI_SPACE to 0.9f,
            UniverseType.PRIMORDIAL_HONG_HOANG to 1.8f,
            UniverseType.CTHULHU_HORROR to 1.4f,
            UniverseType.WARHAMMER_DARK to 1.3f
        )
    ),
    COSMIC_EMP(
        id = "COSMIC_EMP",
        displayName = "Kỷ Nguyên Bão Từ Hỗn Mang (Cosmic EMP)",
        description = "Bão từ hạt nhân và sóng hư không quét qua toàn cõi. Vi mạch bán dẫn cơ giáp Tinh Tế bị quá tải tê liệt. Dị năng sinh học và pháp môn rèn thể Tiên/Võ áp đảo toàn diện.",
        spiritualModifier = 1.0f,
        cultivationSpeedModifiers = mapOf(
            UniverseType.EASTERN_ANCIENT to 1.0f,
            UniverseType.WESTERN_ANCIENT to 1.0f,
            UniverseType.SCIFI_SPACE to 0.4f, // Cơ giáp và vi mạch công nghệ bị đình trệ
            UniverseType.PRIMORDIAL_HONG_HOANG to 1.0f,
            UniverseType.CTHULHU_HORROR to 1.1f,
            UniverseType.WARHAMMER_DARK to 0.8f
        ),
        combatModifiers = mapOf(
            UniverseType.EASTERN_ANCIENT to 1.1f,
            UniverseType.WESTERN_ANCIENT to 1.1f,
            UniverseType.SCIFI_SPACE to 0.5f, // Giảm 50% uy lực cơ giáp
            UniverseType.PRIMORDIAL_HONG_HOANG to 1.0f,
            UniverseType.CTHULHU_HORROR to 1.2f,
            UniverseType.WARHAMMER_DARK to 0.7f
        )
    );

    fun getCultivationSpeedModifier(universeType: UniverseType): Float {
        return cultivationSpeedModifiers[universeType] ?: 1.0f
    }

    fun getCombatModifier(universeType: UniverseType): Float {
        return combatModifiers[universeType] ?: 1.0f
    }

    companion object {
        fun fromId(id: String?): EpochType {
            return entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: NORMAL_BALANCE
        }
    }
}
