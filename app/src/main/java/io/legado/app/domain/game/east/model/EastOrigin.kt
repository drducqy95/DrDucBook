package io.legado.app.domain.game.east.model

/**
 * Xuất Thân Khởi Đầu của Tu Sĩ Đông Phương Cổ Đại
 */
enum class EastOrigin(
    val id: String,
    val title: String,
    val description: String,
    val initialSpiritStones: Long,
    val rootBoneBonus: Int,
    val fortuneBonus: Int,
    val startingItem: String
) {
    SECT_DISCIPLE(
        id = "SECT_DISCIPLE",
        title = "Thảo Căn Bái Sư (Ngoại Môn Đệ Tử)",
        description = "Sinh ra trong gia đình bình phàm, thông qua đại hội khảo nghiệm bái nhập tiên môn, có công pháp nhập môn và điểm tông môn.",
        initialSpiritStones = 50L,
        rootBoneBonus = 2,
        fortuneBonus = 1,
        startingItem = "Thanh Vân Kiếm Quyết Nhập Môn & Tông Môn Lệnh Bài"
    ),
    ARISTOCRAT_CLAN(
        id = "ARISTOCRAT_CLAN",
        title = "Thế Gia Tu Chân (Gia Tộc Thiếu Chủ)",
        description = "Xuất thân từ danh gia vọng tộc ngàn năm, tài nguyên sung túc, mang theo bảo vật gia truyền và linh đan thượng phẩm.",
        initialSpiritStones = 500L,
        rootBoneBonus = 3,
        fortuneBonus = 2,
        startingItem = "Gia Truyền Trúc Cơ Bảo Điển & 3 Viên Hoàng Cực Đan"
    ),
    ROGUE_CULTIVATOR(
        id = "ROGUE_CULTIVATOR",
        title = "Tán Tu Phiêu Bạt (Vô Môn Vô Phái)",
        description = "Không bị quy củ tông môn ràng buộc, bôn ba khắp giang hồ tàn tích, khí vận phi phàm, ý chí cầu sinh cực kỳ kiên cường.",
        initialSpiritStones = 100L,
        rootBoneBonus = 1,
        fortuneBonus = 5,
        startingItem = "Tàn Khuyết Bí Cảnh Bản Đồ & Trận Bàn Ẩn Tức"
    ),
    ALCHEMY_APPRENTICE(
        id = "ALCHEMY_APPRENTICE",
        title = "Đan Đồng Học Nghệ (Dược Viện Tập Sự)",
        description = "Sớm tiếp xúc với dược thảo dị hỏa, nắm vững thuộc tính thảo mộc, sở hữu tỷ lệ thành đan cao hơn thường nhân.",
        initialSpiritStones = 120L,
        rootBoneBonus = 1,
        fortuneBonus = 3,
        startingItem = "Thanh Đồng Đan Lô & Thảo Mộc Bách Khoa Toàn Thư"
    );
}
