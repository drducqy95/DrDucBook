package io.legado.app.domain.game.east.model

/**
 * Ma trận Tương Sinh Tương Khắc giữa các Cõi Luân Hồi & Hệ Thống Tu Chân
 */
object CosmicCounterMatrix {

    data class CounterResult(
        val damageMultiplier: Float,
        val narrativeNote: String? = null
    )

    /**
     * Tính toán hệ số sát thương và ghi chú tương khắc giữa kẻ tấn công và phòng thủ
     */
    fun calculateAffinityMultiplier(
        attackerRealm: SixRealms,
        defenderRealm: SixRealms,
        attackerBranches: List<EastBranch> = emptyList(),
        defenderBranches: List<EastBranch> = emptyList()
    ): CounterResult {
        // 1. Kiểm tra Phật Đạo / Nho Đạo khắc chế Ma, Quỷ, U Hồn, Tu La
        val isAttackerHoly = attackerBranches.any { it == EastBranch.BUDDHIST || it == EastBranch.CONFUCIAN }
        val isDefenderUnderworld = defenderRealm == SixRealms.PRETA || defenderRealm == SixRealms.NARAKA || defenderRealm == SixRealms.ASURA

        if (isAttackerHoly && isDefenderUnderworld) {
            return CounterResult(
                damageMultiplier = 1.60f,
                narrativeNote = "【Khắc Chế Tuyệt Đối】Chính khí Hạo Nhiên & Phật Quang Phổ Chiếu thiêu rụi tà ma oán khí (+60% Sát thương)!"
            )
        }

        // 2. Thiên Nhân khắc chế Địa Ngục & Ngạ Quỷ
        if (attackerRealm == SixRealms.DEVA && (defenderRealm == SixRealms.NARAKA || defenderRealm == SixRealms.PRETA)) {
            return CounterResult(
                damageMultiplier = 1.50f,
                narrativeNote = "【Thiên Quang Áp Chế】Tiên quang thánh khiết thiêu đốt âm hồn quỷ mị (+50% Sát thương)!"
            )
        }

        // 3. A Tu La khắc chế Thiên Nhân
        if (attackerRealm == SixRealms.ASURA && defenderRealm == SixRealms.DEVA) {
            return CounterResult(
                damageMultiplier = 1.35f,
                narrativeNote = "【Sát Khí Phá Thiên】Sát khí Tu La ăn mòn tiên quang hộ thể của Thiên Nhân (+35% Sát thương)!"
            )
        }

        // 4. Ngạ Quỷ / U Hồn khắc chế Phàm Nhân
        if ((attackerRealm == SixRealms.NARAKA || attackerRealm == SixRealms.PRETA) && defenderRealm == SixRealms.HUMAN) {
            val isDefenderCultivator = defenderBranches.any { it != EastBranch.UNCOMMITTED }
            if (!isDefenderCultivator) {
                return CounterResult(
                    damageMultiplier = 1.40f,
                    narrativeNote = "【Câu Hồn Đoạt Phách】Âm khí xâm lấn phàm thai chưa nhập đạo (+40% Sát thương)!"
                )
            }
        }

        // 5. Yêu Tu sợ Thiên Lôi & Chân Hỏa
        val isDefenderBeast = defenderRealm == SixRealms.ANIMAL_PLANT || defenderBranches.contains(EastBranch.MONSTER_DAO)
        val isAttackerImmortal = attackerBranches.contains(EastBranch.IMMORTAL_QI)
        if (isDefenderBeast && isAttackerImmortal) {
            return CounterResult(
                damageMultiplier = 1.30f,
                narrativeNote = "【Lôi Pháp Tru Yêu】Lôi pháp tiên gia đánh thẳng vào hoành cốt mộc linh (+30% Sát thương)!"
            )
        }

        return CounterResult(damageMultiplier = 1.0f)
    }
}
