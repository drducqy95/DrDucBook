package io.legado.app.domain.game.core.model

import androidx.compose.runtime.Immutable

/**
 * 4 Trạng thái biến thiên của Dãy Núi
 */
enum class MountainState(val displayName: String) {
    NORMAL("Nguyên Vẹn Sừng Sững"),
    COLLAPSED("Sạt Lở / Sập Do Thiên Kiếp Lôi Phạt"),
    FLOATING("Phù Không Sơn Lơ Lửng Giữa Tầng Mây")
}

/**
 * 4 Trạng thái biến thiên của Dòng Sông
 */
enum class RiverState(val displayName: String) {
    FLOWING("Dòng Chảy Cuồn Cuộn"),
    DIVERTED("Đổi Dòng Uốn Khúc Sau Biến Cố"),
    DRIED_UP("Khô Cạn Trơ Đáy"),
    FLOODED("Vỡ Bờ Tràn Ngập Hồng Thủy")
}

/**
 * 3 Trạng thái biến thiên của Đại Hồ
 */
enum class LakeState(val displayName: String) {
    NORMAL("Mặt Nước Phẳng Lặng Như Gương"),
    EXPANDED("Mở Rộng Sau Đại Hồng Thủy"),
    DRIED_CRATER("Cạn Nước Thành Lòng Chảo Nứt Nẻ")
}

/**
 * 3 Trạng thái biến thiên của Hải Đảo
 */
enum class IslandState(val displayName: String) {
    SURFACE("Đảo Nổi Trên Mặt Biển"),
    SUBMERGED("Chìm Xuống Đáy Biển Sau Đại Biến"),
    FLOATING("Phù Đảo Bay Lơ Lửng Trên Không")
}

/**
 * Thực thể Dãy Núi Non Động
 */
@Immutable
data class DynamicMountain(
    val id: String,
    val name: String,
    val peakX: Float,
    val peakY: Float,
    val ridgeRadius: Float = 160f,
    val elevation: Float = 0.85f,
    val state: MountainState = MountainState.NORMAL
)

/**
 * Thực thể Dòng Sông Động (Chuỗi điểm Catmull-Rom spline uốn lượn)
 */
@Immutable
data class DynamicRiver(
    val id: String,
    val name: String,
    val waypoints: List<Pair<Float, Float>>,
    val width: Float = 18f,
    val state: RiverState = RiverState.FLOWING
)

/**
 * Thực thể Đại Hồ Động
 */
@Immutable
data class DynamicLake(
    val id: String,
    val name: String,
    val centerX: Float,
    val centerY: Float,
    val radiusX: Float = 95f,
    val radiusY: Float = 65f,
    val state: LakeState = LakeState.NORMAL
)

/**
 * Thực thể Hải Đảo Động
 */
@Immutable
data class DynamicIsland(
    val id: String,
    val name: String,
    val centerX: Float,
    val centerY: Float,
    val radius: Float = 75f,
    val state: IslandState = IslandState.SURFACE
)

/**
 * Bản Đồ Địa Lý Thế Giới Tổng Thể (World Geography)
 * Gồm Khung Bát Hoang 5 Vực cố định + Tập hợp các thực thể địa hình động vi mô
 */
@Immutable
data class WorldGeography(
    val worldWidth: Float = 2000f,
    val worldHeight: Float = 2000f,
    val coastLineX: Float = 1450f, // Đường bờ biển ngăn cách Lục địa phía Tây và Đông Hải phía Đông
    val mountains: List<DynamicMountain> = emptyList(),
    val rivers: List<DynamicRiver> = emptyList(),
    val lakes: List<DynamicLake> = emptyList(),
    val islands: List<DynamicIsland> = emptyList()
) {
    /**
     * Kiểm tra một tọa độ (x, y) có nằm gần mặt nước (biển, sông, hồ) không
     * Trả về khoảng cách tối thiểu tới mặt nước gần nhất
     */
    fun distanceToWater(x: Float, y: Float): Float {
        var minWaterDist = Float.MAX_VALUE

        // 1. Khoảng cách tới bờ biển Đông Hải (x > coastLineX là biển)
        val coastDist = kotlin.math.abs(x - coastLineX)
        if (coastDist < minWaterDist) minWaterDist = coastDist

        // 2. Khoảng cách tới các hồ nước
        for (lake in lakes) {
            if (lake.state == LakeState.DRIED_CRATER) continue
            val dx = x - lake.centerX
            val dy = y - lake.centerY
            // Chuẩn hóa elip
            val distCenter = kotlin.math.sqrt(dx * dx + dy * dy)
            val lakeEdgeDist = kotlin.math.abs(distCenter - (lake.radiusX + lake.radiusY) * 0.5f)
            if (lakeEdgeDist < minWaterDist) minWaterDist = lakeEdgeDist
        }

        // 3. Khoảng cách tới các dòng sông (các đoạn thẳng tạo thành sông)
        for (river in rivers) {
            if (river.state == RiverState.DRIED_UP) continue
            val pts = river.waypoints
            for (i in 0 until (pts.size - 1)) {
                val d = distToSegment(x, y, pts[i].first, pts[i].second, pts[i + 1].first, pts[i + 1].second)
                if (d < minWaterDist) minWaterDist = d
            }
        }

        return minWaterDist
    }

    /**
     * Khoảng cách từ điểm (px, py) tới đoạn thẳng AB
     */
    private fun distToSegment(px: Float, py: Float, x1: Float, y1: Float, x2: Float, y2: Float): Float {
        val dx = x2 - x1
        val dy = y2 - y1
        if (dx == 0f && dy == 0f) {
            val dpx = px - x1
            val dpy = py - y1
            return kotlin.math.sqrt(dpx * dpx + dpy * dpy)
        }
        val t = (((px - x1) * dx + (py - y1) * dy) / (dx * dx + dy * dy)).coerceIn(0f, 1f)
        val nearestX = x1 + t * dx
        val nearestY = y1 + t * dy
        val distX = px - nearestX
        val distY = py - nearestY
        return kotlin.math.sqrt(distX * distX + distY * distY)
    }

    /**
     * Kiểm tra một tọa độ (x, y) có nằm trong vùng núi không
     */
    fun isNearMountainPeak(x: Float, y: Float, threshold: Float = 140f): DynamicMountain? {
        return mountains.firstOrNull { m ->
            m.state != MountainState.COLLAPSED && run {
                val dx = x - m.peakX
                val dy = y - m.peakY
                kotlin.math.sqrt(dx * dx + dy * dy) <= threshold
            }
        }
    }
}
