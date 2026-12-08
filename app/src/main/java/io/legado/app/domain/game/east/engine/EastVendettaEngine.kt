package io.legado.app.domain.game.east.engine

import io.legado.app.domain.game.core.model.GameEntityDomain
import io.legado.app.domain.game.core.model.RelationType
import io.legado.app.domain.game.core.model.RelationshipDomain
import java.util.UUID

/**
 * Động Cơ Báo Thù Huyết Hải (East Vendetta Engine)
 * - Khi Player hạ sát một NPC: Tự động kích hoạt chuỗi cừu hận từ người thân (Sư phụ, Đạo lữ, Huynh đệ)
 * - Kẻ Báo Thù sẽ lần theo dấu vết tiếp cận Player và phục kích sinh tử
 */
object EastVendettaEngine {

    /**
     * Kích hoạt cừu thù Vendetta khi một NPC bị tiêu diệt
     * Trả về danh sách quan hệ được cập nhật thành VENDETTA
     */
    fun triggerVendettaOnSlayNpc(
        slainNpc: GameEntityDomain,
        killerId: String,
        allRelationships: List<RelationshipDomain>,
        allEntitiesMap: Map<String, GameEntityDomain>
    ): List<RelationshipDomain> {
        val updatedRelations = mutableListOf<RelationshipDomain>()

        // Tìm tất cả các quan hệ thân thiết gắn bó với người bị sát hại (hảo cảm >= 70 hoặc sư đồ/đạo lữ/huynh đệ)
        val closeRelations = allRelationships.filter { rel ->
            (rel.fromEntityId == slainNpc.entityId || rel.toEntityId == slainNpc.entityId) &&
                    (rel.favorability >= 70 || rel.relationType == RelationType.TAOIST_PARTNER ||
                            rel.relationType == RelationType.MASTER_DISCIPLE || rel.relationType == RelationType.CLAN_MEMBER)
        }

        for (rel in closeRelations) {
            val avengerId = if (rel.fromEntityId == slainNpc.entityId) rel.toEntityId else rel.fromEntityId
            val avenger = allEntitiesMap[avengerId]

            // Kẻ báo thù phải còn sống và không phải chính là kẻ giết
            if (avenger != null && avenger.isAlive && avengerId != killerId) {
                // Tạo mới hoặc cập nhật quan hệ thù hận Vendetta trực tiếp nhắm vào Player
                val vendettaRelation = RelationshipDomain(
                    relationId = "vendetta_${UUID.randomUUID().toString().take(8)}",
                    universeId = slainNpc.universeId,
                    fromEntityId = avengerId,
                    toEntityId = killerId,
                    relationType = RelationType.VENDETTA,
                    favorability = -100,
                    grudgeLevel = 100 // Căm thù tột độ
                )
                updatedRelations.add(vendettaRelation)
            }
        }

        return updatedRelations
    }

    /**
     * Kiểm tra xem tại vị trí node hiện tại có Kẻ Báo Thù đang đứng phục kích không
     */
    fun checkVendettaAmbush(
        playerNodeId: String,
        playerId: String,
        npcsAtCurrentNode: List<GameEntityDomain>,
        relationships: List<RelationshipDomain>
    ): GameEntityDomain? {
        val vendettaEnemyIds = relationships
            .filter { it.toEntityId == playerId && it.isVendettaActive }
            .map { it.fromEntityId }
            .toSet()

        return npcsAtCurrentNode.firstOrNull { it.isAlive && vendettaEnemyIds.contains(it.entityId) }
    }
}
