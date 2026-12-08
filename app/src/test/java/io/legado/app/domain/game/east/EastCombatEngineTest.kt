package io.legado.app.domain.game.east

import io.legado.app.domain.game.core.model.CultivationStats
import io.legado.app.domain.game.core.model.GameEntityDomain
import io.legado.app.domain.game.core.model.PowerTier
import io.legado.app.domain.game.core.model.UniverseType
import io.legado.app.domain.game.east.engine.EastCombatEngine
import io.legado.app.domain.game.east.model.EastCombatLoadout
import org.junit.Assert.*
import org.junit.Test
import java.util.Random

class EastCombatEngineTest {

    private val playerEntity = GameEntityDomain(
        entityId = "player_01",
        universeId = UniverseType.EASTERN_ANCIENT.id,
        name = "Hàn Lập",
        isPlayer = true,
        powerTier = PowerTier.TIER_2_TRANSCENDENT_MASTER,
        currentNodeId = "node_01",
        stats = CultivationStats(
            hp = 2500L,
            maxHp = 2500L,
            spiritualPower = 1500L,
            maxSpiritualPower = 1500L,
            stamina = 100f,
            attack = 250L,
            defense = 120L,
            speed = 80L
        )
    )

    private val enemyEntity = GameEntityDomain(
        entityId = "enemy_01",
        universeId = UniverseType.EASTERN_ANCIENT.id,
        name = "Hắc Huyết Lão Ma",
        isPlayer = false,
        powerTier = PowerTier.TIER_2_TRANSCENDENT_MASTER,
        currentNodeId = "node_01",
        stats = CultivationStats(
            hp = 2000L,
            maxHp = 2000L,
            spiritualPower = 1200L,
            maxSpiritualPower = 1200L,
            stamina = 100f,
            attack = 220L,
            defense = 100L,
            speed = 70L
        )
    )

    @Test
    fun testCombatTurn_executeTurnAndInflictTrauma() {
        val loadout = EastCombatLoadout()
        var callCount = 0
        val mockRandomHitAndTrauma = object : Random() {
            override fun nextFloat(): Float {
                callCount++
                return if (callCount == 1) 0.90f else 0.05f // Lần 1: né đòn thất bại (hit), Lần 2: dính trauma
            }
            override fun nextInt(bound: Int): Int = 0
        }

        val round = EastCombatEngine.executeCombatTurn(
            attacker = playerEntity,
            attackerSkill = loadout.slot3Divine, // Cửu Thiên Thần Lôi có 25% trauma
            defender = enemyEntity,
            defenderSkill = loadout.slot1Basic,
            roundNumber = 1,
            random = mockRandomHitAndTrauma
        )

        assertTrue(round.damageDealtToDefender > 0)
        assertNotNull(round.traumaInflictedOnDefender)
        assertTrue(round.attackerActionLog.contains("Cửu Thiên Thần Lôi"))
    }

    @Test
    fun testSimulateFullCombat_endsDecisively() {
        val loadoutA = EastCombatLoadout()
        val loadoutB = EastCombatLoadout()

        val combatHistory = EastCombatEngine.simulateFullCombat(
            entityA = playerEntity,
            loadoutA = loadoutA,
            entityB = enemyEntity,
            loadoutB = loadoutB
        )

        assertTrue(combatHistory.isNotEmpty())
        val finalRound = combatHistory.last()
        assertTrue("Trận đấu phải kết thúc dứt khoát hoặc đạt giới hạn hiệp", finalRound.isCombatEnded || combatHistory.size == 10)
    }
}
