package io.legado.app.domain.game.east.model

/**
 * 4 Loại Địa Danh Tiên Hiệp Đặc Thù Đông Phương
 */
enum class EastLocationType(val displayName: String, val baseDanger: Int) {
    TOWN_AND_MARKET("Thành Trì & Phường Thị Tu Chân", 1),
    SECT_STRONGHOLD("Sơn Môn Tông Phái", 2),
    PERILOUS_WILDERNESS("Hiểm Địa / Rừng Sâu Yêu Thú", 3),
    ANCIENT_RUINS("Động Phủ Vô Chủ & Tàn Tích Cổ", 4)
}

/**
 * 7 Lựa Chọn Tương Tác Thành Trấn MUD Đông Phương
 */
enum class EastTownOption(val id: Int, val title: String, val description: String) {
    INQUIRE_FOLK(1, "Thăm Hỏi Dân Chúng", "Trò chuyện cùng phàm nhân và tu sĩ vãng lai, nghe ngóng phong thổ kỳ ngộ."),
    TEA_HOUSE(2, "Trà Lâu Giang Hồ", "Nhâm nhi linh trà, ngóng tin tức bí cảnh di tích và biến động tông môn."),
    INN_REST(3, "Khách Điếm Nghỉ Ngơi", "Thuê phòng thượng hạng đả tọa, tiêu hao ngân lượng/linh thạch hồi phục 100% thể lực."),
    MARKET_BAZAAR(4, "Phường Thị Tu Chân", "Giao dịch linh đan, pháp bảo, khoáng thạch, tham gia đấu giá hội và ký gửi."),
    CASINO_GAMBLE(5, "Đấu Trường & Sòng Bạc", "Thử tài đoán xúc xắc dựa vào cơ duyên khí vận tranh đoạt linh thạch."),
    CLINIC_HEAL(6, "Y Quán Đan Y", "Mời danh y đan sư chữa trị rạn nứt kinh mạch, thanh lọc độc chướng yêu thú."),
    BOUNTY_BOARD(7, "Bảng Treo Thưởng Tông Môn", "Nhận thưởng nhiệm vụ trảm yêu trừ ma, hái thuốc hộ tống tích lũy công đức.")
}

/**
 * 4 Tabs của Phường Thị Tu Chân
 */
enum class MarketTab(val title: String) {
    BUY("Thu Mua Đan Dược & Phù Lục"),
    SELL("Thanh Lý Chiến Lợi Phẩm"),
    AUCTION("Đấu Giá Hội Vạn Bảo"),
    CONSIGNMENT("Ký Gửi Hàng Hóa")
}

/**
 * Nhiệm vụ Bảng Treo Thưởng
 */
data class BountyTask(
    val taskId: String,
    val title: String,
    val description: String,
    val targetNodeId: String,
    val rewardSpiritStones: Long,
    val rewardKarmaPoints: Long,
    val requiredTier: Int = 1,
    val isCompleted: Boolean = false
)

/**
 * Kết quả tương tác Thành trấn
 */
data class TownInteractionResult(
    val option: EastTownOption,
    val isSuccess: Boolean,
    val staminaRecovered: Float = 0f,
    val spiritStonesDelta: Long = 0L,
    val injuryHealed: Int = 0,
    val narrativeLog: String,
    val discoveredClue: String? = null
)
