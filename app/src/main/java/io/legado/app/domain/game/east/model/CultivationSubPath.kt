package io.legado.app.domain.game.east.model

import androidx.compose.runtime.Stable
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

/**
 * Các Chi Nhánh Chuyên Tu & Đại Nghệ Gắn Liền Đại Đạo Thống (Cultivation Sub-Paths).
 *
 * Phân Loại:
 * 1. BINH TU: Kiếm, Đao, Thương, Cung, Côn, Quyền Chưởng.
 * 2. NHÃ TU: Cầm, Kỳ, Thư, Họa.
 * 3. BÁCH NGHỆ: Đan Đạo, Luyện Khí, Trận Pháp, Phù Lục, Ngự Thú, Ngự Thi.
 * 4. LINH CĂN: Kim, Mộc, Thủy, Hỏa, Thổ, Lôi, Phong, Băng.
 *
 * Ràng buộc:
 * - Một số chi nhánh đặc thù bị KHÓA CỨNG (exclusiveBranch) vào Đại Đạo Thống nhất định.
 * - Ví dụ: Ngự Thi (CORPSE_REFINING) CHỈ CÓ Ma Đạo mới được tu luyện an toàn!
 */
@Stable
enum class SubPathCategory(val displayName: String) {
    MARTIAL_WEAPON("Binh Tu (Binh Khí Đạo)"),
    SCHOLAR_ARTS("Nhã Tu (Tứ Đại Nhã Nghệ)"),
    CRAFT_PROFESSION("Bách Nghệ (Tiên Gia Chuyên Tu)"),
    ELEMENTAL_SPIRIT("Linh Căn (Nguyên Tố Tương Sinh)")
}

@Stable
enum class CultivationSubPath(
    val id: String,
    val displayName: String,
    val category: SubPathCategory,
    val description: String,
    val primaryStatBonus: String,
    val exclusiveBranch: EastBranch? = null // Nhánh bị khóa cứng (nếu khác null)
) {
    // ==========================================
    // 1. BINH TU (VŨ KHÍ ĐẠO)
    // ==========================================
    SWORD(
        id = "SWORD",
        displayName = "Kiếm Tu (Nhất Kiếm Phá Vạn Pháp)",
        category = SubPathCategory.MARTIAL_WEAPON,
        description = "Sắc bén vô song, lấy kiếm nhập đạo, tốc độ xuất chiêu cực nhanh, bạo kích chí mạng cao nhất.",
        primaryStatBonus = "+30% Bạo Kích & Sát Thương Xuyên Giáp Kiếm Khí"
    ),
    SABER(
        id = "SABER",
        displayName = "Đao Tu (Bá Đạo Tuyệt Luân)",
        category = SubPathCategory.MARTIAL_WEAPON,
        description = "Bá đạo dũng mãnh, một đao chém đứt sơn hà, sát thương diện rộng và áp chế mục tiêu.",
        primaryStatBonus = "+25% Sát Thương Cơ Bản & Khả Năng Hút Máu Trảm Sát"
    ),
    SPEAR(
        id = "SPEAR",
        displayName = "Thương Tu (Như Long Xuất Hải)",
        category = SubPathCategory.MARTIAL_WEAPON,
        description = "Điểm phá hư không, công thủ toàn diện, cự ly tầm trung áp đảo mọi phòng ngự.",
        primaryStatBonus = "+20% Xuyên Thấu Giáp & Tốc Độ Đánh"
    ),
    BOW(
        id = "BOW",
        displayName = "Cung Tu (Xạ Nhật Thần Tiễn)",
        category = SubPathCategory.MARTIAL_WEAPON,
        description = "Bách bộ xuyên dương, cự ly xa nhất chiến trường, truy kích mục tiêu không lối thoát.",
        primaryStatBonus = "+35% Tầm Đánh & Tỷ Lệ Đánh Trúng Tuyệt Đối"
    ),
    STAFF(
        id = "STAFF",
        displayName = "Côn Tu (Tảo Đãng Bát Hoang)",
        category = SubPathCategory.MARTIAL_WEAPON,
        description = "Trầm trọng uy dũng, một bổng quét sạch vạn yêu, khả năng gây choáng và đánh ngã.",
        primaryStatBonus = "+25% Khống Chế Choáng & Giảm Sát Thương Nhận Vào"
    ),
    UNARMED_FIST(
        id = "UNARMED_FIST",
        displayName = "Quyền Chưởng (Quyền Khuynh Thiên Hạ)",
        category = SubPathCategory.MARTIAL_WEAPON,
        description = "Tay không xé trời, kết hợp hoàn hảo cùng Thể Tu, quyền kình nổ tung nội tạng.",
        primaryStatBonus = "+30% Nội Kình Bạo Phát & Kháng Khống Chế"
    ),

    // ==========================================
    // 2. NHÃ TU (TỨ ĐẠI NHÃ NGHỆ)
    // ==========================================
    ZITHER(
        id = "ZITHER",
        displayName = "Cầm Tu (Thiên Lại Phạn Âm)",
        category = SubPathCategory.SCHOLAR_ARTS,
        description = "Tiếng đàn nhiếp phách, câu thông thiên địa, có thể trị liệu định thần hoặc sát nhân vô hình bằng âm ba.",
        primaryStatBonus = "+25% Thần Thức Niệm Lực & Trị Liệu Khí Huyết"
    ),
    GO_CHESS(
        id = "GO_CHESS",
        displayName = "Kỳ Tu (Bàn Cờ Càn Khôn)",
        category = SubPathCategory.SCHOLAR_ARTS,
        description = "Lấy thiên địa làm bàn cờ, chúng sinh làm quân cờ, tính toán chiến thuật và bố cục trận địa sâu xa.",
        primaryStatBonus = "+20% Tỷ Lệ Né Tránh & Dự Đoán Chiêu Thức Kẻ Thù"
    ),
    CALLIGRAPHY(
        id = "CALLIGRAPHY",
        displayName = "Thư Tu (Mặc Bảo Trấn Tà)",
        category = SubPathCategory.SCHOLAR_ARTS,
        description = "Bút hạ phong lôi, chữ viết hóa rồng phượng, câu thông Hạo Nhiên Chính Khí trấn áp tà ma.",
        primaryStatBonus = "+30% Sát Thương Hạo Nhiên Khí & Phong Ấn Ma Đạo",
        exclusiveBranch = EastBranch.CONFUCIAN_RIGHTEOUS
    ),
    PAINTING(
        id = "PAINTING",
        displayName = "Họa Tu (Họa Địa Vi Lao)",
        category = SubPathCategory.SCHOLAR_ARTS,
        description = "Vẽ cảnh hóa chân thực, nhốt địch trong tranh cuộn, triệu hoán thần thú mặc họa chiến đấu.",
        primaryStatBonus = "+25% Huyễn Cảnh Áo Thuật & Triệu Hoán Vật Trợ Chiến",
        exclusiveBranch = EastBranch.CONFUCIAN_RIGHTEOUS
    ),

    // ==========================================
    // 3. BÁCH NGHỆ (CHUYÊN TU TIÊN GIA)
    // ==========================================
    ALCHEMY(
        id = "ALCHEMY",
        displayName = "Đan Tu (Thần Nông Diệu Đan)",
        category = SubPathCategory.CRAFT_PROFESSION,
        description = "Luyện chế cửu chuyển kim đan, nghịch chuyển sinh tử, tăng tốc độ phá cảnh và thọ nguyên.",
        primaryStatBonus = "+40% Hiệu Suất Đan Dược & Giảm 50% Kháng Thuốc"
    ),
    FORGING(
        id = "FORGING",
        displayName = "Khí Tu (Luyện Khí Đại Sư)",
        category = SubPathCategory.CRAFT_PROFESSION,
        description = "Rèn đúc thần binh pháp bảo, bản mệnh phi kiếm, tôi luyện linh văn cường hóa trang bị.",
        primaryStatBonus = "+30% Hiệu Năng Pháp Bảo & Thêm 1 Ô Bản Mệnh Binh Khí"
    ),
    ARRAY(
        id = "ARRAY",
        displayName = "Trận Tu (Thiên Cơ Đại Trận)",
        category = SubPathCategory.CRAFT_PROFESSION,
        description = "Bày bố trận bàn phong tỏa không gian, tụ tập linh khí cửu châu, lấy yếu thắng mạnh.",
        primaryStatBonus = "+35% Uy Lực Trận Pháp & Giảm 30% Tiêu Hao Khi Lập Trận"
    ),
    TALISMAN(
        id = "TALISMAN",
        displayName = "Phù Tu (Vạn Phù Quy Nhất)",
        category = SubPathCategory.CRAFT_PROFESSION,
        description = "Vẽ bùa chú thông thần, thuấn phát lôi hỏa bùa chú, áp đảo kẻ thù bằng hỏa lực thần tốc.",
        primaryStatBonus = "+40% Tốc Độ Kích Hoạt Phù Chú & Tăng Thời Gian Tác Dụng"
    ),
    BEAST_TAMING(
        id = "BEAST_TAMING",
        displayName = "Ngự Thú (Bách Thú Tiên Tôn)",
        category = SubPathCategory.CRAFT_PROFESSION,
        description = "Ký kết linh khế cùng hồng hoang dị thú, cộng hưởng linh lực cùng chiến sủng xông pha chiến trường.",
        primaryStatBonus = "+30% Thuộc Tính Toàn Diện Cho Linh Thú Xuất Trận"
    ),
    CORPSE_REFINING(
        id = "CORPSE_REFINING",
        displayName = "Ngự Thi (Thi Vương Huyết Tế)",
        category = SubPathCategory.CRAFT_PROFESSION,
        description = "Tế luyện thi khôi đồng giáp, ngâm độc huyết ma, triệu hoán Hạn Bạt thượng cổ hộ thân.",
        primaryStatBonus = "+40% Khí Huyết & Phòng Ngự Cho Thi Khôi Hộ Vệ",
        exclusiveBranch = EastBranch.DEMONIC_BLOOD // KHÓA CỨNG VÀO MA ĐẠO!
    ),

    // ==========================================
    // 4. LINH CĂN NGUYÊN TỐ
    // ==========================================
    ELEMENT_FIRE(
        id = "ELEMENT_FIRE",
        displayName = "Hỏa Linh Căn (Liệt Hỏa Phần Thiên)",
        category = SubPathCategory.ELEMENTAL_SPIRIT,
        description = "Ngọn lửa thuần dương thiêu đốt vạn vật, thiêu hủy phòng ngự và gây sát thương bỏng liên tục.",
        primaryStatBonus = "+25% Sát Thương Hỏa Hệ & Thiêu Đốt 5% Máu Mỗi Lượt"
    ),
    ELEMENT_WATER(
        id = "ELEMENT_WATER",
        displayName = "Thủy Linh Căn (Thượng Thiện Nhược Thủy)",
        category = SubPathCategory.ELEMENTAL_SPIRIT,
        description = "Dịu dàng liên miên nhưng không gì cản nổi, hồi phục sinh lực và hóa giải sát thương bộc phát.",
        primaryStatBonus = "+20% Khả Năng Hồi Phục & Giảm 15% Sát Thương Nhận Vào"
    ),
    ELEMENT_THUNDER(
        id = "ELEMENT_THUNDER",
        displayName = "Lôi Linh Căn (Cửu Tiêu Thần Lôi)",
        category = SubPathCategory.ELEMENTAL_SPIRIT,
        description = "Khí tức cương mãnh nhất thế gian, tốc độ cực nhanh, gây tê liệt và khắc chế ma tà âm hồn.",
        primaryStatBonus = "+35% Bạo Kích Sấm Sét & +50% Sát Thương Lên Tà Tu Ma Đạo"
    ),
    ELEMENT_WIND(
        id = "ELEMENT_WIND",
        displayName = "Phong Linh Căn (Ngự Phong Vô Ngân)",
        category = SubPathCategory.ELEMENTAL_SPIRIT,
        description = "Thân pháp phiêu dật như gió lốc, ra vào chiến trường tự do, tăng tối đa tốc độ né tránh.",
        primaryStatBonus = "+30% Thân Pháp Tốc Độ & +25% Tỷ Lệ Né Chiêu"
    );

    companion object {
        fun fromId(id: String): CultivationSubPath? = entries.find { it.id.equals(id, ignoreCase = true) }
    }
}
