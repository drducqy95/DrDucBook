package io.legado.app.domain.game.core.algorithm

import io.legado.app.domain.game.core.model.*
import java.util.PriorityQueue

/**
 * Động cơ Điều Khiển Di Chuyển & Tiêu Chí Dừng Ngắt (Movement Execution Engine)
 * - Tiếp nhận lệnh Double-Click từ Canvas -> Tìm đường tối ưu A*
 * - Khấu trừ Thể Lực và Thọ Nguyên theo từng bước di chuyển
 * - Tự động dừng khẩn cấp khi gặp 4 điều kiện dừng ngắt:
 *   1. OUT_OF_LIFESPAN: Hết thọ nguyên
 *   2. EXHAUSTED: Kiệt quệ khí lực
 *   3. BLOCKED_PATH: Tuyến đường bị phong tỏa
 *   4. EN_ROUTE_EVENT: Gặp biến cố ngẫu nhiên / quái thú / phục kích
 */
object MovementExecutionEngine {

    const val BASE_STAMINA_COST_PER_STEP = 15f
    const val LIFESPAN_MONTHS_COST_PER_STEP = 1
    const val BASE_SPEED_DISTANCE_PER_MONTH = 120f // 120 đơn vị tọa độ thế giới tương đương 1 tháng di chuyển chuẩn

    /**
     * Tính toán thời gian di chuyển (tính bằng Tháng) tỷ lệ thuận với khoảng cách thực tế và địa hình
     */
    fun calculateStepMonths(distance: Float, difficulty: Float): Int {
        val raw = (distance * difficulty) / BASE_SPEED_DISTANCE_PER_MONTH
        return kotlin.math.max(1, kotlin.math.round(raw).toInt())
    }

    /**
     * Tìm lộ trình A* giữa 2 MapNode trên đồ thị
     */
    fun findPathAStar(
        startNodeId: String,
        targetNodeId: String,
        mapNodes: Map<String, MapNode>
    ): MovementPath? {
        if (startNodeId == targetNodeId) {
            return MovementPath(
                originNodeId = startNodeId,
                destinationNodeId = targetNodeId,
                nodeSequence = listOf(startNodeId),
                totalDistance = 0f,
                estimatedStaminaCost = 0f,
                estimatedLifespanMonthsCost = 0
            )
        }

        val startNode = mapNodes[startNodeId] ?: return null
        val targetNode = mapNodes[targetNodeId] ?: return null

        data class NodeRecord(
            val nodeId: String,
            val gScore: Float,
            val fScore: Float
        ) : Comparable<NodeRecord> {
            override fun compareTo(other: NodeRecord): Int = fScore.compareTo(other.fScore)
        }

        fun heuristic(n1: MapNode, n2: MapNode): Float {
            val dx = n1.x - n2.x
            val dy = n1.y - n2.y
            return kotlin.math.sqrt(dx * dx + dy * dy)
        }

        val openSet = PriorityQueue<NodeRecord>()
        val cameFrom = mutableMapOf<String, String>()
        val gScore = mutableMapOf<String, Float>().withDefault { Float.MAX_VALUE }
        val fScore = mutableMapOf<String, Float>().withDefault { Float.MAX_VALUE }

        gScore[startNodeId] = 0f
        fScore[startNodeId] = heuristic(startNode, targetNode)
        openSet.add(NodeRecord(startNodeId, 0f, fScore.getValue(startNodeId)))

        val closedSet = mutableSetOf<String>()

        while (openSet.isNotEmpty()) {
            val currentRecord = openSet.poll() ?: break
            val currentId = currentRecord.nodeId

            if (currentId == targetNodeId) {
                // Tái tạo đường đi
                val path = mutableListOf<String>()
                var curr: String? = targetNodeId
                while (curr != null) {
                    path.add(0, curr)
                    curr = cameFrom[curr]
                }

                // Tính toán chi phí ước tính tỷ lệ thuận với khoảng cách thực tế
                var totalDist = 0f
                var totalStamina = 0f
                var totalMonths = 0
                for (i in 0 until path.size - 1) {
                    val nA = mapNodes[path[i]]!!
                    val nB = mapNodes[path[i + 1]]!!
                    val dist = heuristic(nA, nB)
                    totalDist += dist
                    totalStamina += BASE_STAMINA_COST_PER_STEP * nB.biome.movementDifficulty * kotlin.math.max(1f, dist / BASE_SPEED_DISTANCE_PER_MONTH)
                    totalMonths += calculateStepMonths(dist, nB.biome.movementDifficulty)
                }

                return MovementPath(
                    originNodeId = startNodeId,
                    destinationNodeId = targetNodeId,
                    nodeSequence = path,
                    totalDistance = totalDist,
                    estimatedStaminaCost = totalStamina,
                    estimatedLifespanMonthsCost = kotlin.math.max(1, totalMonths)
                )
            }

            closedSet.add(currentId)
            val currentNode = mapNodes[currentId] ?: continue

            for (neighborId in currentNode.neighborIds) {
                if (closedSet.contains(neighborId)) continue
                val neighborNode = mapNodes[neighborId] ?: continue

                // Nếu node bị chặn hoàn toàn thì bỏ qua
                if (neighborNode.state == NodeState.BLOCKED) continue

                val dist = heuristic(currentNode, neighborNode) * neighborNode.biome.movementDifficulty
                val tentativeGScore = gScore.getValue(currentId) + dist

                if (tentativeGScore < gScore.getValue(neighborId)) {
                    cameFrom[neighborId] = currentId
                    gScore[neighborId] = tentativeGScore
                    val newF = tentativeGScore + heuristic(neighborNode, targetNode)
                    fScore[neighborId] = newF
                    openSet.add(NodeRecord(neighborId, tentativeGScore, newF))
                }
            }
        }

        return null // Không tìm thấy đường đi khả dĩ
    }

    /**
     * Thực thi di chuyển từng bước theo lộ trình, kiểm tra 4 tiêu chí dừng ngắt
     */
    fun executeMovement(
        path: MovementPath,
        currentStamina: Float,
        currentRemainingLifespanMonths: Int,
        mapNodes: Map<String, MapNode>,
        enRouteEventsByNode: Map<String, CausalEvent> = emptyMap(),
        eventTriggerProbability: Float = 0.05f
    ): MovementExecutionResult {
        var stamina = currentStamina
        var lifespanMonths = currentRemainingLifespanMonths
        var totalMonthsTaken = 0
        val visited = mutableListOf<String>()

        val nodeSeq = path.nodeSequence
        if (nodeSeq.isEmpty()) {
            return MovementExecutionResult(
                isCompleted = true,
                finalNodeId = path.originNodeId,
                visitedNodes = emptyList(),
                haltReason = null,
                remainingStamina = stamina,
                remainingLifespanMonths = lifespanMonths,
                travelMonthsTaken = 0
            )
        }

        visited.add(nodeSeq.first())

        for (i in 1 until nodeSeq.size) {
            val nextNodeId = nodeSeq[i]
            val nextNode = mapNodes[nextNodeId]

            // 1. Kiểm tra Tuyến đường bị phong tỏa
            if (nextNode == null || nextNode.state == NodeState.BLOCKED) {
                return MovementExecutionResult(
                    isCompleted = false,
                    finalNodeId = visited.last(),
                    visitedNodes = visited,
                    haltReason = MovementHaltReason.BLOCKED_PATH,
                    remainingStamina = stamina,
                    remainingLifespanMonths = lifespanMonths,
                    travelMonthsTaken = totalMonthsTaken
                )
            }

            // Tính chi phí bước đi tỷ lệ thuận với khoảng cách thực tế và địa hình
            val prevNode = mapNodes[nodeSeq[i - 1]]
            val dist = if (prevNode != null) {
                val dx = prevNode.x - nextNode.x
                val dy = prevNode.y - nextNode.y
                kotlin.math.sqrt(dx * dx + dy * dy)
            } else BASE_SPEED_DISTANCE_PER_MONTH

            val stepStaminaCost = BASE_STAMINA_COST_PER_STEP * nextNode.biome.movementDifficulty * kotlin.math.max(1f, dist / BASE_SPEED_DISTANCE_PER_MONTH)
            val stepLifespanCost = calculateStepMonths(dist, nextNode.biome.movementDifficulty)

            // 2. Kiểm tra Thọ Nguyên
            if (lifespanMonths - stepLifespanCost <= 0) {
                return MovementExecutionResult(
                    isCompleted = false,
                    finalNodeId = visited.last(),
                    visitedNodes = visited,
                    haltReason = MovementHaltReason.OUT_OF_LIFESPAN,
                    remainingStamina = stamina,
                    remainingLifespanMonths = 0,
                    travelMonthsTaken = totalMonthsTaken
                )
            }

            // 3. Kiểm tra Thể Lực Kiệt Quệ
            if (stamina - stepStaminaCost <= 0f) {
                return MovementExecutionResult(
                    isCompleted = false,
                    finalNodeId = visited.last(),
                    visitedNodes = visited,
                    haltReason = MovementHaltReason.EXHAUSTED,
                    remainingStamina = 0f,
                    remainingLifespanMonths = lifespanMonths,
                    travelMonthsTaken = totalMonthsTaken
                )
            }

            // Trừ tài nguyên
            stamina -= stepStaminaCost
            lifespanMonths -= stepLifespanCost
            totalMonthsTaken += stepLifespanCost
            visited.add(nextNodeId)

            // 4. Kiểm tra Biến cố bất ngờ dọc đường (Quái thú / Phục kích / Kỳ ngộ)
            val directEvent = enRouteEventsByNode[nextNodeId]
            if (directEvent != null) {
                return MovementExecutionResult(
                    isCompleted = false,
                    finalNodeId = nextNodeId,
                    visitedNodes = visited,
                    haltReason = MovementHaltReason.EN_ROUTE_EVENT,
                    remainingStamina = stamina,
                    remainingLifespanMonths = lifespanMonths,
                    triggeredEvent = directEvent,
                    travelMonthsTaken = totalMonthsTaken
                )
            }

            // Nếu node bị chiếm đóng (OCCUPIED) -> Tự động dừng lại để chiến đấu
            if (nextNode.state == NodeState.OCCUPIED) {
                val occupiedEvent = CausalEvent(
                    eventId = "occupied_${nextNode.id}_${System.currentTimeMillis()}",
                    universeId = nextNode.universeId,
                    tier = nextNode.dangerLevel,
                    category = CausalCategory.DISASTER_AND_WAR,
                    title = "Chạm Trán Quái Cứ Điểm: ${nextNode.name}",
                    description = "Cứ điểm ${nextNode.name} đang bị ma vật tà phái chiếm cứ, cản trở bước chân tiến tới!",
                    triggerYear = 1,
                    triggerMonth = 1,
                    affectedNodeId = nextNode.id
                )
                return MovementExecutionResult(
                    isCompleted = false,
                    finalNodeId = nextNodeId,
                    visitedNodes = visited,
                    haltReason = MovementHaltReason.EN_ROUTE_EVENT,
                    remainingStamina = stamina,
                    remainingLifespanMonths = lifespanMonths,
                    triggeredEvent = occupiedEvent,
                    travelMonthsTaken = totalMonthsTaken
                )
            }
        }

        // Hoàn thành trọn vẹn lộ trình
        return MovementExecutionResult(
            isCompleted = true,
            finalNodeId = nodeSeq.last(),
            visitedNodes = visited,
            haltReason = null,
            remainingStamina = stamina,
            remainingLifespanMonths = lifespanMonths,
            travelMonthsTaken = totalMonthsTaken
        )
    }
}
