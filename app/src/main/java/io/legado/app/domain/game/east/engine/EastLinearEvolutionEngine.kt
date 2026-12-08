package io.legado.app.domain.game.east.engine

import io.legado.app.domain.game.core.model.DynamicIsland
import io.legado.app.domain.game.core.model.DynamicLake
import io.legado.app.domain.game.core.model.DynamicMountain
import io.legado.app.domain.game.core.model.DynamicRiver
import io.legado.app.domain.game.core.model.IslandState
import io.legado.app.domain.game.core.model.MapNode
import io.legado.app.domain.game.core.model.MountainState
import io.legado.app.domain.game.core.model.NodeState
import io.legado.app.domain.game.core.model.WorldGeography
import io.legado.app.domain.game.east.model.EastLocationType
import java.util.Random

/**
 * Động Cơ Tiến Hóa Tuyến Tính Địa Hình Đông Phương Theo Thời Gian (East Linear Evolution Engine)
 * - Tầng 1: Khung Bát Hoang cố định (Đông Nam Tây Bắc Trung Nguyên + 4 Đại Hải)
 * - Tầng 2: Thực thể Địa lý Động thay đổi theo 3 động lực:
 *   1. Tuyến tính thời gian (Chu kỳ 100 năm: Trường Giang/Hoàng Hà uốn lượn đổi dòng, phù sa bồi đắp)
 *   2. Sự kiện thiên tai (Chu kỳ 200 năm: Lôi kiếp sập núi COLLAPSED, đại hồng thủy vỡ bờ nở hồ)
 *   3. Tu sĩ xây dựng / đại năng thi triển thần thông (Chu kỳ 500 năm: Di sơn đảo hải, tạo Phù Không Sơn, trồi Đảo Tiên)
 * - Tầng 3: Linh Mạch Thăng Trầm (Chu kỳ 60 năm Giáp Tý) & Yêu Triều Khuếch Trương (Chu kỳ 15 năm)
 */
object EastLinearEvolutionEngine {

    const val JIA_ZI_CYCLE_YEARS = 60
    const val BEAST_HORDE_EXPANSION_YEARS = 15
    const val RIVER_MEANDER_CYCLE_YEARS = 100
    const val CALAMITY_CYCLE_YEARS = 200
    const val CULTIVATOR_TERRAFORM_YEARS = 500

    /**
     * Tiến hóa thực thể địa lý động thế giới theo tuyến tính thời gian, thiên tai và đại năng tu sĩ
     */
    fun evolveWorldGeography(
        geography: WorldGeography,
        currentYear: Int,
        yearsElapsed: Int,
        random: Random = Random()
    ): Pair<WorldGeography, List<String>> {
        if (yearsElapsed <= 0) return Pair(geography, emptyList())

        val eventLogs = mutableListOf<String>()
        val newMountains = geography.mountains.toMutableList()
        val newRivers = geography.rivers.toMutableList()
        val newLakes = geography.lakes.toMutableList()
        val newIslands = geography.islands.toMutableList()

        // 1. Tuyến tính 100 năm: Sông lớn đổi dòng, uốn khúc (Meandering)
        if (currentYear % RIVER_MEANDER_CYCLE_YEARS == 0 && newRivers.isNotEmpty()) {
            val rIdx = random.nextInt(newRivers.size)
            val river = newRivers[rIdx]
            if (river.waypoints.size > 2) {
                val midIdx = 1 + random.nextInt(river.waypoints.size - 2)
                val oldWp = river.waypoints[midIdx]
                val deltaY = (random.nextFloat() - 0.5f) * 30f
                val newWp = Pair(oldWp.first, (oldWp.second + deltaY).coerceIn(300f, 1700f))
                val updatedWps = river.waypoints.toMutableList().apply { set(midIdx, newWp) }
                newRivers[rIdx] = river.copy(waypoints = updatedWps)
                eventLogs.add("【Thương Hải Tang Điền】Trăm năm luân chuyển: Dòng chảy [${river.name}] uốn lượn đổi dòng, phù sa bồi đắp thêm cồn bãi mới!")
            }
        }

        // 2. Sự kiện Thiên tai 200 năm: Lôi kiếp phá hủy núi hoặc hồng thủy tràn ngập hồ
        if (currentYear % CALAMITY_CYCLE_YEARS == 0) {
            if (random.nextBoolean() && newMountains.isNotEmpty()) {
                val intactMountains = newMountains.filter { it.state == MountainState.NORMAL }
                if (intactMountains.isNotEmpty()) {
                    val targetMt = intactMountains[random.nextInt(intactMountains.size)]
                    val mIdx = newMountains.indexOfFirst { it.id == targetMt.id }
                    if (mIdx != -1) {
                        newMountains[mIdx] = targetMt.copy(
                            state = MountainState.COLLAPSED,
                            elevation = targetMt.elevation * 0.72f,
                            ridgeRadius = targetMt.ridgeRadius * 1.15f
                        )
                        eventLogs.add("【Thiên Tai Dị Biến】Cửu Thiên Lôi Kiếp oanh tạc đỉnh [${targetMt.name}]! Ngọn núi sụp đổ phân nửa, đất đá ngăn dòng tạo thung lũng mới!")
                    }
                }
            } else if (newLakes.isNotEmpty()) {
                val lIdx = random.nextInt(newLakes.size)
                val targetLake = newLakes[lIdx]
                newLakes[lIdx] = targetLake.copy(
                    radiusX = targetLake.radiusX * 1.12f,
                    radiusY = targetLake.radiusY * 1.12f
                )
                eventLogs.add("【Hồng Thủy Trào Dâng】Đại hồng thủy ngàn năm: Nước ngập tràn bờ, mặt nước [${targetLake.name}] khuếch trương thêm mười dặm!")
            }
        }

        // 3. Đại năng tu sĩ thi triển thần thông 500 năm: Di sơn hoán nhạc / Tạo lập Tiên đảo
        if (currentYear % CULTIVATOR_TERRAFORM_YEARS == 0) {
            if (random.nextBoolean() && newMountains.isNotEmpty()) {
                val intactMountains = newMountains.filter { it.state == MountainState.NORMAL }
                if (intactMountains.isNotEmpty()) {
                    val targetMt = intactMountains[random.nextInt(intactMountains.size)]
                    val mIdx = newMountains.indexOfFirst { it.id == targetMt.id }
                    if (mIdx != -1) {
                        newMountains[mIdx] = targetMt.copy(state = MountainState.FLOATING)
                        eventLogs.add("【Đại Năng Chuyển Sơn】Hóa Thần Chân Quân thi triển đại thần thông 'Di Sơn Đảo Hải', nhấc bổng [${targetMt.name}] lên tầng mây thành Phù Không Tiên Sơn!")
                    }
                }
            } else {
                val newIsle = DynamicIsland(
                    id = "isle_miracle_${currentYear}",
                    name = "Hư Không Tiên Đảo",
                    centerX = 1620f + random.nextFloat() * 220f,
                    centerY = 480f + random.nextFloat() * 950f,
                    radius = 75f,
                    state = IslandState.FLOATING
                )
                newIslands.add(newIsle)
                eventLogs.add("【Hải Ngoại Tiên Cảnh】Biển Đông chấn động ngút trời: [${newIsle.name}] trồi lên từ đáy sâu biển cả, ẩn hiện động phủ thượng cổ!")
            }
        }

        val updatedGeography = geography.copy(
            mountains = newMountains,
            rivers = newRivers,
            lakes = newLakes,
            islands = newIslands
        )

        return Pair(updatedGeography, eventLogs)
    }

    /**
     * Mô phỏng biến động thế giới theo từng năm (hoặc chu kỳ năm)
     */
    fun evolveWorldNodes(
        nodes: List<MapNode>,
        currentYear: Int,
        yearsElapsed: Int,
        random: Random = Random()
    ): Pair<List<MapNode>, List<String>> {
        val updatedNodes = nodes.toMutableList()
        val eventLogs = mutableListOf<String>()

        val nodeMap = nodes.associateBy { it.id }

        // 1. Linh Mạch Thăng Trầm (Chu kỳ 60 năm Giáp Tý)
        if (currentYear % JIA_ZI_CYCLE_YEARS == 0 && yearsElapsed > 0) {
            val wildernessNodes = updatedNodes.filter { it.facilityType == EastLocationType.PERILOUS_WILDERNESS.name }
            if (wildernessNodes.isNotEmpty()) {
                val luckyNode = wildernessNodes[random.nextInt(wildernessNodes.size)]
                val idx = updatedNodes.indexOfFirst { it.id == luckyNode.id }
                if (idx != -1) {
                    updatedNodes[idx] = luckyNode.copy(
                        spiritualDensity = 3.0f,
                        state = NodeState.PROSPEROUS
                    )
                    eventLogs.add("Chu kỳ Giáp Tý 60 năm luân hồi: Địa mạch bộc phát tại ${luckyNode.name}! Sinh ra mỏ linh thạch cực phẩm ngàn năm!")
                }
            }
        }

        // 2. Yêu Triều Khuếch Trương (Mỗi 15 năm một lần)
        if (currentYear > 0 && currentYear % BEAST_HORDE_EXPANSION_YEARS == 0 && yearsElapsed > 0) {
            val dangerousNodes = updatedNodes.filter {
                it.facilityType == EastLocationType.PERILOUS_WILDERNESS.name && it.dangerLevel >= 3
            }

            for (dangerNode in dangerousNodes) {
                // Xác suất 20% yêu thú tràn sang 1 node láng giềng bình thường
                if (random.nextFloat() < 0.20f) {
                    val neighborCandidates = dangerNode.neighborIds
                        .mapNotNull { nodeMap[it] }
                        .filter { it.state == NodeState.NORMAL && it.facilityType == EastLocationType.TOWN_AND_MARKET.name }

                    if (neighborCandidates.isNotEmpty()) {
                        val victim = neighborCandidates[random.nextInt(neighborCandidates.size)]
                        val idx = updatedNodes.indexOfFirst { it.id == victim.id }
                        if (idx != -1) {
                            updatedNodes[idx] = victim.copy(state = NodeState.OCCUPIED)
                            eventLogs.add("Yêu Triều Đại Loạn: Yêu thú từ ${dangerNode.name} tràn xuống chiếm đóng ${victim.name}! Cứ điểm đã bị phong tỏa cô lập!")
                        }
                    }
                }
            }
        }

        return Pair(updatedNodes, eventLogs)
    }
}
