package io.legado.app.domain.game.east.model

import androidx.compose.runtime.Stable

/**
 * Lục Đạo Luân Hồi (Six Realms of Samsara)
 */
@Stable
enum class SixRealms(
    val id: String,
    val displayName: String,
    val iconEmoji: String,
    val description: String,
    val requiredMeritKarmaDesc: String,
    val innateAdvantage: String,
) {
    DEVA(
        id = "DEVA",
        displayName = "Thiên Nhân Đạo",
        iconEmoji = "👑",
        description = "Chuyển sinh làm con cái của NPC Tiên Nhân / Chân Thần Tier 6+, thức tỉnh Tiên Thiên Linh Thể, ngậm ngọc mà sinh, phúc báo vô lượng.",
        requiredMeritKarmaDesc = "Đại công đức (Công Đức - Nghiệp Lực ≥ 300)",
        innateAdvantage = "Bẩm sinh Căn Cốt & Ngộ Tính ≥ 85, Khí Vận Hoàng Kim, Thọ nguyên ban đầu 200+ năm."
    ),
    HUMAN(
        id = "HUMAN",
        displayName = "Nhân Đạo",
        iconEmoji = "👤",
        description = "Chuyển sinh làm người bình thường phàm thai, tiềm năng ngẫu nhiên, ngộ tính linh hoạt nhất, có thể tự do tầm đạo và đồng tu nhiều hệ thống.",
        requiredMeritKarmaDesc = "Công đức nghiệp lực quân bình",
        innateAdvantage = "Tiềm năng phát triển vô hạn, linh hoạt bái nhập mọi tông môn thế lực."
    ),
    ANIMAL_PLANT(
        id = "ANIMAL_PLANT",
        displayName = "Súc Sinh Đạo",
        iconEmoji = "🐾",
        description = "Chuyển sinh thành Dã Thú (săn mồi sinh tồn, luyện hoành cốt thành Yêu Tu) hoặc Cây Cỏ (bất động, không trần thọ nguyên, kiên trì ngàn năm khai mở linh trí).",
        requiredMeritKarmaDesc = "Nghiệp si mê, sát sinh vô độ hoặc thiếu huệ căn",
        innateAdvantage = "Sở hữu Thiên Phú Thần Thông gắn với 50 chủng tộc; Cây cỏ không có trần thọ nguyên."
    ),
    ASURA(
        id = "ASURA",
        displayName = "A Tu La Đạo",
        iconEmoji = "⚔️",
        description = "Chuyển sinh thành Chiến Binh Tula giữa chiến trường huyết sát, cuồng bạo hiếu chiến, tu luyện Sát Đạo Tu La hấp thu chiến ý để đột phá.",
        requiredMeritKarmaDesc = "Sát nghiệp sâu nặng nhưng có đạo tâm cương trực",
        innateAdvantage = "+50% Sát thương vật lý và bạo kích; hấp thu huyết sát chiến trường tăng tu vi."
    ),
    PRETA(
        id = "PRETA",
        displayName = "Ngạ Quỷ Đạo",
        iconEmoji = "👻",
        description = "Chuyển sinh thành Ngạ Quỷ (Dạ Xoa / Quỷ Đói), vĩnh viễn đói khát chân nguyên, kháng 50% sát thương vật lý, tu Quỷ Đạo thôn phệ âm khí.",
        requiredMeritKarmaDesc = "Nghiệp tham lam, vơ vét của cải kiếp trước",
        innateAdvantage = "Kháng 50% sát thương vật lý, di chuyển xuyên qua địa hình hiểm trở."
    ),
    NARAKA(
        id = "NARAKA",
        displayName = "Địa Ngục Đạo",
        iconEmoji = "🌋",
        description = "Chuyển sinh thành U Hồn khổ tu trong hỏa ngục, hàn băng ngục để rèn giũa chân linh tiêu trừ tội nghiệt, miễn nhiễm vật lý và độc tố, đánh thẳng linh hồn.",
        requiredMeritKarmaDesc = "Đại tội ác kiếp trước",
        innateAdvantage = "Miễn nhiễm 100% đòn đánh vật lý & độc tố; công kích đánh trực tiếp vào hồn phách."
    );
}
