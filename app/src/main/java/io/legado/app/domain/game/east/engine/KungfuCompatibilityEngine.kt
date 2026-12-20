package io.legado.app.domain.game.east.engine

import androidx.compose.runtime.Stable
import io.legado.app.domain.game.east.model.CultivationSubPath
import io.legado.app.domain.game.east.model.EastBranch
import io.legado.app.domain.game.core.model.CharacterUi
import io.legado.app.domain.game.core.model.CultivatedKungfuUi

/**
 * Động Cơ Thẩm Định Tính Tương Thích & Khóa Cứng Đạo Thống (Kungfu Compatibility Engine).
 *
 * Quy tắc:
 * 1. Khóa cứng đạo thống:
 *    - Ngự Thi (CORPSE_REFINING) CHỈ CÓ Ma Đạo mới được tu luyện!
 *    - Thư Tu / Họa Tu ưu tiên Nho Đạo.
 * 2. Phản phệ Đạo tâm (Karmic Backlash):
 *    - Nếu đệ tử Tiên Đạo hoặc Phật Đạo cố tình học công pháp độc chiếm của Ma Đạo mà KHÔNG CÓ công pháp Song Tu bảo hộ,
 *      sẽ bị Chân Khí Phản Phệ: Đạo Tâm giảm mạnh, Tâm Ma bùng phát, có nguy cơ nổ xác tẩu hỏa!
 * 3. Miễn nhiễm phản phệ khi có Đạo Điển Song Tu Xuyên Đạo Thống (ví dụ: "Nhất Niệm Ma Phật", "Hỗn Nguyên Đạo Điển").
 */
@Stable
data class CompatibilityCheckResult(
    val isCompatible: Boolean,
    val isCrossDaoException: Boolean = false,
    val warningMessage: String? = null,
    val backlashInnerDemonIncrease: Float = 0f,
    val backlashDaoHeartLoss: Int = 0
)

object KungfuCompatibilityEngine {

    // Danh sách các công pháp song tu giải trừ giới hạn đạo thống
    private val CROSS_DAO_SCRIPTURE_IDS = setOf(
        "kf_nhat_niem_ma_phat",       // Phật - Ma Song Tu
        "kf_hon_nguyen_dao_dien",      // Tiên - Thể Song Tu
        "kf_hao_nhien_kiem_thi",      // Tiên - Nho Song Tu
        "kf_bat_cuu_huyen_cong",      // Tiên - Yêu Song Tu
        "kf_huong_hoa_kim_cuong",     // Thần - Phật Song Tu
        "kf_thai_so_hon_don_kinh"      // Đại Đạo Tối Cao - Vạn Đạo Quy Nhất
    )

    /**
     * Kiểm tra xem nhân vật có mang công pháp Song Tu xuyên đạo thống không
     */
    fun hasCrossDaoScripture(character: CharacterUi): Boolean {
        return character.kungfuList.any { it.id in CROSS_DAO_SCRIPTURE_IDS }
    }

    /**
     * Thẩm định khi nhân vật học một Chi Nhánh Chuyên Tu
     */
    fun checkSubPathCompatibility(character: CharacterUi, subPath: CultivationSubPath): CompatibilityCheckResult {
        val exclusive = subPath.exclusiveBranch ?: return CompatibilityCheckResult(isCompatible = true)
        val charBranch = character.branch.canonical()

        // Nếu trùng đạo thống độc quyền -> Hoàn toàn tương thích
        if (charBranch == exclusive) {
            return CompatibilityCheckResult(isCompatible = true)
        }

        // Nếu có Đạo Điển Song Tu giải trừ phong ấn
        if (hasCrossDaoScripture(character)) {
            return CompatibilityCheckResult(
                isCompatible = true,
                isCrossDaoException = true,
                warningMessage = "Nhờ tu luyện Đạo Điển Song Tu, Đạo hữu đã dung hợp thành công chi nhánh đặc thù [${subPath.displayName}] mà không bị phản phệ!"
            )
        }

        // Trường hợp vi phạm khóa cứng -> Phản phệ nghiêm trọng!
        return CompatibilityCheckResult(
            isCompatible = false,
            warningMessage = "CẢNH BÁO: Chi nhánh [${subPath.displayName}] độc quyền của ${exclusive.displayName}! Tu vi của Đạo hữu thuộc ${charBranch.displayName}, nếu cưỡng ép tu luyện sẽ bị Đạo Tâm Phản Phệ cực kỳ nguy hiểm!",
            backlashInnerDemonIncrease = 40f,
            backlashDaoHeartLoss = 25
        )
    }

    /**
     * Thẩm định khi nhân vật học một Công Pháp cụ thể
     */
    fun checkKungfuCompatibility(character: CharacterUi, kungfu: CultivatedKungfuUi): CompatibilityCheckResult {
        val isDemonicKungfu = kungfu.id.contains("demon") || kungfu.id.contains("ma_") || kungfu.description.contains("Ma Đạo") || kungfu.description.contains("Huyết Sát")
        val isCorpseKungfu = kungfu.id.contains("corpse") || kungfu.id.contains("ngu_thi") || kungfu.name.contains("Ngự Thi")

        val charBranch = character.branch.canonical()

        // Công pháp Ngự Thi hoặc Ma Đạo tột bực
        if (isCorpseKungfu || (isDemonicKungfu && charBranch == EastBranch.BUDDHIST_MERIT)) {
            if (charBranch != EastBranch.DEMONIC_BLOOD) {
                if (hasCrossDaoScripture(character)) {
                    return CompatibilityCheckResult(
                        isCompatible = true,
                        isCrossDaoException = true,
                        warningMessage = "Đạo Điển Song Tu đã che chở thức hải, chuyển hóa tà khí thành đạo lực."
                    )
                }
                return CompatibilityCheckResult(
                    isCompatible = false,
                    warningMessage = "Kinh mạch xung đột kịch liệt! Phật Đạo / Tiên gia tu luyện tà thuật Ngự Thi sẽ dẫn khởi thiên lôi tru diệt và đọa lạc ma đạo!",
                    backlashInnerDemonIncrease = 50f,
                    backlashDaoHeartLoss = 30
                )
            }
        }

        return CompatibilityCheckResult(isCompatible = true)
    }
}
