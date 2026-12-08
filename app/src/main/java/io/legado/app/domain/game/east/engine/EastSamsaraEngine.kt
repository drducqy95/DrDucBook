package io.legado.app.domain.game.east.engine

import io.legado.app.domain.game.east.model.DaoFruit
import io.legado.app.domain.game.east.model.LifeChronicle
import io.legado.app.domain.game.east.model.SamsaraAchievement
import io.legado.app.domain.game.east.model.SixRealms
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList

/**
 * Luân Hồi Điện Engine: Quản lý Đạo Quả, Đánh giá Thành Tựu & Tính điểm Karma
 */
object EastSamsaraEngine {

    val defaultDaoFruits: List<DaoFruit> = listOf(
        DaoFruit(
            id = "FRUIT_TIEN_THIEN_DAO_THE",
            name = "Tiên Thiên Đạo Thể",
            iconEmoji = "🟣",
            costPoints = 150,
            description = "Đúc thành đạo thể bẩm sinh, kinh mạch thông suốt.",
            bonusSummary = "Căn Cốt +15, Sinh mệnh tối đa +300 HP.",
            rootBoneBonus = 15,
        ),
        DaoFruit(
            id = "FRUIT_THAT_KHIEU_LINH_LUNG",
            name = "Thất Khiếu Linh Lung",
            iconEmoji = "🔵",
            costPoints = 130,
            description = "Trái tim bảy lỗ thông suốt, thể ngộ vạn vật đất trời.",
            bonusSummary = "Ngộ Tính +15, đốn ngộ thần thông nhanh hơn.",
            comprehensionBonus = 15,
        ),
        DaoFruit(
            id = "FRUIT_KHI_VAN_CHI_TU",
            name = "Khí Vận Chi Tử",
            iconEmoji = "🟡",
            costPoints = 180,
            description = "Sinh ra có điềm lành rọi sáng, được trời cao chiếu cố.",
            bonusSummary = "Khí Vận +20, khởi đầu thêm 200 Linh Thạch.",
            fortuneBonus = 20,
            spiritStonesBonus = 200L,
        ),
        DaoFruit(
            id = "FRUIT_BAN_THACH_DAO_TAM",
            name = "Bàn Thạch Đạo Tâm",
            iconEmoji = "🔴",
            costPoints = 110,
            description = "Đạo tâm kiên cố như bàn thạch, không màng danh lợi tà niệm.",
            bonusSummary = "Đạo Tâm +20, khởi đầu tâm ma = 0.",
            daoHeartBonus = 20,
        ),
        DaoFruit(
            id = "FRUIT_TRUONG_SINH_CHI_CAN",
            name = "Trường Sinh Chi Căn",
            iconEmoji = "🟢",
            costPoints = 90,
            description = "Gốc rễ trường sinh ăn sâu vào sinh mệnh linh mạch.",
            bonusSummary = "Thọ nguyên cơ sở +35 năm.",
            lifespanYearsBonus = 35,
        ),
        DaoFruit(
            id = "FRUIT_THIEN_CUONG_CHIEN_KHI",
            name = "Thiên Cương Chiến Khí",
            iconEmoji = "⚔️",
            costPoints = 140,
            description = "Chiến ý ngưng tụ thành cương khí hộ thể xé rách địch nhân.",
            bonusSummary = "Chiến lực cơ sở +25%.",
            combatPowerBonusPercent = 0.25f,
        ),
        DaoFruit(
            id = "FRUIT_GIA_TRUYEN_BAO_VAT",
            name = "Gia Truyền Bảo Khí",
            iconEmoji = "💎",
            costPoints = 70,
            description = "Tiền nhân để lại một túi trữ vật chứa đầy linh thạch tổ truyền.",
            bonusSummary = "Khởi đầu thêm 350 Linh Thạch.",
            spiritStonesBonus = 350L,
        ),
        DaoFruit(
            id = "FRUIT_BACH_KIEP_BAT_DIET",
            name = "Bách Kiếp Bất Diệt",
            iconEmoji = "🌟",
            costPoints = 250,
            description = "Chân Linh bất diệt qua trăm kiếp luân hồi, kế thừa 30% tiềm năng.",
            bonusSummary = "Tất cả chỉ số bẩm sinh kiếp sau tăng thêm 10%.",
            rootBoneBonus = 8,
            comprehensionBonus = 8,
            fortuneBonus = 8,
            daoHeartBonus = 8,
        )
    )

    fun generateLifeChronicle(
        characterName: String,
        daoTitle: String,
        originName: String,
        currentRealmOfSamsara: SixRealms,
        primaryBranchName: String,
        highestRealmName: String,
        peakCombatPower: Long,
        ageLivedYears: Int,
        maxLifespanYears: Int,
        spiritStonesAccumulated: Long,
        nodesExploredCount: Int,
        battlesWonCount: Int,
        breakthroughsAchievedCount: Int,
        deathCause: String,
        currentMerit: Long,
        currentKarmaDebt: Long,
        previousTotalKarmaPoints: Int,
    ): LifeChronicle {
        val earnedAchievements = mutableListOf<SamsaraAchievement>()

        if (breakthroughsAchievedCount >= 1) {
            earnedAchievements.add(
                SamsaraAchievement("ACH_PHA_GIOI", "Phá Giới Nhập Đạo", "🌟", "Đột phá thăng hoa cảnh giới tu chân thành công.", 100)
            )
        }
        if (breakthroughsAchievedCount >= 3) {
            earnedAchievements.add(
                SamsaraAchievement("ACH_THOAT_TUC", "Thoát Tục Chi Cảnh", "✨", "Đạt cảnh giới Kim Đan / Tông Sư trở lên.", 250)
            )
        }
        if (battlesWonCount >= 1) {
            earnedAchievements.add(
                SamsaraAchievement("ACH_SO_LO", "Sơ Lộ Phong Mang", "⚔️", "Thắng trận đấu pháp luận bàn đầu tiên.", 50)
            )
        }
        if (battlesWonCount >= 3) {
            earnedAchievements.add(
                SamsaraAchievement("ACH_BACH_CHIEN", "Bách Chiến Thần Uy", "🏆", "Kích bại từ 3 đối thủ trở lên.", 150)
            )
        }
        if (nodesExploredCount >= 5) {
            earnedAchievements.add(
                SamsaraAchievement("ACH_VAN_DAM", "Vạn Dặm Du Lịch", "🗺️", "Đặt chân thám hiểm trên 5 cứ điểm khác nhau.", 100)
            )
        }
        if (ageLivedYears >= 80) {
            earnedAchievements.add(
                SamsaraAchievement("ACH_THO_KHAO", "Thọ Khảo Tam Tuần", "⏳", "Hưởng thọ trên 80 năm tuổi.", 80)
            )
        }
        if (spiritStonesAccumulated >= 150) {
            earnedAchievements.add(
                SamsaraAchievement("ACH_PHU_GIA", "Tích Lũy Thành Vàng", "💎", "Tích lũy từ 150 Linh Thạch trở lên.", 60)
            )
        }

        val achievementKarma = earnedAchievements.sumOf { it.karmaReward }
        val combatKarma = (peakCombatPower / 12).toInt()
        val ageKarma = (ageLivedYears * 1.2f).toInt()
        val meritKarmaBonus = (currentMerit.coerceAtLeast(0) / 2).toInt()

        val earnedKarmaPoints = (100 + achievementKarma + combatKarma + ageKarma + meritKarmaBonus).coerceAtLeast(50)
        val newTotalKarmaPoints = previousTotalKarmaPoints + earnedKarmaPoints

        // Phán định cõi giáng sinh cho kiếp tiếp theo
        val nextDestinedRealm = KarmaJudgmentEngine.judgeNextRealm(currentMerit, currentKarmaDebt)

        return LifeChronicle(
            characterName = characterName,
            daoTitle = daoTitle,
            originName = originName,
            realmOfSamsara = currentRealmOfSamsara,
            primaryBranchName = primaryBranchName,
            highestRealmName = highestRealmName,
            peakCombatPower = peakCombatPower,
            ageLivedYears = ageLivedYears,
            maxLifespanYears = maxLifespanYears,
            spiritStonesAccumulated = spiritStonesAccumulated,
            nodesExploredCount = nodesExploredCount,
            battlesWonCount = battlesWonCount,
            breakthroughsAchievedCount = breakthroughsAchievedCount,
            deathCause = deathCause,
            keyMilestones = persistentListOf(
                "Chân Linh giáng sinh tại cõi [${currentRealmOfSamsara.displayName}] với thân phận [$originName].",
                "Hưởng thọ $ageLivedYears năm, tu vi đỉnh cao đạt tới [$highestRealmName], chiến lực đạt $peakCombatPower.",
                "Nguyên nhân tạ thế: $deathCause.",
                "Công Đức tích lũy: $currentMerit • Nghiệp Lực gánh chịu: $currentKarmaDebt.",
                "Chân Linh quy nhập Luân Hồi Điện, định mệnh kiếp sau chuyển thế vào [${nextDestinedRealm.displayName}]."
            ),
            achievements = earnedAchievements.toImmutableList(),
            earnedKarmaPoints = earnedKarmaPoints,
            previousKarmaPoints = previousTotalKarmaPoints,
            totalKarmaPoints = newTotalKarmaPoints,
            nextDestinedRealm = nextDestinedRealm
        )
    }
}
