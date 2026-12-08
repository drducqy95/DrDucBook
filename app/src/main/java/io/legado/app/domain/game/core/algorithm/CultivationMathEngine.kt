package io.legado.app.domain.game.core.algorithm

import io.legado.app.domain.game.core.model.*
import java.util.Random
import kotlin.math.pow

/**
 * Thuật Toán Lõi 4: Toán Học Tu Luyện, Xác Suất Vượt Ải & Thọ Nguyên
 * - Hàm thọ nguyên cấp số mũ (Tier 0..8): Phàm nhân 80 tuổi -> Tiên nhân 50.000 tuổi -> Đại La vô lượng kiếp
 * - Xác suất đột phá: P_success = Clamp(P_base + w_a*Aptitude + w_p*Pill - w_m*Demon - w_i*Injury, 0.05, 0.95)
 * - 3 Kết quả đột phá: Đại Thành, Tiểu Thành, Thất Bại (ám thương / trừ thọ nguyên)
 * - Đại Kiếp Phi Thăng (Ascension Tribulation): Cửu Trọng Lôi Kiếp thoát ly phàm giới
 * - Công thức tăng trưởng chỉ số chiến lực ~ 2.2x - 2.5x mỗi đại cảnh giới
 */
object CultivationMathEngine {

    /**
     * Xác định Thọ Nguyên tối đa chuẩn hóa theo PowerTier
     */
    fun calculateMaxLifespan(tier: PowerTier, rootBoneBonus: Int = 0): Int {
        if (tier == PowerTier.TIER_8_COSMIC_HEGEMON || tier == PowerTier.TIER_8A_SAGE || tier == PowerTier.TIER_8B_DAO_ANCESTOR) return Int.MAX_VALUE
        val base = tier.baseLifespan
        val bonus = (rootBoneBonus * 2).coerceAtLeast(0)
        return (base + bonus).coerceAtMost(Int.MAX_VALUE)
    }

    /**
     * Tính toán xác suất đột phá cảnh giới chuẩn xác
     */
    fun calculateBreakthroughProbability(
        currentTier: PowerTier,
        subLevel: Int,
        aptitude: Int,       // [1..30]
        pillGrade: Int = 0,  // Phẩm cấp đan dược/hỗ trợ [0..3]
        daoHeart: Int = 50,  // [0..100]
        innerDemon: Int = 0, // [0..100]
        injuryLevel: Int = 0,// [0..100]
        epochModifier: Float = 1.0f // Hệ số linh khí kỷ nguyên (ví dụ Mạt Pháp = 0.3f)
    ): Float {
        // P_base theo từng cảnh giới
        val baseP = when (currentTier) {
            PowerTier.TIER_0_MORTAL -> 0.85f
            PowerTier.TIER_1_SUPERHUMAN_NOVICE -> 0.65f
            PowerTier.TIER_2_TRANSCENDENT_MASTER -> 0.50f
            PowerTier.TIER_3_GRANDMASTER -> 0.35f
            PowerTier.TIER_4_DOMAIN_SOVEREIGN -> 0.20f
            PowerTier.TIER_5_APEX_MORTAL -> 0.10f // Đại kiếp phi thăng lên Tiên Nhân
            PowerTier.TIER_6_ASCENDED_IMMORTAL -> 0.06f
            PowerTier.TIER_7_GOLDEN_IMMORTAL -> 0.02f
            PowerTier.TIER_8_COSMIC_HEGEMON -> 0.005f
            PowerTier.TIER_8A_SAGE -> 0.001f
            PowerTier.TIER_8B_DAO_ANCESTOR -> 0.00f
        }

        // Tác động từ tiểu cảnh giới (subLevel 4 lên cấp tiếp theo khó hơn)
        val subLevelPenalty = if (subLevel >= 4) 0.05f else 0.0f

        val wa = 0.012f // Trọng số căn cốt/tư chất
        val wp = 0.08f  // Trọng số đan dược
        val wd = 0.0015f // Trọng số đạo tâm
        val wm = 0.0025f // Trọng số tâm ma
        val wi = 0.004f  // Trọng số ám thương

        val rawP = (baseP - subLevelPenalty +
                aptitude * wa +
                pillGrade * wp +
                daoHeart * wd -
                innerDemon * wm -
                injuryLevel * wi) * epochModifier

        return rawP.coerceIn(0.05f, 0.95f)
    }

    /**
     * Thực thi tính toán đột phá cảnh giới
     */
    fun attemptBreakthrough(
        currentTier: PowerTier,
        currentSubLevel: Int,
        stats: CultivationStats,
        pillGrade: Int = 0,
        epochModifier: Float = 1.0f,
        random: Random = Random()
    ): BreakthroughResult {
        val pSuccess = calculateBreakthroughProbability(
            currentTier = currentTier,
            subLevel = currentSubLevel,
            aptitude = stats.rootBone,
            pillGrade = pillGrade,
            daoHeart = stats.daoHeart,
            innerDemon = stats.innerDemon,
            injuryLevel = stats.injuryLevel,
            epochModifier = epochModifier
        )

        val roll = random.nextFloat()

        return if (roll < pSuccess) {
            // ĐỘT PHÁ THÀNH CÔNG
            val isGreatSuccess = roll < pSuccess * 0.40f

            val nextSubLevel: Int
            val nextTier: PowerTier
            if (currentSubLevel < 4) {
                nextSubLevel = currentSubLevel + 1
                nextTier = currentTier
            } else {
                nextSubLevel = 1
                nextTier = PowerTier.fromIndex(currentTier.tierIndex + 1)
            }

            val statMultiplier = if (isGreatSuccess) 2.5 else 1.8
            val lifespanDelta = if (nextTier != currentTier) {
                val baseDelta = (nextTier.baseLifespan - currentTier.baseLifespan).coerceAtLeast(10)
                if (isGreatSuccess) baseDelta else (baseDelta * 0.7).toInt()
            } else {
                if (isGreatSuccess) 15 else 5
            }

            val outcome = if (isGreatSuccess) BreakthroughOutcome.GREAT_SUCCESS else BreakthroughOutcome.SMALL_SUCCESS
            val msg = if (isGreatSuccess) {
                "Khí tức ngập tràn thiên địa, đan điền mở rộng, kinh mạch lấp lánh như ngọc! Đột phá ĐẠI THÀNH cảnh giới ${nextTier.title} (Tiểu giai $nextSubLevel)!"
            } else {
                "Vượt qua hiểm cảnh trong gang tấc, chân nguyên ngưng tụ thành công. Đột phá TIỂU THÀNH cảnh giới ${nextTier.title} (Tiểu giai $nextSubLevel)!"
            }

            BreakthroughResult(
                outcome = outcome,
                tierBefore = currentTier,
                tierAfter = nextTier,
                subLevelBefore = currentSubLevel,
                subLevelAfter = nextSubLevel,
                successProbability = pSuccess,
                statGainMultiplier = statMultiplier,
                lifespanDeltaYears = lifespanDelta,
                injuryAdded = if (isGreatSuccess) 0 else 5,
                innerDemonDelta = if (isGreatSuccess) -10 else -2,
                message = msg
            )
        } else {
            // ĐỘT PHÁ THẤT BẠI
            val isFatal = roll > 0.98f && currentTier.tierIndex >= PowerTier.TIER_4_DOMAIN_SOVEREIGN.tierIndex
            val outcome = if (isFatal) BreakthroughOutcome.FAILURE_FATAL else BreakthroughOutcome.FAILURE_INJURED

            val lifespanLoss = if (isFatal) 9999 else (10 + (currentTier.tierIndex * 5))
            val injury = if (isFatal) 100 else (20 + (currentTier.tierIndex * 5))
            val demonGain = 15

            val msg = if (isFatal) {
                "Thiên đạo phản phệ, cửu u lôi hỏa công tâm! Kinh mạch đứt đoạn, hồn phi phách tán tọa hóa tại chỗ!"
            } else {
                "Tâm ma quấy nhiễu, khí tức nghịch chuyển! Đột phá thất bại, rạn nứt kinh mạch, tổn hao $lifespanLoss năm thọ nguyên!"
            }

            BreakthroughResult(
                outcome = outcome,
                tierBefore = currentTier,
                tierAfter = currentTier,
                subLevelBefore = currentSubLevel,
                subLevelAfter = currentSubLevel,
                successProbability = pSuccess,
                statGainMultiplier = 1.0,
                lifespanDeltaYears = -lifespanLoss,
                injuryAdded = injury,
                innerDemonDelta = demonGain,
                message = msg
            )
        }
    }

    /**
     * Thử thách Cửu Trọng Lôi Kiếp Phi Thăng (Ascension Tribulation)
     * Chuyển hóa từ Đỉnh Phong Phàm Giới (Tier 5) lên Tiên Nhân / Chân Thần (Tier 6)
     */
    fun performAscensionTribulation(
        stats: CultivationStats,
        random: Random = Random()
    ): AscensionTribulationResult {
        var strikesEndured = 0
        var currentHp = stats.hp
        var isDestroyed = false

        for (strike in 1..9) {
            val strikePower = (strike * 2500L) + (random.nextInt(1000) - 500)
            val defenseMitigation = stats.defense * 2L
            val damage = (strikePower - defenseMitigation).coerceAtLeast(100L)

            currentHp -= damage
            if (currentHp > 0) {
                strikesEndured++
            } else {
                // Nhục thân sụp đổ ở kiếp lôi này
                isDestroyed = true
                break
            }
        }

        return if (strikesEndured == 9) {
            AscensionTribulationResult(
                passed = true,
                strikesEndured = 9,
                totalDamageTaken = stats.hp - currentHp,
                heavenlyReward = "Tiên Khí Quán Đỉnh, Tố Cốt Tẩy Tủy, Ngưng Tụ Tiên Cách / Thần Cách",
                ascendedToRealm = "Chân Tiên / Chân Thần Sơ Cấp (Thần Quốc Khởi Nguyên)",
                isFleshDestroyed = false
            )
        } else {
            // Không trọn vẹn
            val canBecomeLooseImmortal = stats.daoHeart >= 75 && strikesEndured >= 6
            AscensionTribulationResult(
                passed = canBecomeLooseImmortal,
                strikesEndured = strikesEndured,
                totalDamageTaken = stats.hp,
                heavenlyReward = if (canBecomeLooseImmortal) "Binh Giải Chuyển Tu Binh Tiên / Tán Tiên Hồn Thể" else "Hồn Phi Phách Tán",
                ascendedToRealm = if (canBecomeLooseImmortal) "Địa Tiên / Binh Tiên Tán Tu" else "Chết",
                isFleshDestroyed = true
            )
        }
    }

    /**
     * Tính toán chỉ số chiến lực theo công thức tăng trưởng đa tầng
     */
    fun calculateCombatPower(
        tier: PowerTier,
        subLevel: Int,
        rootBone: Int,
        baseAttack: Long = 10L,
        baseDefense: Long = 5L,
        baseHp: Long = 100L
    ): Long {
        val tierExponent = tier.tierIndex.toDouble()
        val tierMultiplier = 2.2.pow(tierExponent)
        val subMultiplier = 1.0 + (subLevel * 0.3)
        val rootBoneMultiplier = 1.0 + (rootBone / 20.0)

        val totalStatFactor = tierMultiplier * subMultiplier * rootBoneMultiplier
        val totalPower = ((baseAttack + baseDefense) * totalStatFactor + (baseHp * 0.1 * totalStatFactor)).toLong()
        return totalPower.coerceAtLeast(10L)
    }
}
