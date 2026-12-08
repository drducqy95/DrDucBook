package io.legado.app.domain.game.east.model

import androidx.compose.runtime.Stable
import io.legado.app.domain.game.core.model.EpochType

/**
 * Các Nhánh Tu Luyện Chính của Thế Giới Đông Phương & Lục Đạo (Chuẩn Hóa 1 + 7 Đại Đạo Thống)
 */
@Stable
enum class EastBranch(
    val id: String,
    val displayName: String,
    val powerSource: String,
    val coreResourceName: String,
    val description: String,
    val primaryCombatBonus: String
) {
    // 0. Phàm Nhân Chưa Nhập Đạo
    UNCOMMITTED(
        id = "UNCOMMITTED",
        displayName = "Phàm Trần Tự Do",
        powerSource = "Thân Thể Huyết Nhục & Trí Tuệ Phàm Nhân",
        coreResourceName = "Thể Lực Phàm Trần",
        description = "Chưa dấn thân vào bất kỳ con đường tu chân nào. Tự do chu du thiên hạ, tìm kiếm kỳ ngộ cơ duyên để mở ra con đường tu hành phù hợp.",
        primaryCombatBonus = "Chưa giác ngộ công pháp"
    ),
    MORTAL_UNCOMMITTED(
        id = "MORTAL_UNCOMMITTED",
        displayName = "Phàm Nhân Sơ Khởi",
        powerSource = "Thân Thể Huyết Nhục & Trí Tuệ Phàm Nhân",
        coreResourceName = "Thể Lực Phàm Trần",
        description = "Huyết nhục phàm thai, vạn sự khởi đầu nan, đợi chờ kỳ ngộ bái nhập đại đạo.",
        primaryCombatBonus = "Chưa giác ngộ công pháp"
    ),

    // 1. Tiên Đạo (Khí Tu)
    IMMORTAL_QI(
        id = "IMMORTAL_QI",
        displayName = "Tiên Đạo (Khí Tu)",
        powerSource = "Linh Khí Trời Đất & Thiên Địa Nhật Nguyệt",
        coreResourceName = "Thiên Địa Linh Khí",
        description = "Thu nạp thiên địa linh khí, luyện đan rèn khí, ngự kiếm phi hành, thần thông diện rộng. Thọ nguyên dài nhất nhưng cực kỳ phụ thuộc nồng độ linh khí.",
        primaryCombatBonus = "+25% Sát thương Pháp Thuật & Thần Thông Diện Rộng"
    ),

    // 2. Võ Đạo / Thể Tu
    MARTIAL_BODY(
        id = "MARTIAL_BODY",
        displayName = "Võ Đạo (Thể Tu)",
        powerSource = "Huyết Khí Thao Thiết & Tôi Luyện Cân Cốt",
        coreResourceName = "Khí Huyết Tinh Hoa",
        description = "Nung nấu khí huyết như lò lửa thần, gân cốt như thép nguội, quyền đả nứt núi. Tuyệt đối không cần linh khí trời đất, miễn nhiễm với thời kỳ Mạt Pháp.",
        primaryCombatBonus = "+35% Sát thương Cận Chiến & Giảm 30% Sát thương Vật Lý"
    ),
    PRIMAL_BODY(
        id = "PRIMAL_BODY",
        displayName = "Hoang Cổ Thể Tu",
        powerSource = "Huyết Khí Lò Lửa & Cổ Thần Cốt Tủy",
        coreResourceName = "Khí Huyết Tinh Hoa",
        description = "Lấy thân thể làm pháp bảo, lôi hỏa thối thể, tích huyết trùng sinh, nhục thân thành thánh áp đảo vạn pháp.",
        primaryCombatBonus = "+40% Sát thương Cận Chiến, Phá Khiên Pháp Thuật & Miễn Nhiễm Mạt Pháp"
    ),

    // 3. Thần Đạo (Hương Hỏa)
    DIVINE_INCENSE(
        id = "DIVINE_INCENSE",
        displayName = "Thần Đạo (Hương Hỏa Tu)",
        powerSource = "Hương Hỏa Phụng Tự & Công Đức Đức Tin",
        coreResourceName = "Hương Hỏa Tín Ngưỡng",
        description = "Được nhân gian phụng thờ, cai quản non sông bờ cõi, lập thần quốc trong miếu mạo. Bất tử trong lãnh địa bản hạt, ban phúc trừ tai ách cho lê dân.",
        primaryCombatBonus = "+30% Phòng Ngự Thần Quốc & Hồi Phục Khi Có Tín Chúng"
    ),
    DIVINE_FAITH(
        id = "DIVINE_FAITH",
        displayName = "Thần Đạo Hương Hỏa",
        powerSource = "Hương Hỏa Phụng Tự & Phong Thần Sắc Chiếu",
        coreResourceName = "Hương Hỏa Tín Ngưỡng",
        description = "Chưởng quản cương vực non sông, phân định Cửu Phẩm Thần Chức, thụ lý sớ nguyện hiển linh, bất tử trong Thần Vực.",
        primaryCombatBonus = "+80% Chiến Lực & Bất Tử Khi Ở Trong Thần Vực Bản Hạt"
    ),

    // 4. Nho Đạo (Hạo Nhiên)
    CONFUCIAN(
        id = "CONFUCIAN",
        displayName = "Nho Đạo (Hạo Nhiên Khí)",
        powerSource = "Thi Thư Lễ Nhạc & Hạo Nhiên Chính Khí",
        coreResourceName = "Hạo Nhiên Chính Khí",
        description = "Nuôi dưỡng một bầu hạo nhiên chính khí trong lồng ngực. Xuất khẩu thành thơ, khẩu tru bút phạt, áp chế tà túy ma đạo, định quốc an bang.",
        primaryCombatBonus = "+40% Sát thương Khắc Tà & Giảm 50% Nguy Cơ Tâm Ma"
    ),
    CONFUCIAN_RIGHTEOUS(
        id = "CONFUCIAN_RIGHTEOUS",
        displayName = "Nho Đạo Hạo Nhiên",
        powerSource = "Văn Khí Thi Phú & Hạo Nhiên Chính Khí",
        coreResourceName = "Hạo Nhiên Chính Khí",
        description = "Đọc vạn cuốn sách, đi vạn dặm đường. Khẩu tru bút phạt, họa quyển sơn hà, chính khí trấn tà áp chế ma đạo.",
        primaryCombatBonus = "+50% Sát thương Lên Ma Đạo & Khóa Ma Thuật 2 Lượt"
    ),

    // 5. Phật Đạo (Công Đức & Bồ Đề)
    BUDDHIST(
        id = "BUDDHIST",
        displayName = "Phật Đạo (Thiền & Kim Cang)",
        powerSource = "Bồ Đề Đạo Tâm & Nguyện Lực Chúng Sinh",
        coreResourceName = "Bồ Đề Công Đức",
        description = "Đúc thành Kim Cang Bất Hoại Thể, khai mở Lục Thần Thông. Từ bi hỷ xả, siêu độ oan hồn, khắc chế tuyệt đối tâm ma và huyết sát.",
        primaryCombatBonus = "+45% Phòng Ngự Kim Cang, Miễn Nhiễm Hoàn Toàn Tâm Ma"
    ),
    BUDDHIST_MERIT(
        id = "BUDDHIST_MERIT",
        displayName = "Phật Đạo Kim Cương",
        powerSource = "Bồ Đề Đạo Tâm, Công Đức & Đại Hoằng Nguyện",
        coreResourceName = "Bồ Đề Công Đức",
        description = "Đốn ngộ Thánh Quả Tứ Diệu Đế, Kim Cang Bất Hoại, siêu độ oan hồn dứt sạch lậu hoặc, phổ độ chúng sinh.",
        primaryCombatBonus = "+60% Sát Thương Chuẩn (True DMG) Khắc Chế Oán Linh & Miễn Nhiễm Tâm Ma"
    ),

    // 6. Ma Đạo (Huyết Sát / Thiên Ma)
    ASURA_SLAUGHTER(
        id = "ASURA_SLAUGHTER",
        displayName = "Sát Đạo Tu La",
        powerSource = "Chiến Ý Cuồng Nộ & Huyết Sát Chiến Trường",
        coreResourceName = "Huyết Sát Ma Khí",
        description = "Lấy sát ngăn sát, sinh ra từ tro tàn chiến trận. Sát khí ngập trời, chém rách hư không, cuồng chiến bất bại.",
        primaryCombatBonus = "+50% Sát thương Huyết Sát & Hút Máu Khi Trảm Sát"
    ),
    DEMONIC_BLOOD(
        id = "DEMONIC_BLOOD",
        displayName = "Ma Đạo Huyết Tu",
        powerSource = "Huyết Trì Thôn Phệ, Ma Diễm & Vạn Hồn Sát Khí",
        coreResourceName = "Huyết Sát Ma Khí",
        description = "Tốc độ tu luyện bộc phát cực nhanh gấp 3 lần, luyện hồn ngự thi, nhưng phải gánh chịu Cửu U Ma Kiếp và Nghiệp Hỏa.",
        primaryCombatBonus = "+60% Sát thương Bạo Kích, +25% Hút Máu & Ô Uế Pháp Bảo Tiên Gia"
    ),

    // 7. Yêu Đạo (Huyết Mạch Thần Thú)
    MONSTER_DAO(
        id = "MONSTER_DAO",
        displayName = "Yêu Tu (Huyết Mạch Thao Thiết)",
        powerSource = "Nhật Nguyệt Tinh Hoa & Huyết Khí Tổ Tiên",
        coreResourceName = "Tổ Huyết Tinh Nguyên",
        description = "Dành cho sinh linh Súc Sinh Đạo. Luyện hóa hoành cốt, thức tỉnh Thiên Phú Thần Thông bẩm sinh, thuế biến tổ mạch thần thú xé rách trời đất.",
        primaryCombatBonus = "+40% Thể Lực & Kích Hoạt Thiên Phú Thần Thông Chủng Tộc"
    ),
    MONSTER_BLOODLINE(
        id = "MONSTER_BLOODLINE",
        displayName = "Yêu Đạo Huyết Mạch",
        powerSource = "Nhật Nguyệt Tinh Túy & Huyết Mạch Viễn Cổ Thần Thú",
        coreResourceName = "Tổ Huyết Tinh Nguyên",
        description = "Luyện hóa hoành cốt, ngưng kết nội đan, vượt lôi kiếp hóa hình, thức tỉnh chân thân Thần Thú vạn trượng.",
        primaryCombatBonus = "+50% Thể Lực Tối Đa & Hóa Thân Chân Thần Thú Thái Cổ"
    ),

    // Các Nhánh Đặc Thù Khác (Lục Đạo U Minh / Kiếm Tu)
    SWORD_DAO(
        id = "SWORD_DAO",
        displayName = "Kiếm Đạo (Thuần Kiếm Tu)",
        powerSource = "Bản Mệnh Kiếm Thai & Kiếm Ý Vô Song",
        coreResourceName = "Vô Song Kiếm Ý",
        description = "Một kiếm phá vạn pháp. Đời này chỉ tu một thanh kiếm, sát phạt đệ nhất chư thiên. Sát thương đơn mục tiêu cực hạn nhưng thọ nguyên hao tổn.",
        primaryCombatBonus = "+60% Sát thương Bạo Kích Đơn Mục Tiêu & Xuyên Thấu Hộ Thể"
    ),
    GHOST_DEVOUR(
        id = "GHOST_DEVOUR",
        displayName = "Quỷ Đạo (Thôn Phệ)",
        powerSource = "Cửu U Âm Khí & Oán Hồn Vong Linh",
        coreResourceName = "Cửu U Âm Khí",
        description = "Ngạ Quỷ tu luyện. Thôn phệ âm khí và hồn phách để giải tỏa cơn đói khát, luyện thành Vạn Quỷ Khiên và U Minh Thần Thông.",
        primaryCombatBonus = "Kháng 50% Sát thương Vật Lý & Di Chuyển Xuyên Địa Hình"
    ),
    NETHER_CULTIVATION(
        id = "NETHER_CULTIVATION",
        displayName = "Minh Đạo (U Hồn Khổ Tu)",
        powerSource = "Nghiệt Hỏa Địa Ngục & U Minh Chân Hỏa",
        coreResourceName = "U Minh Chân Hỏa",
        description = "U Hồn Địa Ngục rèn giũa chân linh trong hỏa hàn ngục, tiêu trừ nghiệp chướng, tôi luyện linh hồn thành Minh Vương Chân Thể bất diệt.",
        primaryCombatBonus = "Miễn Nhiễm 100% Đòn Đánh Vật Lý, Sát Thương Đánh Thẳng Hồn Phách"
    );

    /**
     * Chuẩn hóa về 1 + 7 Đại Đạo Thống Cốt Lõi
     */
    fun canonical(): EastBranch {
        return when (this) {
            UNCOMMITTED, MORTAL_UNCOMMITTED -> MORTAL_UNCOMMITTED
            IMMORTAL_QI, SWORD_DAO -> IMMORTAL_QI
            BUDDHIST, BUDDHIST_MERIT -> BUDDHIST_MERIT
            DIVINE_INCENSE, DIVINE_FAITH -> DIVINE_FAITH
            MARTIAL_BODY, PRIMAL_BODY -> PRIMAL_BODY
            ASURA_SLAUGHTER, DEMONIC_BLOOD, GHOST_DEVOUR, NETHER_CULTIVATION -> DEMONIC_BLOOD
            CONFUCIAN, CONFUCIAN_RIGHTEOUS -> CONFUCIAN_RIGHTEOUS
            MONSTER_DAO, MONSTER_BLOODLINE -> MONSTER_BLOODLINE
        }
    }

    /**
     * Tốc độ tu luyện thực tế phụ thuộc vào Kỷ Nguyên (Epoch)
     */
    fun getEffectiveCultivationRate(epoch: EpochType): Float {
        return when (this.canonical()) {
            MORTAL_UNCOMMITTED -> 1.0f
            IMMORTAL_QI -> when (epoch) {
                EpochType.QI_DROUGHT -> 0.30f
                EpochType.MANA_SURGE -> 2.20f
                EpochType.COSMIC_EMP -> 1.00f
                EpochType.NORMAL_BALANCE -> 1.00f
            }
            PRIMAL_BODY -> when (epoch) {
                EpochType.QI_DROUGHT -> 1.15f
                EpochType.MANA_SURGE -> 1.00f
                EpochType.COSMIC_EMP -> 1.10f
                EpochType.NORMAL_BALANCE -> 1.00f
            }
            DIVINE_FAITH -> when (epoch) {
                EpochType.QI_DROUGHT -> 0.90f
                EpochType.MANA_SURGE -> 1.10f
                EpochType.COSMIC_EMP -> 1.00f
                EpochType.NORMAL_BALANCE -> 1.00f
            }
            CONFUCIAN_RIGHTEOUS -> when (epoch) {
                EpochType.QI_DROUGHT -> 1.10f
                EpochType.MANA_SURGE -> 1.00f
                EpochType.COSMIC_EMP -> 1.05f
                EpochType.NORMAL_BALANCE -> 1.00f
            }
            BUDDHIST_MERIT -> 1.00f
            DEMONIC_BLOOD -> when (epoch) {
                EpochType.QI_DROUGHT -> 1.20f
                EpochType.MANA_SURGE -> 1.10f
                EpochType.COSMIC_EMP -> 1.00f
                EpochType.NORMAL_BALANCE -> 1.00f
            }
            MONSTER_BLOODLINE -> when (epoch) {
                EpochType.QI_DROUGHT -> 0.70f
                EpochType.MANA_SURGE -> 1.50f
                EpochType.COSMIC_EMP -> 1.00f
                EpochType.NORMAL_BALANCE -> 1.00f
            }
            else -> 1.00f
        }
    }
}
