package io.legado.app.domain.game.core.algorithm

import io.legado.app.domain.game.core.model.DynamicIsland
import io.legado.app.domain.game.core.model.DynamicLake
import io.legado.app.domain.game.core.model.DynamicMountain
import io.legado.app.domain.game.core.model.DynamicRiver
import io.legado.app.domain.game.core.model.MapNode
import io.legado.app.domain.game.core.model.NodeState
import io.legado.app.domain.game.core.model.TerrainBiome
import io.legado.app.domain.game.core.model.UniverseType
import io.legado.app.domain.game.core.model.WorldGeography
import java.util.Random
import kotlin.math.*

/**
 * Thuật Toán Lõi 1: Rải Địa Hình Tự Nhiên & Biome Phi Lưới
 * - Poisson Disc Sampling (Bridson's Algorithm): Rmin = 120, k = 30, bounds [0, 2000]^2
 * - Gabriel Graph / Delaunay: Liên thông tự nhiên, lọc bỏ cạnh chéo thừa (degree 2-4)
 * - 2D Simplex / fBm Noise: Sinh Elevation & Moisture xác định 12 Biomes Whittaker
 * - Catmull-Rom Spline: Nội suy đường cong uốn lượn cho tuyến đường Canvas
 */
object OrganicTerrainEngine {

    const val MAP_WIDTH = 2000f
    const val MAP_HEIGHT = 2000f
    const val MIN_DISTANCE_DEFAULT = 120f
    const val MARGIN = 100f

    /**
     * Khởi tạo Khung Bát Hoang 5 Vực Cố Định & Thực thể Địa lý Động cho Đông Phương
     */
    fun createDefaultEasternGeography(seed: Long = 1337L): WorldGeography {
        val mountains = listOf(
            DynamicMountain("mt_conlon", "Côn Lôn Thần Sơn", 380f, 520f, 180f, 0.95f),
            DynamicMountain("mt_thaihang", "Thái Hành Tuyết Sơn", 420f, 1100f, 160f, 0.88f),
            DynamicMountain("mt_bacminh", "Bắc Minh Hàn Sơn", 1050f, 260f, 150f, 0.90f),
            DynamicMountain("mt_thapvan", "Thập Vạn Đại Sơn", 750f, 1680f, 170f, 0.82f)
        )

        val riverTruongGiang = DynamicRiver(
            id = "river_truong_giang",
            name = "Trường Giang Đại Giang",
            waypoints = listOf(
                Pair(380f, 550f),
                Pair(620f, 680f),
                Pair(880f, 740f),
                Pair(1060f, 960f),
                Pair(1160f, 1050f),
                Pair(1460f, 1080f),
                Pair(1850f, 1120f)
            ),
            width = 20f
        )

        val riverHoangHa = DynamicRiver(
            id = "river_hoang_ha",
            name = "Hoàng Hà Tiên Lưu",
            waypoints = listOf(
                Pair(440f, 1150f),
                Pair(720f, 1360f),
                Pair(1080f, 1500f),
                Pair(1460f, 1600f),
                Pair(1880f, 1720f)
            ),
            width = 18f
        )

        val lakes = listOf(
            DynamicLake("lake_dongdinh", "Động Đình Đại Hồ", 1120f, 1050f, 120f, 85f),
            DynamicLake("lake_bichba", "Bích Ba Đàm", 880f, 740f, 75f, 60f)
        )

        val islands = listOf(
            DynamicIsland("isle_bonglai", "Bồng Lai Tiên Đảo", 1750f, 720f, 95f),
            DynamicIsland("isle_doanhchau", "Doanh Châu Đảo", 1820f, 1260f, 80f),
            DynamicIsland("isle_phuongtruong", "Phương Trượng Đảo", 1720f, 1640f, 85f)
        )

        return WorldGeography(
            worldWidth = MAP_WIDTH,
            worldHeight = MAP_HEIGHT,
            coastLineX = 1450f,
            mountains = mountains,
            rivers = listOf(riverTruongGiang, riverHoangHa),
            lakes = lakes,
            islands = islands
        )
    }

    /**
     * Sinh tập điểm phân bổ toàn bộ 4 đại phân vùng + trung nguyên trong không gian 2000x2000
     */
    fun generateRegionalWorldPoints(seed: Long = 1337L): List<Pair<Float, Float>> {
        val random = Random(seed)
        val allPoints = mutableListOf<Pair<Float, Float>>()

        val regions = listOf(
            // 1. Tây Bắc Côn Lôn Thần Sơn & Băng Nguyên (Tây Bắc)
            Triple(240f..750f, 240f..1150f, 12),
            // 2. Trung Nguyên Thần Châu (Trung tâm bình nguyên, đại hồ, giao thương)
            Triple(750f..1420f, 650f..1400f, 18),
            // 3. Đông Nam Duyên Hải & Bồng Lai Tiên Đảo (Đông Hải)
            Triple(1420f..1880f, 320f..1800f, 14),
            // 4. Nam Hoang Miêu Cương & Thập Vạn Thú Lâm (Phương Nam)
            Triple(350f..1420f, 1400f..1880f, 12)
        )

        for ((xRange, yRange, count) in regions) {
            val regPoints = mutableListOf<Pair<Float, Float>>()
            var attempts = 0
            while (regPoints.size < count && attempts < 1000) {
                attempts++
                val candX = xRange.start + random.nextFloat() * (xRange.endInclusive - xRange.start)
                val candY = yRange.start + random.nextFloat() * (yRange.endInclusive - yRange.start)

                val tooClose = allPoints.any { pt ->
                    val dx = pt.first - candX
                    val dy = pt.second - candY
                    (dx * dx + dy * dy) < (110f * 110f)
                } || regPoints.any { pt ->
                    val dx = pt.first - candX
                    val dy = pt.second - candY
                    (dx * dx + dy * dy) < (120f * 120f)
                }

                if (!tooClose) {
                    val p = Pair(candX, candY)
                    regPoints.add(p)
                    allPoints.add(p)
                }
            }
        }

        return allPoints
    }

    /**
     * Sinh tập điểm phi lưới bằng Bridson's Poisson Disc Sampling
     */
    fun generatePoissonPoints(
        width: Float = MAP_WIDTH,
        height: Float = MAP_HEIGHT,
        minDistance: Float = MIN_DISTANCE_DEFAULT,
        k: Int = 30,
        targetRange: IntRange = 40..60,
        randomSeed: Long = 1337L
    ): List<Pair<Float, Float>> {
        val random = Random(randomSeed)
        val cellSize = minDistance / sqrt(2.0f)
        val gridWidth = ceil((width - 2 * MARGIN) / cellSize).toInt()
        val gridHeight = ceil((height - 2 * MARGIN) / cellSize).toInt()
        val grid = Array(gridWidth) { arrayOfNulls<Pair<Float, Float>>(gridHeight) }

        val activeList = mutableListOf<Pair<Float, Float>>()
        val points = mutableListOf<Pair<Float, Float>>()

        // Khởi tạo điểm đầu tiên ở gần trung tâm
        val firstX = MARGIN + (width - 2 * MARGIN) * 0.5f + (random.nextFloat() - 0.5f) * 50f
        val firstY = MARGIN + (height - 2 * MARGIN) * 0.5f + (random.nextFloat() - 0.5f) * 50f
        val firstPoint = Pair(firstX, firstY)

        points.add(firstPoint)
        activeList.add(firstPoint)

        val gx = ((firstX - MARGIN) / cellSize).toInt().coerceIn(0, gridWidth - 1)
        val gy = ((firstY - MARGIN) / cellSize).toInt().coerceIn(0, gridHeight - 1)
        grid[gx][gy] = firstPoint

        while (activeList.isNotEmpty() && points.size < targetRange.last) {
            val randomIndex = random.nextInt(activeList.size)
            val basePoint = activeList[randomIndex]
            var foundCandidate = false

            for (attempt in 0 until k) {
                val angle = random.nextFloat() * 2f * PI.toFloat()
                val radius = minDistance * (1f + random.nextFloat()) // [r, 2r]
                val candidateX = basePoint.first + radius * cos(angle)
                val candidateY = basePoint.second + radius * sin(angle)

                if (candidateX < MARGIN || candidateX > width - MARGIN ||
                    candidateY < MARGIN || candidateY > height - MARGIN
                ) {
                    continue
                }

                val candGx = ((candidateX - MARGIN) / cellSize).toInt()
                val candGy = ((candidateY - MARGIN) / cellSize).toInt()

                if (candGx !in 0 until gridWidth || candGy !in 0 until gridHeight) continue

                // Kiểm tra các ô xung quanh xem có điểm nào gần hơn minDistance không
                var tooClose = false
                val startX = max(0, candGx - 2)
                val endX = min(gridWidth - 1, candGx + 2)
                val startY = max(0, candGy - 2)
                val endY = min(gridHeight - 1, candGy + 2)

                for (ix in startX..endX) {
                    for (iy in startY..endY) {
                        val neighbor = grid[ix][iy] ?: continue
                        val distSq = (neighbor.first - candidateX).let { it * it } +
                                (neighbor.second - candidateY).let { it * it }
                        if (distSq < minDistance * minDistance) {
                            tooClose = true
                            break
                        }
                    }
                    if (tooClose) break
                }

                if (!tooClose) {
                    val candidate = Pair(candidateX, candidateY)
                    points.add(candidate)
                    activeList.add(candidate)
                    grid[candGx][candGy] = candidate
                    foundCandidate = true
                    break
                }
            }

            if (!foundCandidate) {
                activeList.removeAt(randomIndex)
            }
        }

        return points
    }

    /**
     * Xây dựng đồ thị Gabriel Graph lọc bỏ các cạnh chéo thừa
     * Hai điểm P, Q nối với nhau khi và chỉ khi hình tròn đường kính PQ không chứa bất kỳ điểm nào khác
     * Giới hạn khoảng cách tối đa maxEdgeDistSq để tránh đường nối xuyên đại dương hoặc nối 2 đầu thế giới
     */
    fun buildGabrielGraphEdges(
        points: List<Pair<Float, Float>>,
        maxEdgeDistSq: Float = 450f * 450f
    ): Map<Int, List<Int>> {
        val n = points.size
        val adj = Array(n) { mutableSetOf<Int>() }

        fun distSq(i: Int, j: Int): Float {
            val dx = points[i].first - points[j].first
            val dy = points[i].second - points[j].second
            return dx * dx + dy * dy
        }

        // 1. Gabriel Graph edges
        for (i in 0 until n) {
            val p1 = points[i]
            for (j in i + 1 until n) {
                if (distSq(i, j) > maxEdgeDistSq) continue
                val p2 = points[j]
                val midX = (p1.first + p2.first) * 0.5f
                val midY = (p1.second + p2.second) * 0.5f
                val radiusSq = ((p1.first - p2.first) * (p1.first - p2.first) +
                        (p1.second - p2.second) * (p1.second - p2.second)) * 0.25f

                var isGabrielEdge = true
                for (k in 0 until n) {
                    if (k == i || k == j) continue
                    val p3 = points[k]
                    val dSq = (p3.first - midX) * (p3.first - midX) + (p3.second - midY) * (p3.second - midY)
                    if (dSq < radiusSq) {
                        isGabrielEdge = false
                        break
                    }
                }

                if (isGabrielEdge) {
                    adj[i].add(j)
                    adj[j].add(i)
                }
            }
        }

        // 2. Prune edges for nodes with degree > 4 (ưu tiên xóa cạnh dài nhất)
        val allEdges = mutableListOf<Triple<Int, Int, Float>>()
        for (i in 0 until n) {
            for (j in adj[i]) {
                if (i < j) {
                    allEdges.add(Triple(i, j, distSq(i, j)))
                }
            }
        }
        allEdges.sortByDescending { it.third }

        for (edge in allEdges) {
            val u = edge.first
            val v = edge.second
            if (adj[u].contains(v)) {
                if ((adj[u].size > 4 || adj[v].size > 4) && adj[u].size > 2 && adj[v].size > 2) {
                    adj[u].remove(v)
                    adj[v].remove(u)
                }
            }
        }

        for (i in 0 until n) {
            if (adj[i].size > 4) {
                val sortedNeighbors = adj[i].sortedBy { distSq(i, it) }
                val keep = sortedNeighbors.take(4).toSet()
                val remove = adj[i] - keep
                for (rem in remove) {
                    adj[i].remove(rem)
                    adj[rem].remove(i)
                }
            }
        }

        // 3. Đảm bảo mỗi node có tối thiểu 2 liên kết (kết nối với láng giềng gần nhất có bậc < 4 trong bán kính maxEdgeDistSq)
        for (i in 0 until n) {
            if (adj[i].size < 2) {
                val candidates = (0 until n)
                    .filter { it != i && !adj[i].contains(it) && adj[it].size < 4 && distSq(i, it) <= maxEdgeDistSq }
                    .sortedBy { distSq(i, it) }

                for (cand in candidates) {
                    if (adj[i].size >= 2) break
                    adj[i].add(cand)
                    adj[cand].add(i)
                }
            }
        }

        // Xử lý trường hợp ngoại lệ còn node bậc < 2
        for (i in 0 until n) {
            if (adj[i].size < 2) {
                val candidates = (0 until n)
                    .filter { it != i && !adj[i].contains(it) && distSq(i, it) <= maxEdgeDistSq * 1.5f }
                    .sortedBy { distSq(i, it) }

                for (cand in candidates) {
                    if (adj[i].size >= 2) break
                    if (adj[cand].size >= 4) {
                        val removable = adj[cand].sortedByDescending { distSq(cand, it) }
                            .firstOrNull { adj[it].size > 2 }
                        if (removable != null) {
                            adj[cand].remove(removable)
                            adj[removable].remove(cand)
                        }
                    }
                    if (adj[cand].size < 4) {
                        adj[i].add(cand)
                        adj[cand].add(i)
                    }
                }
            }
        }

        return adj.indices.associateWith { adj[it].toList() }
    }

    /**
     * Tạo ma trận độ cao và độ ẩm bằng Fractal Brownian Motion (fBm)
     */
    fun sampleFbmNoise(
        x: Float,
        y: Float,
        seed: Long,
        octaves: Int = 4,
        lacunarity: Float = 2.0f,
        gain: Float = 0.5f,
        scale: Float = 0.003f
    ): Float {
        var total = 0f
        var frequency = scale
        var amplitude = 1f
        var maxValue = 0f

        for (i in 0 until octaves) {
            val sampleX = x * frequency + (seed and 0xFFFFL).toFloat()
            val sampleY = y * frequency + ((seed shr 16) and 0xFFFFL).toFloat()
            val noise = (sin(sampleX.toDouble()) * cos(sampleY.toDouble()) + 1.0) * 0.5
            total += (noise.toFloat() * amplitude)
            maxValue += amplitude
            amplitude *= gain
            frequency *= lacunarity
        }

        return (total / maxValue).coerceIn(0f, 1f)
    }

    /**
     * Nội suy đường cong mềm mại Catmull-Rom Spline
     * Trả về danh sách điểm nội suy giữa P1 và P2
     */
    fun interpolateCatmullRom(
        p0: Pair<Float, Float>,
        p1: Pair<Float, Float>,
        p2: Pair<Float, Float>,
        p3: Pair<Float, Float>,
        steps: Int = 10
    ): List<Pair<Float, Float>> {
        val result = mutableListOf<Pair<Float, Float>>()
        for (i in 0..steps) {
            val t = i.toFloat() / steps
            val t2 = t * t
            val t3 = t2 * t

            // Ma trận Catmull-Rom chuẩn
            val x = 0.5f * (
                    (2f * p1.first) +
                            (-p0.first + p2.first) * t +
                            (2f * p0.first - 5f * p1.first + 4f * p2.first - p3.first) * t2 +
                            (-p0.first + 3f * p1.first - 3f * p2.first + p3.first) * t3
                    )
            val y = 0.5f * (
                    (2f * p1.second) +
                            (-p0.second + p2.second) * t +
                            (2f * p0.second - 5f * p1.second + 4f * p2.second - p3.second) * t2 +
                            (-p0.second + 3f * p1.second - 3f * p2.second + p3.second) * t3
                    )
            result.add(Pair(x, y))
        }
        return result
    }

    /**
     * Thông tin điểm giao cắt giữa Tuyến đường và Dòng sông (Cầu Đá / Bến Đò)
     */
    data class RiverCrossing(
        val x: Float,
        val y: Float,
        val riverName: String,
        val roadAngleRad: Float
    )

    /**
     * Tìm các điểm giao cắt giữa một đoạn đường (p1, p2) và các dòng sông để đặt Cầu Đá
     */
    fun findRiverCrossings(
        p1: Pair<Float, Float>,
        p2: Pair<Float, Float>,
        rivers: List<DynamicRiver>
    ): List<RiverCrossing> {
        val crossings = mutableListOf<RiverCrossing>()
        val roadDx = p2.first - p1.first
        val roadDy = p2.second - p1.second
        val roadAngle = atan2(roadDy.toDouble(), roadDx.toDouble()).toFloat()

        for (river in rivers) {
            val wps = river.waypoints
            if (wps.size < 2) continue
            for (i in 0 until (wps.size - 1)) {
                val r1 = wps[i]
                val r2 = wps[i + 1]

                val denom = (p1.first - p2.first) * (r1.second - r2.second) - (p1.second - p2.second) * (r1.first - r2.first)
                if (abs(denom) < 1e-4f) continue

                val t = ((p1.first - r1.first) * (r1.second - r2.second) - (p1.second - r1.second) * (r1.first - r2.first)) / denom
                val u = -((p1.first - p2.first) * (p1.second - r1.second) - (p1.second - p2.second) * (p1.first - r1.first)) / denom

                // Giới hạn t trong khoảng (0.05..0.95) để tránh cầu trùng đỉnh node, u trong (0..1) nằm trên đoạn sông
                if (t in 0.05f..0.95f && u in 0.0f..1.0f) {
                    val ix = p1.first + t * roadDx
                    val iy = p1.second + t * roadDy
                    crossings.add(RiverCrossing(ix, iy, river.name, roadAngle))
                }
            }
        }
        return crossings
    }

    /**
     * Tính điểm uốn lượn tự nhiên (Bézier Control Point) cho tuyến đường giữa p1 và p2
     */
    fun computeRoadCurvedControlPoint(
        p1: Pair<Float, Float>,
        p2: Pair<Float, Float>,
        seed: Int
    ): Pair<Float, Float> {
        val midX = (p1.first + p2.first) * 0.5f
        val midY = (p1.second + p2.second) * 0.5f
        val dx = p2.first - p1.first
        val dy = p2.second - p1.second
        val dist = sqrt(dx * dx + dy * dy)
        if (dist < 1e-3f) return Pair(midX, midY)

        // Vector vuông góc chuẩn hóa
        val perpX = -dy / dist
        val perpY = dx / dist

        // Độ lệch tự nhiên theo hash của 2 điểm [-1f..1f]
        val pseudoRandom = ((abs(seed) % 100) - 50) / 50f
        val curveOffset = pseudoRandom * 0.12f * dist // Lệch tối đa 12% khoảng cách

        return Pair(midX + perpX * curveOffset, midY + perpY * curveOffset)
    }

    /**
     * Tạo tên địa danh phù hợp theo từng thế giới quan
     */
    private fun generateNodeName(universeType: UniverseType, index: Int, biome: TerrainBiome): String {
        return when (universeType) {
            UniverseType.EASTERN_ANCIENT -> {
                val prefixes = listOf("Thanh Vân", "Thiên Kiếm", "U Minh", "Cửu U", "Bích Lạc", "Lạc Hà", "Huyền Vũ", "Côn Lôn", "Bồng Lai", "Vạn Kiếp", "Đan Tiên", "Lôi Ngục")
                val suffixes = listOf("Tông", "Sơn", "Cốc", "Thành", "Động", "Trấn", "Trì", "Lĩnh", "Phong", "Viện")
                val p = prefixes[index % prefixes.size]
                val s = suffixes[(index / prefixes.size) % suffixes.size]
                "$p $s"
            }
            UniverseType.WESTERN_ANCIENT -> {
                val prefixes = listOf("Ironhold", "Silvergard", "Ravenspire", "Stormwatch", "Frostfall", "Dragonpeak", "Valoria", "Highcrown", "Shadowfen", "Goldvale")
                val suffixes = listOf("Keep", "Castle", "Fortress", "Haven", "Tower", "Spire", "Sanctuary", "Ruins")
                val p = prefixes[index % prefixes.size]
                val s = suffixes[(index / prefixes.size) % suffixes.size]
                "$p $s"
            }
            UniverseType.SCIFI_SPACE -> {
                val prefixes = listOf("Sector Alpha", "Neo Tokyo", "Cyber Core", "Orbital Hub", "Titan Forge", "Starlight", "Nexus Prime", "Quantum Base", "Void Station")
                val suffixes = listOf("01", "07", "X-9", "Core", "Port", "Array", "Matrix", "Colony")
                val p = prefixes[index % prefixes.size]
                val s = suffixes[(index / prefixes.size) % suffixes.size]
                "$p-$s"
            }
            UniverseType.PRIMORDIAL_HONG_HOANG -> {
                val prefixes = listOf("Bất Chu", "Thái Sơ", "Hỗn Độn", "Bàn Cổ", "Ngũ Hành", "Chu Tước", "Bạch Hổ", "Tử Tiêu")
                val suffixes = listOf("Cung", "Sơn", "Vực", "Trận", "Đàm", "Nguyên")
                "${prefixes[index % prefixes.size]} ${suffixes[(index / prefixes.size) % suffixes.size]}"
            }
            UniverseType.CTHULHU_HORROR -> {
                val prefixes = listOf("R'lyeh", "Innsmouth", "Arkham", "Dunwich", "Kingsport", "Miskatonic", "Kadath")
                val suffixes = listOf("Depth", "Lair", "Abyss", "Sanctum", "Asylum", "Vault")
                "${prefixes[index % prefixes.size]} ${suffixes[(index / prefixes.size) % suffixes.size]}"
            }
            UniverseType.WARHAMMER_DARK -> {
                val prefixes = listOf("Terra", "Macragge", "Cadia", "Armageddon", "Baal", "Fenris", "Mars Forge")
                val suffixes = listOf("Prime", "Secundus", "Citadel", "Hive", "Bastion")
                "${prefixes[index % prefixes.size]} ${suffixes[(index / prefixes.size) % suffixes.size]}"
            }
        }
    }

    /**
     * Sinh toàn bộ Bản Đồ Khung hoàn chỉnh cho một Vũ Trụ
     */
    fun generateMap(
        universeType: UniverseType,
        seed: Long,
        minDistance: Float = MIN_DISTANCE_DEFAULT,
        targetRange: IntRange = 40..60,
        geography: WorldGeography = createDefaultEasternGeography(seed)
    ): List<MapNode> {
        val points = if (universeType == UniverseType.EASTERN_ANCIENT) {
            generateRegionalWorldPoints(seed)
        } else {
            generatePoissonPoints(
                width = MAP_WIDTH,
                height = MAP_HEIGHT,
                minDistance = minDistance,
                targetRange = targetRange,
                randomSeed = seed
            )
        }

        val graph = buildGabrielGraphEdges(points, maxEdgeDistSq = 450f * 450f)
        val nodes = mutableListOf<MapNode>()

        for (i in points.indices) {
            val pt = points[i]
            val elevation: Float
            val moisture: Float
            val biome: TerrainBiome

            if (universeType == UniverseType.EASTERN_ANCIENT) {
                val nearMountain = geography.isNearMountainPeak(pt.first, pt.second)
                val distWater = geography.distanceToWater(pt.first, pt.second)
                val fbmElev = sampleFbmNoise(pt.first, pt.second, seed, octaves = 4, scale = 0.003f)
                val fbmMoist = sampleFbmNoise(pt.first, pt.second, seed + 99999L, octaves = 4, scale = 0.0035f)

                if (nearMountain != null) {
                    elevation = (0.75f + fbmElev * 0.25f).coerceIn(0.70f, 1.0f)
                    moisture = fbmMoist
                    biome = if (pt.second < 600f) TerrainBiome.SNOW_MOUNTAIN else TerrainBiome.SACRED_MOUNTAIN
                } else if (pt.first >= geography.coastLineX) {
                    // Ngoài hải ngoại
                    val isNearIsland = geography.islands.any {
                        val dx = it.centerX - pt.first
                        val dy = it.centerY - pt.second
                        (dx * dx + dy * dy) <= (it.radius * 1.5f) * (it.radius * 1.5f)
                    }
                    elevation = if (isNearIsland) 0.45f else 0.15f
                    moisture = 0.95f
                    biome = TerrainBiome.OCEAN_COAST
                } else if (distWater <= 55f) {
                    // Gần sông lớn hoặc đại hồ
                    val isNearLake = geography.lakes.any {
                        val dx = it.centerX - pt.first
                        val dy = it.centerY - pt.second
                        (dx * dx + dy * dy) <= (it.radiusX * 1.3f) * (it.radiusX * 1.3f)
                    }
                    elevation = 0.35f
                    moisture = 0.90f
                    biome = if (isNearLake) TerrainBiome.MYSTIC_LAKE else TerrainBiome.GREAT_RIVER
                } else {
                    // Đất liền bình thường
                    elevation = fbmElev
                    moisture = fbmMoist
                    biome = when {
                        pt.second > 1400f -> if (moisture > 0.45f) TerrainBiome.TOXIC_SWAMP else TerrainBiome.ANCIENT_FOREST
                        pt.first < 600f -> if (elevation > 0.6f) TerrainBiome.SACRED_MOUNTAIN else TerrainBiome.DESERT
                        pt.second < 500f -> TerrainBiome.SNOW_MOUNTAIN
                        else -> if (moisture > 0.5f) TerrainBiome.GRASSLAND else TerrainBiome.ANCIENT_FOREST
                    }
                }
            } else {
                elevation = sampleFbmNoise(pt.first, pt.second, seed, octaves = 4, scale = 0.003f)
                moisture = sampleFbmNoise(pt.first, pt.second, seed + 99999L, octaves = 4, scale = 0.0035f)
                biome = TerrainBiome.fromElevationAndMoisture(elevation, moisture)
            }

            val neighborIndices = graph[i] ?: emptyList()
            val neighborIds = neighborIndices.map { "node_${universeType.id}_$it" }

            val danger = when {
                elevation > 0.8f || biome == TerrainBiome.VOID_ABYSS -> 4
                elevation > 0.65f || biome == TerrainBiome.SNOW_MOUNTAIN || biome == TerrainBiome.TOXIC_SWAMP -> 3
                biome == TerrainBiome.ANCIENT_FOREST || biome == TerrainBiome.DESERT -> 2
                else -> 1
            }

            val spiritualDensity = (0.5f + elevation * 1.5f + (1f - moisture) * 0.5f).coerceIn(0.2f, 3.0f)
            val nodeName = generateNodeName(universeType, i, biome)

            nodes.add(
                MapNode(
                    id = "node_${universeType.id}_$i",
                    universeId = universeType.id,
                    name = nodeName,
                    x = pt.first,
                    y = pt.second,
                    elevation = elevation,
                    moisture = moisture,
                    biome = biome,
                    dangerLevel = danger,
                    neighborIds = neighborIds,
                    state = NodeState.NORMAL,
                    spiritualDensity = spiritualDensity
                )
            )
        }

        return nodes
    }
}
