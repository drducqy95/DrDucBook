package io.legado.app.domain.game.core.algorithm

import io.legado.app.domain.game.core.model.PowerTier
import io.legado.app.domain.game.core.model.UniverseType
import kotlin.math.pow

/**
 * Động Cơ Đối Chiếu Chiến Lực Đa Hệ Thống (Cross-Realm Power Alignment Engine)
 * - Chuẩn hóa UCPT Tier 0..8, không đánh đồng cơ học
 * - Phân biệt rạch ròi: Luyện Khí (Tier 1) tuyệt đối không ngang hàng phàm nhân (Tier 0)
 * - Ma trận tương sinh tương khắc giữa 6 hệ thống vũ trụ
 */
object CrossRealmPowerAlignmentEngine {

    /**
     * Lấy tên cảnh giới chuẩn hóa theo UniverseType và PowerTier
     */
    fun getRealmTitle(universeType: UniverseType, tier: PowerTier): String {
        return tier.getRealmName(universeType)
    }

    /**
     * Tính toán Hệ số Ưu thế Chiến đấu giữa Kẻ Tấn Công và Kẻ Phòng Thủ
     * - Chênh lệch Tier đóng vai trò quyết định áp đảo (hệ số lũy thừa 2.5x mỗi bậc)
     * - Cùng Tier áp dụng ma trận tương khắc đặc thù
     */
    fun calculateAdvantageFactor(
        attackerTier: PowerTier,
        attackerUniverse: UniverseType,
        defenderTier: PowerTier,
        defenderUniverse: UniverseType
    ): Double {
        val tierDiff = attackerTier.tierIndex - defenderTier.tierIndex

        // Hệ số chênh lệch cảnh giới
        val baseTierMultiplier = if (tierDiff >= 0) {
            2.5.pow(tierDiff.toDouble())
        } else {
            (1.0 / 2.5).pow((-tierDiff).toDouble())
        }

        // Ma trận tương khắc giữa các hệ thống khi ở cùng hoặc cận cảnh giới (khoảng cách <= 1 tier)
        var universeCounterModifier = 1.0

        if (kotlin.math.abs(tierDiff) <= 1) {
            when (attackerUniverse) {
                UniverseType.EASTERN_ANCIENT -> {
                    // Tiên đạo linh thức công kích buồng lái phi thuyền mech
                    if (defenderUniverse == UniverseType.SCIFI_SPACE && attackerTier.tierIndex >= 3) {
                        universeCounterModifier += 0.25 // Thần thức trực tiếp chấn thương Pilot
                    }
                    // Tiên đạo chính khí khắc tà ma
                    if (defenderUniverse == UniverseType.CTHULHU_HORROR) {
                        universeCounterModifier += 0.20
                    }
                }
                UniverseType.WESTERN_ANCIENT -> {
                    // Thánh điện kỵ sĩ thánh quang diệt tà ma và hỗn mang
                    if (defenderUniverse == UniverseType.CTHULHU_HORROR || defenderUniverse == UniverseType.WARHAMMER_DARK) {
                        universeCounterModifier += 0.25
                    }
                }
                UniverseType.SCIFI_SPACE -> {
                    // Hỏa lực pháo hạt nhân tầm xa áp chế võ giả/kiếm tu sơ cấp
                    if ((defenderUniverse == UniverseType.EASTERN_ANCIENT || defenderUniverse == UniverseType.WESTERN_ANCIENT) && defenderTier.tierIndex <= 2) {
                        universeCounterModifier += 0.30
                    }
                }
                UniverseType.CTHULHU_HORROR -> {
                    // Ô nhiễm thần trí cực mạnh với kẻ không có tâm tính kiên định
                    if (defenderUniverse == UniverseType.SCIFI_SPACE) {
                        universeCounterModifier += 0.35 // Dân khoa học công nghệ dễ sụp đổ Sanity
                    }
                }
                UniverseType.WARHAMMER_DARK -> {
                    // Giáp năng lượng và vũ khí xích cưa cuồng bạo
                    if (defenderUniverse == UniverseType.WESTERN_ANCIENT && defenderTier.tierIndex <= 2) {
                        universeCounterModifier += 0.25
                    }
                }
                UniverseType.PRIMORDIAL_HONG_HOANG -> {
                    // Thần ma Bàn Cổ thể phách áp đảo thiên địa
                    universeCounterModifier += 0.20
                }
            }
        }

        return baseTierMultiplier * universeCounterModifier
    }

    /**
     * So sánh chi tiết hai thực thể để đưa ra kết luận chiến lực
     */
    fun compareCombatants(
        entityAName: String,
        tierA: PowerTier,
        universeA: UniverseType,
        entityBName: String,
        tierB: PowerTier,
        universeB: UniverseType
    ): String {
        val factor = calculateAdvantageFactor(tierA, universeA, tierB, universeB)
        val realmA = getRealmTitle(universeA, tierA)
        val realmB = getRealmTitle(universeB, tierB)

        return when {
            factor >= 10.0 -> "$entityAName ($realmA) áp đảo hoàn toàn, nghiền nát $entityBName ($realmB) như sâu kiến (Chênh lệch: ${String.format("%.1f", factor)}x)!"
            factor >= 2.0 -> "$entityAName ($realmA) chiếm ưu thế áp đảo trước $entityBName ($realmB) (Ưu thế: ${String.format("%.1f", factor)}x)."
            factor >= 1.1 -> "$entityAName ($realmA) nhỉnh hơn một bậc nhờ ưu thế cảnh giới / đặc tính thế giới."
            factor <= 0.1 -> "$entityAName ($realmA) hoàn toàn bất lực trước uy áp vĩ đại của $entityBName ($realmB)!"
            factor <= 0.5 -> "$entityAName ($realmA) lép vế nặng nề trước $entityBName ($realmB)."
            else -> "Hai bên thế trận giằng co ngang ngửa, cục diện cân bằng khó đoán!"
        }
    }
}
