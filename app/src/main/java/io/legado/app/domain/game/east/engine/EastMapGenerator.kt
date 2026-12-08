package io.legado.app.domain.game.east.engine

import io.legado.app.domain.game.core.algorithm.OrganicTerrainEngine
import io.legado.app.domain.game.core.model.MapNode
import io.legado.app.domain.game.core.model.NodeState
import io.legado.app.domain.game.core.model.PowerTier
import io.legado.app.domain.game.core.model.TerrainBiome
import io.legado.app.domain.game.core.model.UniverseType
import io.legado.app.domain.game.core.model.WorldGeography
import io.legado.app.domain.game.east.model.EastLocationType

/**
 * Bộ Sinh Bản Đồ Khung Thủy Mặc Đông Phương Cổ Đại (East Map Generator)
 * - Phân bổ 50-60 địa danh khớp chuẩn với địa hình tự nhiên (sông, hồ, biển, núi non)
 * - Cảng biển & bến đò nằm cạnh sông hồ, hải dương
 * - Tông môn & đạo quán ngự trên đỉnh núi cao hoặc tiên đảo hải ngoại
 * - Sương mù trắng thần thức (Fog of War) theo cảnh giới tu vi
 */
object EastMapGenerator {

    /**
     * Sinh tập hợp MapNode đặc thù cho Đông Phương Cổ Đại gắn liền với thực thể địa lý
     */
    fun generateEastWorldMap(
        seed: Long = 1337L,
        geography: WorldGeography = OrganicTerrainEngine.createDefaultEasternGeography(seed)
    ): List<MapNode> {
        val baseNodes = OrganicTerrainEngine.generateMap(
            universeType = UniverseType.EASTERN_ANCIENT,
            seed = seed,
            minDistance = 110f,
            targetRange = 50..58,
            geography = geography
        )

        val total = baseNodes.size
        val updatedNodes = mutableListOf<MapNode>()

        for (i in 0 until total) {
            val original = baseNodes[i]
            val nearMountain = geography.isNearMountainPeak(original.x, original.y)
            val distWater = geography.distanceToWater(original.x, original.y)
            val isOceanOrCoast = original.x >= geography.coastLineX || original.biome == TerrainBiome.OCEAN_COAST
            val isWaterNear = distWater <= 60f || original.biome == TerrainBiome.GREAT_RIVER || original.biome == TerrainBiome.MYSTIC_LAKE

            val locationType: EastLocationType
            val name: String

            when {
                // 1. Vùng biển và duyên hải
                isOceanOrCoast -> {
                    val isNearIsland = geography.islands.any {
                        val dx = it.centerX - original.x
                        val dy = it.centerY - original.y
                        (dx * dx + dy * dy) <= (it.radius * 1.5f) * (it.radius * 1.5f)
                    }
                    if (isNearIsland) {
                        locationType = if (i % 2 == 0) EastLocationType.SECT_STRONGHOLD else EastLocationType.ANCIENT_RUINS
                        name = EastNameGenerator.generateIslandLocationName(i)
                    } else {
                        locationType = EastLocationType.TOWN_AND_MARKET
                        name = EastNameGenerator.generateWaterLocationName(i, isOcean = true)
                    }
                }

                // 2. Cạnh sông lớn hoặc hồ nước
                isWaterNear -> {
                    locationType = EastLocationType.TOWN_AND_MARKET
                    name = EastNameGenerator.generateWaterLocationName(i, isOcean = false)
                }

                // 3. Đỉnh núi cao, thần sơn, tuyết sơn
                nearMountain != null || original.elevation >= 0.65f || original.biome == TerrainBiome.SACRED_MOUNTAIN || original.biome == TerrainBiome.SNOW_MOUNTAIN -> {
                    locationType = if (original.elevation > 0.85f && i % 3 == 0) {
                        EastLocationType.ANCIENT_RUINS
                    } else {
                        EastLocationType.SECT_STRONGHOLD
                    }
                    name = EastNameGenerator.generateMountainLocationName(i)
                }

                // 4. Vùng đầm lầy hiểm trở, hoang mạc, rừng rậm bí ẩn
                original.biome == TerrainBiome.TOXIC_SWAMP || original.biome == TerrainBiome.DESERT || original.biome == TerrainBiome.VOID_ABYSS || original.y > 1450f -> {
                    locationType = EastLocationType.PERILOUS_WILDERNESS
                    name = EastNameGenerator.generateWildernessLocationName(i)
                }

                // 5. Bình nguyên màu mỡ, thung lũng trung nguyên
                else -> {
                    if (i % 4 == 0) {
                        locationType = EastLocationType.ANCIENT_RUINS
                        name = EastNameGenerator.generateValleyLocationName(i)
                    } else {
                        locationType = EastLocationType.TOWN_AND_MARKET
                        name = EastNameGenerator.generateTownLocationName(i)
                    }
                }
            }

            val danger = when (locationType) {
                EastLocationType.TOWN_AND_MARKET -> 1
                EastLocationType.SECT_STRONGHOLD -> if (original.elevation > 0.7f) 2 else 1
                EastLocationType.PERILOUS_WILDERNESS -> if (original.elevation > 0.6f || original.biome == TerrainBiome.TOXIC_SWAMP) 4 else 3
                EastLocationType.ANCIENT_RUINS -> 4
            }

            val spiritualDensity = when (locationType) {
                EastLocationType.SECT_STRONGHOLD -> 2.2f // Động thiên phúc địa
                EastLocationType.ANCIENT_RUINS -> 2.5f  // Trữ lượng cổ xưa
                EastLocationType.PERILOUS_WILDERNESS -> 1.2f
                EastLocationType.TOWN_AND_MARKET -> 0.8f
            }

            updatedNodes.add(
                original.copy(
                    name = name,
                    dangerLevel = danger,
                    facilityType = locationType.name,
                    spiritualDensity = spiritualDensity
                )
            )
        }

        return updatedNodes
    }

    /**
     * Tính toán tập hợp các node được thần thức người chơi soi sáng (Fog of War)
     */
    fun calculateExploredNodes(
        mapNodes: Map<String, MapNode>,
        currentNodeId: String,
        playerTier: PowerTier,
        previouslyExploredIds: Set<String>
    ): Set<String> {
        val newlyVisible = mutableSetOf<String>()
        newlyVisible.add(currentNodeId)

        // Bán kính tầm nhìn thần thức dựa theo cảnh giới
        val sightRadiusHops = when {
            playerTier.tierIndex >= PowerTier.TIER_6_ASCENDED_IMMORTAL.tierIndex -> 999 // Tiên nhân nhìn thấu cõi
            playerTier.tierIndex >= PowerTier.TIER_4_DOMAIN_SOVEREIGN.tierIndex -> 3   // Nguyên Anh / Hóa Thần nhìn 3 bước
            playerTier.tierIndex >= PowerTier.TIER_2_TRANSCENDENT_MASTER.tierIndex -> 2 // Trúc Cơ / Kim Đan nhìn 2 bước
            else -> 1 // Phàm nhân / Luyện khí nhìn 1 bước (láng giềng trực tiếp)
        }

        if (sightRadiusHops >= 999) {
            return mapNodes.keys
        }

        // BFS loang tầm nhìn theo số bước hops
        var currentFrontier = setOf(currentNodeId)
        for (hop in 1..sightRadiusHops) {
            val nextFrontier = mutableSetOf<String>()
            for (nodeId in currentFrontier) {
                val node = mapNodes[nodeId] ?: continue
                for (neighborId in node.neighborIds) {
                    if (!newlyVisible.contains(neighborId)) {
                        newlyVisible.add(neighborId)
                        nextFrontier.add(neighborId)
                    }
                }
            }
            currentFrontier = nextFrontier
        }

        return previouslyExploredIds + newlyVisible
    }
}
