package io.legado.app.domain.game.east.engine

import io.legado.app.domain.game.core.model.GameEntityDomain
import io.legado.app.domain.game.east.model.*
import java.util.Random

/**
 * Động Cơ Đấu Pháp Theo Lượt 4-Slot Kỹ Năng & Ma Trận Tương Sinh Tương Khắc (East Combat Engine)
 */
object EastCombatEngine {

    /**
     * Mô phỏng một hiệp đấu giữa bên tấn công và bên phòng thủ
     */
    fun executeCombatTurn(
        attacker: GameEntityDomain,
        attackerSkill: CombatSkill,
        defender: GameEntityDomain,
        defenderSkill: CombatSkill,
        roundNumber: Int,
        attackerRealm: SixRealms = SixRealms.HUMAN,
        defenderRealm: SixRealms = SixRealms.HUMAN,
        random: Random = Random()
    ): CombatTurnRound {
        // 1. Kiểm tra né đòn
        val dodgeChance = (defenderSkill.dodgeBonus + (defender.stats.speed / 200f)).coerceIn(0.05f, 0.90f)
        val isDodged = random.nextFloat() < dodgeChance

        var damageToDefender = 0L
        var traumaInflicted: PermanentTrauma? = null
        val attackerLog: String

        // Kiểm tra tương sinh tương khắc giữa 2 cõi
        val affinity = CosmicCounterMatrix.calculateAffinityMultiplier(attackerRealm, defenderRealm)

        if (isDodged) {
            attackerLog = "${attacker.name} thi triển [${attackerSkill.name}] nhưng bị ${defender.name} dùng thân pháp né tránh ngoạn mục!"
        } else {
            // Tính toán sát thương kèm hệ số tương khắc
            val rawAttack = attacker.stats.attack * attackerSkill.baseDamageMultiplier * affinity.damageMultiplier
            val defenseMitigation = defender.stats.defense * 0.5
            val netDamage = (rawAttack - defenseMitigation).toLong().coerceAtLeast(10L)
            damageToDefender = netDamage

            // Kiểm tra gây Ám Thương Vĩnh Viễn
            val traumaChance = attackerSkill.traumaInflictChance
            if (random.nextFloat() < traumaChance) {
                val traumas = PermanentTrauma.entries
                traumaInflicted = traumas[random.nextInt(traumas.size)]
            }

            val note = affinity.narrativeNote?.let { " $it" } ?: ""
            attackerLog = "${attacker.name} tung chiêu [${attackerSkill.name}] đánh trúng ${defender.name}, gây ra $netDamage điểm sát thương!$note" +
                    (if (traumaInflicted != null) " Xuất hiện đòn chí mạng xé rách khí hải! Gây ra Ám Thương Vĩnh Viễn: [${traumaInflicted.title}]!" else "")
        }

        // 2. Bên phòng thủ phản kích (nếu còn HP)
        var damageToAttacker = 0L
        val defenderLog: String
        val remainingDefenderHp = defender.stats.hp - damageToDefender

        if (remainingDefenderHp > 0) {
            val counterRaw = defender.stats.attack * defenderSkill.baseDamageMultiplier * 0.7
            val counterDefense = attacker.stats.defense * 0.5
            damageToAttacker = (counterRaw - counterDefense).toLong().coerceAtLeast(5L)
            defenderLog = "${defender.name} phản kích bằng [${defenderSkill.name}], trả đòn $damageToAttacker sát thương lên ${attacker.name}!"
        } else {
            defenderLog = "${defender.name} trọng thương ngã gục, không thể phản kích!"
        }

        val isEnded = (remainingDefenderHp <= 0) || (attacker.stats.hp - damageToAttacker <= 0)
        val winner = if (isEnded) {
            if (remainingDefenderHp <= 0) attacker.name else defender.name
        } else null

        return CombatTurnRound(
            roundNumber = roundNumber,
            attackerActionLog = attackerLog,
            defenderActionLog = defenderLog,
            damageDealtToDefender = damageToDefender,
            damageDealtToAttacker = damageToAttacker,
            traumaInflictedOnDefender = traumaInflicted,
            isCombatEnded = isEnded,
            winnerName = winner
        )
    }

    /**
     * Mô phỏng trọn vẹn trận đấu
     */
    fun simulateFullCombat(
        entityA: GameEntityDomain,
        loadoutA: EastCombatLoadout,
        entityB: GameEntityDomain,
        loadoutB: EastCombatLoadout,
        realmA: SixRealms = SixRealms.HUMAN,
        realmB: SixRealms = SixRealms.HUMAN,
        random: Random = Random()
    ): List<CombatTurnRound> {
        val rounds = mutableListOf<CombatTurnRound>()
        var curA = entityA
        var curB = entityB

        for (round in 1..10) {
            val skillA = when (round % 4) {
                1 -> loadoutA.slot1Basic
                2 -> loadoutA.slot2Movement
                3 -> loadoutA.slot3Divine
                else -> loadoutA.slot4Occult
            }
            val skillB = when (round % 4) {
                1 -> loadoutB.slot1Basic
                2 -> loadoutB.slot2Movement
                3 -> loadoutB.slot3Divine
                else -> loadoutB.slot4Occult
            }

            val roundResult = executeCombatTurn(
                attacker = curA,
                attackerSkill = skillA,
                defender = curB,
                defenderSkill = skillB,
                roundNumber = round,
                attackerRealm = realmA,
                defenderRealm = realmB,
                random = random
            )
            rounds.add(roundResult)

            val nextHpB = (curB.stats.hp - roundResult.damageDealtToDefender).coerceAtLeast(0L)
            val nextHpA = (curA.stats.hp - roundResult.damageDealtToAttacker).coerceAtLeast(0L)
            curB = curB.copy(stats = curB.stats.copy(hp = nextHpB))
            curA = curA.copy(stats = curA.stats.copy(hp = nextHpA))

            if (roundResult.isCombatEnded) break
        }

        return rounds
    }
}
