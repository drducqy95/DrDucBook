package io.legado.app.domain.game.east.engine

import io.legado.app.domain.game.east.model.CultivatedPath
import io.legado.app.domain.game.east.model.DaoFruit
import io.legado.app.domain.game.east.model.EastBranch
import io.legado.app.domain.game.east.model.IncarnationType
import io.legado.app.domain.game.east.model.InnateTalent

/**
 * Thuật toán tính toán chỉ số Thể Chất, Thọ Nguyên & Chiến Lực động từ các hệ thống đồng tu
 */
object DynamicCultivationStatsEngine {

    data class CalculatedStats(
        val maxLifespanYears: Int, // -1 nếu là cây cỏ (vô cực)
        val maxHp: Long,
        val maxStamina: Float,
        val maxSpiritualPower: Long,
        val combatPower: Long,
        val compositeTitle: String,
    )

    fun calculateStats(
        incarnationType: IncarnationType,
        cultivatedPaths: List<CultivatedPath>,
        rootBone: Int,
        comprehension: Int,
        fortune: Int,
        daoHeart: Int,
        innateTalent: InnateTalent? = null,
        activeDaoFruits: List<DaoFruit> = emptyList(),
    ): CalculatedStats {
        // Cây cỏ: Vô cực thọ mệnh (-1)
        var maxLifespan = if (incarnationType == IncarnationType.PLANT) -1 else 80

        var baseHp = 1000L
        var baseStamina = 100f
        var baseQi = 100L
        var totalCombatPower = 150L

        // Cộng dồn chỉ số từ các nhánh đồng tu
        val branchTitles = mutableListOf<String>()

        cultivatedPaths.forEach { path ->
            val realm = path.realm
            val branch = path.branch

            branchTitles.add(realm.realmName)

            // Thọ nguyên đóng góp từ từng nhánh (nếu không phải cây cỏ)
            if (maxLifespan != -1) {
                val branchLifespan = when (branch.canonical()) {
                    EastBranch.IMMORTAL_QI -> (realm.baseLifespan * 0.8f).toInt()
                    EastBranch.PRIMAL_BODY -> (realm.baseLifespan * 0.5f).toInt()
                    EastBranch.DIVINE_FAITH -> (realm.baseLifespan * 0.7f).toInt()
                    EastBranch.BUDDHIST_MERIT -> (realm.baseLifespan * 0.6f).toInt()
                    EastBranch.CONFUCIAN_RIGHTEOUS -> (realm.baseLifespan * 0.4f).toInt()
                    EastBranch.MONSTER_BLOODLINE -> (realm.baseLifespan * 1.2f).toInt() // Yêu tu thọ dài
                    EastBranch.DEMONIC_BLOOD -> (realm.baseLifespan * 0.4f).toInt()
                    EastBranch.MORTAL_UNCOMMITTED -> 0
                    else -> (realm.baseLifespan * 0.5f).toInt()
                }
                maxLifespan = maxOf(maxLifespan, branchLifespan)
            }

            // Sinh mệnh & Thể lực
            when (branch.canonical()) {
                EastBranch.PRIMAL_BODY -> {
                    baseHp += (realm.powerTier.tierIndex * 400L)
                    baseStamina += (realm.powerTier.tierIndex * 30f)
                }
                EastBranch.BUDDHIST_MERIT -> {
                    baseHp += (realm.powerTier.tierIndex * 300L)
                }
                EastBranch.MONSTER_BLOODLINE -> {
                    baseHp += (realm.powerTier.tierIndex * 350L)
                    baseStamina += (realm.powerTier.tierIndex * 25f)
                }
                EastBranch.IMMORTAL_QI -> {
                    baseQi += (realm.powerTier.tierIndex * 500L)
                }
                else -> {}
            }

            // Chiến lực từ cảnh giới
            val branchCp = (realm.powerTier.statMultiplier * 300L).toLong()
            totalCombatPower += branchCp
        }

        // Tác động từ Thiên Phú Thần Thông (Yêu Tu)
        innateTalent?.let { talent ->
            if (talent.lifespanYearsBonus > 0 && maxLifespan != -1) {
                maxLifespan += talent.lifespanYearsBonus
            }
            if (talent.combatDamageBonusPercent > 0) {
                totalCombatPower = (totalCombatPower * (1f + talent.combatDamageBonusPercent)).toLong()
            }
        }

        // Tác động từ Đạo Quả mang theo
        activeDaoFruits.forEach { fruit ->
            if (fruit.lifespanYearsBonus > 0 && maxLifespan != -1) {
                maxLifespan += fruit.lifespanYearsBonus
            }
            if (fruit.combatPowerBonusPercent > 0) {
                totalCombatPower = (totalCombatPower * (1f + fruit.combatPowerBonusPercent)).toLong()
            }
        }

        // Tác động từ Căn Cốt & Thể Chất
        baseHp = (baseHp * (1f + rootBone / 100f)).toLong()
        totalCombatPower = (totalCombatPower * (1f + (comprehension + fortune) / 200f)).toLong()

        val compositeTitle = if (branchTitles.isEmpty()) "Phàm Nhân Tự Do"
        else branchTitles.take(2).joinToString(" • ")

        return CalculatedStats(
            maxLifespanYears = maxLifespan,
            maxHp = baseHp,
            maxStamina = baseStamina,
            maxSpiritualPower = baseQi,
            combatPower = totalCombatPower,
            compositeTitle = compositeTitle
        )
    }
}
