package io.legado.app.domain.game.core

import io.legado.app.domain.game.core.algorithm.CrossRealmPowerAlignmentEngine
import io.legado.app.domain.game.core.algorithm.EpochCycleEngine
import io.legado.app.domain.game.core.model.EpochType
import io.legado.app.domain.game.core.model.PowerTier
import io.legado.app.domain.game.core.model.UniverseType
import org.junit.Assert.*
import org.junit.Test
import java.util.Random

class CrossRealmAndEpochTest {

    @Test
    fun testUCPTTierDifference_overwhelmingFactor() {
        // Luyện khí kỳ (Tier 1) vs Phàm nhân (Tier 0)
        val luyenKhiVsPhamNhan = CrossRealmPowerAlignmentEngine.calculateAdvantageFactor(
            attackerTier = PowerTier.TIER_1_SUPERHUMAN_NOVICE,
            attackerUniverse = UniverseType.EASTERN_ANCIENT,
            defenderTier = PowerTier.TIER_0_MORTAL,
            defenderUniverse = UniverseType.EASTERN_ANCIENT
        )
        assertTrue("Luyện Khí Kỳ phải áp đảo phàm nhân tối thiểu 2.5 lần", luyenKhiVsPhamNhan >= 2.5)

        // Tiên Nhân (Tier 6) vs Nguyên Anh (Tier 4)
        val tienNhanVsNguyenAnh = CrossRealmPowerAlignmentEngine.calculateAdvantageFactor(
            attackerTier = PowerTier.TIER_6_ASCENDED_IMMORTAL,
            attackerUniverse = UniverseType.EASTERN_ANCIENT,
            defenderTier = PowerTier.TIER_4_DOMAIN_SOVEREIGN,
            defenderUniverse = UniverseType.EASTERN_ANCIENT
        )
        // 2.5^2 = 6.25
        assertTrue("Tiên Nhân phải áp đảo Nguyên Anh cự đầu tối thiểu 6.0 lần", tienNhanVsNguyenAnh >= 6.0)
    }

    @Test
    fun testCounterMatrix_mindAttackVsMech() {
        // Tiên đạo Kim Đan (Tier 3) dùng thần thức công kích Mech Pilot (Tier 3)
        val daoistVsMech = CrossRealmPowerAlignmentEngine.calculateAdvantageFactor(
            attackerTier = PowerTier.TIER_3_GRANDMASTER,
            attackerUniverse = UniverseType.EASTERN_ANCIENT,
            defenderTier = PowerTier.TIER_3_GRANDMASTER,
            defenderUniverse = UniverseType.SCIFI_SPACE
        )
        assertTrue("Thần thức tiên đạo phải có lợi thế trước buồng lái phi thuyền mech", daoistVsMech > 1.2)
    }

    @Test
    fun testEpochCycle_qiDroughtImpact() {
        val drought = EpochType.QI_DROUGHT
        val easternRate = EpochCycleEngine.getCultivationRateModifier(drought, UniverseType.EASTERN_ANCIENT)
        val scifiRate = EpochCycleEngine.getCultivationRateModifier(drought, UniverseType.SCIFI_SPACE)

        // Tiên Đạo suy giảm 70% (tức tốc độ chỉ còn 0.3)
        assertEquals(0.3f, easternRate, 0.01f)
        // Khoa huyễn công nghệ ít bị ảnh hưởng thậm chí vươn lên
        assertTrue(scifiRate >= 1.0f)
    }

    @Test
    fun testEpochCycle_cosmicEmpImpact() {
        val emp = EpochType.COSMIC_EMP
        val scifiCombat = EpochCycleEngine.getCombatPowerModifier(emp, UniverseType.SCIFI_SPACE)
        val easternCombat = EpochCycleEngine.getCombatPowerModifier(emp, UniverseType.EASTERN_ANCIENT)

        // Mech bị tê liệt giảm 50% uy lực
        assertEquals(0.5f, scifiCombat, 0.01f)
        // Tiên đạo / thể phách không bị tê liệt bởi bão từ
        assertTrue(easternCombat >= 1.0f)
    }

    @Test
    fun testAdvanceEpochTime_transitionsAfterDuration() {
        val currentEpoch = EpochType.NORMAL_BALANCE
        val remainingYears = 5
        val random = Random(555L)

        // Năm trôi qua chưa hết
        val (sameEpoch, stillRemaining) = EpochCycleEngine.advanceEpochTime(currentEpoch, remainingYears, 3, random)
        assertEquals(EpochType.NORMAL_BALANCE, sameEpoch)
        assertEquals(2, stillRemaining)

        // Năm trôi qua vượt quá duration -> Chuyển sang kỷ nguyên mới
        val (newEpoch, newDuration) = EpochCycleEngine.advanceEpochTime(currentEpoch, remainingYears, 6, random)
        assertNotEquals(EpochType.NORMAL_BALANCE, newEpoch)
        assertTrue(newDuration in EpochCycleEngine.MIN_EPOCH_YEARS..EpochCycleEngine.MAX_EPOCH_YEARS)
    }
}
