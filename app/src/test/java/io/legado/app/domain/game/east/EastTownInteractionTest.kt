package io.legado.app.domain.game.east

import io.legado.app.domain.game.core.model.CultivationStats
import io.legado.app.domain.game.core.model.MapNode
import io.legado.app.domain.game.core.model.NodeState
import io.legado.app.domain.game.core.model.TerrainBiome
import io.legado.app.domain.game.core.model.UniverseType
import io.legado.app.domain.game.east.engine.EastTownInteractionEngine
import io.legado.app.domain.game.east.model.EastTownOption
import io.legado.app.domain.game.east.model.MarketTab
import org.junit.Assert.*
import org.junit.Test
import java.util.Random

class EastTownInteractionTest {

    private val sampleTownNode = MapNode(
        id = "town_01",
        universeId = UniverseType.EASTERN_ANCIENT.id,
        name = "Thanh Vân Thành",
        x = 500f,
        y = 500f,
        elevation = 0.2f,
        moisture = 0.5f,
        biome = TerrainBiome.GRASSLAND,
        dangerLevel = 1,
        neighborIds = listOf("sect_01", "wild_01"),
        state = NodeState.NORMAL
    )

    private val baseStats = CultivationStats(
        hp = 1000L,
        maxHp = 1000L,
        spiritualPower = 500L,
        maxSpiritualPower = 500L,
        stamina = 40f, // Mệt mỏi
        attack = 100L,
        defense = 50L,
        speed = 40L,
        fortune = 25,
        injuryLevel = 20 // Có ám thương
    )

    @Test
    fun testAll7TownOptions_supportedProperly() {
        // 1. Thăm hỏi dân chúng
        val resInquire = EastTownInteractionEngine.interactWithTown(
            node = sampleTownNode,
            option = EastTownOption.INQUIRE_FOLK,
            stats = baseStats,
            currentSpiritStones = 100L
        )
        assertTrue(resInquire.isSuccess)
        assertNotNull(resInquire.discoveredClue)

        // 2. Trà lâu
        val resTea = EastTownInteractionEngine.interactWithTown(
            node = sampleTownNode,
            option = EastTownOption.TEA_HOUSE,
            stats = baseStats,
            currentSpiritStones = 100L
        )
        assertTrue(resTea.isSuccess)
        assertEquals(-1L, resTea.spiritStonesDelta)

        // 3. Khách điếm nghỉ ngơi
        val resInn = EastTownInteractionEngine.interactWithTown(
            node = sampleTownNode,
            option = EastTownOption.INN_REST,
            stats = baseStats,
            currentSpiritStones = 100L
        )
        assertTrue(resInn.isSuccess)
        assertEquals(60f, resInn.staminaRecovered, 0.01f) // 100 - 40 = 60
        assertEquals(-5L, resInn.spiritStonesDelta)

        // 4. Phường thị 4 tabs
        for (tab in MarketTab.entries) {
            val resMarket = EastTownInteractionEngine.interactWithTown(
                node = sampleTownNode,
                option = EastTownOption.MARKET_BAZAAR,
                stats = baseStats,
                currentSpiritStones = 100L,
                marketTab = tab
            )
            assertTrue(resMarket.isSuccess)
        }

        // 5. Sòng bạc
        val mockRandomWin = object : Random() {
            override fun nextFloat(): Float = 0.1f // win
        }
        val resGamble = EastTownInteractionEngine.interactWithTown(
            node = sampleTownNode,
            option = EastTownOption.CASINO_GAMBLE,
            stats = baseStats,
            currentSpiritStones = 100L,
            gambleWager = 20L,
            random = mockRandomWin
        )
        assertTrue(resGamble.isSuccess)
        assertEquals(20L, resGamble.spiritStonesDelta) // +20 net gain

        // 6. Y quán trị liệu
        val resClinic = EastTownInteractionEngine.interactWithTown(
            node = sampleTownNode,
            option = EastTownOption.CLINIC_HEAL,
            stats = baseStats,
            currentSpiritStones = 100L
        )
        assertTrue(resClinic.isSuccess)
        assertEquals(20, resClinic.injuryHealed)
        assertEquals(-40L, resClinic.spiritStonesDelta) // 20 * 2 = 40

        // 7. Bảng treo thưởng
        val resBounty = EastTownInteractionEngine.interactWithTown(
            node = sampleTownNode,
            option = EastTownOption.BOUNTY_BOARD,
            stats = baseStats,
            currentSpiritStones = 100L
        )
        assertTrue(resBounty.isSuccess)
    }
}
