package io.legado.app.domain.game.core.model

/**
 * 6 Loại Vũ Trụ trong Hệ thống Luân Hồi Đa Vũ Trụ
 */
enum class UniverseType(
    val id: String,
    val displayName: String,
    val isStarterUniverse: Boolean,
    val themeColorHex: Long,
    val realmStyle: String,
    val description: String
) {
    EASTERN_ANCIENT(
        id = "EASTERN_ANCIENT",
        displayName = "Đông Phương Cổ Đại",
        isStarterUniverse = true,
        themeColorHex = 0xFFFFD700, // Vàng kim tiên đạo
        realmStyle = "Tiên Hiệp Cổ Phong",
        description = "Thế giới tu chân tiên hiệp, ngự kiếm phi hành, 5 đại cảnh giới, linh khí đất trời, cửu trọng lôi kiếp."
    ),
    WESTERN_ANCIENT(
        id = "WESTERN_ANCIENT",
        displayName = "Tây Phương Cổ Đại",
        isStarterUniverse = true,
        themeColorHex = 0xFFC0C0C0, // Bạc kỵ sĩ & Đỏ hoàng gia
        realmStyle = "Trung Cổ Kiếm & Ma Pháp",
        description = "Lâu đài gothic, kỵ sĩ giáp thép, đấu khí bộc phá, học viện ma pháp nguyên tố và tín ngưỡng thánh điện."
    ),
    SCIFI_SPACE(
        id = "SCIFI_SPACE",
        displayName = "Hiện Đại Tinh Tế",
        isStarterUniverse = true,
        themeColorHex = 0xFF00E5FF, // Xanh Cyan Cyberpunk
        realmStyle = "Khoa Huyễn & Cơ Giáp",
        description = "Đô thị Cyberpunk đa tầng, phi hành gia điều khiển cơ giáp Titan, dị năng gen Omega, hạm đội không gian FTL."
    ),
    PRIMORDIAL_HONG_HOANG(
        id = "PRIMORDIAL_HONG_HOANG",
        displayName = "Hồng Hoang Khai Thiên",
        isStarterUniverse = false,
        themeColorHex = 0xFF9C27B0, // Tím hỗn độn
        realmStyle = "Thần Thoại Viễn Cổ",
        description = "Hỗn độn sơ khai, thần ma viễn cổ Bàn Cổ đại lục, tranh đoạt đại đạo pháp tắc, thánh nhân bất tử."
    ),
    CTHULHU_HORROR(
        id = "CTHULHU_HORROR",
        displayName = "Cthulhu & Vực Thẳm",
        isStarterUniverse = false,
        themeColorHex = 0xFF2E7D32, // Xanh rêu phong u ám
        realmStyle = "Kinh Dị Cổ Xưa",
        description = "Cổ thần thức tỉnh dưới đáy biển sâu, ô nhiễm tinh thần, kiểm tra thần trí Sanity, tế lễ cấm kỵ méo mó."
    ),
    WARHAMMER_DARK(
        id = "WARHAMMER_DARK",
        displayName = "Warhammer Hắc Ám",
        isStarterUniverse = false,
        themeColorHex = 0xFFB71C1C, // Đỏ máu gỉ sét
        realmStyle = "Chiến Tranh Không Gian Hỗn Mang",
        description = "Chiến trường tàn khốc vạn năm, không gian Warp dị giáo, đế chế cơ giới sắt thép, cuộc thanh trừng bất tận."
    );

    companion object {
        fun fromId(id: String?): UniverseType {
            return entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: EASTERN_ANCIENT
        }

        val starterUniverses: List<UniverseType> get() = entries.filter { it.isStarterUniverse }
        val advancedUniverses: List<UniverseType> get() = entries.filter { !it.isStarterUniverse }
    }
}
