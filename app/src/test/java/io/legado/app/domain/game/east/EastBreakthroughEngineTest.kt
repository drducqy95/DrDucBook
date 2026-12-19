package io.legado.app.domain.game.east

import io.legado.app.domain.game.core.model.CultivationStats
import io.legado.app.domain.game.core.model.EpochType
import io.legado.app.domain.game.east.engine.EastBreakthroughEngine
import io.legado.app.domain.game.east.model.EastBranch
import io.legado.app.domain.game.east.model.EastBreakthroughGrade
import io.legado.app.domain.game.east.model.EastRealm
import org.junit.Assert.*
import org.junit.Test
import java.util.Random

class EastBreakthroughEngineTest {

    private val baseStats = CultivationStats(
        hp = 1000L,
        maxHp = 1000L,
        spiritualPower = 500L,
        maxSpiritualPower = 500L,
        stamina = 100f,
        attack = 100L,
        defense = 60L,
        speed = 50L,
        rootBone = 15,
        daoHeart = 70,
        innerDemon = 0
    )

    @Test
    fun testHeavenDaoBreakthrough_guaranteedSuccess() {
        val result = EastBreakthroughEngine.attemptEastBreakthrough(
            branch = EastBranch.IMMORTAL_QI,
            currentRealm = EastRealm.QI_LUYEN_KHI,
            targetRealm = EastRealm.QI_TRUC_CO,
            grade = EastBreakthroughGrade.HEAVEN_DAO,
            stats = baseStats,
            epoch = EpochType.NORMAL_BALANCE
        )

        assertTrue("Thiên Đạo Trúc Cơ phải đảm bảo 100% thành công", result.isSuccess)
        assertEquals(2.50, result.statMultiplier, 0.01)
        assertEquals(50, result.lifespanDeltaYears)
        assertNotNull(result.unlockedTalent)
        assertTrue(result.narrativeLog.contains("THIÊN ĐẠO"))
    }

    @Test
    fun testMortalDaoBreakthrough_failurePenalty() {
        // Giả lập xúc xắc thất bại (roll = 0.99)
        val mockRandom = object : Random() {
            override fun nextFloat(): Float = 0.99f
        }

        val result = EastBreakthroughEngine.attemptEastBreakthrough(
            branch = EastBranch.IMMORTAL_QI,
            currentRealm = EastRealm.QI_LUYEN_KHI,
            targetRealm = EastRealm.QI_TRUC_CO,
            grade = EastBreakthroughGrade.MORTAL_DAO,
            stats = baseStats,
            epoch = EpochType.NORMAL_BALANCE,
            random = mockRandom
        )

        assertFalse("Nhân Đạo Trúc Cơ với roll 0.99 phải thất bại", result.isSuccess)
        assertEquals(-20, result.lifespanDeltaYears)
        assertTrue(result.injuryDelta >= 30)
    }

    @Test
    fun testQiDrought_affectsImmortalQiButSparesMartialBody() {
        val drought = EpochType.QI_DROUGHT

        // Tiên Đạo suy thoái tốc độ tu luyện chỉ còn 0.3 (giảm 70%)
        val qiRate = EastBranch.IMMORTAL_QI.getEffectiveCultivationRate(drought)
        assertEquals(0.30f, qiRate, 0.01f)

        // Võ Đạo hoàn toàn miễn nhiễm, thậm chí hưng thịnh (1.15)
        val martialRate = EastBranch.MARTIAL_BODY.getEffectiveCultivationRate(drought)
        assertTrue("Võ Đạo trong Mạt Pháp phải giữ vững hoặc tăng trưởng", martialRate >= 1.0f)

        // Thần Đạo ít bị ảnh hưởng (0.90)
        val divineRate = EastBranch.DIVINE_INCENSE.getEffectiveCultivationRate(drought)
        assertEquals(0.90f, divineRate, 0.01f)
    }

    @Test
    fun testEastRealms_completeHierarchyAcrossBranches() {
        val qiRealms = EastRealm.getRealmsForBranch(EastBranch.IMMORTAL_QI)
        assertEquals(14, qiRealms.size)
        assertEquals("Luyện Khí Kỳ", qiRealms[0].realmName)
        assertEquals("Độ Kiếp Chân Tiên", qiRealms[8].realmName)
        assertEquals("ĐẠO TỔ (Hợp Đạo Khởi Nguyên)", qiRealms[13].realmName)

        val martialRealms = EastRealm.getRealmsForBranch(EastBranch.MARTIAL_BODY)
        assertEquals(9, martialRealms.size)
        assertEquals("Luyện Bì Đoán Cốt", martialRealms[0].realmName)
        assertEquals("Phá Hư Võ Tiên (Thể Phách Động Thiên)", martialRealms[5].realmName)
        assertEquals("VÔ THƯỢNG VÕ TỔ (Lực Lượng Khởi Nguyên)", martialRealms[8].realmName)

        val divineRealms = EastRealm.getRealmsForBranch(EastBranch.DIVINE_INCENSE)
        assertEquals(9, divineRealms.size)
        assertEquals("Cửu Phẩm Thần (Thổ Địa / Du Thần)", divineRealms[0].realmName)
        assertEquals("Nhị Phẩm Chân Thần (Phong Đô / Lôi Bộ Tôn)", divineRealms[5].realmName)
        assertEquals("CHÍ CAO THẦN TỔ (Ý Chí Vũ Trụ)", divineRealms[8].realmName)
    }
}
