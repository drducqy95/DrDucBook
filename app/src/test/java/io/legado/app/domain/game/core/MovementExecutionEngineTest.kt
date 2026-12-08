package io.legado.app.domain.game.core

import io.legado.app.domain.game.core.algorithm.MovementExecutionEngine
import io.legado.app.domain.game.core.algorithm.OrganicTerrainEngine
import io.legado.app.domain.game.core.model.*
import org.junit.Assert.*
import org.junit.Test

class MovementExecutionEngineTest {

    @Test
    fun testAStarPathfindingAndCostCalculation() {
        val nodes = OrganicTerrainEngine.generateMap(UniverseType.EASTERN_ANCIENT, 456L)
        val mapNodes = nodes.associateBy { it.id }

        val start = nodes[0]
        val target = nodes[5]

        val path = MovementExecutionEngine.findPathAStar(start.id, target.id, mapNodes)
        assertNotNull("Phải tìm được đường đi A* giữa 2 điểm trong đồ thị liên thông", path)
        assertEquals(start.id, path!!.originNodeId)
        assertEquals(target.id, path.destinationNodeId)
        assertTrue(path.nodeSequence.size >= 2)
        assertTrue(path.estimatedStaminaCost > 0f)
        assertTrue(path.estimatedLifespanMonthsCost >= 1)
    }

    @Test
    fun testMovementExecution_haltConditions() {
        val nodes = OrganicTerrainEngine.generateMap(UniverseType.EASTERN_ANCIENT, 888L)
        val mapNodes = nodes.associateBy { it.id }.toMutableMap()

        val start = nodes[0]
        val target = nodes[4]
        val path = MovementExecutionEngine.findPathAStar(start.id, target.id, mapNodes)!!

        // 1. Kiểm tra Dừng do Kiệt sức (stamina = 5f, không đủ cho 1 bước 15f)
        val exhaustResult = MovementExecutionEngine.executeMovement(
            path = path,
            currentStamina = 5f,
            currentRemainingLifespanMonths = 120,
            mapNodes = mapNodes
        )
        assertFalse(exhaustResult.isCompleted)
        assertEquals(MovementHaltReason.EXHAUSTED, exhaustResult.haltReason)

        // 2. Kiểm tra Dừng do Hết thọ nguyên (lifespan = 1 tháng, bước đầu tiên cạn sạch)
        val lifespanResult = MovementExecutionEngine.executeMovement(
            path = path,
            currentStamina = 100f,
            currentRemainingLifespanMonths = 1,
            mapNodes = mapNodes
        )
        assertFalse(lifespanResult.isCompleted)
        assertEquals(MovementHaltReason.OUT_OF_LIFESPAN, lifespanResult.haltReason)

        // 3. Kiểm tra Dừng do Tuyến đường bị phong tỏa
        val blockedNodeId = path.nodeSequence[1]
        val blockedNode = mapNodes[blockedNodeId]!!.copy(state = NodeState.BLOCKED)
        mapNodes[blockedNodeId] = blockedNode

        val blockedResult = MovementExecutionEngine.executeMovement(
            path = path,
            currentStamina = 100f,
            currentRemainingLifespanMonths = 1000,
            mapNodes = mapNodes
        )
        assertFalse(blockedResult.isCompleted)
        assertEquals(MovementHaltReason.BLOCKED_PATH, blockedResult.haltReason)

        // 4. Kiểm tra Dừng do Biến cố bất ngờ dọc đường
        val normalNode = blockedNode.copy(state = NodeState.NORMAL)
        mapNodes[blockedNodeId] = normalNode

        val event = CausalEvent(
            eventId = "evt_ambush_01",
            universeId = UniverseType.EASTERN_ANCIENT.id,
            tier = 2,
            category = CausalCategory.DISASTER_AND_WAR,
            title = "Yêu Thú Chặn Đường",
            description = "Một con Hắc Lôi Hổ bậc 2 xuất hiện gầm thét cản đường!",
            triggerYear = 1,
            triggerMonth = 1
        )
        val eventResult = MovementExecutionEngine.executeMovement(
            path = path,
            currentStamina = 100f,
            currentRemainingLifespanMonths = 1000,
            mapNodes = mapNodes,
            enRouteEventsByNode = mapOf(blockedNodeId to event)
        )
        assertFalse(eventResult.isCompleted)
        assertEquals(MovementHaltReason.EN_ROUTE_EVENT, eventResult.haltReason)
        assertEquals("evt_ambush_01", eventResult.triggeredEvent?.eventId)
    }
}
