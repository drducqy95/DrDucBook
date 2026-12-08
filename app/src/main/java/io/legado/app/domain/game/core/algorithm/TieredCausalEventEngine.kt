package io.legado.app.domain.game.core.algorithm

import io.legado.app.domain.game.core.model.*
import java.util.UUID

/**
 * Thuật Toán Lõi 3: Bể Sự Kiện Phân Tầng & Chuỗi Nhân Quả Đa Nhóm (Causal DAG)
 * - 5 Tiers phân tầng (Tier 1..5)
 * - 5 Nhóm sự kiện: SECT_AND_POWER, EXPLORATION_AND_RUINS, SOCIAL_AND_DESTINY, DISASTER_AND_WAR, ECONOMY_AND_TRADE
 * - Quản lý CausalSeed: Gieo mầm -> Ủ mầm 5-30 năm -> Trổ quả phát tán biến cố
 */
object TieredCausalEventEngine {

    /**
     * Gieo một Hạt Giống Nhân Quả mới
     */
    fun plantSeed(
        universeId: String,
        initiatorEntityId: String,
        targetEntityId: String? = null,
        plantedYear: Int,
        incubationYears: Int,
        category: CausalCategory,
        title: String,
        description: String,
        karmaWeight: Long = 10L,
        consequencePayloadJson: String = "{}"
    ): CausalSeed {
        val clampedIncubation = incubationYears.coerceIn(5, 30)
        return CausalSeed(
            seedId = "seed_${UUID.randomUUID().toString().take(8)}",
            universeId = universeId,
            initiatorEntityId = initiatorEntityId,
            targetEntityId = targetEntityId,
            plantedYear = plantedYear,
            incubationYears = clampedIncubation,
            category = category,
            title = title,
            description = description,
            karmaWeight = karmaWeight,
            status = CausalSeedStatus.PLANTED,
            consequencePayloadJson = consequencePayloadJson
        )
    }

    /**
     * Duyệt danh sách hạt giống nhân quả theo năm hiện tại
     * Trả về danh sách hạt giống đã cập nhật và danh sách các sự kiện mới trổ quả
     */
    fun processCausalSeeds(
        seeds: List<CausalSeed>,
        currentYear: Int,
        currentMonth: Int
    ): Pair<List<CausalSeed>, List<CausalEvent>> {
        val updatedSeeds = mutableListOf<CausalSeed>()
        val generatedEvents = mutableListOf<CausalEvent>()

        for (seed in seeds) {
            when (seed.status) {
                CausalSeedStatus.PLANTED -> {
                    // Chuyển sang trạng thái ủ mầm
                    if (currentYear >= seed.bloomTargetYear) {
                        // Trổ quả ngay
                        updatedSeeds.add(seed.copy(status = CausalSeedStatus.BLOOMED))
                        generatedEvents.add(createBloomEvent(seed, currentYear, currentMonth))
                    } else {
                        updatedSeeds.add(seed.copy(status = CausalSeedStatus.INCUBATING))
                    }
                }
                CausalSeedStatus.INCUBATING -> {
                    if (seed.shouldBloom(currentYear)) {
                        updatedSeeds.add(seed.copy(status = CausalSeedStatus.BLOOMED))
                        generatedEvents.add(createBloomEvent(seed, currentYear, currentMonth))
                    } else {
                        updatedSeeds.add(seed)
                    }
                }
                CausalSeedStatus.BLOOMED,
                CausalSeedStatus.RESOLVED,
                CausalSeedStatus.WITHERED -> {
                    updatedSeeds.add(seed)
                }
            }
        }

        return Pair(updatedSeeds, generatedEvents)
    }

    /**
     * Tạo sự kiện thế giới khi một hạt giống trổ quả
     */
    private fun createBloomEvent(seed: CausalSeed, currentYear: Int, currentMonth: Int): CausalEvent {
        val tier = when {
            seed.karmaWeight > 80 -> 5
            seed.karmaWeight > 50 -> 4
            seed.karmaWeight > 30 -> 3
            seed.karmaWeight > 15 -> 2
            else -> 1
        }

        return CausalEvent(
            eventId = "event_bloom_${seed.seedId}_${currentYear}_$currentMonth",
            universeId = seed.universeId,
            tier = tier,
            category = seed.category,
            title = "Nhân Quả Trổ Quả: ${seed.title}",
            description = "Năm xưa gieo nhân (${seed.plantedYear}), trải qua ${seed.incubationYears} năm ủ mầm. Nay duyên phận đã điểm: ${seed.description}",
            triggerYear = currentYear,
            triggerMonth = currentMonth,
            relatedSeedId = seed.seedId,
            isResolved = false,
            affectedEntityId = seed.targetEntityId ?: seed.initiatorEntityId
        )
    }

    /**
     * Sinh sự kiện ngẫu nhiên theo Tier và Nhóm sự kiện khi vũ trụ biến động
     */
    fun generateRandomWorldEvent(
        universeType: UniverseType,
        tier: Int,
        category: CausalCategory,
        year: Int,
        month: Int,
        nodeId: String? = null
    ): CausalEvent {
        val clampedTier = tier.coerceIn(1, 5)
        val title = when (category) {
            CausalCategory.SECT_AND_POWER -> when (universeType) {
                UniverseType.EASTERN_ANCIENT -> "Đại Hội Luận Đạo & Tranh Đoạt Thiên Kiêu Bảng"
                UniverseType.WESTERN_ANCIENT -> "Cuộc Thập Tự Chinh Của Thánh Điện"
                UniverseType.SCIFI_SPACE -> "Tập Đoàn Đa Tinh Hệ Tranh Chấp Nguồn Khoáng"
                UniverseType.PRIMORDIAL_HONG_HOANG -> "Thần Ma Tranh Đoạt Khí Vận Bàn Cổ"
                UniverseType.CTHULHU_HORROR -> "Hội Kín Tế Lễ Triệu Hồi Cổ Thần"
                UniverseType.WARHAMMER_DARK -> "Hạm Đội Đen Khởi Động Chiến Dịch Trừng Phạt"
            }
            CausalCategory.EXPLORATION_AND_RUINS -> "Bí Cảnh Cổ Xưa Khai Mở Bất Ngờ"
            CausalCategory.SOCIAL_AND_DESTINY -> "Cơ Duyên Đạo Lữ & Ân Oán Tương Phùng"
            CausalCategory.DISASTER_AND_WAR -> "Thiên Kiếp Dị Tượng Hoặc Yêu Thú Triều Tấn Công"
            CausalCategory.ECONOMY_AND_TRADE -> "Đấu Giá Hội Vạn Năm Xuất Hiện Chí Bảo"
        }

        val description = "Tại cõi ${universeType.displayName}, khí vận giao thoa cấp bậc $clampedTier thuộc lĩnh vực ${category.displayName} làm chấn động phương viên vạn dặm."

        return CausalEvent(
            eventId = "event_rnd_${UUID.randomUUID().toString().take(8)}",
            universeId = universeType.id,
            tier = clampedTier,
            category = category,
            title = title,
            description = description,
            triggerYear = year,
            triggerMonth = month,
            affectedNodeId = nodeId
        )
    }
}
