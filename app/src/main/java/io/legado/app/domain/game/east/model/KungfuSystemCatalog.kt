package io.legado.app.domain.game.east.model

import androidx.compose.runtime.Stable
import io.legado.app.domain.game.core.model.CultivatedKungfuUi
import io.legado.app.domain.game.core.model.ItemGrade
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

/**
 * Đại Thư Viện Công Pháp & Kỹ Năng Đấu Pháp Toàn Bát Hoang (Kungfu System Catalog).
 *
 * Bao gồm:
 * 1. Các Công Pháp Khởi Đầu & Trấn Phái cho cả 7 Đại Đạo Thống.
 * 2. Bộ 6 Đạo Điển Song Tu Xuyên Đạo Thống Tối Thượng (Phật Ma, Tiên Thể, Tiên Nho, Tiên Yêu, Thần Phật, Hỗn Độn).
 */
@Stable
data class KungfuDefinition(
    val id: String,
    val name: String,
    val branch: EastBranch,
    val grade: ItemGrade,
    val typeName: String,
    val description: String,
    val combatPowerBonus: Long,
    val isCrossDao: Boolean = false,
    val pairedBranchesText: String? = null
) {
    fun toUi(): CultivatedKungfuUi = CultivatedKungfuUi(
        id = id,
        name = name,
        grade = grade,
        typeName = typeName,
        description = description
    )
}

object KungfuSystemCatalog {

    // ==========================================
    // 6 ĐẠO ĐIỂN SONG TU XUYÊN ĐẠO THỐNG (TỐI THƯỢNG)
    // ==========================================
    val CROSS_DAO_SCRIPTURES: ImmutableList<KungfuDefinition> = persistentListOf(
        KungfuDefinition(
            id = "kf_nhat_niem_ma_phat",
            name = "Nhất Niệm Ma Phật Thần Điển",
            branch = EastBranch.BUDDHIST_MERIT,
            grade = ItemGrade.APEX,
            typeName = "Phật Ma Đồng Thể Bí Điển",
            description = "Nửa thân là Phật quang từ bi phổ độ chúng sinh, nửa thân là Huyết Ma đồ lục thiên địa. Cho phép chuyển hóa tương hỗ 100% giữa Điểm Công Đức và Khí Sát Phạt, miễn nhiễm tẩu hỏa nhập ma.",
            combatPowerBonus = 3500L,
            isCrossDao = true,
            pairedBranchesText = "Phật Đạo & Ma Đạo Song Tu"
        ),
        KungfuDefinition(
            id = "kf_hon_nguyen_dao_dien",
            name = "Hỗn Nguyên Nhất Khí Thể Điển",
            branch = EastBranch.IMMORTAL_QI,
            grade = ItemGrade.APEX,
            typeName = "Tiên Thể Đồng Tu Đạo Điển",
            description = "Dung hợp Thiên Địa Linh Khí vào từng tế bào cốt tủy, vừa ngự kiếm phi hành vừa nắm giữ sức mạnh phá toái hư không. Miễn nhiễm ảnh hưởng suy yếu của kỷ nguyên Linh Khí Khô Kiệt.",
            combatPowerBonus = 3200L,
            isCrossDao = true,
            pairedBranchesText = "Tiên Đạo & Thể Tu Song Tu"
        ),
        KungfuDefinition(
            id = "kf_hao_nhien_kiem_thi",
            name = "Hạo Nhiên Kiếm Thi Thánh Điển",
            branch = EastBranch.CONFUCIAN_RIGHTEOUS,
            grade = ItemGrade.HEAVEN,
            typeName = "Tiên Nho Kiếm Khí Điển",
            description = "Bút hạ như rồng, kiếm xuất như sấm. Lấy Hạo Nhiên Chính Khí gia trì vào Vạn Kiếm Quy Tông, mỗi câu thơ ngâm ra hóa thành ngàn vạn đạo kiếm mang trấn áp tà ma ngoại đạo.",
            combatPowerBonus = 2800L,
            isCrossDao = true,
            pairedBranchesText = "Tiên Đạo & Nho Đạo Song Tu"
        ),
        KungfuDefinition(
            id = "kf_bat_cuu_huyen_cong",
            name = "Bát Cửu Huyền Công (Thất Thập Nhị Biến)",
            branch = EastBranch.PRIMAL_BODY,
            grade = ItemGrade.APEX,
            typeName = "Tiên Yêu Thể Phách Thần Thông",
            description = "Nhục thân bất hoại, vạn kiếp bất ma, nắm giữ 72 phép biến hóa của hồng hoang yêu thánh. Dung hợp hoàn hảo giữa đan điền tiên gia và huyết mạch thao thiết thái cổ.",
            combatPowerBonus = 4000L,
            isCrossDao = true,
            pairedBranchesText = "Tiên Đạo & Yêu Đạo Song Tu"
        ),
        KungfuDefinition(
            id = "kf_huong_hoa_kim_cuong",
            name = "Hương Hỏa Kim Cương Thần Thể Lục",
            branch = EastBranch.DIVINE_FAITH,
            grade = ItemGrade.HEAVEN,
            typeName = "Thần Phật Hộ Đạo Pháp",
            description = "Đúc kết kim thân từ hương hỏa vạn dân và công đức bồ đề. Thần chức càng cao, thân thể kim cương càng kiên cố, miễn nhiễm sát thương tinh thần và đoạt xá.",
            combatPowerBonus = 2600L,
            isCrossDao = true,
            pairedBranchesText = "Thần Đạo & Phật Đạo Song Tu"
        ),
        KungfuDefinition(
            id = "kf_thai_so_hon_don_kinh",
            name = "Thái Sơ Hỗn Độn Chân Kinh (Vạn Đạo Quy Nhất)",
            branch = EastBranch.IMMORTAL_QI,
            grade = ItemGrade.APEX,
            typeName = "Chí Cao Vô Thượng Đạo Điển",
            description = "Đại Đạo chí giản, vạn lưu quy hải. Phá vỡ toàn bộ xiềng xích môn quy, tự do tu luyện và dung hợp tất cả các chi nhánh (Binh, Nhã, Bách Nghệ, Ngự Thi, Huyết Ma) mà không hề bị phản phệ.",
            combatPowerBonus = 6000L,
            isCrossDao = true,
            pairedBranchesText = "Bao Trùm Toàn Bộ 7 Đại Đạo Thống"
        )
    )

    // ==========================================
    // CÔNG PHÁP TIÊN ĐẠO (KHÍ TU)
    // ==========================================
    val IMMORTAL_QI_CATALOG: ImmutableList<KungfuDefinition> = persistentListOf(
        KungfuDefinition("kf_qi_1", "Thanh Hư Khí Quyết", EastBranch.IMMORTAL_QI, ItemGrade.YELLOW, "Tâm Pháp Khí Hải", "Dẫn khí quán thông kinh mạch sơ khởi.", 150L),
        KungfuDefinition("kf_qi_2", "Tử Phủ Ngưng Khí Quyết", EastBranch.IMMORTAL_QI, ItemGrade.MYSTIC, "Tâm Pháp Trúc Cơ", "Mở rộng đan điền thành tử phủ hồ thiên.", 350L),
        KungfuDefinition("kf_qi_3", "Thuần Dương Đan Kinh", EastBranch.IMMORTAL_QI, ItemGrade.EARTH, "Tâm Pháp Kết Đan", "Nung nấu chân hỏa kết thành Thuần Dương Kim Đan.", 800L),
        KungfuDefinition("kf_qi_4", "Cửu Chuyển Hóa Thần Điển", EastBranch.IMMORTAL_QI, ItemGrade.HEAVEN, "Tâm Pháp Nguyên Thần", "Xuất khiếu du ngoạn cửu châu vạn dặm.", 1800L),
        KungfuDefinition("kf_qi_5", "Thái Thanh Đạo Tổ Chân Quyết", EastBranch.IMMORTAL_QI, ItemGrade.APEX, "Tâm Pháp Đạo Tổ", "Hòa mình cùng quy luật vận hành thiên địa.", 4500L)
    )

    // ==========================================
    // CÔNG PHÁP PHẬT ĐẠO (CÔNG ĐỨC TU)
    // ==========================================
    val BUDDHIST_CATALOG: ImmutableList<KungfuDefinition> = persistentListOf(
        KungfuDefinition("kf_bud_1", "Bát Nhã Tâm Kinh", EastBranch.BUDDHIST_MERIT, ItemGrade.YELLOW, "Thiền Môn Khai Trí", "Thanh tịnh tâm can, giải trừ tà niệm.", 140L),
        KungfuDefinition("kf_bud_2", "Kim Cương Bất Hoại Thể", EastBranch.BUDDHIST_MERIT, ItemGrade.MYSTIC, "Hộ Pháp Thần Công", "Phật quang bao phủ toàn thân như đúc bằng vàng ròng.", 380L),
        KungfuDefinition("kf_bud_3", "Đại Bi Chú Trấn Ma Điển", EastBranch.BUDDHIST_MERIT, ItemGrade.EARTH, "Phạn Âm Trấn Ma", "Tiếng tụng kinh hàng phục yêu ma quỷ quái.", 850L),
        KungfuDefinition("kf_bud_4", "Như Lai Thần Chưởng", EastBranch.BUDDHIST_MERIT, ItemGrade.HEAVEN, "Thần Chưởng Độ Kiếp", "Chưởng ấn từ trên trời giáng xuống trấn áp vạn tà.", 2000L),
        KungfuDefinition("kf_bud_5", "Đại Thừa Bồ Đề Vô Thượng Kinh", EastBranch.BUDDHIST_MERIT, ItemGrade.APEX, "Phật Chủ Đạo Điển", "Chứng đắc Niết Bàn vô thượng quang minh.", 4600L)
    )

    // ==========================================
    // CÔNG PHÁP THẦN ĐẠO (HƯƠNG HỎA TÍN NGƯỠNG)
    // ==========================================
    val DIVINE_CATALOG: ImmutableList<KungfuDefinition> = persistentListOf(
        KungfuDefinition("kf_div_1", "Hương Hỏa Nguyện Lực Lục", EastBranch.DIVINE_FAITH, ItemGrade.YELLOW, "Thần Vị Khởi Điểm", "Thu nạp hương khói dân gian ngưng tụ chân thần.", 130L),
        KungfuDefinition("kf_div_2", "Sơn Hà Địa Mạch Sớ", EastBranch.DIVINE_FAITH, ItemGrade.MYSTIC, "Trấn Vực Thần Thuật", "Mượn địa mạch cửu châu gia trì thần lực.", 360L),
        KungfuDefinition("kf_div_3", "Cửu Phẩm Phong Thần Lệnh", EastBranch.DIVINE_FAITH, ItemGrade.EARTH, "Khâm Sai Sắc Mệnh", "Chiếu cáo thiên hạ, hiệu triệu thần binh âm tướng.", 820L),
        KungfuDefinition("kf_div_4", "Cửu Thiên Ứng Nguyên Lôi Kinh", EastBranch.DIVINE_FAITH, ItemGrade.HEAVEN, "Thiên Đình Thần Tướng", "Chưởng quản thiên lôi chấp pháp tam giới.", 1950L),
        KungfuDefinition("kf_div_5", "Chí Cao Vô Cực Thần Chủ Điển", EastBranch.DIVINE_FAITH, ItemGrade.APEX, "Thần Đạo Tối Cao", "Hóa thân thành ý chí của vạn ức sinh linh tín ngưỡng.", 4500L)
    )

    // ==========================================
    // CÔNG PHÁP THỂ TU (NHỤC THÂN THÀNH THÁNH)
    // ==========================================
    val PRIMAL_BODY_CATALOG: ImmutableList<KungfuDefinition> = persistentListOf(
        KungfuDefinition("kf_body_1", "Cửu Chuyển Hoán Cốt Quyết", EastBranch.PRIMAL_BODY, ItemGrade.YELLOW, "Thối Thể Luyện Nhục", "Đúc xương như thép, đúc tủy như đồng.", 160L),
        KungfuDefinition("kf_body_2", "Thao Thiết Huyết Khí Kinh", EastBranch.PRIMAL_BODY, ItemGrade.MYSTIC, "Khí Huyết Hóa Rồng", "Nuốt chửng linh dược thú huyết bồi bổ đan điền nhục thân.", 400L),
        KungfuDefinition("kf_body_3", "Chân Long Bất Diệt Thể", EastBranch.PRIMAL_BODY, ItemGrade.EARTH, "Long Thể Thần Thông", "Mọc vảy rồng hộ thể, lực bạt sơn hề khí cái thế.", 900L),
        KungfuDefinition("kf_body_4", "Thần Ma Trấn Ngục Kình", EastBranch.PRIMAL_BODY, ItemGrade.HEAVEN, "Bá Đạo Lực Lượng", "Một quyền nổ tung tinh tú, phá vỡ cấm chế hư không.", 2200L),
        KungfuDefinition("kf_body_5", "Vũ Hóa Võ Tổ Chân Kinh", EastBranch.PRIMAL_BODY, ItemGrade.APEX, "Võ Tổ Nhục Thân", "Nhục thân sánh ngang tiên thiên linh bảo tối thượng.", 4700L)
    )

    // ==========================================
    // CÔNG PHÁP MA ĐẠO (HUYẾT SÁT MA CÔNG & NGỰ THI)
    // ==========================================
    val DEMONIC_CATALOG: ImmutableList<KungfuDefinition> = persistentListOf(
        KungfuDefinition("kf_demon_1", "Thôn Thiên Huyết Sát Công", EastBranch.DEMONIC_BLOOD, ItemGrade.YELLOW, "Ma Đồ Nhập Môn", "Hút sinh cơ huyết sát gia tăng sức mạnh thần tốc.", 170L),
        KungfuDefinition("kf_demon_2", "Cửu U Hóa Huyết Thần Đao", EastBranch.DEMONIC_BLOOD, ItemGrade.MYSTIC, "Huyết Đao Ma Kỹ", "Chém ra đao khí ăn mòn linh khí đối phương.", 420L),
        KungfuDefinition("kf_demon_3", "Hạn Bạt Thi Vương Luyện Điển", EastBranch.DEMONIC_BLOOD, ItemGrade.EARTH, "Ngự Thi Độc Quyền", "Tế luyện thiết giáp cương thi ngàn năm bất toái.", 950L),
        KungfuDefinition("kf_demon_4", "Tha Hóa Tự Tại Thiên Ma Quyết", EastBranch.DEMONIC_BLOOD, ItemGrade.HEAVEN, "Thiên Ma Diệu Pháp", "Huyễn hóa thiên ma vô ảnh vô hình, đoạt xá thức hải.", 2300L),
        KungfuDefinition("kf_demon_5", "Nguyên Thủy Ma Tổ Chân Điển", EastBranch.DEMONIC_BLOOD, ItemGrade.APEX, "Ma Tổ Bất Diệt", "Chúa tể vực ngoại thiên ma, vạn kiếp bất phục.", 4800L)
    )

    // ==========================================
    // CÔNG PHÁP NHO ĐẠO (HẠO NHIÊN CHÍNH KHÍ)
    // ==========================================
    val CONFUCIAN_CATALOG: ImmutableList<KungfuDefinition> = persistentListOf(
        KungfuDefinition("kf_conf_1", "Chính Khí Ca", EastBranch.CONFUCIAN_RIGHTEOUS, ItemGrade.YELLOW, "Văn Viện Khai Khẩu", "Ngâm nga thơ phú ngưng tụ hạo nhiên văn khí.", 140L),
        KungfuDefinition("kf_conf_2", "Mặc Thư Trấn Tà Bi", EastBranch.CONFUCIAN_RIGHTEOUS, ItemGrade.MYSTIC, "Thư Họa Phong Ấn", "Hạ bút viết chữ 'Trấn', áp chế tà ma quỳ rạp.", 370L),
        KungfuDefinition("kf_conf_3", "Khẩu Tru Bút Phạt Luận", EastBranch.CONFUCIAN_RIGHTEOUS, ItemGrade.EARTH, "Văn Đạo Sát Chiêu", "Lời nói như đao kiếm, luận tội trảm thần hồn kẻ ác.", 860L),
        KungfuDefinition("kf_conf_4", "Thánh Hiền Trọng Khí Điển", EastBranch.CONFUCIAN_RIGHTEOUS, ItemGrade.HEAVEN, "Văn Thánh Chi Khí", "Khí phách ngút trời, chư tà bất xâm vạn pháp bất nhiễm.", 2100L),
        KungfuDefinition("kf_conf_5", "Vạn Cổ Văn Tổ Hỗn Nguyên Kinh", EastBranch.CONFUCIAN_RIGHTEOUS, ItemGrade.APEX, "Văn Tổ Đạo Cực", "Dùng ngòi bút vẽ nên quy tắc càn khôn vũ trụ.", 4600L)
    )

    // ==========================================
    // CÔNG PHÁP YÊU ĐẠO (HUYẾT MẠCH BÁCH LINH)
    // ==========================================
    val MONSTER_CATALOG: ImmutableList<KungfuDefinition> = persistentListOf(
        KungfuDefinition("kf_mon_1", "Thao Thiết Thôn Linh Điển", EastBranch.MONSTER_BLOODLINE, ItemGrade.YELLOW, "Khai Trí Sơ Kỳ", "Thôn phệ tinh hoa nhật nguyệt bồi bổ yêu đan.", 150L),
        KungfuDefinition("kf_mon_2", "Huyết Mạch Hoán Cốt Biến", EastBranch.MONSTER_BLOODLINE, ItemGrade.MYSTIC, "Yêu Thể Biến Hóa", "Lột xác yêu thân, tăng cường lực phòng ngự thiên bẩm.", 390L),
        KungfuDefinition("kf_mon_3", "Thiên Yêu Thần Lôi Quyết", EastBranch.MONSTER_BLOODLINE, ItemGrade.EARTH, "Yêu Vương Lôi Đình", "Kích hoạt lôi đình bản mạng của lôi điểu thượng cổ.", 880L),
        KungfuDefinition("kf_mon_4", "Thái Cổ Chân Yêu Pháp Tướng", EastBranch.MONSTER_BLOODLINE, ItemGrade.HEAVEN, "Pháp Tướng Vạn Trượng", "Triệu hoán hư ảnh cự thú viễn cổ chấn nhiếp hồng hoang.", 2150L),
        KungfuDefinition("kf_mon_5", "Hỗn Độn Yêu Tổ Vô Thượng Điển", EastBranch.MONSTER_BLOODLINE, ItemGrade.APEX, "Yêu Tổ Hóa Thân", "Nắm giữ tạo hóa đại đạo của vạn linh yêu tộc.", 4700L)
    )

    fun getAllKungfu(): ImmutableList<KungfuDefinition> = persistentListOf(
        *CROSS_DAO_SCRIPTURES.toTypedArray(),
        *IMMORTAL_QI_CATALOG.toTypedArray(),
        *BUDDHIST_CATALOG.toTypedArray(),
        *DIVINE_CATALOG.toTypedArray(),
        *PRIMAL_BODY_CATALOG.toTypedArray(),
        *DEMONIC_CATALOG.toTypedArray(),
        *CONFUCIAN_CATALOG.toTypedArray(),
        *MONSTER_CATALOG.toTypedArray()
    )

    fun findKungfu(id: String): KungfuDefinition? = getAllKungfu().find { it.id == id }
}
