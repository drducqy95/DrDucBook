package io.legado.app.domain.game.east

import io.legado.app.domain.game.core.model.GameEntityDomain
import io.legado.app.domain.game.core.model.PowerTier
import io.legado.app.domain.game.core.model.RelationType
import io.legado.app.domain.game.core.model.RelationshipDomain
import io.legado.app.domain.game.core.model.UniverseType
import io.legado.app.domain.game.east.engine.EastVendettaEngine
import org.junit.Assert.*
import org.junit.Test

class EastVendettaEngineTest {

    @Test
    fun testVendettaTrigger_whenNpcIsSlain() {
        val player = GameEntityDomain(
            entityId = "player_01",
            universeId = UniverseType.EASTERN_ANCIENT.id,
            name = "Hàn Lập",
            isPlayer = true,
            currentNodeId = "node_01"
        )

        val slainNpc = GameEntityDomain(
            entityId = "npc_victim",
            universeId = UniverseType.EASTERN_ANCIENT.id,
            name = "Lục Vô Kỵ",
            isPlayer = false,
            currentNodeId = "node_01"
        )

        val masterNpc = GameEntityDomain(
            entityId = "npc_master",
            universeId = UniverseType.EASTERN_ANCIENT.id,
            name = "Huyền Âm Lão Tổ",
            isPlayer = false,
            powerTier = PowerTier.TIER_4_DOMAIN_SOVEREIGN,
            currentNodeId = "node_99"
        )

        val relationships = listOf(
            RelationshipDomain(
                relationId = "rel_master_disciple",
                universeId = UniverseType.EASTERN_ANCIENT.id,
                fromEntityId = masterNpc.entityId,
                toEntityId = slainNpc.entityId,
                relationType = RelationType.MASTER_DISCIPLE,
                favorability = 95
            )
        )

        val entitiesMap = mapOf(
            player.entityId to player,
            slainNpc.entityId to slainNpc,
            masterNpc.entityId to masterNpc
        )

        // Người chơi giết Lục Vô Kỵ
        val vendettaRelations = EastVendettaEngine.triggerVendettaOnSlayNpc(
            slainNpc = slainNpc,
            killerId = player.entityId,
            allRelationships = relationships,
            allEntitiesMap = entitiesMap
        )

        assertEquals(1, vendettaRelations.size)
        val vendetta = vendettaRelations.first()
        assertEquals(masterNpc.entityId, vendetta.fromEntityId)
        assertEquals(player.entityId, vendetta.toEntityId)
        assertEquals(RelationType.VENDETTA, vendetta.relationType)
        assertEquals(100, vendetta.grudgeLevel)
        assertTrue(vendetta.isVendettaActive)
    }

    @Test
    fun testVendettaAmbushDetection() {
        val player = GameEntityDomain(
            entityId = "player_01",
            universeId = UniverseType.EASTERN_ANCIENT.id,
            name = "Hàn Lập",
            isPlayer = true,
            currentNodeId = "node_target"
        )

        val enemy = GameEntityDomain(
            entityId = "npc_enemy",
            universeId = UniverseType.EASTERN_ANCIENT.id,
            name = "Huyền Âm Lão Tổ",
            isPlayer = false,
            currentNodeId = "node_target" // Cùng node!
        )

        val relations = listOf(
            RelationshipDomain(
                relationId = "rel_v",
                universeId = UniverseType.EASTERN_ANCIENT.id,
                fromEntityId = enemy.entityId,
                toEntityId = player.entityId,
                relationType = RelationType.VENDETTA,
                grudgeLevel = 100
            )
        )

        val ambusher = EastVendettaEngine.checkVendettaAmbush(
            playerNodeId = "node_target",
            playerId = player.entityId,
            npcsAtCurrentNode = listOf(enemy),
            relationships = relations
        )

        assertNotNull("Phải phát hiện kẻ thù phục kích khi ở cùng node", ambusher)
        assertEquals(enemy.entityId, ambusher!!.entityId)
    }
}
