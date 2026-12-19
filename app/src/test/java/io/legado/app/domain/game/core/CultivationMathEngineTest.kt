package io.legado.app.domain.game.core

import io.legado.app.domain.game.core.algorithm.CultivationMathEngine
import io.legado.app.domain.game.core.model.BreakthroughOutcome
import io.legado.app.domain.game.core.model.CultivationStats
import io.legado.app.domain.game.core.model.PowerTier
import org.junit.Assert.*
import org.junit.Test
import java.util.Random

class CultivationMathEngineTest {

    @Test
    fun testUCPTLifespanCalculation() {
        assertEquals(80, CultivationMathEngine.calculateMaxLifespan(PowerTier.TIER_0_MORTAL))
        assertEquals(120, CultivationMathEngine.calculateMaxLifespan(PowerTier.TIER_1_SUPERHUMAN_NOVICE))
        assertEquals(250, CultivationMathEngine.calculateMaxLifespan(PowerTier.TIER_2_TRANSCENDENT_MASTER))
        assertEquals(800, CultivationMathEngine.calculateMaxLifespan(PowerTier.TIER_3_GRANDMASTER))
        assertEquals(3000, CultivationMathEngine.calculateMaxLifespan(PowerTier.TIER_4_DOMAIN_SOVEREIGN))
        assertEquals(20000, CultivationMathEngine.calculateMaxLifespan(PowerTier.TIER_5_APEX_MORTAL))
        assertEquals(100000, CultivationMathEngine.calculateMaxLifespan(PowerTier.TIER_6_ASCENDED_IMMORTAL))
        assertEquals(10000000, CultivationMathEngine.calculateMaxLifespan(PowerTier.TIER_7_GOLDEN_IMMORTAL))
        assertEquals(Int.MAX_VALUE, CultivationMathEngine.calculateMaxLifespan(PowerTier.TIER_8_COSMIC_HEGEMON))
    }

    @Test
    fun testBreakthroughProbability_clampedRange() {
        // Kiểm tra trường hợp cực đoan: debuff cực nặng vẫn không dưới 0.05
        val minP = CultivationMathEngine.calculateBreakthroughProbability(
            currentTier = PowerTier.TIER_5_APEX_MORTAL,
            subLevel = 4,
            aptitude = 1,
            pillGrade = 0,
            daoHeart = 0,
            innerDemon = 100,
            injuryLevel = 100,
            epochModifier = 0.2f
        )
        assertEquals(0.05f, minP, 0.0001f)

        // Kiểm tra trường hợp cực thuận lợi: không vượt quá 0.95
        val maxP = CultivationMathEngine.calculateBreakthroughProbability(
            currentTier = PowerTier.TIER_0_MORTAL,
            subLevel = 1,
            aptitude = 30,
            pillGrade = 3,
            daoHeart = 100,
            innerDemon = 0,
            injuryLevel = 0,
            epochModifier = 3.0f
        )
        assertEquals(0.95f, maxP, 0.0001f)
    }

    @Test
    fun testAttemptBreakthrough_outcomes() {
        val stats = CultivationStats(
            hp = 500L,
            maxHp = 500L,
            spiritualPower = 300L,
            maxSpiritualPower = 300L,
            stamina = 100f,
            attack = 50L,
            defense = 30L,
            speed = 20L,
            rootBone = 20,
            daoHeart = 80,
            innerDemon = 5
        )

        // Giả lập roll nhỏ -> Đại thành
        val mockRandomSuccess = object : Random() {
            override fun nextFloat(): Float = 0.01f
        }
        val greatSuccess = CultivationMathEngine.attemptBreakthrough(
            currentTier = PowerTier.TIER_1_SUPERHUMAN_NOVICE,
            currentSubLevel = 1,
            stats = stats,
            random = mockRandomSuccess
        )
        assertEquals(BreakthroughOutcome.GREAT_SUCCESS, greatSuccess.outcome)
        assertEquals(2.5, greatSuccess.statGainMultiplier, 0.01)
        assertTrue(greatSuccess.lifespanDeltaYears > 0)

        // Giả lập roll lớn -> Thất bại
        val mockRandomFailure = object : Random() {
            override fun nextFloat(): Float = 0.96f
        }
        val failure = CultivationMathEngine.attemptBreakthrough(
            currentTier = PowerTier.TIER_1_SUPERHUMAN_NOVICE,
            currentSubLevel = 1,
            stats = stats,
            random = mockRandomFailure
        )
        assertEquals(BreakthroughOutcome.FAILURE_INJURED, failure.outcome)
        assertTrue(failure.lifespanDeltaYears < 0)
        assertTrue(failure.injuryAdded > 0)
    }

    @Test
    fun testAscensionTribulation_survive9Strikes() {
        val highTierStats = CultivationStats(
            hp = 100000L,
            maxHp = 100000L,
            spiritualPower = 50000L,
            maxSpiritualPower = 50000L,
            stamina = 100f,
            attack = 5000L,
            defense = 1500L, // Phòng ngự mạnh
            speed = 500L,
            daoHeart = 95
        )

        val result = CultivationMathEngine.performAscensionTribulation(highTierStats)
        assertTrue(result.passed)
        assertEquals(9, result.strikesEndured)
        assertFalse(result.isFleshDestroyed)
        assertTrue(result.ascendedToRealm.contains("Chân Tiên"))
    }
}
