package io.legado.app.domain.game.east.engine

import androidx.compose.runtime.Stable
import io.legado.app.domain.game.core.model.PowerTier
import io.legado.app.domain.game.east.model.EastBranch
import io.legado.app.domain.game.east.model.EastRealm
import io.legado.app.domain.game.core.model.CharacterUi
import kotlin.random.Random

/**
 * Động Cơ Đột Phá Bất Đối Xứng Toàn Diện 7 Đại Đạo Thống (Asymmetric Breakthrough Engine).
 *
 * Xử lý cơ chế đột phá đặc thù từ Phàm Nhân lên tới cảnh giới ĐẠO TỔ:
 * - Không đối ứng 1-1 cứng nhắc.
 * - Mỗi nhánh có tài nguyên đột phá, thử thách kiếp nạn và tỷ lệ thành công riêng biệt:
 *   1. Tiên Đạo: Tiêu hao Linh Khí + Đan Dược; Độ Lôi Kiếp Thiên Địa.
 *   2. Phật Đạo: Tiêu hao Công Đức; Độ Tâm Ma Nghiệp Chướng; không có lôi phạt nhưng yêu cầu Đạo Tâm thanh tịnh.
 *   3. Thần Đạo: Tiêu hao Tín Ngưỡng + Tín Chúng; Đột phá theo Phẩm Hàm Miếu Vũ & Thiên Đạo Sắc Phong.
 *   4. Thể Tu: Tiêu hao Khí Huyết Thao Thiết + Thú Dược; Tôi rèn Nhục Thân Thành Thánh, bất chấp mạt pháp linh khí.
 *   5. Ma Đạo: Tiêu hao Sát Khí; Nghịch chuyển thiên đạo, nguy cơ Ma Niệm Phệ Chủ.
 *   6. Nho Đạo: Tiêu hao Hạo Nhiên Chính Khí; Khảo thí văn miếu, luận đạo thiên hạ.
 *   7. Yêu Đạo: Tiêu hao Yêu Đan Tinh Hoa; Hoán huyết thuế biến, kích hoạt thần thông tổ tiên.
 */
@Stable
data class BreakthroughRequirementUi(
    val currentRealm: EastRealm,
    val nextRealm: EastRealm?,
    val branch: EastBranch,
    val resourceName: String,
    val currentResourceAmount: Long,
    val requiredResourceAmount: Long,
    val specialItemRequired: String?,
    val tribulationChallengeName: String,
    val tribulationDescription: String,
    val baseSuccessRatePercent: Int,
    val canAttempt: Boolean,
    val failureRiskDescription: String
)

@Stable
sealed interface AsymmetricBreakthroughOutcome {
    data class Success(
        val oldRealm: EastRealm,
        val newRealm: EastRealm,
        val newPowerTier: PowerTier,
        val gainedLifespanYears: Int,
        val gainedCombatPower: Long,
        val announcementText: String
    ) : AsymmetricBreakthroughOutcome

    data class FailureInjured(
        val realmRetained: EastRealm,
        val healthDamage: Long,
        val innerDemonGained: Float,
        val reasonMessage: String
    ) : AsymmetricBreakthroughOutcome

    data class FailureFatal(
        val deathOrFallText: String
    ) : AsymmetricBreakthroughOutcome
}

object AsymmetricBreakthroughEngine {

    /**
     * Tra cứu cảnh giới tiếp theo của nhánh tu luyện
     */
    fun getNextRealm(currentRealm: EastRealm, branch: EastBranch): EastRealm? {
        val realms = EastRealm.getRealmsForBranch(branch.canonical())
        val currentIndex = realms.indexOfFirst { it.realmName == currentRealm.realmName }
        return if (currentIndex >= 0 && currentIndex < realms.size - 1) {
            realms[currentIndex + 1]
        } else null
    }

    /**
     * Tính toán điều kiện và xác suất đột phá chi tiết theo từng Đạo thống
     */
    fun evaluateBreakthrough(character: CharacterUi): BreakthroughRequirementUi {
        val canonicalBranch = character.branch.canonical()
        val nextRealm = getNextRealm(character.realm, canonicalBranch)

        // Nếu đã ở đỉnh phong Đạo Tổ
        if (nextRealm == null) {
            return BreakthroughRequirementUi(
                currentRealm = character.realm,
                nextRealm = null,
                branch = canonicalBranch,
                resourceName = "Đạo Thể Viên Mãn",
                currentResourceAmount = 0L,
                requiredResourceAmount = 0L,
                specialItemRequired = null,
                tribulationChallengeName = "Vô Thượng Khởi Nguyên",
                tribulationDescription = "Đã ngự trị trên đỉnh phong của Đại Đạo, bất sinh bất diệt, vạn kiếp bất ma.",
                baseSuccessRatePercent = 100,
                canAttempt = false,
                failureRiskDescription = "Không còn kiếp nạn."
            )
        }

        val targetTier = nextRealm.powerTier
        val tierIndex = targetTier.tierIndex

        return when (canonicalBranch) {
            EastBranch.IMMORTAL_QI -> {
                val reqQi = (tierIndex * 1500L).coerceAtLeast(100L)
                val currentQi = character.currentSpiritQi.toLong()
                val pill = if (tierIndex >= 3) "Đột Phá Kim Đan Đan" else if (tierIndex >= 1) "Trúc Cơ Đan" else null
                val thunderBolts = tierIndex * 3 + 3
                val rate = (85 - tierIndex * 9 + character.aptitudeModifier()).coerceIn(5, 95)
                BreakthroughRequirementUi(
                    currentRealm = character.realm,
                    nextRealm = nextRealm,
                    branch = canonicalBranch,
                    resourceName = "Thiên Địa Linh Khí",
                    currentResourceAmount = currentQi,
                    requiredResourceAmount = reqQi,
                    specialItemRequired = pill,
                    tribulationChallengeName = "Thiên Kiếp Lôi Đình ($thunderBolts Đạo Lôi Phạt)",
                    tribulationDescription = "Thiên địa giáng lôi kiếp thanh tẩy phàm cốt, ngưng tụ tiên linh chân nguyên.",
                    baseSuccessRatePercent = rate,
                    canAttempt = currentQi >= reqQi,
                    failureRiskDescription = "Bị Lôi phạt oanh kích tổn thương kinh mạch, hao tổn 30% HP."
                )
            }
            EastBranch.BUDDHIST_MERIT -> {
                val reqMerit = (tierIndex * 800L).coerceAtLeast(150L)
                val rate = (90 - tierIndex * 7 - (character.innerDemon * 0.8f).toInt()).coerceIn(10, 95)
                BreakthroughRequirementUi(
                    currentRealm = character.realm,
                    nextRealm = nextRealm,
                    branch = canonicalBranch,
                    resourceName = "Điểm Công Đức Bồ Đề",
                    currentResourceAmount = character.meritPoints,
                    requiredResourceAmount = reqMerit,
                    specialItemRequired = if (tierIndex >= 4) "Xá Lợi Phật Cốt" else null,
                    tribulationChallengeName = "Tâm Ma Nghiệp Chướng Khảo Nghiệm",
                    tribulationDescription = "Không có sấm sét giáng thế, nhưng trăm vạn ảo ảnh ma niệm hồng trần bủa vây thức hải.",
                    baseSuccessRatePercent = rate,
                    canAttempt = character.meritPoints >= reqMerit && character.innerDemon <= 25f,
                    failureRiskDescription = "Tâm ma quấy phá, nếu thất bại sẽ tăng 15 điểm Tâm Ma và hao tổn thọ nguyên."
                )
            }
            EastBranch.DIVINE_FAITH -> {
                val reqFaith = (tierIndex * 1200L).coerceAtLeast(200L)
                val reqTemple = (tierIndex / 2).coerceAtLeast(1)
                val rate = (92 - tierIndex * 8).coerceIn(15, 98)
                BreakthroughRequirementUi(
                    currentRealm = character.realm,
                    nextRealm = nextRealm,
                    branch = canonicalBranch,
                    resourceName = "Điểm Tín Ngưỡng Hương Hỏa",
                    currentResourceAmount = character.faithPoints,
                    requiredResourceAmount = reqFaith,
                    specialItemRequired = if (tierIndex >= 3) "Thiên Đạo Phong Thần Sớ" else null,
                    tribulationChallengeName = "Vạn Dân Nguyện Lực Khảo Khắc",
                    tribulationDescription = "Gánh vác hương hỏa nguyện lực bá tánh cửu châu, thần ấn thăng cấp phẩm hàm.",
                    baseSuccessRatePercent = rate,
                    canAttempt = character.faithPoints >= reqFaith && character.templeLevel >= reqTemple,
                    failureRiskDescription = "Hương hỏa phản phệ, miếu vũ suy sụp, mất đi một phần tín chúng."
                )
            }
            EastBranch.PRIMAL_BODY -> {
                val reqBlood = (tierIndex * 1000L).coerceAtLeast(120L)
                val rate = (80 - tierIndex * 8 + (character.rootBone / 2)).coerceIn(10, 92)
                BreakthroughRequirementUi(
                    currentRealm = character.realm,
                    nextRealm = nextRealm,
                    branch = canonicalBranch,
                    resourceName = "Huyết Khí Thao Thiết",
                    currentResourceAmount = character.vitalBloodQi,
                    requiredResourceAmount = reqBlood,
                    specialItemRequired = if (tierIndex >= 2) "Thái Cổ Thú Huyết" else null,
                    tribulationChallengeName = "Vạn Cân Băng Liệt Thối Thể Kiếp",
                    tribulationDescription = "Xé rách cơ nhục hoán đổi cốt tủy, không phụ thuộc linh khí đất trời.",
                    baseSuccessRatePercent = rate,
                    canAttempt = character.vitalBloodQi >= reqBlood && character.currentStamina >= 80f,
                    failureRiskDescription = "Cân mạch đứt đoạn, nhục thân trọng thương, thể lực tụt giảm nghiêm trọng."
                )
            }
            EastBranch.DEMONIC_BLOOD -> {
                val reqSlaughter = (tierIndex * 900L).coerceAtLeast(150L)
                // Ma đạo: Tâm ma cao lại tăng tỷ lệ thành công nhưng tăng rủi ro chết người!
                val rate = (70 - tierIndex * 7 + (character.innerDemon * 0.4f).toInt()).coerceIn(15, 95)
                BreakthroughRequirementUi(
                    currentRealm = character.realm,
                    nextRealm = nextRealm,
                    branch = canonicalBranch,
                    resourceName = "Khí Sát Phạt Ma Đạo",
                    currentResourceAmount = character.slaughterQi,
                    requiredResourceAmount = reqSlaughter,
                    specialItemRequired = if (tierIndex >= 4) "Thiên Ma Tinh Huyết" else null,
                    tribulationChallengeName = "Ma Niệm Nghịch Thiên Huyết Kiếp",
                    tribulationDescription = "Nghịch chuyển kinh mạch, triệu hoán Vực Ngoại Thiên Ma rèn giũa sát tính.",
                    baseSuccessRatePercent = rate,
                    canAttempt = character.slaughterQi >= reqSlaughter,
                    failureRiskDescription = "Ma niệm phệ chủ! Rủi ro tẩu hỏa nhập ma cực cao."
                )
            }
            EastBranch.CONFUCIAN_RIGHTEOUS -> {
                val reqRighteous = (tierIndex * 750L).coerceAtLeast(100L)
                val rate = (88 - tierIndex * 8 + (character.comprehension / 2)).coerceIn(15, 95)
                BreakthroughRequirementUi(
                    currentRealm = character.realm,
                    nextRealm = nextRealm,
                    branch = canonicalBranch,
                    resourceName = "Hạo Nhiên Chính Khí",
                    currentResourceAmount = character.righteousQi,
                    requiredResourceAmount = reqRighteous,
                    specialItemRequired = if (tierIndex >= 3) "Văn Miếu Thánh Quyển" else null,
                    tribulationChallengeName = "Văn Đạo Vấn Tâm Khảo Thí",
                    tribulationDescription = "Văn chương câu thông thiên địa thánh hiền, vấn tâm vô hổ thẹn giữa cõi càn khôn.",
                    baseSuccessRatePercent = rate,
                    canAttempt = character.righteousQi >= reqRighteous && character.daoHeart >= 50,
                    failureRiskDescription = "Đạo tâm dao động, văn khí tiêu tán, gián đoạn tu luyện."
                )
            }
            EastBranch.MONSTER_BLOODLINE -> {
                val reqEssence = (tierIndex * 950L).coerceAtLeast(120L)
                val rate = (82 - tierIndex * 8).coerceIn(10, 92)
                BreakthroughRequirementUi(
                    currentRealm = character.realm,
                    nextRealm = nextRealm,
                    branch = canonicalBranch,
                    resourceName = "Yêu Đan Huyết Tinh",
                    currentResourceAmount = character.combatPower / 2,
                    requiredResourceAmount = reqEssence,
                    specialItemRequired = if (tierIndex >= 2) "Hồng Hoang Dị Chủng Chi Tủy" else null,
                    tribulationChallengeName = "Hoán Huyết Hóa Hình Kiếp",
                    tribulationDescription = "Lột xác huyết mạch, bộc phát bản năng thái cổ chấn nhiếp hồng hoang.",
                    baseSuccessRatePercent = rate,
                    canAttempt = (character.combatPower / 2) >= reqEssence,
                    failureRiskDescription = "Huyết mạch bài xích phản phệ, rơi vào trạng thái ngủ say trọng thương."
                )
            }
            else -> {
                BreakthroughRequirementUi(
                    currentRealm = character.realm,
                    nextRealm = null,
                    branch = canonicalBranch,
                    resourceName = "Thể Lực Phàm Thai",
                    currentResourceAmount = 100L,
                    requiredResourceAmount = 0L,
                    specialItemRequired = null,
                    tribulationChallengeName = "Chưa Nhập Đạo",
                    tribulationDescription = "Phàm nhân cần bái nhập môn phái hoặc tìm kiếm cơ duyên nhập đạo.",
                    baseSuccessRatePercent = 0,
                    canAttempt = false,
                    failureRiskDescription = "Chưa có công pháp dẫn dắt."
                )
            }
        }
    }

    /**
     * Thực thi nỗ lực đột phá bất đối xứng
     */
    fun attemptBreakthrough(character: CharacterUi, randSeed: Long = System.currentTimeMillis()): AsymmetricBreakthroughOutcome {
        val eval = evaluateBreakthrough(character)
        val nextRealm = eval.nextRealm ?: return AsymmetricBreakthroughOutcome.FailureInjured(
            realmRetained = character.realm,
            healthDamage = 0L,
            innerDemonGained = 0f,
            reasonMessage = "Đã ở đỉnh phong Đạo Tổ, không thể đột phá thêm!"
        )

        val rand = Random(randSeed)
        val roll = rand.nextInt(100)

        // Nếu thành công
        if (roll < eval.baseSuccessRatePercent) {
            val gainedYears = (nextRealm.baseLifespan - character.realm.baseLifespan).coerceAtLeast(20)
            val gainedCp = ((nextRealm.powerTier.statMultiplier - character.realm.powerTier.statMultiplier) * 450L).toLong().coerceAtLeast(150L)
            val announce = when (character.branch.canonical()) {
                EastBranch.IMMORTAL_QI -> "Thiên kiếp lôi đình tan biến! Đạo hữu thuận lợi phá cảnh 【${nextRealm.realmName}】, tiên khí quán đỉnh, thọ nguyên tăng thêm $gainedYears năm!"
                EastBranch.BUDDHIST_MERIT -> "Vạn đóa sen vàng nở rộ! Đạo hữu thấu triệt thiền cơ, chứng đắc quả vị 【${nextRealm.realmName}】, Phật quang chiếu rọi!"
                EastBranch.DIVINE_FAITH -> "Thiên đạo ban sắc phong! Vạn dân phủ phục dâng hương, Đạo hữu đăng cơ thần vị 【${nextRealm.realmName}】!"
                EastBranch.PRIMAL_BODY -> "Khí huyết ngưng tụ thành Chân Long! Nhục thân phá toái hư không, tiến vào cảnh giới 【${nextRealm.realmName}】!"
                EastBranch.DEMONIC_BLOOD -> "Huyết hải sôi trào vạn dặm! Đạo hữu đồ lục thiên ma, ngưng kết ma tôn chi khu, thành tựu 【${nextRealm.realmName}】!"
                EastBranch.CONFUCIAN_RIGHTEOUS -> "Hạo Nhiên Chính Khí quán triệt trời mây! Đạo hữu hạ bút định càn khôn, đăng lâm cảnh giới 【${nextRealm.realmName}】!"
                EastBranch.MONSTER_BLOODLINE -> "Gầm thét rung chuyển cửu châu! Huyết mạch thái cổ thức tỉnh hoàn toàn, thuế biến thành công 【${nextRealm.realmName}】!"
                else -> "Đột phá thành công cảnh giới mới!"
            }

            return AsymmetricBreakthroughOutcome.Success(
                oldRealm = character.realm,
                newRealm = nextRealm,
                newPowerTier = nextRealm.powerTier,
                gainedLifespanYears = gainedYears,
                gainedCombatPower = gainedCp,
                announcementText = announce
            )
        }

        // Nếu thất bại
        val isFatal = roll > 96 && character.realm.powerTier.tierIndex >= PowerTier.TIER_5_APEX_MORTAL.tierIndex
        if (isFatal) {
            return AsymmetricBreakthroughOutcome.FailureFatal(
                deathOrFallText = "Đại kiếp giáng lâm quá đỗi hung hiểm! Chân thân bị thiên đạo lôi kiếp/ma niệm đánh tan nát, vạn kiếp bất phục!"
            )
        }

        val hpDamage = (character.maxHp * 0.25f).toLong().coerceAtLeast(100L)
        val demonGain = if (character.branch.canonical() == EastBranch.DEMONIC_BLOOD) 12f else 5f
        return AsymmetricBreakthroughOutcome.FailureInjured(
            realmRetained = character.realm,
            healthDamage = hpDamage,
            innerDemonGained = demonGain,
            reasonMessage = "Đột phá thất bại do ${eval.tribulationChallengeName}! Chân khí nghịch chuyển tổn thương $hpDamage HP và sinh ra $demonGain điểm Tâm Ma."
        )
    }

    private fun CharacterUi.aptitudeModifier(): Int = (rootBone + comprehension) / 4
}
