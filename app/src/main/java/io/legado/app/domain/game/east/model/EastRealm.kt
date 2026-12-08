package io.legado.app.domain.game.east.model

import androidx.compose.runtime.Stable
import io.legado.app.domain.game.core.model.PowerTier

/**
 * Cảnh Giới Chi Tiết của Các Phân Nhánh Đông Phương Cổ Đại & Lục Đạo (Đến Cấp Độ Đạo Tổ)
 */
@Stable
data class EastRealm(
    val branch: EastBranch,
    val powerTier: PowerTier,
    val realmName: String,
    val subLevelCount: Int,
    val baseLifespan: Int,
    val breakthroughExpRequired: Long,
    val realmDescription: String
) {
    companion object {
        // --- 0. PHÀM NHÂN TỰ DO ---
        val MORTAL = EastRealm(
            branch = EastBranch.MORTAL_UNCOMMITTED,
            powerTier = PowerTier.TIER_0_MORTAL,
            realmName = "Phàm Nhân Tự Do",
            subLevelCount = 1,
            baseLifespan = 80,
            breakthroughExpRequired = 300L,
            realmDescription = "Chưa dấn thân vào con đường tu chân, thân mang huyết nhục phàm thai, đợi chờ cơ duyên mở lối."
        )

        // ==========================================
        // 1. TIÊN ĐẠO (Khí Tu) - 14 CẢNH GIỚI CHUẨN MỰC
        // ==========================================
        val QI_LUYEN_KHI = EastRealm(
            branch = EastBranch.IMMORTAL_QI,
            powerTier = PowerTier.TIER_1_SUPERHUMAN_NOVICE,
            realmName = "Luyện Khí Kỳ",
            subLevelCount = 9,
            baseLifespan = 120,
            breakthroughExpRequired = 1000L,
            realmDescription = "Khai mở đan điền, dẫn khí nhập thể, phân biệt thanh trọc, điều khiển phi kiếm sơ nhập."
        )

        val QI_TRUC_CO = EastRealm(
            branch = EastBranch.IMMORTAL_QI,
            powerTier = PowerTier.TIER_2_TRANSCENDENT_MASTER,
            realmName = "Trúc Cơ Kỳ",
            subLevelCount = 4,
            baseLifespan = 250,
            breakthroughExpRequired = 8000L,
            realmDescription = "Linh khí hóa lỏng đúc thành đạo đài vững chắc, ngự phong phi hành ngàn dặm."
        )

        val QI_KIM_DAN = EastRealm(
            branch = EastBranch.IMMORTAL_QI,
            powerTier = PowerTier.TIER_3_GRANDMASTER,
            realmName = "Kết Đan / Kim Đan Kỳ",
            subLevelCount = 9,
            baseLifespan = 500,
            breakthroughExpRequired = 80000L,
            realmDescription = "Đạo đài cô đọng thành Kim Đan bất hoại, đan khí hộ thể, một viên kim đan định sinh tử."
        )

        val QI_NGUYEN_ANH = EastRealm(
            branch = EastBranch.IMMORTAL_QI,
            powerTier = PowerTier.TIER_3_GRANDMASTER,
            realmName = "Nguyên Anh Kỳ",
            subLevelCount = 4,
            baseLifespan = 1200,
            breakthroughExpRequired = 500000L,
            realmDescription = "Phá đan hóa anh, thần thức xuất khiếu ngao du thái hư, dù nhục thân hủy diệt vẫn đoạt xá trường tồn."
        )

        val QI_HOA_THAN = EastRealm(
            branch = EastBranch.IMMORTAL_QI,
            powerTier = PowerTier.TIER_4_DOMAIN_SOVEREIGN,
            realmName = "Hóa Thần Kỳ",
            subLevelCount = 4,
            baseLifespan = 3000,
            breakthroughExpRequired = 2500000L,
            realmDescription = "Thần thông hóa cảnh, lĩnh ngộ một tia quy tắc thiên địa, dậm chân nứt toác ngàn dặm sơn hà."
        )

        val QI_LUYEN_HU = EastRealm(
            branch = EastBranch.IMMORTAL_QI,
            powerTier = PowerTier.TIER_4_DOMAIN_SOVEREIGN,
            realmName = "Luyện Hư Kỳ",
            subLevelCount = 4,
            baseLifespan = 6000,
            breakthroughExpRequired = 8000000L,
            realmDescription = "Thân hóa hư vô, mượn cớ đại thế càn khôn, câu thông pháp tắc thiên địa không gì cản nổi."
        )

        val QI_HOP_THE = EastRealm(
            branch = EastBranch.IMMORTAL_QI,
            powerTier = PowerTier.TIER_5_APEX_MORTAL,
            realmName = "Hợp Thể Kỳ",
            subLevelCount = 4,
            baseLifespan = 15000,
            breakthroughExpRequired = 25000000L,
            realmDescription = "Nguyên Anh cùng thể xác hợp nhất viên mãn, ngưng tụ tiểu thế giới chi lực trong đan điền."
        )

        val QI_DAI_THUA = EastRealm(
            branch = EastBranch.IMMORTAL_QI,
            powerTier = PowerTier.TIER_5_APEX_MORTAL,
            realmName = "Đại Thừa / Độ Kiếp Kỳ",
            subLevelCount = 3,
            baseLifespan = 30000,
            breakthroughExpRequired = 80000000L,
            realmDescription = "Đỉnh phong phàm giới, chuẩn bị nghênh đón Cửu Cửu Thiên Kiếp phi thăng Tiên Giới."
        )

        val QI_CHAN_TIEN = EastRealm(
            branch = EastBranch.IMMORTAL_QI,
            powerTier = PowerTier.TIER_6_ASCENDED_IMMORTAL,
            realmName = "Độ Kiếp Chân Tiên",
            subLevelCount = 3,
            baseLifespan = 100000,
            breakthroughExpRequired = 250000000L,
            realmDescription = "Lột xác thành Tiên nhân bất tử, chân linh ngưng tụ vĩnh hằng, thể nội tiên khí cuộn trào."
        )

        val QI_KIM_TIEN = EastRealm(
            branch = EastBranch.IMMORTAL_QI,
            powerTier = PowerTier.TIER_6_ASCENDED_IMMORTAL,
            realmName = "Kim Tiên Cảnh",
            subLevelCount = 3,
            baseLifespan = 1000000,
            breakthroughExpRequired = 800000000L,
            realmDescription = "Đúc thành Kim Tính Bất Hủ, vạn kiếp bất ma, bất tử trong vũ trụ phàm trần."
        )

        val QI_THAI_AT = EastRealm(
            branch = EastBranch.IMMORTAL_QI,
            powerTier = PowerTier.TIER_7_GOLDEN_IMMORTAL,
            realmName = "Thái Ất Kim Tiên",
            subLevelCount = 3,
            baseLifespan = Int.MAX_VALUE,
            breakthroughExpRequired = 3000000000L,
            realmDescription = "Nhảy ra khỏi ngũ hành, chưởng khống quy tắc hoàn chỉnh, tự do chu du chư thiên tinh tú."
        )

        val QI_DAI_LA = EastRealm(
            branch = EastBranch.IMMORTAL_QI,
            powerTier = PowerTier.TIER_7_GOLDEN_IMMORTAL,
            realmName = "Đại La Kim Tiên",
            subLevelCount = 3,
            baseLifespan = Int.MAX_VALUE,
            breakthroughExpRequired = 10000000000L,
            realmDescription = "Nhảy ra khỏi tam giới, siêu thoát khỏi dòng sông thời gian trường hà, ngắm nhìn vạn kiếp luân hồi."
        )

        val QI_THANH_NHAN = EastRealm(
            branch = EastBranch.IMMORTAL_QI,
            powerTier = PowerTier.TIER_8A_SAGE,
            realmName = "Thánh Nhân / Hỗn Nguyên Đại La",
            subLevelCount = 3,
            baseLifespan = Int.MAX_VALUE,
            breakthroughExpRequired = 50000000000L,
            realmDescription = "Chân linh ký thác Thiên Đạo, vạn kiếp bất diệt, phất tay tạo dựng đại thiên thế giới càn khôn."
        )

        val QI_DAO_TO = EastRealm(
            branch = EastBranch.IMMORTAL_QI,
            powerTier = PowerTier.TIER_8B_DAO_ANCESTOR,
            realmName = "ĐẠO TỔ (Hợp Đạo Khởi Nguyên)",
            subLevelCount = 1,
            baseLifespan = Int.MAX_VALUE,
            breakthroughExpRequired = Long.MAX_VALUE,
            realmDescription = "Hợp Đạo Thiên Địa, Vô Thượng Chi Cảnh, khởi nguyên của vạn vật và quy tắc đại đạo."
        )

        // ==========================================
        // 2. PHẬT ĐẠO (Bồ Đề & Công Đức) - 9 BẬC ĐỐN NGỘ
        // ==========================================
        val BUDDHIST_SA_DI = EastRealm(
            branch = EastBranch.BUDDHIST_MERIT,
            powerTier = PowerTier.TIER_1_SUPERHUMAN_NOVICE,
            realmName = "Sa Di Nhập Môn",
            subLevelCount = 9,
            baseLifespan = 110,
            breakthroughExpRequired = 950L,
            realmDescription = "Quy y tam bảo, trì tụng kinh văn, bồ đề đạo tâm sơ khởi, tâm ma khó bề xâm lấn."
        )

        val BUDDHIST_TY_KHEO = EastRealm(
            branch = EastBranch.BUDDHIST_MERIT,
            powerTier = PowerTier.TIER_2_TRANSCENDENT_MASTER,
            realmName = "Đắc Đạo Tỳ Kheo",
            subLevelCount = 4,
            baseLifespan = 240,
            breakthroughExpRequired = 7600L,
            realmDescription = "Thân đúc tiểu Kim Cang, phật quang phổ chiếu, tụng niệm kinh văn siêu độ oan hồn dã quỷ."
        )

        val BUDDHIST_TU_DA_HOAN = EastRealm(
            branch = EastBranch.BUDDHIST_MERIT,
            powerTier = PowerTier.TIER_3_GRANDMASTER,
            realmName = "Tu Đà Hoàn (Sơ Quả Nhập Lưu)",
            subLevelCount = 4,
            baseLifespan = 800,
            breakthroughExpRequired = 250000L,
            realmDescription = "Đoạn trừ ba kiết sử, đạt bất thối chuyển, thần thông bao quát cả Kết Đan và Nguyên Anh."
        )

        val BUDDHIST_TU_DA_HAM = EastRealm(
            branch = EastBranch.BUDDHIST_MERIT,
            powerTier = PowerTier.TIER_4_DOMAIN_SOVEREIGN,
            realmName = "Tư Đà Hàm (Nhị Quả Nhất Lai)",
            subLevelCount = 4,
            baseLifespan = 4000,
            breakthroughExpRequired = 4000000L,
            realmDescription = "Làm nhẹ tham sân si, pháp thân câu thông thiên địa, phá vỡ hư không sánh ngang Luyện Hư."
        )

        val BUDDHIST_A_NA_HAM = EastRealm(
            branch = EastBranch.BUDDHIST_MERIT,
            powerTier = PowerTier.TIER_5_APEX_MORTAL,
            realmName = "A Na Hàm (Tam Quả Bất Lai)",
            subLevelCount = 3,
            baseLifespan = 25000,
            breakthroughExpRequired = 45000000L,
            realmDescription = "Đoạn trừ ngũ hạ phần kiết sử, không trở lại dục giới, quang minh vô biên sẵn sàng nhập niết bàn."
        )

        val BUDDHIST_A_LA_HAN = EastRealm(
            branch = EastBranch.BUDDHIST_MERIT,
            powerTier = PowerTier.TIER_6_ASCENDED_IMMORTAL,
            realmName = "A La Hán (Tứ Quả Vô Sinh)",
            subLevelCount = 3,
            baseLifespan = 500000,
            breakthroughExpRequired = 400000000L,
            realmDescription = "Dứt sạch lậu hoặc, đúc thành Kim Thân Bất Hoại, Lục Thần Thông viên mãn sánh ngang Chân Tiên - Kim Tiên."
        )

        val BUDDHIST_BO_TAT = EastRealm(
            branch = EastBranch.BUDDHIST_MERIT,
            powerTier = PowerTier.TIER_7_GOLDEN_IMMORTAL,
            realmName = "Thập Địa Bồ Tát",
            subLevelCount = 3,
            baseLifespan = Int.MAX_VALUE,
            breakthroughExpRequired = 5000000000L,
            realmDescription = "Đại từ đại bi, hóa thân ngàn cánh tay cứu vớt trầm luân, phật quốc trang nghiêm hàng phục ma vương."
        )

        val BUDDHIST_PHAT_DA = EastRealm(
            branch = EastBranch.BUDDHIST_MERIT,
            powerTier = PowerTier.TIER_8A_SAGE,
            realmName = "Vô Thượng Phật Đà (Như Lai)",
            subLevelCount = 3,
            baseLifespan = Int.MAX_VALUE,
            breakthroughExpRequired = 50000000000L,
            realmDescription = "Đại triệt đại ngộ, chứng đắc Niết Bàn Vô Thượng, Tam Thân viên mãn chiếu rọi đại thiên thế giới."
        )

        val BUDDHIST_PHAT_CHU = EastRealm(
            branch = EastBranch.BUDDHIST_MERIT,
            powerTier = PowerTier.TIER_8B_DAO_ANCESTOR,
            realmName = "VẠN PHẬT CHI CHỦ (Tỳ Lô Giá Na)",
            subLevelCount = 1,
            baseLifespan = Int.MAX_VALUE,
            breakthroughExpRequired = Long.MAX_VALUE,
            realmDescription = "Khởi nguyên của Phật tính trong mười phương ba đời, nhất hoa nhất thế giới, dung hợp hư không pháp giới."
        )

        // Compatibility aliases for Buddhist
        val BUDDHIST_LA_HAN = BUDDHIST_A_LA_HAN

        // ==========================================
        // 3. THẦN ĐẠO (Hương Hỏa) - CỬU PHẨM THẦN CHỨC
        // ==========================================
        val GOD_THO_DIA = EastRealm(
            branch = EastBranch.DIVINE_FAITH,
            powerTier = PowerTier.TIER_1_SUPERHUMAN_NOVICE,
            realmName = "Cửu Phẩm Thần (Thổ Địa / Du Thần)",
            subLevelCount = 9,
            baseLifespan = 130,
            breakthroughExpRequired = 950L,
            realmDescription = "Hấp thu hương hỏa sơ khởi, chưởng quản thôn xóm bờ cõi, bảo hộ bá tánh mưa thuận gió hòa."
        )

        val GOD_THANH_HOANG = EastRealm(
            branch = EastBranch.DIVINE_FAITH,
            powerTier = PowerTier.TIER_2_TRANSCENDENT_MASTER,
            realmName = "Bát Phẩm Thần (Hương Xã / Huyện Hà Thần)",
            subLevelCount = 4,
            baseLifespan = 300,
            breakthroughExpRequired = 7500L,
            realmDescription = "Trấn thủ nhất phương đại thành, tuần tra âm dương hai cõi, chưởng quản hộ tịch âm ti."
        )

        val GOD_SON_THAN = EastRealm(
            branch = EastBranch.DIVINE_FAITH,
            powerTier = PowerTier.TIER_3_GRANDMASTER,
            realmName = "Thất Phẩm / Lục Phẩm (Huyện Phủ Thành Hoàng)",
            subLevelCount = 4,
            baseLifespan = 800,
            breakthroughExpRequired = 280000L,
            realmDescription = "Ngự trị núi cao sông dài, hô mưa gọi gió, linh vận non sông hội tụ trong thần vị ấn tín."
        )

        val GOD_TONG_DOC = EastRealm(
            branch = EastBranch.DIVINE_FAITH,
            powerTier = PowerTier.TIER_4_DOMAIN_SOVEREIGN,
            realmName = "Ngũ Phẩm / Tứ Phẩm (Châu Thành Hoàng / Sơn Thần)",
            subLevelCount = 4,
            baseLifespan = 3500,
            breakthroughExpRequired = 3500000L,
            realmDescription = "Thần linh cấp đại châu, triệu hoán trăm ngàn âm binh thần tướng bình định quỷ dịch họa loạn."
        )

        val GOD_CUU_CHAU = EastRealm(
            branch = EastBranch.DIVINE_FAITH,
            powerTier = PowerTier.TIER_5_APEX_MORTAL,
            realmName = "Tam Phẩm Thần Quân (Tứ Hải Long Vương)",
            subLevelCount = 3,
            baseLifespan = 25000,
            breakthroughExpRequired = 40000000L,
            realmDescription = "Cai quản toàn bộ địa mạch non sông của một đại lục/đại dương, điều động thiên địa khí vận."
        )

        val GOD_THIEN_DINH = EastRealm(
            branch = EastBranch.DIVINE_FAITH,
            powerTier = PowerTier.TIER_6_ASCENDED_IMMORTAL,
            realmName = "Nhị Phẩm Chân Thần (Phong Đô / Lôi Bộ Tôn)",
            subLevelCount = 3,
            baseLifespan = 500000,
            breakthroughExpRequired = 380000000L,
            realmDescription = "Thần linh đăng lâm Thiên Đình/Minh Giới, nắm giữ sinh tử luân hồi và lôi đình thiên phạt."
        )

        val GOD_NHAT_PHAM = EastRealm(
            branch = EastBranch.DIVINE_FAITH,
            powerTier = PowerTier.TIER_7_GOLDEN_IMMORTAL,
            realmName = "Nhất Phẩm Thần Tôn (Tứ Ngự Thiên Đình)",
            subLevelCount = 3,
            baseLifespan = Int.MAX_VALUE,
            breakthroughExpRequired = 4500000000L,
            realmDescription = "Chưởng quản thiên quy thiên luật, điều động chư thiên tinh đẩu, vạn thần phục tùng."
        )

        val GOD_CO_THAN = EastRealm(
            branch = EastBranch.DIVINE_FAITH,
            powerTier = PowerTier.TIER_8A_SAGE,
            realmName = "Tiên Thiên Cổ Thần (Bàn Cổ Thần Duệ)",
            subLevelCount = 3,
            baseLifespan = Int.MAX_VALUE,
            breakthroughExpRequired = 48000000000L,
            realmDescription = "Sinh ra trước trời đất, bản thân chính là hiện thân của quy tắc thiên nhiên vũ trụ."
        )

        val GOD_CHI_CAO_TO = EastRealm(
            branch = EastBranch.DIVINE_FAITH,
            powerTier = PowerTier.TIER_8B_DAO_ANCESTOR,
            realmName = "CHÍ CAO THẦN TỔ (Ý Chí Vũ Trụ)",
            subLevelCount = 1,
            baseLifespan = Int.MAX_VALUE,
            breakthroughExpRequired = Long.MAX_VALUE,
            realmDescription = "Căn nguyên của ý chí vũ trụ, chưởng quản toàn bộ Thiên Đạo Luân Hồi và Thần Đạo Khởi Nguyên."
        )

        // ==========================================
        // 4. VÕ ĐẠO / THỂ TU - 9 TẦNG NHỤC THÂN THÀNH THÁNH
        // ==========================================
        val BODY_HAU_THIEN = EastRealm(
            branch = EastBranch.PRIMAL_BODY,
            powerTier = PowerTier.TIER_1_SUPERHUMAN_NOVICE,
            realmName = "Luyện Bì Đoán Cốt",
            subLevelCount = 9,
            baseLifespan = 100,
            breakthroughExpRequired = 900L,
            realmDescription = "Luyện da thịt gân cốt, khí huyết như hồng, một quyền đánh nứt bia đá trăm cân."
        )

        val BODY_TIEN_THIEN = EastRealm(
            branch = EastBranch.PRIMAL_BODY,
            powerTier = PowerTier.TIER_2_TRANSCENDENT_MASTER,
            realmName = "Tiên Thiên Tông Sư",
            subLevelCount = 4,
            baseLifespan = 180,
            breakthroughExpRequired = 7000L,
            realmDescription = "Nối liền Nhâm Đốc nhị mạch, chân khí ngoại phóng hóa thành kình phong trảm sắt như bùn."
        )

        val BODY_VO_VUONG = EastRealm(
            branch = EastBranch.PRIMAL_BODY,
            powerTier = PowerTier.TIER_3_GRANDMASTER,
            realmName = "Hoán Huyết Tông Sư (Long Tượng)",
            subLevelCount = 4,
            baseLifespan = 600,
            breakthroughExpRequired = 260000L,
            realmDescription = "Huyết dịch cô đọng như thủy ngân, tủy sinh kim quang, lực bạt sơn hà chấn toái linh thuẫn."
        )

        val BODY_VO_HOANG = EastRealm(
            branch = EastBranch.PRIMAL_BODY,
            powerTier = PowerTier.TIER_4_DOMAIN_SOVEREIGN,
            realmName = "Kim Thân Bất Hoại (Huyền Thiết Cự Bá)",
            subLevelCount = 4,
            baseLifespan = 2500,
            breakthroughExpRequired = 3800000L,
            realmDescription = "Thân thể đúc thành Huyền Thiết Lưu Ly, quyền kình xé toạc không gian, một giọt máu trọng như núi."
        )

        val BODY_VO_TONG = EastRealm(
            branch = EastBranch.PRIMAL_BODY,
            powerTier = PowerTier.TIER_5_APEX_MORTAL,
            realmName = "Bất Tử Chi Thân (Tích Huyết Trùng Sinh)",
            subLevelCount = 3,
            baseLifespan = 20000,
            breakthroughExpRequired = 42000000L,
            realmDescription = "Chỉ cần một giọt máu còn lại cũng có thể tái sinh nhục thân, khí huyết bốc lên như thái dương đốt cháy hư không."
        )

        val BODY_VO_THAN = EastRealm(
            branch = EastBranch.PRIMAL_BODY,
            powerTier = PowerTier.TIER_6_ASCENDED_IMMORTAL,
            realmName = "Phá Hư Võ Tiên (Thể Phách Động Thiên)",
            subLevelCount = 3,
            baseLifespan = 300000,
            breakthroughExpRequired = 350000000L,
            realmDescription = "Lấy lực chứng đạo đấm rách tiên môn phi thăng, thể nội mở ra động thiên khiếu huyệt sánh ngang sao trời."
        )

        val BODY_THAI_CO = EastRealm(
            branch = EastBranch.PRIMAL_BODY,
            powerTier = PowerTier.TIER_7_GOLDEN_IMMORTAL,
            realmName = "Thái Cổ Thần Ma Thể",
            subLevelCount = 3,
            baseLifespan = Int.MAX_VALUE,
            breakthroughExpRequired = 4200000000L,
            realmDescription = "Thân cao vạn trượng, tay bắt tinh thần, chân đạp nhật nguyệt, nhục thân kháng cự quy tắc thời gian không gian."
        )

        val BODY_THANH_NHAN = EastRealm(
            branch = EastBranch.PRIMAL_BODY,
            powerTier = PowerTier.TIER_8A_SAGE,
            realmName = "Nhục Thân Thành Thánh (Bất Diệt Chân Thể)",
            subLevelCount = 3,
            baseLifespan = Int.MAX_VALUE,
            breakthroughExpRequired = 46000000000L,
            realmDescription = "Vạn kiếp lôi đình không thể làm trầy da, chưởng toái đại thiên thế giới, lực lượng tuyệt đối áp đảo vạn pháp."
        )

        val BODY_VO_TO = EastRealm(
            branch = EastBranch.PRIMAL_BODY,
            powerTier = PowerTier.TIER_8B_DAO_ANCESTOR,
            realmName = "VÔ THƯỢNG VÕ TỔ (Lực Lượng Khởi Nguyên)",
            subLevelCount = 1,
            baseLifespan = Int.MAX_VALUE,
            breakthroughExpRequired = Long.MAX_VALUE,
            realmDescription = "Hiện thân của sức mạnh Bàn Cổ Khai Thiên, một quyền định ra càn khôn trật tự, lực chi đại đạo quy tông."
        )

        // ==========================================
        // 5. MA ĐẠO (Huyết Sát & Thiên Ma) - 9 BẬC
        // ==========================================
        val DEMON_MA_DO = EastRealm(
            branch = EastBranch.DEMONIC_BLOOD,
            powerTier = PowerTier.TIER_1_SUPERHUMAN_NOVICE,
            realmName = "Ma Đồ Khai Mạch",
            subLevelCount = 9,
            baseLifespan = 95,
            breakthroughExpRequired = 850L,
            realmDescription = "Luyện ma khí, huyết sát nhập cốt, tàn bạo cuồng nộ."
        )

        val DEMON_MA_BINH = EastRealm(
            branch = EastBranch.DEMONIC_BLOOD,
            powerTier = PowerTier.TIER_2_TRANSCENDENT_MASTER,
            realmName = "Ma Binh Hóa Sát",
            subLevelCount = 4,
            baseLifespan = 200,
            breakthroughExpRequired = 6500L,
            realmDescription = "Ngưng tụ ma diễm, sát khí hộ thân, đao phong nhuốm máu."
        )

        val DEMON_HUYET_DAN = EastRealm(
            branch = EastBranch.DEMONIC_BLOOD,
            powerTier = PowerTier.TIER_3_GRANDMASTER,
            realmName = "Huyết Đan / Ngưng Ma (Vạn Hồn Phiên)",
            subLevelCount = 4,
            baseLifespan = 650,
            breakthroughExpRequired = 220000L,
            realmDescription = "Ngưng tụ Huyết Đan hoặc Vạn Hồn Phiên, sức chiến đấu cực mạnh ở giai đoạn này."
        )

        val DEMON_THIEN_MA = EastRealm(
            branch = EastBranch.DEMONIC_BLOOD,
            powerTier = PowerTier.TIER_4_DOMAIN_SOVEREIGN,
            realmName = "Thiên Ma Pháp Thân",
            subLevelCount = 4,
            baseLifespan = 2800,
            breakthroughExpRequired = 3200000L,
            realmDescription = "Thân hóa vô hình thiên ma, đoạt xá thôn phệ, tâm ma vô khổng bất nhập."
        )

        val DEMON_MA_HOANG = EastRealm(
            branch = EastBranch.DEMONIC_BLOOD,
            powerTier = PowerTier.TIER_5_APEX_MORTAL,
            realmName = "Vạn Kiếp Ma Hoàng",
            subLevelCount = 3,
            baseLifespan = 18000,
            breakthroughExpRequired = 38000000L,
            realmDescription = "Lãnh thổ ngàn dặm biến thành Ma Thổ, triệu hoán ức vạn ma binh."
        )

        val DEMON_CHAN_MA = EastRealm(
            branch = EastBranch.DEMONIC_BLOOD,
            powerTier = PowerTier.TIER_6_ASCENDED_IMMORTAL,
            realmName = "Cửu U Chân Ma (Hắc Ám Ma Vương)",
            subLevelCount = 3,
            baseLifespan = 400000,
            breakthroughExpRequired = 360000000L,
            realmDescription = "Ma diễm bất diệt, nhập ma đạo tiên giới, trường sinh bất tử trong bóng tối."
        )

        val DEMON_DAI_LA = EastRealm(
            branch = EastBranch.DEMONIC_BLOOD,
            powerTier = PowerTier.TIER_7_GOLDEN_IMMORTAL,
            realmName = "Đại La Ma Tôn",
            subLevelCount = 3,
            baseLifespan = Int.MAX_VALUE,
            breakthroughExpRequired = 4500000000L,
            realmDescription = "Dung hợp Hắc Ám Đại Đạo, thao túng dục vọng và chấp niệm của chư thiên sinh linh."
        )

        val DEMON_MA_THANH = EastRealm(
            branch = EastBranch.DEMONIC_BLOOD,
            powerTier = PowerTier.TIER_8A_SAGE,
            realmName = "Nguyên Thủy Ma Thánh",
            subLevelCount = 3,
            baseLifespan = Int.MAX_VALUE,
            breakthroughExpRequired = 48000000000L,
            realmDescription = "Khởi nguyên của tà niệm và hủy diệt trong vũ trụ, chấp niệm bất diệt thì ma thánh bất tử."
        )

        val DEMON_MA_TO = EastRealm(
            branch = EastBranch.DEMONIC_BLOOD,
            powerTier = PowerTier.TIER_8B_DAO_ANCESTOR,
            realmName = "VÔ THƯỢNG MA TỔ (La Hầu Khởi Nguyên)",
            subLevelCount = 1,
            baseLifespan = Int.MAX_VALUE,
            breakthroughExpRequired = Long.MAX_VALUE,
            realmDescription = "Đại đạo sát lục và hủy diệt, đối trọng trực tiếp của Tiên Đạo Đạo Tổ."
        )

        // Compatibility for Asura
        val ASURA_TU_LA_BINH = DEMON_MA_DO
        val ASURA_TU_LA_VUONG = DEMON_HUYET_DAN
        val ASURA_TU_LA_THAN = DEMON_CHAN_MA

        // ==========================================
        // 6. NHO ĐẠO (Hạo Nhiên Văn Khí) - 9 BẬC
        // ==========================================
        val CONFUCIAN_TU_TAI = EastRealm(
            branch = EastBranch.CONFUCIAN_RIGHTEOUS,
            powerTier = PowerTier.TIER_1_SUPERHUMAN_NOVICE,
            realmName = "Đồng Sinh / Tú Tài",
            subLevelCount = 9,
            baseLifespan = 100,
            breakthroughExpRequired = 900L,
            realmDescription = "Thư sinh nhập môn, lồng ngực sinh một tia chính khí, ngâm thơ trừ tà sơ nhập."
        )

        val CONFUCIAN_CU_NHAN = EastRealm(
            branch = EastBranch.CONFUCIAN_RIGHTEOUS,
            powerTier = PowerTier.TIER_2_TRANSCENDENT_MASTER,
            realmName = "Cử Nhân Triều Đình",
            subLevelCount = 4,
            baseLifespan = 200,
            breakthroughExpRequired = 7200L,
            realmDescription = "Xuất khẩu thành thơ, văn chương ngưng tụ thành kim quang hộ thể, ngòi bút áp chế quỷ dị."
        )

        val CONFUCIAN_TIEN_SI = EastRealm(
            branch = EastBranch.CONFUCIAN_RIGHTEOUS,
            powerTier = PowerTier.TIER_3_GRANDMASTER,
            realmName = "Tiến Sĩ / Hàn Lâm",
            subLevelCount = 4,
            baseLifespan = 600,
            breakthroughExpRequired = 250000L,
            realmDescription = "Văn khí hóa đỉnh, ngòi bút như kiếm sát địch ngoài ngàn dặm, khẩu tru áp chế ma đạo."
        )

        val CONFUCIAN_DAI_NHO = EastRealm(
            branch = EastBranch.CONFUCIAN_RIGHTEOUS,
            powerTier = PowerTier.TIER_4_DOMAIN_SOVEREIGN,
            realmName = "Đại Nho Trấn Quốc",
            subLevelCount = 4,
            baseLifespan = 3000,
            breakthroughExpRequired = 3600000L,
            realmDescription = "Hạo nhiên chính khí cuộn trào ngàn dặm, một tiếng thét quát lui vạn quân yêu ma."
        )

        val CONFUCIAN_BAN_THANH = EastRealm(
            branch = EastBranch.CONFUCIAN_RIGHTEOUS,
            powerTier = PowerTier.TIER_5_APEX_MORTAL,
            realmName = "Bán Thánh Viện Trưởng",
            subLevelCount = 3,
            baseLifespan = 22000,
            breakthroughExpRequired = 42000000L,
            realmDescription = "Tam bất hủ: Lập Đức, Lập Công, Lập Ngôn; lời nói hóa thành quy tắc thiên địa."
        )

        val CONFUCIAN_VAN_THANH = EastRealm(
            branch = EastBranch.CONFUCIAN_RIGHTEOUS,
            powerTier = PowerTier.TIER_6_ASCENDED_IMMORTAL,
            realmName = "Văn Thánh Xuất Thế",
            subLevelCount = 3,
            baseLifespan = 450000,
            breakthroughExpRequired = 380000000L,
            realmDescription = "Văn chương ngưng tụ thành Văn Đạo Tiên Khí, ngòi bút vẽ ra sơn hà nhật nguyệt thực tế."
        )

        val CONFUCIAN_A_THANH = EastRealm(
            branch = EastBranch.CONFUCIAN_RIGHTEOUS,
            powerTier = PowerTier.TIER_7_GOLDEN_IMMORTAL,
            realmName = "Khai Sơn Á Thánh",
            subLevelCount = 3,
            baseLifespan = Int.MAX_VALUE,
            breakthroughExpRequired = 4600000000L,
            realmDescription = "Mở ra một môn phái tư tưởng thiên cổ, văn vận trường tồn cùng chư thiên tinh tú."
        )

        val CONFUCIAN_CHI_THANH = EastRealm(
            branch = EastBranch.CONFUCIAN_RIGHTEOUS,
            powerTier = PowerTier.TIER_8A_SAGE,
            realmName = "Chí Thánh Tiên Sư (Khổng Thánh)",
            subLevelCount = 3,
            baseLifespan = Int.MAX_VALUE,
            breakthroughExpRequired = 49000000000L,
            realmDescription = "Đức trạch thiên hạ, vạn thế sư biểu, lời răn dạy trở thành phép tắc Thiên Đạo."
        )

        val CONFUCIAN_VAN_TO = EastRealm(
            branch = EastBranch.CONFUCIAN_RIGHTEOUS,
            powerTier = PowerTier.TIER_8B_DAO_ANCESTOR,
            realmName = "VĂN ĐẠO THỦY TỔ (Thương Hiệt)",
            subLevelCount = 1,
            baseLifespan = Int.MAX_VALUE,
            breakthroughExpRequired = Long.MAX_VALUE,
            realmDescription = "Sáng tạo văn tự, chữ viết ra trời mưa máu quỷ đêm khóc, khởi nguyên của trí tuệ và văn minh."
        )

        // Compatibility for Confucian
        val CONFUCIAN_NHO_THANH = CONFUCIAN_VAN_THANH

        // ==========================================
        // 7. YÊU ĐẠO (Huyết Mạch Thần Thú) - 9 BẬC
        // ==========================================
        val MONSTER_KHAI_TRI = EastRealm(
            branch = EastBranch.MONSTER_BLOODLINE,
            powerTier = PowerTier.TIER_1_SUPERHUMAN_NOVICE,
            realmName = "Khai Trí Hoành Cốt",
            subLevelCount = 9,
            baseLifespan = 150,
            breakthroughExpRequired = 1000L,
            realmDescription = "Dã thú luyện hóa xương họng nói tiếng người / Thảo mộc thức tỉnh linh căn hấp thu yêu khí."
        )

        val MONSTER_THONG_LINH = EastRealm(
            branch = EastBranch.MONSTER_BLOODLINE,
            powerTier = PowerTier.TIER_2_TRANSCENDENT_MASTER,
            realmName = "Thông Linh Đại Yêu",
            subLevelCount = 4,
            baseLifespan = 350,
            breakthroughExpRequired = 8000L,
            realmDescription = "Ngưng tụ yêu khí cuồn cuộn, thân thể bành trướng, thức tỉnh Thiên Phú Thần Thông tổ tiên."
        )

        val MONSTER_YEU_DAN = EastRealm(
            branch = EastBranch.MONSTER_BLOODLINE,
            powerTier = PowerTier.TIER_3_GRANDMASTER,
            realmName = "Yêu Đan Cảnh",
            subLevelCount = 4,
            baseLifespan = 900,
            breakthroughExpRequired = 270000L,
            realmDescription = "Ngưng tụ nội đan bất hoại, hô mưa gọi gió, thống lĩnh một phương sơn lâm thủy vực."
        )

        val MONSTER_YEU_VUONG = EastRealm(
            branch = EastBranch.MONSTER_BLOODLINE,
            powerTier = PowerTier.TIER_4_DOMAIN_SOVEREIGN,
            realmName = "Hóa Hình Yêu Vương",
            subLevelCount = 4,
            baseLifespan = 3500,
            breakthroughExpRequired = 3600000L,
            realmDescription = "Vượt Hóa Hình Lôi Kiếp, lột xác thành hình người, yêu lực che khuất vòm trời."
        )

        val MONSTER_THAI_CO = EastRealm(
            branch = EastBranch.MONSTER_BLOODLINE,
            powerTier = PowerTier.TIER_5_APEX_MORTAL,
            realmName = "Thái Cổ Thiên Yêu",
            subLevelCount = 3,
            baseLifespan = 30000,
            breakthroughExpRequired = 45000000L,
            realmDescription = "Thân thể ngàn trượng, huyết mạch tổ tiên thức tỉnh 80%, gầm thét vỡ nát sơn hà."
        )

        val MONSTER_YEU_THANH = EastRealm(
            branch = EastBranch.MONSTER_BLOODLINE,
            powerTier = PowerTier.TIER_6_ASCENDED_IMMORTAL,
            realmName = "Chân Linh Yêu Tiên",
            subLevelCount = 3,
            baseLifespan = 500000,
            breakthroughExpRequired = 400000000L,
            realmDescription = "Thuế biến thành Thần Thú Thái Cổ (Chân Long, Phượng Hoàng, Thao Thiết), phi thăng Yêu Giới."
        )

        val MONSTER_VIEN_CO = EastRealm(
            branch = EastBranch.MONSTER_BLOODLINE,
            powerTier = PowerTier.TIER_7_GOLDEN_IMMORTAL,
            realmName = "Viễn Cổ Thần Thú Viên Mãn",
            subLevelCount = 3,
            baseLifespan = Int.MAX_VALUE,
            breakthroughExpRequired = 4800000000L,
            realmDescription = "Chân Long, Thiên Phượng viên mãn, thân dài trăm vạn dặm cuộn tròn quanh chư thiên tinh cầu."
        )

        val MONSTER_HON_DON = EastRealm(
            branch = EastBranch.MONSTER_BLOODLINE,
            powerTier = PowerTier.TIER_8A_SAGE,
            realmName = "Hỗn Độn Yêu Thánh (Đông Hoàng)",
            subLevelCount = 3,
            baseLifespan = Int.MAX_VALUE,
            breakthroughExpRequired = 49000000000L,
            realmDescription = "Chưởng quản Chu Thiên Tinh Đấu Trận, hỗn nguyên yêu thể, trấn áp hồng hoang."
        )

        val MONSTER_YEU_TO = EastRealm(
            branch = EastBranch.MONSTER_BLOODLINE,
            powerTier = PowerTier.TIER_8B_DAO_ANCESTOR,
            realmName = "YÊU ĐẠO THỦY TỔ (Nữ Oa Tạo Hóa)",
            subLevelCount = 1,
            baseLifespan = Int.MAX_VALUE,
            breakthroughExpRequired = Long.MAX_VALUE,
            realmDescription = "Khởi sinh của vạn linh yêu tộc, chưởng quản Tạo Hóa Đại Đạo, vá trời luyện đá."
        )

        // Compatibility for other branches
        val SWORD_KIEM_DO = QI_LUYEN_KHI
        val SWORD_KIEM_SI = QI_TRUC_CO
        val SWORD_KIEM_TONG = QI_KIM_DAN
        val SWORD_KIEM_THANH = QI_HOA_THAN
        val SWORD_KIEM_TIEN = QI_CHAN_TIEN

        val GHOST_NGA_QUY = DEMON_MA_DO
        val GHOST_QUY_VUONG = DEMON_THIEN_MA

        val NETHER_U_HON = DEMON_MA_DO
        val NETHER_MINH_VUONG = DEMON_CHAN_MA

        fun getRealmsForBranch(branch: EastBranch): List<EastRealm> {
            return when (branch.canonical()) {
                EastBranch.MORTAL_UNCOMMITTED -> listOf(MORTAL)
                EastBranch.IMMORTAL_QI -> listOf(
                    QI_LUYEN_KHI, QI_TRUC_CO, QI_KIM_DAN, QI_NGUYEN_ANH, QI_HOA_THAN,
                    QI_LUYEN_HU, QI_HOP_THE, QI_DAI_THUA, QI_CHAN_TIEN, QI_KIM_TIEN,
                    QI_THAI_AT, QI_DAI_LA, QI_THANH_NHAN, QI_DAO_TO
                )
                EastBranch.BUDDHIST_MERIT -> listOf(
                    BUDDHIST_SA_DI, BUDDHIST_TY_KHEO, BUDDHIST_TU_DA_HOAN, BUDDHIST_TU_DA_HAM,
                    BUDDHIST_A_NA_HAM, BUDDHIST_A_LA_HAN, BUDDHIST_BO_TAT, BUDDHIST_PHAT_DA, BUDDHIST_PHAT_CHU
                )
                EastBranch.DIVINE_FAITH -> listOf(
                    GOD_THO_DIA, GOD_THANH_HOANG, GOD_SON_THAN, GOD_TONG_DOC, GOD_CUU_CHAU,
                    GOD_THIEN_DINH, GOD_NHAT_PHAM, GOD_CO_THAN, GOD_CHI_CAO_TO
                )
                EastBranch.PRIMAL_BODY -> listOf(
                    BODY_HAU_THIEN, BODY_TIEN_THIEN, BODY_VO_VUONG, BODY_VO_HOANG, BODY_VO_TONG,
                    BODY_VO_THAN, BODY_THAI_CO, BODY_THANH_NHAN, BODY_VO_TO
                )
                EastBranch.DEMONIC_BLOOD -> listOf(
                    DEMON_MA_DO, DEMON_MA_BINH, DEMON_HUYET_DAN, DEMON_THIEN_MA, DEMON_MA_HOANG,
                    DEMON_CHAN_MA, DEMON_DAI_LA, DEMON_MA_THANH, DEMON_MA_TO
                )
                EastBranch.CONFUCIAN_RIGHTEOUS -> listOf(
                    CONFUCIAN_TU_TAI, CONFUCIAN_CU_NHAN, CONFUCIAN_TIEN_SI, CONFUCIAN_DAI_NHO,
                    CONFUCIAN_BAN_THANH, CONFUCIAN_VAN_THANH, CONFUCIAN_A_THANH, CONFUCIAN_CHI_THANH, CONFUCIAN_VAN_TO
                )
                EastBranch.MONSTER_BLOODLINE -> listOf(
                    MONSTER_KHAI_TRI, MONSTER_THONG_LINH, MONSTER_YEU_DAN, MONSTER_YEU_VUONG,
                    MONSTER_THAI_CO, MONSTER_YEU_THANH, MONSTER_VIEN_CO, MONSTER_HON_DON, MONSTER_YEU_TO
                )
                else -> listOf(MORTAL)
            }
        }
    }
}
