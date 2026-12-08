package io.legado.app.domain.game.east

import io.legado.app.domain.game.east.engine.EastCraftingEngine
import io.legado.app.domain.game.east.model.*
import org.junit.Assert.*
import org.junit.Test
import java.util.Random

class EastProfessionAndCraftingTest {

    @Test
    fun testAll9ProfessionsExist() {
        val allProfessions = EastProfessionType.entries
        assertEquals(9, allProfessions.size)

        val expectedIds = setOf(
            "ALCHEMY", "BLACKSMITH", "FORMATION", "TALISMAN", "BEAST_TAMER",
            "PUPPETEER", "GU_MASTER", "GEOMANCY", "SPIRIT_FARMER"
        )
        val actualIds = allProfessions.map { it.id }.toSet()
        assertEquals(expectedIds, actualIds)
    }

    @Test
    fun testCrafting_successAndCritical() {
        val profession = EastProfession(
            type = EastProfessionType.ALCHEMY,
            rank = ProfessionRank.RANK_4 // Đại sư sơ giai
        )

        // Giả lập xúc xắc cực may mắn (roll = 0.05 -> critical success)
        val mockRandomCrit = object : Random() {
            override fun nextFloat(): Float = 0.05f
        }

        val resultCrit = EastCraftingEngine.craftItem(
            profession = profession,
            recipeName = "Hoàng Cực Trúc Cơ Đan",
            targetTier = 2,
            random = mockRandomCrit
        )

        assertTrue(resultCrit.isSuccess)
        assertTrue(resultCrit.isCriticalSuccess)
        assertTrue(resultCrit.itemName.contains("Cực Phẩm Biến Dị"))
        assertEquals(200L, resultCrit.expEarned) // 2 * 50 * 2 = 200
        assertTrue(resultCrit.narrative.contains("ngào ngạt"))
    }

    @Test
    fun testAll4Origins_haveAppropriateStartingBonuses() {
        val origins = EastOrigin.entries
        assertEquals(4, origins.size)

        val sect = EastOrigin.SECT_DISCIPLE
        assertEquals(50L, sect.initialSpiritStones)
        assertTrue(sect.startingItem.contains("Lệnh Bài"))

        val clan = EastOrigin.ARISTOCRAT_CLAN
        assertEquals(500L, clan.initialSpiritStones)
        assertTrue(clan.rootBoneBonus >= 3)

        val rogue = EastOrigin.ROGUE_CULTIVATOR
        assertTrue(rogue.fortuneBonus >= 5)

        val apprentice = EastOrigin.ALCHEMY_APPRENTICE
        assertTrue(apprentice.startingItem.contains("Đan Lô"))
    }
}
