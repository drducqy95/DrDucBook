package io.legado.app.domain.game.core.algorithm

import io.legado.app.domain.game.core.model.*
import java.util.Random
import kotlin.math.exp

/**
 * Thuật Toán Lõi 2: Phân Bổ Sự Kiện & Tương Tác NPC Tuyến Tính Thời Gian
 * - Động cơ thời gian rời rạc: 1 Tick = 1 Tháng (12 Ticks = 1 Năm)
 * - 2-Tier LOD: Active Tier (chạy Utility AI) vs Dormant Tier (chạy macro thống kê)
 * - Vendetta Pursuer: Kẻ thù A* săn đuổi Player theo thời gian
 * - Tần suất sự kiện Poisson: lambda = 1.2 sự kiện/năm
 */
object TemporalEventNpcEngine {

    const val TICKS_PER_YEAR = 12
    const val POISSON_LAMBDA_YEARLY_EVENTS = 1.2

    /**
     * Sinh số lượng sự kiện thế giới ngẫu nhiên trong 1 năm theo phân phối Poisson (Knuth's Algorithm)
     */
    fun samplePoissonEventCount(lambda: Double = POISSON_LAMBDA_YEARLY_EVENTS, random: Random = Random()): Int {
        val l = exp(-lambda)
        var k = 0
        var p = 1.0
        do {
            k++
            p *= random.nextDouble()
        } while (p > l)
        return (k - 1).coerceAtLeast(0)
    }

    /**
     * Xác định xem một NPC thuộc Active Tier (LOD 0) hay Dormant Tier (LOD 1)
     */
    fun isNpcActiveLod(
        npc: GameEntityDomain,
        player: GameEntityDomain,
        playerNeighborNodeIds: Set<String>,
        relationships: List<RelationshipDomain>
    ): Boolean {
        // Cùng node hoặc node lân cận với Player
        if (npc.currentNodeId == player.currentNodeId || playerNeighborNodeIds.contains(npc.currentNodeId)) {
            return true
        }

        // Có quan hệ trực tiếp với Player (Đạo lữ, Sư đồ, Kẻ thù Vendetta)
        val hasDirectRelation = relationships.any { rel ->
            (rel.fromEntityId == npc.entityId && rel.toEntityId == player.entityId) ||
                    (rel.fromEntityId == player.entityId && rel.toEntityId == npc.entityId)
        }
        return hasDirectRelation
    }

    /**
     * Chạy bước mô phỏng cho 1 NPC ở chế độ Dormant Tier (LOD 1)
     * Thống kê vĩ mô: Tăng tuổi, kiểm tra thọ tận, xác suất đột phá nhỏ, xác suất dịch chuyển thấp
     */
    fun tickDormantNpc(
        npc: GameEntityDomain,
        mapNodes: Map<String, MapNode>,
        isYearTick: Boolean,
        random: Random = Random()
    ): GameEntityDomain {
        if (!npc.isAlive) return npc

        var currentAge = npc.currentAge
        var isAlive = true
        var tier = npc.powerTier
        var subLevel = npc.subLevel
        var currentNode = npc.currentNodeId

        if (isYearTick) {
            currentAge += 1
            if (currentAge >= npc.lifespanMax && tier.tierIndex < PowerTier.TIER_6_ASCENDED_IMMORTAL.tierIndex) {
                // Thọ tận tọa hóa
                return npc.copy(currentAge = currentAge, isAlive = false)
            }

            // Xác suất đột phá vĩ mô (3% mỗi năm nếu tư chất tốt)
            if (random.nextFloat() < 0.03f && tier.tierIndex < PowerTier.TIER_5_APEX_MORTAL.tierIndex) {
                if (subLevel < 4) {
                    subLevel += 1
                } else {
                    tier = PowerTier.fromIndex(tier.tierIndex + 1)
                    subLevel = 1
                }
            }

            // Xác suất 10% di chuyển sang node lân cận
            if (random.nextFloat() < 0.10f) {
                val nodeObj = mapNodes[currentNode]
                if (nodeObj != null && nodeObj.neighborIds.isNotEmpty()) {
                    currentNode = nodeObj.neighborIds[random.nextInt(nodeObj.neighborIds.size)]
                }
            }
        }

        return npc.copy(
            currentAge = currentAge,
            isAlive = isAlive,
            powerTier = tier,
            subLevel = subLevel,
            currentNodeId = currentNode
        )
    }

    /**
     * Chạy bước mô phỏng Utility AI cho Active NPC (LOD 0)
     */
    fun tickActiveNpc(
        npc: GameEntityDomain,
        player: GameEntityDomain,
        mapNodes: Map<String, MapNode>,
        relationships: List<RelationshipDomain>,
        isYearTick: Boolean,
        random: Random = Random()
    ): Pair<GameEntityDomain, CausalEvent?> {
        if (!npc.isAlive) return Pair(npc, null)

        var updatedNpc = npc
        if (isYearTick) {
            val newAge = npc.currentAge + 1
            if (newAge >= npc.lifespanMax && npc.powerTier.tierIndex < PowerTier.TIER_6_ASCENDED_IMMORTAL.tierIndex) {
                return Pair(npc.copy(currentAge = newAge, isAlive = false), null)
            }
            updatedNpc = updatedNpc.copy(currentAge = newAge)
        }

        // Kiểm tra xem có phải kẻ thù Vendetta của Player đang truy sát không
        val vendettaRel = relationships.firstOrNull {
            it.fromEntityId == npc.entityId && it.toEntityId == player.entityId && it.isVendettaActive
        }

        val currentNode = mapNodes[updatedNpc.currentNodeId]
        var targetNodeId = updatedNpc.currentNodeId
        var generatedEvent: CausalEvent? = null

        if (vendettaRel != null && currentNode != null) {
            // Vendetta Pursuit: Tìm cách bước về phía Player
            if (updatedNpc.currentNodeId == player.currentNodeId) {
                // Đã bắt kịp Player! Kích hoạt biến cố phục kích huyết thù
                generatedEvent = CausalEvent(
                    eventId = "vendetta_${npc.entityId}_${player.entityId}_${System.currentTimeMillis()}",
                    universeId = npc.universeId,
                    tier = npc.powerTier.tierIndex.coerceIn(1, 5),
                    category = CausalCategory.SOCIAL_AND_DESTINY,
                    title = "Huyết Hải Phục Kích: ${npc.name} Truy Sát!",
                    description = "Cừu nhân ${npc.name} (Cảnh giới: ${npc.powerTier.title}) đã lần theo dấu vết chặn đứng bạn tại ${currentNode.name}!",
                    triggerYear = updatedNpc.currentAge,
                    triggerMonth = 1,
                    affectedNodeId = currentNode.id,
                    affectedEntityId = npc.entityId
                )
            } else {
                // Bước 1 node gần hơn tới Player
                val nextHop = findNextHopTowards(updatedNpc.currentNodeId, player.currentNodeId, mapNodes)
                if (nextHop != null) {
                    targetNodeId = nextHop
                }
            }
        } else if (currentNode != null && currentNode.neighborIds.isNotEmpty()) {
            // Hành động theo 4 nhóm Utility AI
            when (npc.aiArchetype) {
                AiArchetype.AMBITIOUS -> {
                    // Tìm kiếm node có spiritualDensity cao hoặc nguy hiểm cao để đoạt bảo vật
                    val bestNeighbor = currentNode.neighborIds.maxByOrNull { neighborId ->
                        mapNodes[neighborId]?.spiritualDensity ?: 0f
                    }
                    if (bestNeighbor != null && random.nextFloat() < 0.35f) {
                        targetNodeId = bestNeighbor
                    }
                }
                AiArchetype.RIGHTEOUS -> {
                    // Tìm node bình ổn, tránh xa ma đạo
                    val safeNeighbor = currentNode.neighborIds.minByOrNull { neighborId ->
                        mapNodes[neighborId]?.dangerLevel ?: 1
                    }
                    if (safeNeighbor != null && random.nextFloat() < 0.20f) {
                        targetNodeId = safeNeighbor
                    }
                }
                AiArchetype.CAUTIOUS -> {
                    // Cẩu đạo: Ở lỳ tại nơi an toàn, chỉ di chuyển khi nơi hiện tại nguy hiểm
                    if (currentNode.dangerLevel > 2) {
                        val safest = currentNode.neighborIds.minByOrNull { neighborId ->
                            mapNodes[neighborId]?.dangerLevel ?: 1
                        }
                        if (safest != null) targetNodeId = safest
                    }
                }
                AiArchetype.SOCIABLE -> {
                    // Di chuyển ngẫu nhiên giao lưu
                    if (random.nextFloat() < 0.15f) {
                        targetNodeId = currentNode.neighborIds[random.nextInt(currentNode.neighborIds.size)]
                    }
                }
                AiArchetype.MARTIAL_MANIAC -> {
                    // Võ Si: Di chuyển tới node có độ nguy hiểm cao để tôi luyện chiến lực
                    val dangerousNeighbor = currentNode.neighborIds.maxByOrNull { neighborId ->
                        mapNodes[neighborId]?.dangerLevel ?: 1
                    }
                    if (dangerousNeighbor != null && random.nextFloat() < 0.30f) {
                        targetNodeId = dangerousNeighbor
                    }
                }
                AiArchetype.MERCHANT_GREEDY -> {
                    // Phú Giáp: Ưu tiên node thành trấn hoặc nơi an toàn để buôn bán
                    val tradeNeighbor = currentNode.neighborIds.firstOrNull { neighborId ->
                        mapNodes[neighborId]?.dangerLevel == 1
                    } ?: currentNode.neighborIds.minByOrNull { neighborId ->
                        mapNodes[neighborId]?.dangerLevel ?: 1
                    }
                    if (tradeNeighbor != null && random.nextFloat() < 0.25f) {
                        targetNodeId = tradeNeighbor
                    }
                }
            }
        }

        updatedNpc = updatedNpc.copy(currentNodeId = targetNodeId)
        return Pair(updatedNpc, generatedEvent)
    }

    /**
     * Tìm node láng giềng gần nhất để tiến lại gần targetNode (BFS ngắn nhất)
     */
    private fun findNextHopTowards(
        startNodeId: String,
        targetNodeId: String,
        mapNodes: Map<String, MapNode>
    ): String? {
        if (startNodeId == targetNodeId) return null
        val queue = ArrayDeque<String>()
        val visited = mutableSetOf<String>()
        val parentMap = mutableMapOf<String, String>()

        queue.add(startNodeId)
        visited.add(startNodeId)

        var found = false
        while (queue.isNotEmpty()) {
            val curr = queue.removeFirst()
            if (curr == targetNodeId) {
                found = true
                break
            }
            val nodeObj = mapNodes[curr] ?: continue
            for (neighbor in nodeObj.neighborIds) {
                if (!visited.contains(neighbor)) {
                    visited.add(neighbor)
                    parentMap[neighbor] = curr
                    queue.add(neighbor)
                }
            }
        }

        if (!found) return null

        // Truy ngược lại để tìm bước đi đầu tiên sau startNodeId
        var curr = targetNodeId
        while (parentMap[curr] != null && parentMap[curr] != startNodeId) {
            curr = parentMap[curr]!!
        }
        return curr
    }
}
