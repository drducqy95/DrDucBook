package io.legado.app.domain.game.core.model

/**
 * 8 Loại Biome Tự Nhiên (Whittaker Classification)
 */
enum class TerrainBiome(
    val id: String,
    val displayName: String,
    val movementDifficulty: Float, // Hệ số cản trở di chuyển (1.0 = bình thường, 2.0 = hiểm trở)
    val baseDangerLevel: Int,
    val colorHex: Long
) {
    GRASSLAND("GRASSLAND", "Đồng Bằng Phì Nhiêu", 1.0f, 1, 0xFF81C784),
    JADE_VALLEY("JADE_VALLEY", "Thung Lũng Ngọc Thạch", 1.1f, 1, 0xFF4CAF50),
    ANCIENT_FOREST("ANCIENT_FOREST", "Rừng Già Nguyên Sinh", 1.3f, 2, 0xFF2E7D32),
    RAINFOREST("RAINFOREST", "Rừng Mưa Nhiệt Đới", 1.4f, 2, 0xFF1B5E20),
    DESERT("DESERT", "Hoang Mạc Cát Nóng", 1.6f, 3, 0xFFFFB74D),
    TOXIC_SWAMP("TOXIC_SWAMP", "Đầm Lầy Độc Chướng", 1.8f, 3, 0xFF8D6E63),
    SNOW_MOUNTAIN("SNOW_MOUNTAIN", "Dãy Núi Tuyết Băng Giá", 2.0f, 4, 0xFFE0E0E0),
    VOID_ABYSS("VOID_ABYSS", "Vực Thẳm Không Gian / Hư Không", 2.5f, 4, 0xFF311B92),
    OCEAN_COAST("OCEAN_COAST", "Duyên Hải & Vịnh Biển", 1.2f, 1, 0xFF1E3A5F),
    GREAT_RIVER("GREAT_RIVER", "Đại Giang & Bến Đò", 1.5f, 2, 0xFF254B77),
    SACRED_MOUNTAIN("SACRED_MOUNTAIN", "Thần Sơn & Tiên Phong", 2.2f, 3, 0xFF78909C),
    MYSTIC_LAKE("MYSTIC_LAKE", "Đại Hồ & Đầm Sen", 1.3f, 1, 0xFF00695C);

    companion object {
        fun fromElevationAndMoisture(elevation: Float, moisture: Float): TerrainBiome {
            val e = elevation.coerceIn(0f, 1f)
            val m = moisture.coerceIn(0f, 1f)
            return when {
                e > 0.85f -> VOID_ABYSS
                e > 0.70f -> SNOW_MOUNTAIN
                e > 0.50f -> if (m > 0.5f) ANCIENT_FOREST else JADE_VALLEY
                e > 0.30f -> when {
                    m > 0.7f -> RAINFOREST
                    m > 0.3f -> GRASSLAND
                    else -> DESERT
                }
                else -> if (m > 0.6f) TOXIC_SWAMP else GRASSLAND
            }
        }
    }
}

/**
 * Trạng thái tiến hóa của một địa danh / cứ điểm theo thời gian
 */
enum class NodeState(val displayName: String) {
    NORMAL("Bình Thường"),
    PROSPEROUS("Phồn Vinh Hưng Thịnh"),
    RUINED("Tàn Tích Hoang Phế"),
    OCCUPIED("Bị Quái Thú / Ma Tu Chiếm Đóng"),
    BLOCKED("Bị Phong Tỏa Giới Nghiêm")
}

/**
 * Node Địa Danh Trên Bản Đồ Khung
 */
data class MapNode(
    val id: String,
    val universeId: String,
    val name: String,
    val x: Float, // Tọa độ trong không gian [0, 2000]
    val y: Float,
    val elevation: Float, // [0.0, 1.0]
    val moisture: Float,  // [0.0, 1.0]
    val biome: TerrainBiome,
    val dangerLevel: Int, // 1 (An toàn) đến 4 (Cực hiểm)
    val neighborIds: List<String> = emptyList(),
    val state: NodeState = NodeState.NORMAL,
    val ownerFactionId: String? = null,
    val spiritualDensity: Float = 1.0f, // Mật độ tài nguyên / linh khí [0.1, 3.0]
    val facilityType: String? = null
)
