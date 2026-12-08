package io.legado.app.domain.game.east.engine

import io.legado.app.domain.game.east.model.SixRealms
import java.util.Random

/**
 * Phán định Cõi Luân Hồi dựa trên Công Đức vs Nghiệp Lực
 */
object KarmaJudgmentEngine {

    fun judgeNextRealm(
        merit: Long,
        karmaDebt: Long,
        random: Random = Random()
    ): SixRealms {
        val balance = merit - karmaDebt

        return when {
            // Đại công đức (≥ 300) -> Thiên Nhân Đạo
            balance >= 300 -> SixRealms.DEVA

            // Đại tội ác (≤ -300) -> Địa Ngục Đạo
            balance <= -300 -> SixRealms.NARAKA

            // Tham lam, bủn xỉn (-299 .. -100) -> Ngạ Quỷ Đạo
            balance in -299L..-100L -> SixRealms.PRETA

            // Sát nghiệp nhưng có đạo tâm (nghiệp sát cao nhưng công đức cũng cao, hoặc do gieo xúc xắc)
            balance in -99L..-1L -> {
                val roll = random.nextFloat()
                if (roll < 0.40f) SixRealms.ASURA
                else SixRealms.ANIMAL_PLANT
            }

            // Công đức trung hòa (0 .. 299)
            else -> {
                val roll = random.nextFloat()
                when {
                    roll < 0.70f -> SixRealms.HUMAN // 70% vào Nhân Đạo
                    roll < 0.85f -> SixRealms.DEVA  // 15% may mắn phúc báo vào Thiên Nhân
                    else -> SixRealms.ANIMAL_PLANT  // 15% vào Súc Sinh Đạo
                }
            }
        }
    }
}
