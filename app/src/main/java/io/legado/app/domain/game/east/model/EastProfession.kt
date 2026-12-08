package io.legado.app.domain.game.east.model

/**
 * 9 Nghề Nghiệp Phụ Trợ Đông Phương Cổ Đại
 */
enum class EastProfessionType(
    val id: String,
    val displayName: String,
    val description: String,
    val craftItemType: String
) {
    ALCHEMY("ALCHEMY", "Luyện Đan Sư", "Hái lượm linh thảo, phối chế đan phương, dẫn dị hỏa luyện chế đan dược phá cảnh và hồi phục.", "Linh Đan"),
    BLACKSMITH("BLACKSMITH", "Luyện Khí Sư", "Nung chảy huyền thiết, tinh kim, linh phôi rèn đúc phi kiếm, hộ giáp và pháp bảo bản mệnh.", "Pháp Bảo"),
    FORMATION("FORMATION", "Trận Pháp Sư", "Khắc họa trận văn, bày bố linh thạch, kích hoạt tụ linh trận, hộ sơn đại trận và mê tung sát trận.", "Trận Bàn"),
    TALISMAN("TALISMAN", "Phù Lục Sư", "Vẽ chu sa trên hoàng chỉ ngưng tụ chân ngôn phù chú công kích, phòng hộ hoặc độn thổ viễn hành.", "Linh Phù"),
    BEAST_TAMER("BEAST_TAMER", "Ngự Thú Sư", "Ký kết linh hồn huyết khế, thuần dưỡng dị thú thượng cổ làm tọa kỵ và hộ thể chiến sủng.", "Chiến Sủng"),
    PUPPETEER("PUPPETEER", "Khôi Lỗi Sư", "Chế tác rối gỗ huyền cơ, kim cương mộc nhân thay thế bản thân tác chiến hoặc chịu sát thương chí mạng.", "Cơ Quan Khôi Lỗi"),
    GU_MASTER("GU_MASTER", "Cổ Thuật Sư", "Nuôi cấy độc trùng biến dị (Thực Mệnh Cổ, Kim Tằm Cổ, Huyết Cổ) trong huyết nhục để thi triển kỳ thuật.", "Cổ Trùng"),
    GEOMANCY("GEOMANCY", "Tầm Bảo Phong Thủy", "Đoán định long mạch, tầm linh đoạt mạch, phá giải cấm chế lăng mộ thượng cổ khai quật chí bảo.", "Long Mạch La Bàn"),
    SPIRIT_FARMER("SPIRIT_FARMER", "Linh Thực Phu", "Gieo trồng thảo dược ngàn năm, linh cốc, tưới tiêu bằng linh tuyền bồi bổ tài nguyên cho tông môn.", "Linh Dược Viên");
}

/**
 * Cấp bậc thành thạo nghề nghiệp (1 đến 9 Phẩm)
 */
enum class ProfessionRank(val rankIndex: Int, val title: String, val craftSuccessBonus: Float) {
    RANK_1(1, "Học Đồ Sơ Cấp (Nhất Phẩm)", 0.05f),
    RANK_2(2, "Nhập Môn (Nhị Phẩm)", 0.10f),
    RANK_3(3, "Thuần Thục (Tam Phẩm)", 0.15f),
    RANK_4(4, "Đại Sư Sơ Giai (Tứ Phẩm)", 0.20f),
    RANK_5(5, "Đại Sư Trung Giai (Ngũ Phẩm)", 0.25f),
    RANK_6(6, "Đại Sư Đỉnh Phong (Lục Phẩm)", 0.30f),
    RANK_7(7, "Tông Sư Thần Phẩm (Thất Phẩm)", 0.40f),
    RANK_8(8, "Đại Tông Sư (Bát Phẩm)", 0.50f),
    RANK_9(9, "Thánh Cấp Tạo Hóa (Cửu Phẩm)", 0.65f)
}

/**
 * Hồ sơ Nghề nghiệp của một Nhân vật
 */
data class EastProfession(
    val type: EastProfessionType,
    val rank: ProfessionRank = ProfessionRank.RANK_1,
    val exp: Long = 0L,
    val maxExpForNextRank: Long = 500L,
    val unlockedRecipes: List<String> = emptyList()
)
