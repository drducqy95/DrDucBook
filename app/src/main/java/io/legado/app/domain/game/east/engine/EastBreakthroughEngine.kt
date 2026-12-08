package io.legado.app.domain.game.east.engine

import io.legado.app.domain.game.core.model.CultivationStats
import io.legado.app.domain.game.core.model.EpochType
import io.legado.app.domain.game.east.model.*
import java.util.Random

/**
 * Động Cơ Đột Phá Đông Phương Cổ Đại (East Breakthrough Engine)
 * - Đột phá 3 Phẩm Cấp: Thiên Đạo (100%), Địa Đạo (80%), Nhân Đạo (45%)
 * - Ứng biến với Kỷ Nguyên Mạt Pháp (Qi Drought): Tiên Đạo suy giảm, Võ Đạo miễn nhiễm
 */
object EastBreakthroughEngine {

    /**
     * Thực hiện đột phá theo Phẩm Cấp (Thiên / Địa / Nhân Đạo)
     */
    fun attemptEastBreakthrough(
        branch: EastBranch,
        currentRealm: EastRealm,
        targetRealm: EastRealm,
        grade: EastBreakthroughGrade,
        stats: CultivationStats,
        epoch: EpochType,
        hasPillProtection: Boolean = false,
        random: Random = Random()
    ): EastBreakthroughResult {
        // Tỷ lệ thành công cơ bản theo phẩm cấp
        var effectiveRate = grade.successRate

        // Ứng biến Kỷ Nguyên Mạt Pháp:
        val branchRate = branch.getEffectiveCultivationRate(epoch)
        if (branch == EastBranch.IMMORTAL_QI && epoch == EpochType.QI_DROUGHT) {
            // Tiên Đạo trong Mạt Pháp bị giảm mạnh xác suất đột phá nếu không dùng Thiên Đạo
            if (grade != EastBreakthroughGrade.HEAVEN_DAO) {
                effectiveRate *= 0.60f
            }
        } else if (branch == EastBranch.MARTIAL_BODY && epoch == EpochType.QI_DROUGHT) {
            // Võ Đạo trong Mạt Pháp được kích hoạt tiềm năng thể phách (+10% tỷ lệ)
            effectiveRate = (effectiveRate * 1.10f).coerceAtMost(1.0f)
        }

        // Tác động từ tư chất căn cốt và tâm ma
        val aptitudeBonus = (stats.rootBone - 10) * 0.01f
        val demonPenalty = stats.innerDemon * 0.002f
        val finalRate = (effectiveRate + aptitudeBonus - demonPenalty).coerceIn(0.05f, 1.0f)

        val roll = random.nextFloat()
        val isSuccess = roll < finalRate

        return if (isSuccess) {
            val log = when (grade) {
                EastBreakthroughGrade.HEAVEN_DAO ->
                    "Hấp thu trọn vẹn Lục Cực Thiên Linh Khí, thiên hoa loạn trụy, địa dũng kim liên! Đột phá THIÊN ĐẠO thành công tiến nhập ${targetRealm.realmName}! Khí hải mở rộng 250%, tuổi thọ tăng ${grade.lifespanBonusYears} năm!"
                EastBreakthroughGrade.EARTH_DAO ->
                    "Địa mạch ngũ hành chân khí hội tụ đan điền, đúc thành đạo cơ vững chãi! Đột phá ĐỊA ĐẠO thành công tiến nhập ${targetRealm.realmName}! Tuổi thọ tăng ${grade.lifespanBonusYears} năm."
                EastBreakthroughGrade.MORTAL_DAO ->
                    "Nhờ đan dược phàm phẩm xung phá quan ải, chân nguyên bất ổn nhưng may mắn vượt qua! Đột phá NHÂN ĐẠO thành công tiến nhập ${targetRealm.realmName}."
            }

            EastBreakthroughResult(
                grade = grade,
                isSuccess = true,
                statMultiplier = grade.statMultiplier,
                lifespanDeltaYears = grade.lifespanBonusYears,
                injuryDelta = 0,
                unlockedTalent = grade.unlockedTalent,
                narrativeLog = log
            )
        } else {
            // Thất bại
            val lifespanLoss = if (hasPillProtection) grade.failureLifespanLoss / 2 else grade.failureLifespanLoss
            val injury = if (hasPillProtection) grade.failureInjuryLevel / 2 else grade.failureInjuryLevel
            val log = "Khí tức nghịch chuyển, xung kích thất bại! Kinh mạch tổn hại $injury%, thọ nguyên hao tổn $lifespanLoss năm!"

            EastBreakthroughResult(
                grade = grade,
                isSuccess = false,
                statMultiplier = 1.0,
                lifespanDeltaYears = -lifespanLoss,
                injuryDelta = injury,
                unlockedTalent = null,
                narrativeLog = log
            )
        }
    }
}
