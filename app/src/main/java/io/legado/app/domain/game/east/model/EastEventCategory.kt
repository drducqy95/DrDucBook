package io.legado.app.domain.game.east.model

/**
 * 8 Danh Mục Sự Kiện Thế Giới Đặc Thù Đông Phương Cổ Đại
 */
enum class EastEventCategory(
    val id: String,
    val title: String,
    val description: String,
    val isCountDownActive: Boolean = false,
    val defaultDurationYears: Int = 1
) {
    BEAST_HORDE_INVASION(
        id = "BEAST_HORDE_INVASION",
        title = "Yêu Thú Triều Tấn Công Thành Trì",
        description = "Thập Vạn Đại Sơn bạo phát thú triều, hàng vạn yêu thú cuồng nộ vây hãm thành trì biên cương.",
        isCountDownActive = true,
        defaultDurationYears = 2
    ),
    CELESTIAL_PHENOMENON(
        id = "CELESTIAL_PHENOMENON",
        title = "Thiên Địa Dị Tượng & Vẫn Thạch",
        description = "Sao băng rơi xuống đỉnh tuyết sơn, xuất hiện vẫn thiết thái cổ và hoa sen tuyết vạn năm.",
        isCountDownActive = true,
        defaultDurationYears = 1
    ),
    ANCIENT_RUINS_UNVEILED(
        id = "ANCIENT_RUINS_UNVEILED",
        title = "Bí Cảnh Tiên Nhân Xuất Thế",
        description = "Động phủ đại năng thượng cổ kết giới suy yếu, khai mở trong 3 năm đón tu sĩ cửu châu tranh đoạt truyền thừa.",
        isCountDownActive = true,
        defaultDurationYears = 3
    ),
    TREASURE_PURSUIT(
        id = "TREASURE_PURSUIT",
        title = "Đoạt Bảo Bị Truy Sát Vạn Dặm",
        description = "Chí bảo lộ tướng dẫn tới các thế gia vọng tộc và ma đầu phát lệnh truy sát không chết không thôi.",
        isCountDownActive = false
    ),
    DEMONIC_BLOOD_SACRIFICE(
        id = "DEMONIC_BLOOD_SACRIFICE",
        title = "Ma Đạo Huyết Tế Luyện Ma Khí",
        description = "Tà tu ma môn đồ sát thôn trang để luyện chế Vạn Hồn Phiên. Người chơi có thể trừng ác hoặc bái nhập ma đạo.",
        isCountDownActive = false
    ),
    CENTENNIAL_AUCTION(
        id = "CENTENNIAL_AUCTION",
        title = "Thương Hội Đấu Giá Trăm Năm",
        description = "Vạn Bảo Thương Hội mở đại hội đấu giá tại hoàng đô, xuất hiện đan dược phá cảnh và pháp bảo thiên giai.",
        isCountDownActive = true,
        defaultDurationYears = 1
    ),
    TAOIST_PARTNER_DESTINY(
        id = "TAOIST_PARTNER_DESTINY",
        title = "Nhân Duyên Đạo Lữ Song Tu",
        description = "Gặp gỡ hồng nhan tri kỷ trong bí cảnh hoạn nạn, kết tóc đồng tâm, cùng nhau song tu vượt qua kiếp nạn.",
        isCountDownActive = false
    ),
    SECT_TERRITORIAL_WAR(
        id = "SECT_TERRITORIAL_WAR",
        title = "Chiến Tranh Tông Môn Tranh Đoạt Linh Mạch",
        description = "Hai đại tông môn khai chiến kịch liệt tranh giành quyền sở hữu mỏ linh thạch cực phẩm ngàn năm.",
        isCountDownActive = true,
        defaultDurationYears = 3
    )
}
