package io.legado.app.domain.game.east.engine

import io.legado.app.domain.game.core.model.CultivationStats
import io.legado.app.domain.game.core.model.MapNode
import io.legado.app.domain.game.east.model.BountyTask
import io.legado.app.domain.game.east.model.EastTownOption
import io.legado.app.domain.game.east.model.MarketTab
import io.legado.app.domain.game.east.model.TownInteractionResult
import java.util.Random

/**
 * Động Cơ Tương Tác Thành Trấn 7 Lựa Chọn (East Town Interaction Engine)
 * Xử lý logic chuẩn MUD cho 7 tùy chọn tại các cứ điểm Đông Phương Cổ Đại
 */
object EastTownInteractionEngine {

    const val INN_COST_SPIRIT_STONES = 5L
    const val CLINIC_HEAL_COST_PER_POINT = 2L

    /**
     * Tương tác với Thành trấn theo 1 trong 7 lựa chọn
     */
    fun interactWithTown(
        node: MapNode,
        option: EastTownOption,
        stats: CultivationStats,
        currentSpiritStones: Long,
        marketTab: MarketTab? = null,
        gambleWager: Long = 10L,
        random: Random = Random()
    ): TownInteractionResult {
        return when (option) {
            EastTownOption.INQUIRE_FOLK -> {
                val rumors = listOf(
                    "Nghe nói phía Tây Bắc trong Hắc Phong Lâm xuất hiện dị tượng hà quang, nghi có linh thảo ngàn năm xuất thế!",
                    "Gần đây Lôi Ngục Tông và Cửu U Môn tranh đoạt một tòa linh khoáng, chiến sự vô cùng căng thẳng.",
                    "Một vị đan sư thần bí vừa ghé qua phường thị, bán ra vài viên Trúc Cơ Đan cực phẩm rồi phi thăng rời đi."
                )
                val clue = rumors[random.nextInt(rumors.size)]
                TownInteractionResult(
                    option = option,
                    isSuccess = true,
                    narrativeLog = "Trò chuyện cùng lão trượng phàm nhân tại ${node.name}: '$clue'",
                    discoveredClue = clue
                )
            }

            EastTownOption.TEA_HOUSE -> {
                TownInteractionResult(
                    option = option,
                    isSuccess = true,
                    spiritStonesDelta = -1L,
                    narrativeLog = "Thưởng thức một ấm Bích Loa Xuân tại trà quán ${node.name}. Thần thức sảng khoái, thu thập được phong thanh về động phủ di tích sắp khai mở!"
                )
            }

            EastTownOption.INN_REST -> {
                if (currentSpiritStones >= INN_COST_SPIRIT_STONES) {
                    val recovery = 100f - stats.stamina
                    TownInteractionResult(
                        option = option,
                        isSuccess = true,
                        staminaRecovered = recovery,
                        spiritStonesDelta = -INN_COST_SPIRIT_STONES,
                        narrativeLog = "Thuê phòng tĩnh thất tại Tiên Khách Điếm ${node.name}, điều tức trọn một đêm. Khí lực và thể lực hồi phục 100% hoàn mỹ!"
                    )
                } else {
                    TownInteractionResult(
                        option = option,
                        isSuccess = false,
                        narrativeLog = "Linh thạch không đủ để thuê phòng tĩnh thất tại ${node.name} (Cần $INN_COST_SPIRIT_STONES linh thạch)!"
                    )
                }
            }

            EastTownOption.MARKET_BAZAAR -> {
                val tab = marketTab ?: MarketTab.BUY
                val log = when (tab) {
                    MarketTab.BUY -> "Dạo quanh sạp hàng phường thị ${node.name}: Linh đan, bùa chú, dược thảo bày la liệt."
                    MarketTab.SELL -> "Giao dịch cùng chưởng quầy vạn bảo phường: Thanh lý khoáng thạch chiến lợi phẩm thu về linh thạch."
                    MarketTab.AUCTION -> "Đại sảnh đấu giá ngàn người tấp nập, định kỳ 3 năm một lần khai mở tranh đoạt bảo vật."
                    MarketTab.CONSIGNMENT -> "Ký gửi vật phẩm tại thương hội, chờ đợi tu sĩ hữu duyên trả giá."
                }
                TownInteractionResult(
                    option = option,
                    isSuccess = true,
                    narrativeLog = log
                )
            }

            EastTownOption.CASINO_GAMBLE -> {
                if (currentSpiritStones < gambleWager) {
                    TownInteractionResult(
                        option = option,
                        isSuccess = false,
                        narrativeLog = "Linh thạch mang theo không đủ $gambleWager để đặt cược sòng bạc!"
                    )
                } else {
                    // Cơ duyên khí vận ảnh hưởng tỷ lệ thắng
                    val winChance = (0.45f + (stats.fortune / 100f)).coerceIn(0.20f, 0.80f)
                    val win = random.nextFloat() < winChance
                    if (win) {
                        val reward = gambleWager * 2
                        TownInteractionResult(
                            option = option,
                            isSuccess = true,
                            spiritStonesDelta = reward - gambleWager,
                            narrativeLog = "Khí vận hanh thông! Đổ xúc xắc ra tam tài đại thắng, thu về $reward linh thạch!"
                        )
                    } else {
                        TownInteractionResult(
                            option = option,
                            isSuccess = false,
                            spiritStonesDelta = -gambleWager,
                            narrativeLog = "Vận khí không thuận, xúc xắc điểm số bất lợi, mất trắng $gambleWager linh thạch!"
                        )
                    }
                }
            }

            EastTownOption.CLINIC_HEAL -> {
                val injuryToHeal = stats.injuryLevel
                if (injuryToHeal <= 0) {
                    TownInteractionResult(
                        option = option,
                        isSuccess = true,
                        narrativeLog = "Đan sư bắt mạch mỉm cười: 'Kinh mạch đạo hữu lành lặn thông suốt, không có thương tật cần chữa trị!'"
                    )
                } else {
                    val cost = injuryToHeal * CLINIC_HEAL_COST_PER_POINT
                    if (currentSpiritStones >= cost) {
                        TownInteractionResult(
                            option = option,
                            isSuccess = true,
                            injuryHealed = injuryToHeal,
                            spiritStonesDelta = -cost,
                            narrativeLog = "Đan y châm cứu khai thông kỳ kinh, dùng linh dược chữa lành toàn bộ rạn nứt kinh mạch! Tổn phí $cost linh thạch."
                        )
                    } else {
                        TownInteractionResult(
                            option = option,
                            isSuccess = false,
                            narrativeLog = "Linh thạch không đủ để mời đan y trị liệu vết thương (Yêu cầu $cost linh thạch)!"
                        )
                    }
                }
            }

            EastTownOption.BOUNTY_BOARD -> {
                TownInteractionResult(
                    option = option,
                    isSuccess = true,
                    narrativeLog = "Kiểm tra Bảng Treo Thưởng tại ${node.name}: Đang có các cáo thị diệt trừ yêu thú và thu thập linh thảo ngàn năm thưởng linh thạch hậu hĩnh!"
                )
            }
        }
    }
}
