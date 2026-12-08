package io.legado.app.domain.game.core.model

/**
 * Chân Linh Vĩnh Cửu (True Soul Vector)
 * Thực thể bất tử xuyên qua vòng luân hồi chuyển thế của 6 cõi vũ trụ.
 */
data class TrueSoulVector(
    val soulId: String,
    val soulName: String,
    val reincarnationCount: Int = 1,
    val karmaPoints: Long = 0L,
    val daoFruits: Int = 0,
    val unlockedPerks: List<String> = emptyList(),
    val currentUniverse: UniverseType = UniverseType.EASTERN_ANCIENT,
    val highestTierAchieved: PowerTier = PowerTier.TIER_0_MORTAL,
    val totalYearsCultivated: Long = 0L,
    val totalEnemiesDefeated: Int = 0,
    val createdTimestamp: Long = System.currentTimeMillis()
) {
    /**
     * Kiểm tra xem người chơi có quyền tự chọn vũ trụ không.
     * Quy tắc Luân Hồi: Chỉ kiếp 1 (reincarnationCount == 1) hoặc đạt cấp bậc Thánh Nhân (TIER_8) mới được tự chọn!
     */
    val canChooseUniverseManually: Boolean
        get() = reincarnationCount <= 1 || highestTierAchieved == PowerTier.TIER_8_COSMIC_HEGEMON

    /**
     * Kiểm tra xem Chân Linh đã phá giải bức màn sương trắng để mở khóa các cõi cao cấp chưa.
     */
    val isAdvancedRealmUnlocked: Boolean
        get() = reincarnationCount >= 3 || highestTierAchieved.tierIndex >= PowerTier.TIER_5_APEX_MORTAL.tierIndex || daoFruits >= 10
}
