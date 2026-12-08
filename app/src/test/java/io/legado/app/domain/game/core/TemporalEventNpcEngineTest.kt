package io.legado.app.domain.game.core

import io.legado.app.domain.game.core.algorithm.OrganicTerrainEngine
import io.legado.app.domain.game.core.algorithm.TemporalEventNpcEngine
import io.legado.app.domain.game.core.model.*
import org.junit.Assert.*
import org.junit.Test
import java.util.Random

class TemporalEventNpcEngineTest {

    @Test
    fun testPoissonDistribution_meanMatchesLambda() {
        val random = Random(42L)
        val trials = 2000
        var totalEvents = 0
        for (i in 0 until trials) {
            totalEvents += TemporalEventNpcEngine.samplePoissonEventCount(
                lambda = TemporalEventNpcEngine.POISSON_LAMBDA_YEARLY_EVENTS,
                random = random
            )
        }
        val sampleMean = totalEvents.toDouble() / trials
        assertEquals(
            "Trung bình mẫu Poisson phải xấp xỉ 1.2 (Thực tế: $sampleMean)",
            TemporalEventNpcEngine.POISSON_LAMBDA_YEARLY_EVENTS,
            sampleMean,
            0.15
        )
    }

    @Test
    fun test1200TicksSimulation_agingAndMortality() {
        // 1200 ticks = 100 năm
        val mapNodes = OrganicTerrainEngine.generateMap(UniverseType.EASTERN_ANCIENT, 777L)
            .associateBy { it.id }

        val mortalNpc = GameEntityDomain(
            entityId = "mortal_01",
            universeId = UniverseType.EASTERN_ANCIENT.id,
            name = "Trương Tam Phàm Nhân",
            isPlayer = false,
            powerTier = PowerTier.TIER_0_MORTAL,
            lifespanMax = 80,
            currentAge = 20,
            currentNodeId = mapNodes.keys.first()
        )

        val immortalNpc = GameEntityDomain(
            entityId = "immortal_01",
            universeId = UniverseType.EASTERN_ANCIENT.id,
            name = "Thanh Hư Tiên Nhân",
            isPlayer = false,
            powerTier = PowerTier.TIER_6_ASCENDED_IMMORTAL,
            lifespanMax = 50000,
            currentAge = 500,
            currentNodeId = mapNodes.keys.first()
        )

        var curMortal = mortalNpc
        var curImmortal = immortalNpc
        val random = Random(123L)

        // Mô phỏng 1200 ticks
        for (tick in 1..1200) {
            val isYearTick = (tick % TemporalEventNpcEngine.TICKS_PER_YEAR == 0)
            curMortal = TemporalEventNpcEngine.tickDormantNpc(curMortal, mapNodes, isYearTick, random)
            curImmortal = TemporalEventNpcEngine.tickDormantNpc(curImmortal, mapNodes, isYearTick, random)
        }

        // Sau 100 năm:
        // Phàm nhân 20 + 100 = 120 tuổi, lifespanMax = 80 -> Phải chết (isAlive = false)
        assertFalse("Phàm nhân vượt quá thọ nguyên 80 năm phải tọa hóa", curMortal.isAlive)

        // Tiên nhân 500 + 100 = 600 tuổi, lifespanMax = 50000 -> Vẫn sống khỏe
        assertTrue("Tiên nhân thọ vạn niên vẫn phải sống", curImmortal.isAlive)
        assertEquals(600, curImmortal.currentAge)
    }

    @Test
    fun testVendettaPursuer_activelyChasesPlayer() {
        val nodes = OrganicTerrainEngine.generateMap(UniverseType.EASTERN_ANCIENT, 1001L)
        val mapNodes = nodes.associateBy { it.id }

        val startNode = nodes[0]
        val distantNode = nodes[nodes.size - 1]

        val player = GameEntityDomain(
            entityId = "player_01",
            universeId = UniverseType.EASTERN_ANCIENT.id,
            name = "Hàn Lập",
            isPlayer = true,
            currentNodeId = startNode.id
        )

        val vendettaEnemy = GameEntityDomain(
            entityId = "enemy_01",
            universeId = UniverseType.EASTERN_ANCIENT.id,
            name = "Lục Ma Đầu",
            isPlayer = false,
            currentNodeId = distantNode.id,
            powerTier = PowerTier.TIER_2_TRANSCENDENT_MASTER
        )

        val relationships = listOf(
            RelationshipDomain(
                relationId = "rel_vendetta_01",
                universeId = UniverseType.EASTERN_ANCIENT.id,
                fromEntityId = vendettaEnemy.entityId,
                toEntityId = player.entityId,
                relationType = RelationType.VENDETTA,
                grudgeLevel = 90
            )
        )

        var currentEnemy = vendettaEnemy
        var ambushEvent: CausalEvent? = null

        // Chạy từng tick cho đến khi kẻ thù bắt kịp Player hoặc tối đa 50 bước
        for (step in 1..50) {
            val (updatedEnemy, event) = TemporalEventNpcEngine.tickActiveNpc(
                npc = currentEnemy,
                player = player,
                mapNodes = mapNodes,
                relationships = relationships,
                isYearTick = false
            )
            currentEnemy = updatedEnemy
            if (event != null) {
                ambushEvent = event
                break
            }
        }

        assertNotNull("Kẻ thù Vendetta phải lần theo dấu vết và kích hoạt biến cố phục kích", ambushEvent)
        assertEquals(player.currentNodeId, currentEnemy.currentNodeId)
        assertTrue(ambushEvent!!.title.contains("Truy Sát"))
    }
}
