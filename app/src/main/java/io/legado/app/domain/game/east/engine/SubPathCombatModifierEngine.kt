package io.legado.app.domain.game.east.engine

import androidx.compose.runtime.Stable
import io.legado.app.domain.game.east.model.CultivationSubPath
import io.legado.app.domain.game.east.model.SubPathCategory
import io.legado.app.domain.game.core.model.CharacterUi

/**
 * Động Cơ Tính Toán Hệ Số Chiến Thuật Chi Nhánh (Sub-Path Combat Modifier Engine).
 *
 * Tính toán sát thương cộng thêm, tỷ lệ bạo kích, xuyên giáp và hiệu ứng đặc thù
 * khi nhân vật kết hợp các Chi Nhánh Chuyên Tu:
 * - Binh Tu: Kiếm (xuyên giáp bạo kích), Đao (trảm sát hút máu), Thương (xuyên thấu liên kích)...
 * - Nhã Tu: Cầm (trị liệu sóng âm), Thư/Họa (phong ấn áp chế Hạo Nhiên)...
 * - Bách Nghệ: Ngự Thi (thi khôi đỡ đòn), Phù Tu (thuấn phát bùa chú)...
 * - Linh Căn: Hỏa (thiêu đốt), Lôi (tê liệt diệt tà), Thủy (hồi phục), Phong (thân pháp né)...
 */
@Stable
data class CombatModifierResult(
    val damageMultiplier: Float = 1.0f,
    val bonusCritChance: Float = 0f,
    val bonusPenetrationPercent: Float = 0f,
    val bonusDodgePercent: Float = 0f,
    val lifestealPercent: Float = 0f,
    val specialTriggerEffects: List<String> = emptyList()
)

object SubPathCombatModifierEngine {

    /**
     * Tính toán tổng hệ số chiến thuật từ các chi nhánh và công pháp nhân vật đang nắm giữ
     */
    fun calculateModifiers(character: CharacterUi, activeSubPath: CultivationSubPath?): CombatModifierResult {
        if (activeSubPath == null) return CombatModifierResult()

        var mult = 1.0f
        var crit = 0f
        var pene = 0f
        var dodge = 0f
        var lifesteal = 0f
        val effects = mutableListOf<String>()

        when (activeSubPath) {
            CultivationSubPath.SWORD -> {
                mult += 0.30f
                crit += 15.0f
                pene += 25.0f
                effects.add("【Vạn Kiếm Quy Tông】Xuất kiếm kích hoạt kiếm khí tung hoành, xuyên thấu giáp trụ kẻ thù.")
            }
            CultivationSubPath.SABER -> {
                mult += 0.25f
                lifesteal += 12.0f
                effects.add("【Huyết Nguyệt Trảm Sát】Đao phong cuồng bạo, hút 12% sinh lực đối phương bổ dưỡng nhục thân.")
            }
            CultivationSubPath.SPEAR -> {
                mult += 0.20f
                pene += 20.0f
                effects.add("【Như Long Xuất Hải】Thương mang sắc bén, điểm phá sơ hở phòng ngự.")
            }
            CultivationSubPath.BOW -> {
                mult += 0.35f
                crit += 20.0f
                effects.add("【Xạ Nhật Thần Tiễn】Tầm bắn bao quát toàn chiến trường, bạo kích tuyệt đối.")
            }
            CultivationSubPath.STAFF -> {
                mult += 0.20f
                effects.add("【Định Hải Thần Côn】Uy lực nặng vạn cân, có xác suất gây choáng kẻ thù trong 1 lượt.")
            }
            CultivationSubPath.UNARMED_FIST -> {
                mult += 0.30f
                pene += 15.0f
                effects.add("【Khai Sơn Toái Ngọc】Quyền kình áp súc phát nổ nội tạng, bỏ qua phòng ngự giáp ngoài.")
            }
            CultivationSubPath.ZITHER -> {
                mult += 0.15f
                effects.add("【Thiên Lại Phạn Âm】Sóng âm định thần, vừa gây sát thương vừa hồi phục khí huyết cho bản thân.")
            }
            CultivationSubPath.CALLIGRAPHY, CultivationSubPath.PAINTING -> {
                mult += 0.25f
                effects.add("【Hạo Nhiên Mặc Trận】Hạ bút định càn khôn, áp chế 30% sức mạnh của tà tu ma đạo.")
            }
            CultivationSubPath.CORPSE_REFINING -> {
                mult += 0.35f
                lifesteal += 15.0f
                effects.add("【Thi Khôi Hộ Thể】Cương thi đồng giáp lao lên đỡ 30% sát thương chí mạng thay chủ nhân.")
            }
            CultivationSubPath.TALISMAN -> {
                mult += 0.25f
                crit += 10.0f
                effects.add("【Liên Hoàn Bùa Chú】Thuấn phát linh phù phong tỏa hành động đối thủ.")
            }
            CultivationSubPath.ELEMENT_FIRE -> {
                mult += 0.25f
                effects.add("【Tam Muội Chân Hỏa】Thiêu đốt kẻ thù, khiến đối phương mất máu liên tục mỗi hiệp.")
            }
            CultivationSubPath.ELEMENT_THUNDER -> {
                mult += 0.35f
                crit += 20.0f
                effects.add("【Cửu Thiên Lôi Phạt】Sấm sét cuồng bạo làm tê liệt kinh mạch và hủy diệt quỷ mị ma đầu.")
            }
            CultivationSubPath.ELEMENT_WIND -> {
                dodge += 25.0f
                effects.add("【Ngự Phong Vô Ngân】Thân pháp hư ảo phiêu dật, tăng 25% tỷ lệ né tránh công kích.")
            }
            CultivationSubPath.ELEMENT_WATER -> {
                effects.add("【Thủy Ba Hộ Thuẫn】Chuyển hóa 15% sát thương nhận vào thành chân nguyên hồi phục.")
            }
            else -> {}
        }

        return CombatModifierResult(
            damageMultiplier = mult,
            bonusCritChance = crit,
            bonusPenetrationPercent = pene,
            bonusDodgePercent = dodge,
            lifestealPercent = lifesteal,
            specialTriggerEffects = effects
        )
    }
}
