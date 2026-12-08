package io.legado.app.domain.game.east.engine

import io.legado.app.domain.game.east.model.EastProfession
import io.legado.app.domain.game.east.model.EastProfessionType
import io.legado.app.domain.game.east.model.ProfessionRank
import java.util.Random

/**
 * Kết quả Chế tác Nghề Phụ Trợ Đông Phương
 */
data class EastCraftResult(
    val professionType: EastProfessionType,
    val isSuccess: Boolean,
    val itemName: String,
    val itemTier: Int,
    val expEarned: Long,
    val isCriticalSuccess: Boolean,
    val narrative: String
)

/**
 * Động Cơ Chế Tác 9 Nghề Phụ Trợ Đông Phương (East Crafting Engine)
 * - Luyện Đan, Luyện Khí, Trận Pháp, Phù Lục, Ngự Thú, Khôi Lỗi, Cổ Thuật, Phong Thủy, Linh Thực
 */
object EastCraftingEngine {

    /**
     * Thực hiện chế tác vật phẩm nghề nghiệp
     */
    fun craftItem(
        profession: EastProfession,
        recipeName: String,
        targetTier: Int,
        materialQualityMultiplier: Float = 1.0f,
        random: Random = Random()
    ): EastCraftResult {
        // Tỷ lệ thành công dựa trên Rank nghề và chất lượng nguyên liệu
        val baseRate = 0.50f + profession.rank.craftSuccessBonus
        val finalRate = (baseRate * materialQualityMultiplier).coerceIn(0.10f, 0.98f)

        val roll = random.nextFloat()
        val isSuccess = roll < finalRate
        val isCrit = isSuccess && (roll < finalRate * 0.20f)

        return if (isSuccess) {
            val expGain = (targetTier * 50L) * (if (isCrit) 2L else 1L)
            val qualityTitle = if (isCrit) "Cực Phẩm Biến Dị" else "Thượng Phẩm"
            val log = when (profession.type) {
                EastProfessionType.ALCHEMY ->
                    "Lô đan bốc lên hương thơm ngào ngạt, đan văn lấp lánh như ngọc! Luyện thành $qualityTitle $recipeName (Bậc $targetTier)!"
                EastProfessionType.BLACKSMITH ->
                    "Rèn búa vang rền, tôi hỏa thành công! Đúc thành $qualityTitle $recipeName (Bậc $targetTier)!"
                EastProfessionType.FORMATION ->
                    "Trận kỳ tỏa sáng, linh thạch định vị vững vàng! Bố trí hoàn tất $qualityTitle $recipeName (Bậc $targetTier)!"
                EastProfessionType.TALISMAN ->
                    "Chu sa thấm nhuần linh lực, phù văn câu thông thiên địa! Vẽ thành $qualityTitle $recipeName (Bậc $targetTier)!"
                EastProfessionType.BEAST_TAMER ->
                    "Huyết khế thành công, dị thú thuần phục cúi đầu! Thu phục $qualityTitle $recipeName (Bậc $targetTier)!"
                EastProfessionType.PUPPETEER ->
                    "Khớp xương cơ quan ăn khớp hoàn mỹ! Chế tác thành công $qualityTitle $recipeName (Bậc $targetTier)!"
                EastProfessionType.GU_MASTER ->
                    "Vạn cổ thôn phệ sinh ra cổ vương! Nuôi dưỡng thành công $qualityTitle $recipeName (Bậc $targetTier)!"
                EastProfessionType.GEOMANCY ->
                    "La bàn định vị chuẩn xác long mạch! Khai quật thành công $qualityTitle $recipeName (Bậc $targetTier)!"
                EastProfessionType.SPIRIT_FARMER ->
                    "Linh tuyền thấm đất, thần thảo sinh trưởng thần tốc! Thu hoạch $qualityTitle $recipeName (Bậc $targetTier)!"
            }

            EastCraftResult(
                professionType = profession.type,
                isSuccess = true,
                itemName = "$qualityTitle $recipeName",
                itemTier = targetTier,
                expEarned = expGain,
                isCriticalSuccess = isCrit,
                narrative = log
            )
        } else {
            val expGain = (targetTier * 10L)
            val log = "Linh lực xung đột, chế tác thất bại! Nguyên liệu bị tổn hại một phần."

            EastCraftResult(
                professionType = profession.type,
                isSuccess = false,
                itemName = "Phế Phẩm $recipeName",
                itemTier = targetTier,
                expEarned = expGain,
                isCriticalSuccess = false,
                narrative = log
            )
        }
    }
}
