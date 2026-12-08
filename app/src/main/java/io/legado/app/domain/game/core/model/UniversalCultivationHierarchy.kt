package io.legado.app.domain.game.core.model

import androidx.compose.runtime.Stable
import io.legado.app.domain.game.east.model.EastBranch

/**
 * Bản đồ Cảnh giới Quy chiếu Đối chiếu Bất Đối Xứng Giữa 7 Đại Đạo Thống
 * Tiên Đạo 14 bậc làm trục chuẩn (Baseline)
 */
@Stable
data class UniversalRealmMapping(
    val tier: PowerTier,
    val immortalQiRealm: String,      // Tiên Đạo (14 bậc)
    val buddhistMeritRealm: String,   // Phật Đạo (9 bậc)
    val divineFaithRealm: String,     // Thần Đạo (9 bậc)
    val primalBodyRealm: String,      // Thể Tu / Võ Đạo (9 bậc)
    val demonicBloodRealm: String,    // Ma Đạo (9 bậc)
    val confucianRighteousRealm: String, // Nho Đạo (9 bậc)
    val monsterBloodlineRealm: String,   // Yêu Đạo (9 bậc)
    val baseLifespanYears: Int,
    val powerRange: LongRange,
    val description: String
)

object UniversalCultivationHierarchy {

    val HIERARCHY: List<UniversalRealmMapping> = listOf(
        // Tier 0: Phàm Nhân
        UniversalRealmMapping(
            tier = PowerTier.TIER_0_MORTAL,
            immortalQiRealm = "Phàm Nhân Tự Do",
            buddhistMeritRealm = "Thiện Tín Phàm Trần",
            divineFaithRealm = "Tín Đồ Cúng Dâng",
            primalBodyRealm = "Phàm Thai Quyền Cước",
            demonicBloodRealm = "Nhiễm Ma Phàm Nhân",
            confucianRighteousRealm = "Thư Đồng / Mông Học",
            monsterBloodlineRealm = "Dã Thú Chưa Khai Trí",
            baseLifespanYears = 80,
            powerRange = 50L..150L,
            description = "Chưa dấn thân vào con đường tu chân, thân mang huyết nhục phàm thai."
        ),
        // Tier 1: Nhập Môn Sơ Giai
        UniversalRealmMapping(
            tier = PowerTier.TIER_1_SUPERHUMAN_NOVICE,
            immortalQiRealm = "Luyện Khí Kỳ",
            buddhistMeritRealm = "Sa Di Nhập Môn (Thụ Thập Giới)",
            divineFaithRealm = "Cửu Phẩm Thần (Thổ Địa / Du Thần)",
            primalBodyRealm = "Luyện Bì Đoán Cốt (Khí Huyết Như Hồng)",
            demonicBloodRealm = "Ma Đồ Khai Mạch (Luyện Sát Nhập Cốt)",
            confucianRighteousRealm = "Đồng Sinh / Tú Tài (Bút Lạc Kinh Phong)",
            monsterBloodlineRealm = "Khai Trí Hoành Cốt (Luyện Họng Nói Tiếng Người)",
            baseLifespanYears = 120,
            powerRange = 500L..2_000L,
            description = "Dẫn khí/công đức/khí huyết nhập thể, phân biệt thanh trọc, trừ tà sơ nhập."
        ),
        // Tier 2: Thoát Tục Trung Giai
        UniversalRealmMapping(
            tier = PowerTier.TIER_2_TRANSCENDENT_MASTER,
            immortalQiRealm = "Trúc Cơ Kỳ",
            buddhistMeritRealm = "Đắc Đạo Tỳ Kheo (Bồ Đề Tâm Ấn)",
            divineFaithRealm = "Bát Phẩm Thần (Hương Xã Thần / Hà Thần)",
            primalBodyRealm = "Tiên Thiên Tông Sư (Ngoại Cương Hộ Thể)",
            demonicBloodRealm = "Ma Binh Hóa Sát (Ngưng Ma Diễm)",
            confucianRighteousRealm = "Cử Nhân Triều Đình (Khẩu Xuất Chương Nhạc)",
            monsterBloodlineRealm = "Thông Linh Đại Yêu (Thiên Phú Thần Thông Sơ Khai)",
            baseLifespanYears = 250,
            powerRange = 5_000L..15_000L,
            description = "Đúc thành đạo đài vững chắc, chân khí ngoại phóng, ngự phong phi hành ngàn dặm."
        ),
        // Tier 3: Cao Giai Trấn Phái (Kim Đan - Nguyên Anh bao quát)
        UniversalRealmMapping(
            tier = PowerTier.TIER_3_GRANDMASTER,
            immortalQiRealm = "Kết Đan / Kim Đan & Nguyên Anh Kỳ",
            buddhistMeritRealm = "Tu Đà Hoàn (Sơ Quả Nhập Lưu - Đoạn Tam Kiết Sử)",
            divineFaithRealm = "Thất Phẩm & Lục Phẩm (Thành Hoàng Huyện/Phủ)",
            primalBodyRealm = "Hoán Huyết Tông Sư (Tủy Sinh Kim Quang, Long Tượng)",
            demonicBloodRealm = "Huyết Đan / Ngưng Ma Cảnh (Luyện Vạn Hồn Phiên)",
            confucianRighteousRealm = "Tiến Sĩ / Hàn Lâm (Văn Khí Hóa Đỉnh Trấn Tà)",
            monsterBloodlineRealm = "Yêu Đan Cảnh (Nội Đan Bất Hoại, Thống Lĩnh Sơn Lâm)",
            baseLifespanYears = 800,
            powerRange = 30_000L..120_000L,
            description = "Thần thức xuất khiếu, một viên kim đan định sinh tử, diệt thành phá quân."
        ),
        // Tier 4: Cự Đầu Đỉnh Phong (Hóa Thần - Luyện Hư bao quát)
        UniversalRealmMapping(
            tier = PowerTier.TIER_4_DOMAIN_SOVEREIGN,
            immortalQiRealm = "Hóa Thần & Luyện Hư Kỳ",
            buddhistMeritRealm = "Tư Đà Hàm (Nhị Quả Nhất Lai - Pháp Thân Thông Thiên)",
            divineFaithRealm = "Ngũ Phẩm & Tứ Phẩm (Châu Thành Hoàng / Đại Sơn Thần)",
            primalBodyRealm = "Kim Thân Bất Hoại (Huyền Thiết Cự Bá, Toái Không)",
            demonicBloodRealm = "Thiên Ma Pháp Thân (Vô Hình Vô Tướng, Đoạt Xá)",
            confucianRighteousRealm = "Đại Nho Trấn Quốc (Khẩu Tru Bút Phạt Vạn Dặm)",
            monsterBloodlineRealm = "Hóa Hình Yêu Vương (Lột Xác Hình Người, Yêu Vân Che Trời)",
            baseLifespanYears = 3000,
            powerRange = 250_000L..1_000_000L,
            description = "Lĩnh ngộ quy tắc thiên địa, mượn đại thế càn khôn, dậm chân nứt toác ngàn dặm sơn hà."
        ),
        // Tier 5: Đỉnh Phong Phàm Giới (Hợp Thể - Đại Thừa / Độ Kiếp)
        UniversalRealmMapping(
            tier = PowerTier.TIER_5_APEX_MORTAL,
            immortalQiRealm = "Hợp Thể & Đại Thừa / Độ Kiếp Kỳ",
            buddhistMeritRealm = "A Na Hàm (Tam Quả Bất Lai - Đoạn Ngũ Hạ Phần)",
            divineFaithRealm = "Tam Phẩm Thần Quân (Tứ Hải Long Vương / Ngũ Nhạc Sơn Chủ)",
            primalBodyRealm = "Bất Tử Chi Thân (Tích Huyết Trùng Sinh, Huyết Khí Liệt Nhật)",
            demonicBloodRealm = "Vạn Kiếp Ma Hoàng (Ma Thổ Vạn Dặm, Chưởng Ma Vực)",
            confucianRighteousRealm = "Bán Thánh Viện Trưởng (Tam Bất Hủ: Lập Đức, Lập Công, Lập Ngôn)",
            monsterBloodlineRealm = "Thái Cổ Thiên Yêu (Huyết Mạch Tổ Tiên 80%, Thân Cao Ngàn Trượng)",
            baseLifespanYears = 20000,
            powerRange = 2_500_000L..10_000_000L,
            description = "Đỉnh cao tuyệt đối của phàm giới, chuẩn bị đón nhận Cửu Cửu Thiên Kiếp phi thăng."
        ),
        // Tier 6: Tiên Nhân / Chân Thần Bất Tử (Chân Tiên - Kim Tiên)
        UniversalRealmMapping(
            tier = PowerTier.TIER_6_ASCENDED_IMMORTAL,
            immortalQiRealm = "Chân Tiên & Kim Tiên Cảnh (Kim Tính Bất Hủ)",
            buddhistMeritRealm = "A La Hán (Tứ Quả Vô Sinh - Kim Thân Lục Thông)",
            divineFaithRealm = "Nhị Phẩm Chân Thần (Đông Nhạc Đại Đế / Phong Đô / Lôi Bộ Tôn)",
            primalBodyRealm = "Phá Hư Võ Tiên (Thể Phách Động Thiên, Đấm Vỡ Tiên Môn)",
            demonicBloodRealm = "Cửu U Chân Ma (Hắc Ám Ma Vương, Tiên Giới Ma Diễm)",
            confucianRighteousRealm = "Văn Thánh Xuất Thế (Ngòi Bút Định Sơn Hà, Văn Đạo Tiên Khí)",
            monsterBloodlineRealm = "Chân Linh Yêu Tiên (Bất Tử Yêu Thể, Phi Thăng Yêu Giới)",
            baseLifespanYears = 500000,
            powerRange = 25_000_000L..100_000_000L,
            description = "Vượt thiên kiếp đúc thành tiên thể bất hoại, thọ cùng nhật nguyệt tiên giới."
        ),
        // Tier 7: Siêu Thoát Tam Giới (Thái Ất - Đại La Kim Tiên)
        UniversalRealmMapping(
            tier = PowerTier.TIER_7_GOLDEN_IMMORTAL,
            immortalQiRealm = "Thái Ất Kim Tiên & Đại La Kim Tiên Cảnh",
            buddhistMeritRealm = "Thập Địa Bồ Tát (Thiên Thủ Thiên Nhãn, Độ Vô Lượng Chúng)",
            divineFaithRealm = "Nhất Phẩm Thần Tôn (Tứ Ngự Thiên Đình, Ngọc Hoàng / Tử Vi)",
            primalBodyRealm = "Thái Cổ Thần Ma Thể (Tay Nâng Tinh Hà, Chân Đạp Nhật Nguyệt)",
            demonicBloodRealm = "Đại La Ma Tôn (Thao Túng Dục Vọng Vạn Giới, Vạn Ác Chi Sơ)",
            confucianRighteousRealm = "Khai Sơn Á Thánh (Khai Tông Lập Thuyết, Văn Vận Trường Tồn)",
            monsterBloodlineRealm = "Viễn Cổ Thần Thú (Chân Long, Thiên Phượng, Côn Bằng Viên Mãn)",
            baseLifespanYears = Int.MAX_VALUE,
            powerRange = 250_000_000L..1_000_000_000L,
            description = "Nhảy ra khỏi tam giới, không ở trong ngũ hành, siêu thoát dòng sông thời gian trường hà."
        ),
        // Tier 8A: Thánh Nhân Tối Cao (Hỗn Nguyên Đại La)
        UniversalRealmMapping(
            tier = PowerTier.TIER_8A_SAGE,
            immortalQiRealm = "Thánh Nhân (Hỗn Nguyên Đại La Kim Tiên)",
            buddhistMeritRealm = "Vô Thượng Phật Đà (Như Lai Viên Mãn, Tam Thân Hiển Hóa)",
            divineFaithRealm = "Tiên Thiên Cổ Thần (Bàn Cổ Thần Duệ, Chúc Cửu Âm)",
            primalBodyRealm = "Nhục Thân Thành Thánh (Lực Chứng Đạo Quả, Vạn Kiếp Bất Diệt)",
            demonicBloodRealm = "Nguyên Thủy Ma Thánh (Hỗn Độn Ma Thần, Tà Niệm Bất Hoại)",
            confucianRighteousRealm = "Chí Thánh Tiên Sư (Khổng Thánh, Vạn Thế Sư Biểu)",
            monsterBloodlineRealm = "Hỗn Độn Yêu Thánh (Đông Hoàng Thái Nhất, Đế Tuấn)",
            baseLifespanYears = Int.MAX_VALUE,
            powerRange = 5_000_000_000L..25_000_000_000L,
            description = "Chân linh ký thác thiên đạo, vạn kiếp bất ma, mở ra đại thiên thế giới càn khôn."
        ),
        // Tier 8B: ĐẠO TỔ VÔ THƯỢNG (Hợp Đạo Khởi Nguyên)
        UniversalRealmMapping(
            tier = PowerTier.TIER_8B_DAO_ANCESTOR,
            immortalQiRealm = "ĐẠO TỔ (Hợp Đạo Thiên Địa, Vô Thượng Chi Cảnh)",
            buddhistMeritRealm = "VẠN PHẬT CHI CHỦ (Tỳ Lô Giá Na Khởi Nguyên)",
            divineFaithRealm = "CHÍ CAO THẦN TỔ (Ý Chí Vũ Trụ Tối Cao)",
            primalBodyRealm = "VÔ THƯỢNG VÕ TỔ (Bàn Cổ Khai Thiên, Lực Lượng Khởi Nguyên)",
            demonicBloodRealm = "VÔ THƯỢNG MA TỔ (La Hầu Khởi Nguyên, Diệt Thế Chi Đạo)",
            confucianRighteousRealm = "VĂN ĐẠO THỦY TỔ (Thương Hiệt Khởi Tự, Trí Tuệ Vạn Cõi)",
            monsterBloodlineRealm = "YÊU ĐẠO THỦY TỔ (Nữ Oa Tạo Hóa Chi Tổ)",
            baseLifespanYears = Int.MAX_VALUE,
            powerRange = 100_000_000_000L..Long.MAX_VALUE,
            description = "Sáng tạo và chi phối toàn bộ quy tắc vũ trụ, vạn đạo triều tông, vô thủy vô chung."
        )
    )

    fun getMappingForTier(tier: PowerTier): UniversalRealmMapping {
        return HIERARCHY.firstOrNull { it.tier == tier } ?: HIERARCHY.first()
    }

    fun getRealmNameForBranch(branch: EastBranch, tier: PowerTier): String {
        val mapping = getMappingForTier(tier)
        return when (branch.canonical()) {
            EastBranch.MORTAL_UNCOMMITTED -> mapping.immortalQiRealm
            EastBranch.IMMORTAL_QI -> mapping.immortalQiRealm
            EastBranch.BUDDHIST_MERIT -> mapping.buddhistMeritRealm
            EastBranch.DIVINE_FAITH -> mapping.divineFaithRealm
            EastBranch.PRIMAL_BODY -> mapping.primalBodyRealm
            EastBranch.DEMONIC_BLOOD -> mapping.demonicBloodRealm
            EastBranch.CONFUCIAN_RIGHTEOUS -> mapping.confucianRighteousRealm
            EastBranch.MONSTER_BLOODLINE -> mapping.monsterBloodlineRealm
            else -> mapping.immortalQiRealm
        }
    }
}
