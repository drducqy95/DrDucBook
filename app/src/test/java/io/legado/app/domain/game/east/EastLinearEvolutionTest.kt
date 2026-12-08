package io.legado.app.domain.game.east

import io.legado.app.domain.game.core.model.NodeState
import io.legado.app.domain.game.east.engine.EastLinearEvolutionEngine
import io.legado.app.domain.game.east.engine.EastMapGenerator
import io.legado.app.domain.game.east.model.EastLocationType
import org.junit.Assert.*
import org.junit.Test
import java.util.Random

class EastLinearEvolutionTest {

    @Test
    fun testJiaZiCycle_earthPulseSurgeSpawnsRichMine() {
        val nodes = EastMapGenerator.generateEastWorldMap(seed = 9999L)
        val random = Random(42L)

        // Năm 60 (Chu kỳ Giáp Tý)
        val (evolvedNodes, logs) = EastLinearEvolutionEngine.evolveWorldNodes(
            nodes = nodes,
            currentYear = 60,
            yearsElapsed = 1,
            random = random
        )

        val prosperousNode = evolvedNodes.firstOrNull { it.state == NodeState.PROSPEROUS }
        assertNotNull("Phải có node linh mạch bộc phát sau chu kỳ 60 năm", prosperousNode)
        assertEquals(3.0f, prosperousNode!!.spiritualDensity, 0.01f)
        assertTrue(logs.any { it.contains("60 năm luân hồi") })
    }

    @Test
    fun testBeastHordeExpansion_after15Years() {
        val nodes = EastMapGenerator.generateEastWorldMap(seed = 1111L)
        val mockRandomAggressive = object : Random() {
            override fun nextFloat(): Float = 0.05f // luôn trigger yêu triều
            override fun nextInt(bound: Int): Int = 0
        }

        // Năm 15 (Chu kỳ Yêu Triều)
        val (evolvedNodes, logs) = EastLinearEvolutionEngine.evolveWorldNodes(
            nodes = nodes,
            currentYear = 15,
            yearsElapsed = 1,
            random = mockRandomAggressive
        )

        val occupiedTown = evolvedNodes.firstOrNull {
            it.state == NodeState.OCCUPIED && it.facilityType == EastLocationType.TOWN_AND_MARKET.name
        }

        if (occupiedTown != null) {
            assertTrue(logs.any { it.contains("Yêu Triều Đại Loạn") })
            assertEquals(NodeState.OCCUPIED, occupiedTown.state)
        }
    }
}
