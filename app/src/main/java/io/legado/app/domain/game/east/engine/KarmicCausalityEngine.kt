package io.legado.app.domain.game.east.engine

import androidx.compose.runtime.Stable
import io.legado.app.domain.game.core.model.CharacterUi
import kotlin.random.Random

/**
 * Động Cơ Tính Toán Chuỗi Nhân Quả & Nghiệp Duyên (Karmic Causality Engine).
 *
 * Quy luật:
 * 1. Thiện Duyên (Good Karma): Cứu độ lê dân, hoàn thành sớ nguyện, bảo vệ tông môn -> Tích tụ Công Đức (Merit).
 *    -> Kích hoạt kỳ ngộ: Cao nhân tương trợ, linh thú hiến châu, động phủ thượng cổ hiện thế.
 * 2. Ác Nghiệp (Karmic Debt): Sát phạt vô cớ, cướp đoạt pháp bảo, nuôi dưỡng huyết ma -> Tích tụ Nghiệp Chướng (Karma Debt).
 *    -> Kích hoạt kiếp nạn: Huyết Thù Lệnh truy nã, Lôi kiếp uy lực x2, Ma niệm phệ chủ tẩu hỏa nhập ma.
 */
@Stable
data class KarmicEventOutcome(
    val eventTitle: String,
    val description: String,
    val meritChange: Long = 0L,
    val karmaDebtChange: Long = 0L,
    val innerDemonChange: Float = 0f,
    val rewardItem: String? = null,
    val isRetribution: Boolean = false
)

object KarmicCausalityEngine {

    /**
     * Kiểm tra và kích hoạt sự kiện nhân quả định kỳ theo tháng
     */
    fun checkKarmicRipple(character: CharacterUi, randSeed: Long = System.currentTimeMillis()): KarmicEventOutcome? {
        val rand = Random(randSeed)
        val roll = rand.nextInt(100)

        // 1. Ác nghiệp bộc phát nếu Nghiệp chướng quá cao (KarmaDebt >= 200)
        if (character.karmaDebt >= 200L && roll < 40) {
            val debtClear = (character.karmaDebt * 0.3f).toLong()
            return KarmicEventOutcome(
                eventTitle = "【Nhân Quả Báo Ứng】Cừu Gia Tầm Thù",
                description = "Oan hồn vất vưởng và cừu gia ngày trước lần theo nghiệp chướng tìm tới báo thù! Đạo hữu bị tập kích kinh mạch chấn động, tiêu hao $debtClear điểm oan nghiệp.",
                karmaDebtChange = -debtClear,
                innerDemonChange = 15f,
                isRetribution = true
            )
        }

        // 2. Thiện duyên giáng lâm nếu Công đức thâm hậu (Merit >= 300)
        if (character.meritPoints >= 300L && roll < 45) {
            val rewards = listOf("Cửu Chuyển Hoàn Hồn Đan", "Thiên Niên Băng Tinh Thảo", "Thượng Cổ Bát Quái Trận Bàn")
            val chosenReward = rewards[rand.nextInt(rewards.size)]
            return KarmicEventOutcome(
                eventTitle = "【Thiện Duyên Phúc Báo】Linh Thú Báo Ân",
                description = "Nhờ công đức tích lũy sâu dày, một con Linh Hồ thượng cổ từng được Đạo hữu phóng sinh đã tìm đến, dâng tặng dị bảo [$chosenReward] rồi phiêu dật rời đi.",
                meritChange = -50L,
                innerDemonChange = -10f,
                rewardItem = chosenReward,
                isRetribution = false
            )
        }

        return null
    }

    /**
     * Ghi nhận hành động tạo nghiệp hoặc tạo phước
     */
    fun recordAction(
        actionType: String,
        targetName: String,
        isRighteous: Boolean
    ): Pair<Long, Long> {
        return if (isRighteous) {
            Pair(35L, 0L) // +35 Merit, 0 Karma Debt
        } else {
            Pair(0L, 50L) // 0 Merit, +50 Karma Debt
        }
    }
}
