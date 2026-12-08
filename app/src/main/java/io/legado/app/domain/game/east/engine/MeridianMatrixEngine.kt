package io.legado.app.domain.game.east.engine

import io.legado.app.domain.game.east.model.AcupointNode
import io.legado.app.domain.game.east.model.AcupointState
import io.legado.app.domain.game.east.model.EastBranch
import io.legado.app.domain.game.east.model.MeridianMatrix

/**
 * Động Cơ Vận Khí & Bàn Cờ Huyệt Vị Kinh Mạch (Meridian Matrix Engine)
 * - 12 Chính Kinh & Kỳ Kinh Bát Mạch
 * - Vận khí thanh lọc tạp chất, đả thông huyệt vị mở rộng dung lượng chân nguyên
 */
object MeridianMatrixEngine {

    /**
     * Vận khí điều tức xung kích đả thông huyệt vị
     * Trả về Pair(Ma trận kinh mạch mới, Thông báo nhật ký)
     */
    fun circulateQiToAcupoint(
        matrix: MeridianMatrix,
        targetAcupointId: String,
        qiEnergySpent: Int,
        branch: EastBranch
    ): Pair<MeridianMatrix, String> {
        val currentAcupoint = matrix.acupoints[targetAcupointId]
            ?: return Pair(matrix, "Không tìm thấy huyệt vị $targetAcupointId trên kinh mạch đồ!")

        if (currentAcupoint.state == AcupointState.UNLOCKED) {
            return Pair(matrix, "Huyệt vị ${currentAcupoint.name} đã thông suốt hoàn toàn, chân khí lưu chuyển trơn tru!")
        }

        val requiredEnergy = when (currentAcupoint.state) {
            AcupointState.IMPURITY_CLOGGED -> 50
            AcupointState.LOCKED -> 100
            AcupointState.UNLOCKED -> 0
        }

        return if (qiEnergySpent >= requiredEnergy) {
            val newState = when (currentAcupoint.state) {
                AcupointState.LOCKED -> AcupointState.IMPURITY_CLOGGED
                AcupointState.IMPURITY_CLOGGED -> AcupointState.UNLOCKED
                AcupointState.UNLOCKED -> AcupointState.UNLOCKED
            }

            val updatedNode = currentAcupoint.copy(state = newState)
            val updatedMap = matrix.acupoints.toMutableMap()
            updatedMap[targetAcupointId] = updatedNode

            val unlockedCount = updatedMap.values.count { it.state == AcupointState.UNLOCKED }
            val cleansedPercentage = (unlockedCount.toFloat() / updatedMap.size) * 100f

            val msg = if (newState == AcupointState.UNLOCKED) {
                "Chân khí dũng mãnh phá vỡ trói buộc! ĐẢ THÔNG HOÀN TOÀN huyệt vị ${currentAcupoint.name} (${currentAcupoint.meridian.displayName})! Dung lượng đan điền tăng thêm ${currentAcupoint.spiritualCapacityBonus} điểm."
            } else {
                "Vận khí thanh lọc thành công một phần tạp chất tại ${currentAcupoint.name}. Cần thêm chân khí để đả thông hoàn toàn!"
            }

            Pair(
                matrix.copy(
                    acupoints = updatedMap,
                    totalUnlockedAcupoints = unlockedCount,
                    cleansedImpurityPercentage = cleansedPercentage
                ),
                msg
            )
        } else {
            Pair(
                matrix,
                "Chân khí tiêu hao ($qiEnergySpent) không đủ để xung phá huyệt vị ${currentAcupoint.name} (Yêu cầu $requiredEnergy điểm chân khí)!"
            )
        }
    }

    /**
     * Tính toán tổng buff năng lượng từ các huyệt vị đã đả thông
     */
    fun calculateTotalMeridianBonus(matrix: MeridianMatrix): Pair<Int, Float> {
        var totalCapacity = 0
        var totalAbsorptionRate = 0f

        for (node in matrix.acupoints.values) {
            if (node.state == AcupointState.UNLOCKED) {
                totalCapacity += node.spiritualCapacityBonus
                totalAbsorptionRate += node.qiAbsorptionRateBonus
            }
        }

        return Pair(totalCapacity, totalAbsorptionRate)
    }
}
