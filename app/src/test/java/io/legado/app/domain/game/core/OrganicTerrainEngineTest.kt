package io.legado.app.domain.game.core

import io.legado.app.domain.game.core.algorithm.OrganicTerrainEngine
import io.legado.app.domain.game.core.model.TerrainBiome
import io.legado.app.domain.game.core.model.UniverseType
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.sqrt

class OrganicTerrainEngineTest {

    @Test
    fun testPoissonDiscSampling_minimumDistanceRespected() {
        val minDistance = 65f
        val points = OrganicTerrainEngine.generatePoissonPoints(
            width = 1000f,
            height = 1000f,
            minDistance = minDistance,
            targetRange = 40..60,
            randomSeed = 42L
        )

        assertTrue("Điểm sinh ra phải nằm trong khoảng 40..60 (Thực tế: ${points.size})", points.size in 40..60)

        // Kiểm tra tất cả cặp điểm đều cách nhau ít nhất minDistance (sai số sai khác dấu phẩy động 0.01)
        for (i in points.indices) {
            for (j in i + 1 until points.size) {
                val p1 = points[i]
                val p2 = points[j]
                val dist = sqrt((p1.first - p2.first) * (p1.first - p2.first) + (p1.second - p2.second) * (p1.second - p2.second))
                assertTrue(
                    "Cặp điểm $i và $j vi phạm khoảng cách tối thiểu Rmin = $minDistance (Thực tế: $dist)",
                    dist >= minDistance - 0.05f
                )
            }
        }
    }

    @Test
    fun testGabrielGraph_degreeConstraints() {
        val points = OrganicTerrainEngine.generatePoissonPoints(
            width = 1000f,
            height = 1000f,
            minDistance = 65f,
            targetRange = 40..60,
            randomSeed = 999L
        )

        val graph = OrganicTerrainEngine.buildGabrielGraphEdges(points)

        for (i in points.indices) {
            val neighbors = graph[i] ?: emptyList()
            assertTrue("Mỗi node phải có ít nhất 2 láng giềng liên thông (Node $i có ${neighbors.size})", neighbors.size >= 2)
            assertTrue("Mỗi node có tối đa 4 láng giềng tự nhiên (Node $i có ${neighbors.size})", neighbors.size <= 4)
        }
    }

    @Test
    fun testWhittakerBiomeDistribution() {
        val seaLevel = TerrainBiome.fromElevationAndMoisture(0.1f, 0.2f)
        assertEquals(TerrainBiome.GRASSLAND, seaLevel)

        val highSnowMountain = TerrainBiome.fromElevationAndMoisture(0.75f, 0.4f)
        assertEquals(TerrainBiome.SNOW_MOUNTAIN, highSnowMountain)

        val voidAbyss = TerrainBiome.fromElevationAndMoisture(0.90f, 0.8f)
        assertEquals(TerrainBiome.VOID_ABYSS, voidAbyss)
    }

    @Test
    fun testCatmullRomSplineInterpolation() {
        val p0 = Pair(0f, 0f)
        val p1 = Pair(100f, 100f)
        val p2 = Pair(200f, 150f)
        val p3 = Pair(300f, 300f)

        val steps = 10
        val spline = OrganicTerrainEngine.interpolateCatmullRom(p0, p1, p2, p3, steps = steps)
        assertEquals(steps + 1, spline.size)
        // Điểm đầu phải trùng p1 và điểm cuối phải trùng p2
        assertEquals(p1.first, spline.first().first, 0.01f)
        assertEquals(p1.second, spline.first().second, 0.01f)
        assertEquals(p2.first, spline.last().first, 0.01f)
        assertEquals(p2.second, spline.last().second, 0.01f)
    }

    @Test
    fun testGenerateMap_returnsCompleteNodeGraph() {
        val nodes = OrganicTerrainEngine.generateMap(
            universeType = UniverseType.EASTERN_ANCIENT,
            seed = 12345L,
            minDistance = 65f,
            targetRange = 40..60
        )

        assertTrue(nodes.size in 40..60)
        for (node in nodes) {
            assertEquals("EASTERN_ANCIENT", node.universeId)
            assertTrue(node.neighborIds.isNotEmpty())
            assertTrue(node.elevation in 0f..1f)
            assertTrue(node.moisture in 0f..1f)
        }
    }
}
