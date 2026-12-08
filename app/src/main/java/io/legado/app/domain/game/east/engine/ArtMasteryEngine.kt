package io.legado.app.domain.game.east.engine

import androidx.compose.runtime.Stable
import io.legado.app.domain.game.east.model.CultivationSubPath
import io.legado.app.domain.game.east.model.SubPathCategory

/**
 * Động Cơ Tính Cảnh Giới Tinh Thông Chi Nhánh (Art Mastery Engine).
 *
 * 7 Bậc Tinh Thông Chi Nhánh:
 * SƠ KHỞI -> NHẬP MÔN -> TIỂU THÀNH -> ĐẠI THÀNH -> VIÊN MÃN -> HÓA CẢNH -> ĐẠO CẢNH
 */
@Stable
enum class MasteryLevel(
    val levelIndex: Int,
    val title: String,
    val requiredProficiency: Long,
    val combatMultiplier: Float,
    val critBonusPercent: Float,
    val penetrationPercent: Float
) {
    NOVICE(1, "Sơ Khởi", 0L, 1.0f, 0f, 0f),
    APPRENTICE(2, "Nhập Môn", 100L, 1.15f, 3.0f, 5.0f),
    ADEPT(3, "Tiểu Thành", 500L, 1.35f, 6.0f, 10.0f),
    MASTER(4, "Đại Thành", 2_000L, 1.65f, 12.0f, 18.0f),
    GRANDMASTER(5, "Viên Mãn", 8_000L, 2.10f, 20.0f, 28.0f),
    TRANSCENDENT(6, "Hóa Cảnh", 30_000L, 2.80f, 30.0f, 40.0f),
    DAO_ORIGIN(7, "Đạo Cảnh (Vô Thượng)", 100_000L, 4.00f, 50.0f, 60.0f);

    companion object {
        fun fromProficiency(exp: Long): MasteryLevel {
            return entries.lastOrNull { exp >= it.requiredProficiency } ?: NOVICE
        }
    }
}

@Stable
data class SubPathMasteryReport(
    val subPath: CultivationSubPath,
    val proficiency: Long,
    val currentLevel: MasteryLevel,
    val nextLevel: MasteryLevel?,
    val progressPercent: Float,
    val description: String
)

object ArtMasteryEngine {

    /**
     * Tạo báo cáo chi tiết về mức độ tinh thông của một chi nhánh chuyên tu
     */
    fun evaluateMastery(subPath: CultivationSubPath, currentExp: Long): SubPathMasteryReport {
        val currentLevel = MasteryLevel.fromProficiency(currentExp)
        val nextLevel = MasteryLevel.entries.getOrNull(currentLevel.ordinal + 1)

        val progress = if (nextLevel != null) {
            val span = (nextLevel.requiredProficiency - currentLevel.requiredProficiency).toFloat()
            val gained = (currentExp - currentLevel.requiredProficiency).toFloat()
            (gained / span).coerceIn(0f, 1f)
        } else 1.0f

        val desc = when (subPath.category) {
            SubPathCategory.MARTIAL_WEAPON -> "Binh khí nhập thần, xuất chiêu tăng ${((currentLevel.combatMultiplier - 1f) * 100).toInt()}% uy lực, +${currentLevel.critBonusPercent}% bạo kích."
            SubPathCategory.SCHOLAR_ARTS -> "Tứ nghệ thông huyền, định thần chỉ ma, tăng ${((currentLevel.combatMultiplier - 1f) * 100).toInt()}% thần thức."
            SubPathCategory.CRAFT_PROFESSION -> "Bách nghệ tinh thông, tăng phẩm cấp thành phẩm và giảm tiêu hao nguyên liệu."
            SubPathCategory.ELEMENTAL_SPIRIT -> "Nguyên tố cộng hưởng thiên địa, uy lực pháp thuật tăng vọt."
        }

        return SubPathMasteryReport(
            subPath = subPath,
            proficiency = currentExp,
            currentLevel = currentLevel,
            nextLevel = nextLevel,
            progressPercent = progress,
            description = desc
        )
    }
}
