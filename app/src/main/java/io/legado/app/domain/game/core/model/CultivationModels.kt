package io.legado.app.domain.game.core.model

/**
 * Chỉ số thuộc tính căn bản của Nhân vật (Tu Sĩ / Kỵ Sĩ / Pilot / Thực Thể)
 */
data class CultivationStats(
    val hp: Long,
    val maxHp: Long,
    val spiritualPower: Long,
    val maxSpiritualPower: Long,
    val stamina: Float, // [0f, 100f]
    val maxStamina: Float = 100f,
    val attack: Long,
    val defense: Long,
    val speed: Long,
    val rootBone: Int = 10,       // Căn cốt / Tư chất thể phách [1..30]
    val comprehension: Int = 10,  // Ngộ tính [1..30]
    val fortune: Int = 10,        // Cơ duyên / Khí vận [1..30]
    val daoHeart: Int = 50,       // Đạo tâm [0..100]
    val innerDemon: Int = 0,      // Tâm ma [0..100]
    val injuryLevel: Int = 0      // Thương tích / Rạn nứt kinh mạch [0..100]
)

/**
 * Kết quả Đột Phá Cảnh Giới
 */
enum class BreakthroughOutcome(val displayName: String, val isSuccess: Boolean) {
    GREAT_SUCCESS("Đột Phá Đại Thành (Viên Mãn)", true),
    SMALL_SUCCESS("Đột Phá Tiểu Thành (Miễn Cưỡng)", true),
    FAILURE_INJURED("Đột Phá Thất Bại (Ám Thương Khấu Trừ Tu Vi)", false),
    FAILURE_FATAL("Đột Phá Thất Bại (Kinh Mạch Câu Đoạn Tọa Hóa)", false)
}

/**
 * Dữ liệu trả về sau khi tính toán Đột Phá Cảnh Giới
 */
data class BreakthroughResult(
    val outcome: BreakthroughOutcome,
    val tierBefore: PowerTier,
    val tierAfter: PowerTier,
    val subLevelBefore: Int,
    val subLevelAfter: Int,
    val successProbability: Float, // Xác suất thực tế tính được [0.05, 0.95]
    val statGainMultiplier: Double,
    val lifespanDeltaYears: Int,   // Tuổi thọ tăng thêm (hoặc bị trừ nếu thất bại)
    val injuryAdded: Int,          // Mức độ rạn nứt thương tật gia tăng
    val innerDemonDelta: Int,      // Tâm ma biến đổi
    val message: String
)

/**
 * Kết quả vượt qua Đại Kiếp Phi Thăng (Ascension Heavenly Tribulation)
 * Khi chuyển giao từ Phàm Giới (Tier 4/5) lên Tiên Nhân / Chân Thần (Tier 6+)
 */
data class AscensionTribulationResult(
    val passed: Boolean,
    val strikesEndured: Int, // Số lôi kiếp hoặc đòn trừng phạt vượt qua (trên tổng số 9 kiếp)
    val totalDamageTaken: Long,
    val heavenlyReward: String,
    val ascendedToRealm: String,
    val isFleshDestroyed: Boolean = false // Nếu bị hủy nhục thân -> Chuyển thành Tán Tiên hoặc Hồn Thể
)

/**
 * Lộ trình di chuyển A* được tính toán trước
 */
data class MovementPath(
    val originNodeId: String,
    val destinationNodeId: String,
    val nodeSequence: List<String>,
    val totalDistance: Float,
    val estimatedStaminaCost: Float,
    val estimatedLifespanMonthsCost: Int
)

/**
 * Kết quả thực thi di chuyển theo từng bước
 */
data class MovementExecutionResult(
    val isCompleted: Boolean,
    val finalNodeId: String,
    val visitedNodes: List<String>,
    val haltReason: MovementHaltReason? = null,
    val remainingStamina: Float,
    val remainingLifespanMonths: Int,
    val triggeredEvent: CausalEvent? = null,
    val travelMonthsTaken: Int = 0
)

/**
 * Sự kiện Thế Giới & Biến Cố Nhân Quả
 */
data class CausalEvent(
    val eventId: String,
    val universeId: String,
    val tier: Int, // 1..5
    val category: CausalCategory,
    val title: String,
    val description: String,
    val triggerYear: Int,
    val triggerMonth: Int,
    val relatedSeedId: String? = null,
    val isResolved: Boolean = false,
    val affectedNodeId: String? = null,
    val affectedEntityId: String? = null
)
