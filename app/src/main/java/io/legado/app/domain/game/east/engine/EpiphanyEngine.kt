package io.legado.app.domain.game.east.engine

import androidx.compose.runtime.Stable
import io.legado.app.domain.game.east.model.KungfuDefinition
import io.legado.app.domain.game.east.model.KungfuSystemCatalog
import io.legado.app.domain.game.core.model.CharacterUi
import io.legado.app.domain.game.core.model.CultivatedKungfuUi
import kotlin.random.Random

/**
 * Động Cơ Đốn Ngộ Kỳ Duyên (Epiphany Engine).
 *
 * Cho phép nhân vật lĩnh hội thần thông, bí pháp hoặc bừng tỉnh cảnh giới thông qua
 * ngộ tính bản thân khi du ngoạn, đả tọa, ngắm cảnh hoặc gặp gỡ nhân duyên:
 * - Không cần mua sách cứng nhắc.
 * - Chỉ số Ngộ Tính (Comprehension) quyết định trực tiếp tỷ lệ và phẩm cấp đốn ngộ.
 */
@Stable
sealed interface EpiphanyResult {
    data class NewKungfuLearned(
        val kungfu: CultivatedKungfuUi,
        val flavorText: String,
        val bonusExp: Long
    ) : EpiphanyResult

    data class CultivationInsight(
        val gainedExp: Long,
        val innerDemonCleared: Float,
        val insightText: String
    ) : EpiphanyResult

    data object NoEpiphany : EpiphanyResult
}

object EpiphanyEngine {

    /**
     * Thử kích hoạt đốn ngộ dựa trên hành động và chỉ số Ngộ tính
     */
    fun rollEpiphany(
        character: CharacterUi,
        activityContext: String = "Du Ngoạn Thiên Hạ",
        randSeed: Long = System.currentTimeMillis()
    ): EpiphanyResult {
        val rand = Random(randSeed)
        val comprehension = character.comprehension

        // Tỷ lệ cơ bản tính theo Ngộ tính: 20 ngộ tính = 10%, 40 ngộ tính = 20%, 60 ngộ tính = 30%
        val baseChance = (comprehension * 0.5f).coerceIn(5f, 45f)
        val roll = rand.nextFloat() * 100f

        if (roll > baseChance) {
            return EpiphanyResult.NoEpiphany
        }

        val canonical = character.branch.canonical()
        val allBranchKungfu = KungfuSystemCatalog.getAllKungfu().filter { it.branch == canonical }
        val unlearned = allBranchKungfu.filter { kf -> character.kungfuList.none { it.id == kf.id } }

        // 35% khả năng đốn ngộ bí kíp mới nếu còn bí kíp chưa học
        if (rand.nextFloat() < 0.35f && unlearned.isNotEmpty()) {
            val chosen = unlearned[rand.nextInt(unlearned.size)]
            val flavor = when (activityContext) {
                "Tửu Quán" -> "Trong cơn say chếnh choáng tại Tiên Nhân Tửu Quán, nhìn bọt rượu tan biến, Đạo hữu chợt thấu triệt ảo diệu của 【${chosen.name}】!"
                "Linh Điền" -> "Nhìn rễ linh thảo sinh sôi nảy nở bên linh tuyền, Đạo hữu cảm ngộ được quy luật sinh diệt, tự sáng tạo ra 【${chosen.name}】!"
                "Đả Tọa" -> "Một đêm thiền định tĩnh mịch dưới ánh trăng, linh quang lóe sáng trong thức hải, ngộ ra thần thông 【${chosen.name}】!"
                else -> "Du ngoạn giữa non xanh nước biếc, nhìn mây trôi nước chảy, Đạo hữu bỗng nhiên đốn ngộ bí pháp 【${chosen.name}】!"
            }
            return EpiphanyResult.NewKungfuLearned(
                kungfu = chosen.toUi(),
                flavorText = flavor,
                bonusExp = 500L + comprehension * 20L
            )
        }

        // Trường hợp còn lại: Đại đốn ngộ tăng tu vi và tẩy sạch tâm ma
        val expGain = (800L + comprehension * 35L + rand.nextInt(500))
        val demonClear = (10f + (comprehension / 5)).coerceAtMost(30f)
        val insightMsg = "Đạo hữu tâm thần thanh tịnh, thấu triệt một tầng đạo lý càn khôn! Tu vi tăng vọt +$expGain EXP và thanh lọc ${demonClear.toInt()} điểm Tâm Ma."

        return EpiphanyResult.CultivationInsight(
            gainedExp = expGain,
            innerDemonCleared = demonClear,
            insightText = insightMsg
        )
    }
}
