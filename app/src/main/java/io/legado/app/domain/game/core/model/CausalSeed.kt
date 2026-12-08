package io.legado.app.domain.game.core.model

/**
 * Trạng thái của một Hạt Giống Nhân Quả trong Đồ Thị Nhân Quả (Causal DAG)
 */
enum class CausalSeedStatus {
    PLANTED,    // Mới gieo mầm
    INCUBATING, // Đang ủ mầm theo thời gian (5 - 30 năm)
    BLOOMED,    // Đã trổ quả, kích hoạt biến cố / trả giá
    RESOLVED,   // Đã giải quyết / viên mãn kết thúc
    WITHERED    // Bị tiêu vong do dòng thời gian hoặc điều kiện đứt gãy
}

/**
 * Loại hạt giống nhân quả
 */
enum class CausalCategory(val displayName: String) {
    SECT_AND_POWER("Tông Môn & Thế Lực"),
    EXPLORATION_AND_RUINS("Khám Phá & Tàn Tích"),
    SOCIAL_AND_DESTINY("Xã Hội, Ân Oán & Nhân Duyên"),
    DISASTER_AND_WAR("Thiên Tai, Họa Kiếp & Chiến Tranh"),
    ECONOMY_AND_TRADE("Kinh Tế, Đấu Giá & Giao Thương")
}

/**
 * Hạt Giống Nhân Quả (Causal Seed)
 * Cơ chế luân hồi nhân quả: Gieo nhân kiếp này/năm nay -> Ủ mầm 5-30 năm -> Gặt quả.
 */
data class CausalSeed(
    val seedId: String,
    val universeId: String,
    val initiatorEntityId: String,
    val targetEntityId: String? = null,
    val plantedYear: Int,
    val incubationYears: Int, // 5 đến 30 năm
    val category: CausalCategory,
    val title: String,
    val description: String,
    val karmaWeight: Long = 10L, // Điểm nghiệp chướng hoặc công đức tích lũy
    val status: CausalSeedStatus = CausalSeedStatus.PLANTED,
    val triggerConditions: Map<String, String> = emptyMap(),
    val consequencePayloadJson: String = "{}"
) {
    /**
     * Năm dự kiến trổ quả
     */
    val bloomTargetYear: Int get() = plantedYear + incubationYears

    /**
     * Kiểm tra xem hạt giống đã đến lúc trổ quả theo năm hiện tại chưa
     */
    fun shouldBloom(currentYear: Int): Boolean {
        return (status == CausalSeedStatus.PLANTED || status == CausalSeedStatus.INCUBATING) &&
                currentYear >= bloomTargetYear
    }
}
