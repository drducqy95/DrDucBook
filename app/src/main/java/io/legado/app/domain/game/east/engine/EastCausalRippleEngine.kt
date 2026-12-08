package io.legado.app.domain.game.east.engine

import io.legado.app.domain.game.core.model.CausalCategory
import io.legado.app.domain.game.core.model.CausalEvent
import io.legado.app.domain.game.core.model.CausalSeed
import io.legado.app.domain.game.core.model.CausalSeedStatus
import io.legado.app.domain.game.core.model.UniverseType
import java.util.UUID

/**
 * 4 Loại Chuỗi Nhân Quả Cổ Phong Đông Phương (Causal Ripples)
 */
enum class EastCausalRippleType(
    val title: String,
    val incubationYears: Int,
    val category: CausalCategory
) {
    KINDNESS_REPAID(
        title = "Ân Nghĩa Trường Tồn (Cứu Người Báo Ân)",
        incubationYears = 18,
        category = CausalCategory.SOCIAL_AND_DESTINY
    ),
    DEEP_VENDETTA(
        title = "Oán Thù Sâu Nặng (Diệt Môn Báo Thù)",
        incubationYears = 25,
        category = CausalCategory.DISASTER_AND_WAR
    ),
    GREED_SPIRIT_DRAIN(
        title = "Tham Lam Hủy Hoại Linh Mạch",
        incubationYears = 5,
        category = CausalCategory.DISASTER_AND_WAR
    ),
    MERCY_TO_DEMON(
        title = "Từ Bi Nuôi Ma (Tha Mạng Tà Tu)",
        incubationYears = 10,
        category = CausalCategory.SECT_AND_POWER
    )
}

/**
 * Động Cơ Chuỗi Nhân Quả Đông Phương (East Causal Ripple Engine)
 * - Quản lý việc gieo mầm và trổ quả của 4 chuỗi nhân quả điển hình
 */
object EastCausalRippleEngine {

    /**
     * Gieo một chuỗi nhân quả đặc thù Đông Phương
     */
    fun plantEastRippleSeed(
        type: EastCausalRippleType,
        initiatorEntityId: String,
        targetEntityId: String? = null,
        plantedYear: Int,
        detailContext: String
    ): CausalSeed {
        val desc = when (type) {
            EastCausalRippleType.KINDNESS_REPAID ->
                "Năm xưa ra tay cứu giúp một phàm nhân/tán tu bần hàn. Ân tình khắc cốt ghi tâm, ngàn dặm tương phùng."
            EastCausalRippleType.DEEP_VENDETTA ->
                "Hạ sát cường địch, lưu lại hậu hoạn. Đệ tử chân truyền của đối phương mang mối thù diệt môn âm thầm bái sư khổ tu."
            EastCausalRippleType.GREED_SPIRIT_DRAIN ->
                "Đào bới tận diệt linh khoáng địa mạch. Mảnh đất cằn cỗi linh khí khô kiệt, yêu thú cuồng nộ tích lũy oán khí."
            EastCausalRippleType.MERCY_TO_DEMON ->
                "Khởi lòng từ bi tha mạng cho ma tu đầu hàng. Ma tính nan cải, một ngày kia ma trảo lại giương nanh múa vuốt."
        }

        return CausalSeed(
            seedId = "east_seed_${UUID.randomUUID().toString().take(8)}",
            universeId = UniverseType.EASTERN_ANCIENT.id,
            initiatorEntityId = initiatorEntityId,
            targetEntityId = targetEntityId,
            plantedYear = plantedYear,
            incubationYears = type.incubationYears,
            category = type.category,
            title = type.title,
            description = "$desc [$detailContext]",
            karmaWeight = when (type) {
                EastCausalRippleType.KINDNESS_REPAID -> 50L
                EastCausalRippleType.DEEP_VENDETTA -> 80L
                EastCausalRippleType.GREED_SPIRIT_DRAIN -> 40L
                EastCausalRippleType.MERCY_TO_DEMON -> 65L
            },
            status = CausalSeedStatus.PLANTED
        )
    }

    /**
     * Tạo biến cố thế giới khi một hạt giống nhân quả Đông Phương trổ quả
     */
    fun resolveRippleBloom(seed: CausalSeed, currentYear: Int, currentMonth: Int): CausalEvent {
        val title = "Nhân Quả Hội Tụ: ${seed.title}"
        val desc = "Năm xưa gieo nhân tại năm ${seed.plantedYear}, trải qua ${seed.incubationYears} năm ủ mầm. Duyên kiếp đã tới: ${seed.description}"

        return CausalEvent(
            eventId = "ripple_bloom_${seed.seedId}_${currentYear}",
            universeId = seed.universeId,
            tier = when {
                seed.karmaWeight >= 70 -> 4
                seed.karmaWeight >= 50 -> 3
                else -> 2
            },
            category = seed.category,
            title = title,
            description = desc,
            triggerYear = currentYear,
            triggerMonth = currentMonth,
            relatedSeedId = seed.seedId,
            isResolved = false,
            affectedEntityId = seed.targetEntityId ?: seed.initiatorEntityId
        )
    }
}
