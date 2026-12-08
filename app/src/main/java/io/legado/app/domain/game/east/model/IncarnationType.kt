package io.legado.app.domain.game.east.model

import androidx.compose.runtime.Stable

/**
 * Hình thái giáng sinh thực tế của sinh mệnh trong cõi luân hồi
 */
@Stable
enum class IncarnationType(
    val id: String,
    val title: String,
    val canMoveFreely: Boolean,
    val description: String,
) {
    HUMAN(
        id = "HUMAN",
        title = "Nhân Loại",
        canMoveFreely = true,
        description = "Thân mang huyết nhục phàm thai, tự do lữ hành chư thiên, linh hoạt đốn ngộ."
    ),
    BEAST(
        id = "BEAST",
        title = "Dã Thú / Linh Thú",
        canMoveFreely = true,
        description = "Thân là dị thú sơn lâm, săn mồi sinh tồn, tìm linh thảo luyện hóa hoành cốt mở khóa Yêu Tu."
    ),
    PLANT(
        id = "PLANT",
        title = "Thảo Mộc / Cổ Thụ",
        canMoveFreely = false,
        description = "Thân là cây cỏ cắm rễ bất động, không trần thọ nguyên, thổ nạp sương sớm linh khí đợi chờ ngàn năm đắc đạo."
    ),
    DEVA_CELESTIAL(
        id = "DEVA_CELESTIAL",
        title = "Thiên Nhân Quý Tử",
        canMoveFreely = true,
        description = "Con cái của đại năng Tiên Nhân Tier 6+, tiên thiên linh thể, xuất phát điểm vương giả."
    ),
    ASURA_WARRIOR(
        id = "ASURA_WARRIOR",
        title = "Chiến Binh Tu La",
        canMoveFreely = true,
        description = "Sinh ra giữa huyết sát chiến trường, chiến lực cuồng bạo, tu luyện Sát Đạo Tu La."
    ),
    PRETA_GHOST(
        id = "PRETA_GHOST",
        title = "Ngạ Quỷ Dạ Xoa",
        canMoveFreely = true,
        description = "Thân quỷ khô gầy đói khát, kháng 50% vật lý, tu Quỷ Đạo thôn phệ âm khí để sinh tồn."
    ),
    NARAKA_SOUL(
        id = "NARAKA_SOUL",
        title = "Minh Giới U Hồn",
        canMoveFreely = true,
        description = "Chân linh u hồn rèn giũa trong ngục tối, miễn nhiễm vật lý và độc tố, đánh thẳng hồn phách."
    );
}
