package io.legado.app.domain.game.east

import io.legado.app.domain.game.core.model.PowerTier
import io.legado.app.domain.game.east.engine.EastMapGenerator
import io.legado.app.domain.game.east.model.EastLocationType
import org.junit.Assert.*
import org.junit.Test

class EastMapAndFogOfWarTest {

    @Test
    fun testGenerateEastWorldMap_nodeDistributionAndTypes() {
        val nodes = EastMapGenerator.generateEastWorldMap(seed = 1234L)
        assertTrue("Bản đồ phải có từ 40 đến 60 node (Thực tế: ${nodes.size})", nodes.size in 40..60)

        val facilityTypes = nodes.mapNotNull { it.facilityType }.toSet()
        assertTrue(facilityTypes.contains(EastLocationType.TOWN_AND_MARKET.name))
        assertTrue(facilityTypes.contains(EastLocationType.SECT_STRONGHOLD.name))
        assertTrue(facilityTypes.contains(EastLocationType.PERILOUS_WILDERNESS.name))
        assertTrue(facilityTypes.contains(EastLocationType.ANCIENT_RUINS.name))

        val sectNodes = nodes.filter { it.facilityType == EastLocationType.SECT_STRONGHOLD.name }
        assertTrue("Phải có sơn môn tông phái", sectNodes.isNotEmpty())
        for (sect in sectNodes) {
            assertTrue("Mật độ linh khí sơn môn phải cao >= 2.0", sect.spiritualDensity >= 2.0f)
        }
    }

    @Test
    fun testFogOfWar_sightRadiusExpandsWithTier() {
        val nodes = EastMapGenerator.generateEastWorldMap(seed = 5678L)
        val nodeMap = nodes.associateBy { it.id }
        val startNodeId = nodes[0].id

        // 1. Phàm nhân (Tier 0): chỉ nhìn thấy node hiện tại + láng giềng trực tiếp
        val exploredTier0 = EastMapGenerator.calculateExploredNodes(
            mapNodes = nodeMap,
            currentNodeId = startNodeId,
            playerTier = PowerTier.TIER_0_MORTAL,
            previouslyExploredIds = emptySet()
        )
        val expectedDirectNeighbors = (nodeMap[startNodeId]?.neighborIds ?: emptyList()) + startNodeId
        assertEquals(expectedDirectNeighbors.toSet(), exploredTier0)

        // 2. Trúc Cơ (Tier 2): nhìn xa 2 bước hops
        val exploredTier2 = EastMapGenerator.calculateExploredNodes(
            mapNodes = nodeMap,
            currentNodeId = startNodeId,
            playerTier = PowerTier.TIER_2_TRANSCENDENT_MASTER,
            previouslyExploredIds = emptySet()
        )
        assertTrue("Tầm nhìn Trúc Cơ phải rộng hơn Phàm nhân", exploredTier2.size > exploredTier0.size)

        // 3. Tiên Nhân (Tier 6): Thần thức bao quát toàn bộ bản đồ!
        val exploredTier6 = EastMapGenerator.calculateExploredNodes(
            mapNodes = nodeMap,
            currentNodeId = startNodeId,
            playerTier = PowerTier.TIER_6_ASCENDED_IMMORTAL,
            previouslyExploredIds = emptySet()
        )
        assertEquals("Tiên nhân phải nhìn thấu 100% bản đồ", nodeMap.keys, exploredTier6)
    }
}
