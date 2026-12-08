package io.legado.app.domain.game.core.algorithm

import io.legado.app.domain.game.core.model.EpochType
import io.legado.app.domain.game.core.model.UniverseType
import java.util.Random

/**
 * Động Cơ Dao Động Kỷ Nguyên Tuyến Tính (Epoch Cycle Engine)
 * - Quản lý chu kỳ biến đổi môi trường thế giới (60 - 120 năm)
 * - Thay đổi nồng độ linh khí, ảnh hưởng trực tiếp tới tốc độ tu luyện và xác suất đột phá
 * - Kỷ nguyên Mạt Pháp (Qi Drought): Tiên đạo suy thoái (-70%), Võ đạo & Thần đạo thống trị
 * - Kỷ nguyên Bão Từ (Cosmic EMP): Tê liệt vi mạch Mech tinh tế (-60%), Dị năng & Tiên đạo quật khởi
 */
object EpochCycleEngine {

    const val MIN_EPOCH_YEARS = 60
    const val MAX_EPOCH_YEARS = 120

    /**
     * Sinh thời lượng ngẫu nhiên cho một kỷ nguyên (60 - 120 năm)
     */
    fun sampleEpochDuration(random: Random = Random()): Int {
        return MIN_EPOCH_YEARS + random.nextInt(MAX_EPOCH_YEARS - MIN_EPOCH_YEARS + 1)
    }

    /**
     * Tiến bước thời gian của Kỷ Nguyên
     * Trả về Pair(Kỷ nguyên hiện tại/mới, số năm còn lại của kỷ nguyên)
     */
    fun advanceEpochTime(
        currentEpoch: EpochType,
        remainingYears: Int,
        yearsElapsed: Int,
        random: Random = Random()
    ): Pair<EpochType, Int> {
        val newRemaining = remainingYears - yearsElapsed
        if (newRemaining > 0) {
            return Pair(currentEpoch, newRemaining)
        }

        // Kỷ nguyên cũ đã kết thúc -> Chuyển giao sang Kỷ nguyên mới
        val candidates = EpochType.entries.filter { it != currentEpoch }
        val nextEpoch = candidates[random.nextInt(candidates.size)]
        val nextDuration = sampleEpochDuration(random)

        return Pair(nextEpoch, nextDuration)
    }

    /**
     * Lấy hệ số tốc độ tu luyện của một vũ trụ trong kỷ nguyên cụ thể
     */
    fun getCultivationRateModifier(epoch: EpochType, universeType: UniverseType): Float {
        return epoch.getCultivationSpeedModifier(universeType)
    }

    /**
     * Lấy hệ số chiến lực của một vũ trụ trong kỷ nguyên cụ thể
     */
    fun getCombatPowerModifier(epoch: EpochType, universeType: UniverseType): Float {
        return epoch.getCombatModifier(universeType)
    }
}
