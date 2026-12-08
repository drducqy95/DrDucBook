package io.legado.app.ui.game

import io.legado.app.domain.game.core.algorithm.OrganicTerrainEngine
import io.legado.app.domain.game.core.model.MountainState
import io.legado.app.domain.game.core.model.TerrainBiome
import io.legado.app.domain.game.core.model.UniverseType
import io.legado.app.domain.game.east.engine.EastLinearEvolutionEngine
import io.legado.app.domain.game.east.engine.EastMapGenerator
import io.legado.app.domain.game.east.model.EastLocationType
import org.junit.Assert.*
import org.junit.Test
import java.util.Random

class WorldTerrainMapTest {

    @Test
    fun testWorldNodeDistributionCoverage() {
        val seed = 1337L
        val geography = OrganicTerrainEngine.createDefaultEasternGeography(seed)
        val nodes = EastMapGenerator.generateEastWorldMap(seed, geography)

        assertTrue("Bản đồ phải có từ 45 đến 65 cứ điểm, thực tế: ${nodes.size}", nodes.size in 45..65)

        val minX = nodes.minOf { it.x }
        val maxX = nodes.maxOf { it.x }
        val minY = nodes.minOf { it.y }
        val maxY = nodes.maxOf { it.y }

        // Khẳng định bản đồ trải rộng toàn diện trong không gian 2000x2000, không bị co cụm ở giữa
        assertTrue("Node minX phải vươn tới Tây Côn Lôn (< 500f), thực tế: $minX", minX < 500f)
        assertTrue("Node maxX phải vươn tới Đông Hải (> 1600f), thực tế: $maxX", maxX > 1600f)
        assertTrue("Node minY phải vươn tới Bắc Minh (< 500f), thực tế: $minY", minY < 500f)
        assertTrue("Node maxY phải vươn tới Nam Hoang (> 1600f), thực tế: $maxY", maxY > 1600f)

        // Khẳng định độ phủ rộng (span) > 1300f theo cả 2 trục
        assertTrue("Độ phủ X phải > 1300f", (maxX - minX) > 1300f)
        assertTrue("Độ phủ Y phải > 1300f", (maxY - minY) > 1300f)
    }

    @Test
    fun testGabrielGraphConnectivity() {
        val seed = 1337L
        val geography = OrganicTerrainEngine.createDefaultEasternGeography(seed)
        val nodes = EastMapGenerator.generateEastWorldMap(seed, geography)

        for (node in nodes) {
            assertTrue("Mỗi cứ điểm phải có ít nhất 2 liên kết, node [${node.name}] có ${node.neighborIds.size}", node.neighborIds.size >= 2)
            assertTrue("Mỗi cứ điểm có tối đa 4 liên kết sau khi tỉa thưa, node [${node.name}] có ${node.neighborIds.size}", node.neighborIds.size <= 4)
        }
    }

    @Test
    fun testWaterLocationTerrainAlignment() {
        val seed = 1337L
        val geography = OrganicTerrainEngine.createDefaultEasternGeography(seed)
        val nodes = EastMapGenerator.generateEastWorldMap(seed, geography)

        // Các địa danh có chứa "Cảng", "Bến", "Độ Khẩu", "Thuyền Môn"
        val waterNodes = nodes.filter {
            it.name.contains("Cảng") || it.name.contains("Bến") || it.name.contains("Độ Khẩu") || it.name.contains("Thuyền")
        }

        assertTrue("Phải sinh được ít nhất 5 cứ điểm bến cảng/bến đò ven sông biển, thực tế: ${waterNodes.size}", waterNodes.size >= 5)

        for (wn in waterNodes) {
            val distWater = geography.distanceToWater(wn.x, wn.y)
            val isOceanCoast = wn.x >= geography.coastLineX || wn.biome == TerrainBiome.OCEAN_COAST
            val isNearWater = distWater <= 60f || isOceanCoast || wn.biome == TerrainBiome.GREAT_RIVER || wn.biome == TerrainBiome.MYSTIC_LAKE

            assertTrue("Cứ điểm cảng/bến [${wn.name}] tại (${wn.x}, ${wn.y}) phải nằm sát sông/hồ/biển (dist=$distWater, isCoast=$isOceanCoast)", isNearWater)
        }
    }

    @Test
    fun testMountainSectTerrainAlignment() {
        val seed = 1337L
        val geography = OrganicTerrainEngine.createDefaultEasternGeography(seed)
        val nodes = EastMapGenerator.generateEastWorldMap(seed, geography)

        val sectNodes = nodes.filter { it.facilityType == EastLocationType.SECT_STRONGHOLD.name }
        assertTrue("Phải có tông môn sơn môn trên bản đồ", sectNodes.isNotEmpty())

        for (sn in sectNodes) {
            val nearMountain = geography.isNearMountainPeak(sn.x, sn.y)
            val isIsland = sn.x >= geography.coastLineX
            val isHighElevation = sn.elevation >= 0.65f || sn.biome == TerrainBiome.SACRED_MOUNTAIN || sn.biome == TerrainBiome.SNOW_MOUNTAIN

            assertTrue(
                "Sơn môn [${sn.name}] tại (${sn.x}, ${sn.y}) phải tọa lạc trên núi cao hoặc tiên đảo hải ngoại (elevation=${sn.elevation}, isPeak=${nearMountain != null}, isIsland=$isIsland)",
                nearMountain != null || isIsland || isHighElevation
            )
        }
    }

    @Test
    fun testDynamicGeographyLinearEvolution() {
        val seed = 1337L
        var geography = OrganicTerrainEngine.createDefaultEasternGeography(seed)
        val random = Random(42L)

        // 1. Tiến hóa 100 năm: Meandering sông
        val (geo100, logs100) = EastLinearEvolutionEngine.evolveWorldGeography(geography, 100, 100, random)

        assertTrue("Sau 100 năm phải có nhật ký đổi dòng sông", logs100.any { it.contains("uốn lượn đổi dòng") })
        val riverChanged = geo100.rivers.zip(geography.rivers).any { (newR, oldR) ->
            newR.waypoints != oldR.waypoints
        }
        assertTrue("Dòng chảy Trường Giang hoặc Hoàng Hà phải biến thiên sau 100 năm", riverChanged)

        // 2. Tiến hóa 200 năm: Thiên tai dị biến sập núi hoặc vỡ hồ
        val (geo200, logs200) = EastLinearEvolutionEngine.evolveWorldGeography(geo100, 200, 100, random)
        assertTrue("Sau 200 năm phải có nhật ký thiên tai", logs200.isNotEmpty())

        // 3. Tiến hóa 500 năm: Đại năng di sơn hoán nhạc tạo Phù Không Sơn hoặc Đảo mới
        val (geo500, logs500) = EastLinearEvolutionEngine.evolveWorldGeography(geo200, 500, 300, random)
        assertTrue("Sau 500 năm phải có nhật ký đại năng chuyển sơn hoặc đảo mới", logs500.isNotEmpty())
        val hasFloatingOrNewIsland = geo500.mountains.any { it.state == MountainState.FLOATING } || geo500.islands.size > geo200.islands.size
        assertTrue("Phải xuất hiện Phù Không Sơn hoặc Tiên Đảo mới trồi lên", hasFloatingOrNewIsland)
    }

    @Test
    fun testRoadCurvatureAndBridgeCrossings() {
        val seed = 1337L
        val geography = OrganicTerrainEngine.createDefaultEasternGeography(seed)
        val nodes = EastMapGenerator.generateEastWorldMap(seed, geography)

        // 1. Kiểm thử thuật toán sinh điểm uốn cong tự nhiên cho quan đạo
        val p1 = Pair(400f, 400f)
        val p2 = Pair(600f, 600f)
        val ctrl = OrganicTerrainEngine.computeRoadCurvedControlPoint(p1, p2, seed = 42)

        // Điểm điều khiển phải nằm giữa 2 đầu mút và bị uốn nhẹ
        val midX = (p1.first + p2.first) * 0.5f
        val midY = (p1.second + p2.second) * 0.5f
        val distToMid = kotlin.math.sqrt((ctrl.first - midX) * (ctrl.first - midX) + (ctrl.second - midY) * (ctrl.second - midY))
        assertTrue("Điểm uốn phải có độ lệch nhẹ tự nhiên > 0", distToMid > 0f)
        assertTrue("Độ lệch không được quá 40f để tránh méo mó", distToMid < 40f)

        // 2. Kiểm thử phát hiện giao cắt sông để cắm Cầu Đá
        // Trường Giang chảy ngang qua vùng Y ~ 700..1100f
        // Tuyến đường dọc từ Y=600f xuống Y=1200f tại X=1060f chắc chắn cắt Trường Giang
        val roadAcrossRiver1 = Pair(1060f, 600f)
        val roadAcrossRiver2 = Pair(1060f, 1200f)
        val crossings = OrganicTerrainEngine.findRiverCrossings(roadAcrossRiver1, roadAcrossRiver2, geography.rivers)

        assertTrue("Phải phát hiện ít nhất 1 điểm giao cắt sông để đặt Cầu Đá", crossings.isNotEmpty())
        val bridge = crossings.first()
        assertTrue("Điểm cầu phải nằm trong phạm vi sông X=1060", kotlin.math.abs(bridge.x - 1060f) < 1e-3f)
        assertTrue("Tên sông phải được ghi nhận chính xác", bridge.riverName.contains("Trường Giang") || bridge.riverName.contains("Hoàng Hà"))

        // Tuyến đường không cắt sông thì không có cầu
        val roadNoRiver1 = Pair(100f, 100f)
        val roadNoRiver2 = Pair(150f, 150f)
        val emptyCrossings = OrganicTerrainEngine.findRiverCrossings(roadNoRiver1, roadNoRiver2, geography.rivers)
        assertTrue("Đoạn đường không cắt sông thì không có cầu", emptyCrossings.isEmpty())
    }
}
