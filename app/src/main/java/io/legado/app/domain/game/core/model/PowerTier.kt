package io.legado.app.domain.game.core.model

/**
 * Universal Combat Power Tier (UCPT Tier 0 đến Tier 8B Đạo Tổ)
 * Chuẩn hóa mức chiến lực đẳng cấp xuyên vũ trụ, không đánh đồng cơ học.
 */
enum class PowerTier(
    val tierIndex: Int,
    val title: String,
    val easternName: String,
    val westernName: String,
    val scifiName: String,
    val mythicName: String,
    val baseLifespan: Int,
    val statMultiplier: Double
) {
    TIER_0_MORTAL(
        tierIndex = 0,
        title = "Phàm Trần",
        easternName = "Phàm Nhân / Quyền Cước Chưa Nhập Lưu",
        westernName = "Nông Nô / Lính Giáo Phàm Trần",
        scifiName = "Dân Cư Cyberpunk Chưa Cấy Ghép",
        mythicName = "Tín Đồ Cuồng Tín / Lính Nghĩa Vụ",
        baseLifespan = 80,
        statMultiplier = 1.0
    ),
    TIER_1_SUPERHUMAN_NOVICE(
        tierIndex = 1,
        title = "Siêu Phàm Sơ Nhập (Một Địch Trăm Phàm)",
        easternName = "Luyện Khí Kỳ / Sa Di / Cửu Phẩm Thần / Luyện Bì",
        westernName = "Kỵ Sĩ Tập Sự / Học Đồ Ma Pháp",
        scifiName = "Pilot Cơ Giáp Hạng E-D / Dị Năng Cấp F-E",
        mythicName = "Tu Sĩ Hỗn Mang Sơ Cấp / Lính Giáp Tăng Cường",
        baseLifespan = 120,
        statMultiplier = 2.5
    ),
    TIER_2_TRANSCENDENT_MASTER(
        tierIndex = 2,
        title = "Thoát Tục Trung Cấp (Một Địch Ngàn Quân)",
        easternName = "Trúc Cơ Kỳ / Tỳ Kheo / Bát Phẩm Thần / Tiên Thiên",
        westernName = "Đại Hiệp Sĩ / Ma Pháp Sư Trung Cấp",
        scifiName = "Pilot Cơ Giáp Hạng C-B / Dị Năng Cấp D-C",
        mythicName = "Dị Giáo Tế Tư / Space Marine Trinh Sát",
        baseLifespan = 250,
        statMultiplier = 6.0
    ),
    TIER_3_GRANDMASTER(
        tierIndex = 3,
        title = "Trấn Phái Cao Cấp (San Bằng Chiến Trường)",
        easternName = "Kim Đan - Nguyên Anh / Tu Đà Hoàn / Hoán Huyết / Thất-Lục Phẩm",
        westernName = "Thánh Kỵ Sĩ / Đại Ma Pháp Sư",
        scifiName = "Ace Pilot Hạng A / Dị Năng Cấp B-A",
        mythicName = "Chaos Champion / Terminator / Shoggoth",
        baseLifespan = 800,
        statMultiplier = 15.0
    ),
    TIER_4_DOMAIN_SOVEREIGN(
        tierIndex = 4,
        title = "Cự Đầu Tông Phái (Diệt Thành Phá Quốc)",
        easternName = "Hóa Thần - Luyện Hư / Tư Đà Hàm / Kim Thân / Ngũ-Tứ Phẩm",
        westernName = "Bán Thần / Hiệp Sĩ Rồng / Pháp Thần",
        scifiName = "Chỉ Huy Tuần Dương Hạm S / Dị Năng S",
        mythicName = "Daemon Prince / Chapter Master / Đại Tế Tư Cthulhu",
        baseLifespan = 3000,
        statMultiplier = 40.0
    ),
    TIER_5_APEX_MORTAL(
        tierIndex = 5,
        title = "Đỉnh Phong Phàm Giới (Phi Thăng Giới Hạn)",
        easternName = "Hợp Thể - Đại Thừa / A Na Hàm / Bất Tử Thân / Tam Phẩm",
        westernName = "Bán Thần Đỉnh Phong / Thần Binh Tòa Thánh",
        scifiName = "Titan Pilot SS / Dị Năng Omega",
        mythicName = "Greater Daemon / Primarch / Cổ Thần Avatar",
        baseLifespan = 20000,
        statMultiplier = 100.0
    ),
    TIER_6_ASCENDED_IMMORTAL(
        tierIndex = 6,
        title = "Tiên Nhân / Chân Thần Sơ Giai (Thoát Ly Phàm Tục)",
        easternName = "Chân Tiên - Kim Tiên / A La Hán / Phá Hư Võ Tiên / Nhị Phẩm",
        westernName = "Hạ Vị Thần / Chân Thần Sơ Cấp (Thần Quốc)",
        scifiName = "Thực Thể Thuần Năng Lượng / Văn Minh Cấp II-III",
        mythicName = "Cthulhu Phục Sinh / Thần Linh Sơ Khai",
        baseLifespan = 100000,
        statMultiplier = 300.0
    ),
    TIER_7_GOLDEN_IMMORTAL(
        tierIndex = 7,
        title = "Kim Tiên / Thái Ất / Đại La (Kim Tính Bất Hủ)",
        easternName = "Thái Ất - Đại La Kim Tiên / Thập Địa Bồ Tát / Nhất Phẩm Tứ Ngự",
        westernName = "Thượng Vị Thần / Chủ Thần (Arch-Deity)",
        scifiName = "Văn Minh Cấp IV / Tinh Hệ Chúa Tể (Galactic Overlord)",
        mythicName = "Daemon Primarch Thượng Đỉnh / Nyarlathotep",
        baseLifespan = 10000000,
        statMultiplier = 1000.0
    ),
    TIER_8_COSMIC_HEGEMON(
        tierIndex = 8,
        title = "Thánh Nhân / Hỗn Nguyên Đại La (Bất Hủ Vĩnh Hằng)",
        easternName = "Thánh Nhân / Vô Thượng Phật Đà / Nhục Thân Thành Thánh",
        westernName = "Thần Vương Tối Cao / Sáng Thế Thần (Omni-Deity)",
        scifiName = "Văn Minh Cấp V / Thực Thể Đa Chiều (Multiverse Entity)",
        mythicName = "Azathoth / Yog-Sothoth / Tứ Đại Thần Hỗn Mang",
        baseLifespan = Int.MAX_VALUE, // Vô lượng kiếp
        statMultiplier = 5000.0
    ),
    TIER_8A_SAGE(
        tierIndex = 8,
        title = "Thánh Nhân / Hỗn Nguyên Đại La (Chân Linh Ký Thác Thiên Đạo)",
        easternName = "Thánh Nhân / Vô Thượng Phật Đà / Nhục Thân Thành Thánh / Khổng Thánh",
        westernName = "Thần Vương Tối Cao / Creator Sovereign",
        scifiName = "Văn Minh Cấp V / Multiverse Architect",
        mythicName = "Chân Linh Ký Thác Thiên Đạo / Hỗn Nguyên Cổ Ma",
        baseLifespan = Int.MAX_VALUE,
        statMultiplier = 10000.0
    ),
    TIER_8B_DAO_ANCESTOR(
        tierIndex = 9,
        title = "ĐẠO TỔ / VÔ THƯỢNG KHỞI NGUYÊN (Hợp Đạo Thiên Địa)",
        easternName = "ĐẠO TỔ / VẠN PHẬT CHI CHỦ / CHÍ CAO THẦN TỔ / VÔ THƯỢNG VÕ TỔ / MA TỔ",
        westernName = "Sáng Thế Thần Tối Cao / Omni-Origin",
        scifiName = "Thực Thể Sáng Tạo Đa Vũ Trụ / Văn Minh Vô Hạn",
        mythicName = "Hồng Quân Lão Tổ / Sáng Thế Khởi Nguyên",
        baseLifespan = Int.MAX_VALUE,
        statMultiplier = 50000.0
    );

    fun getRealmName(universeType: UniverseType): String {
        return when (universeType) {
            UniverseType.EASTERN_ANCIENT -> easternName
            UniverseType.WESTERN_ANCIENT -> westernName
            UniverseType.SCIFI_SPACE -> scifiName
            UniverseType.PRIMORDIAL_HONG_HOANG,
            UniverseType.CTHULHU_HORROR,
            UniverseType.WARHAMMER_DARK -> mythicName
        }
    }

    companion object {
        fun fromIndex(index: Int): PowerTier {
            val clamped = index.coerceIn(0, 9)
            return entries.firstOrNull { it.tierIndex == clamped } ?: TIER_0_MORTAL
        }
    }
}
