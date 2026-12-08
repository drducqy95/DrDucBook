package io.legado.app.domain.game.east.model

import androidx.compose.runtime.Stable
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

/**
 * Đạo Quả Luân Hồi - Thiên phú mua bằng Luân Hồi Điểm để mang sang kiếp sau
 */
@Stable
data class DaoFruit(
    val id: String,
    val name: String,
    val iconEmoji: String,
    val costPoints: Int,
    val description: String,
    val bonusSummary: String,
    val rootBoneBonus: Int = 0,
    val comprehensionBonus: Int = 0,
    val fortuneBonus: Int = 0,
    val daoHeartBonus: Int = 0,
    val lifespanYearsBonus: Int = 0,
    val spiritStonesBonus: Long = 0L,
    val combatPowerBonusPercent: Float = 0f,
)

/**
 * Kỷ Lục Thành Tựu Kiếp Này
 */
@Stable
data class SamsaraAchievement(
    val id: String,
    val title: String,
    val iconEmoji: String,
    val description: String,
    val karmaReward: Int,
)

/**
 * Bản tóm tắt cuộc đời sau một kiếp (Life Chronicle)
 */
@Stable
data class LifeChronicle(
    val characterName: String,
    val daoTitle: String,
    val originName: String,
    val realmOfSamsara: SixRealms,
    val primaryBranchName: String,
    val highestRealmName: String,
    val peakCombatPower: Long,
    val ageLivedYears: Int,
    val maxLifespanYears: Int, // -1 nếu vô cực (cây cỏ)
    val spiritStonesAccumulated: Long,
    val nodesExploredCount: Int,
    val battlesWonCount: Int,
    val breakthroughsAchievedCount: Int,
    val deathCause: String,
    val keyMilestones: ImmutableList<String> = persistentListOf(),
    val achievements: ImmutableList<SamsaraAchievement> = persistentListOf(),
    val earnedKarmaPoints: Int,
    val previousKarmaPoints: Int,
    val totalKarmaPoints: Int,
    val nextDestinedRealm: SixRealms = SixRealms.HUMAN,
)
