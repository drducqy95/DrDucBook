package io.legado.app.domain.game.east.model

import androidx.compose.runtime.Stable
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

/**
 * Ma Trận Thần Hệ & Cửu Phẩm Thần Vị (Divine Sphere Matrix - P112 / MASTER_P112_P120).
 *
 * 5 Thần Hệ Cổ Kính:
 * 1. EARTH_DEITY (Thổ Địa Thần Hệ) - Thổ nhưỡng, nông canh, phúc đức phàm trần.
 * 2. MOUNTAIN_DEITY (Sơn Thần Hệ) - Hiểm trở, trấn thủ sơn mạch, thụ ân bách thú.
 * 3. WATER_DEITY (Hà Thần / Thủy Phủ) - Sông ngòi, mưa thuận gió hòa, thủy tộc thống suất.
 * 4. HEAVENLY_DEITY (Thiên Đình Thần Chức) - Thiên quy, sấm sét lôi phạt, hộ đạo thiên hạ.
 * 5. UNDERWORLD_DEITY (Âm Ti Thần Hệ) - Minh giới, phán xét hồn phách, luân hồi tiếp dẫn.
 */
@Stable
enum class DivineSphere(
    val id: String,
    val displayName: String,
    val domainDescription: String,
    val coreIncenseModifier: Float,
    val prayerBonusType: String
) {
    EARTH_DEITY(
        id = "EARTH_DEITY",
        displayName = "Thổ Địa Thần Hệ",
        domainDescription = "Chưởng quản đất đai, bảo hộ thôn trấn, tăng phúc thọ nông canh và bình an bá tánh.",
        coreIncenseModifier = 1.20f,
        prayerBonusType = "Tăng thọ nguyên phàm trần & mùa màng bội thu"
    ),
    MOUNTAIN_DEITY(
        id = "MOUNTAIN_DEITY",
        displayName = "Sơn Thần Hệ",
        domainDescription = "Trấn áp đại nhạc danh sơn, hiệu triệu linh thú hiểm địa, ngưng tụ địa mạch linh túy.",
        coreIncenseModifier = 1.10f,
        prayerBonusType = "Phòng ngự nhục thân & giảm sát thương yêu thú"
    ),
    WATER_DEITY(
        id = "WATER_DEITY",
        displayName = "Hà Thần Thủy Phủ",
        domainDescription = "Chưởng quản giang hà hồ hải, điều tiết phong điều vũ thuận, cứu độ thuyền chài ngư dân.",
        coreIncenseModifier = 1.15f,
        prayerBonusType = "Gia tốc di chuyển đường thủy & miễn nhiễm phong ba bão táp"
    ),
    HEAVENLY_DEITY(
        id = "HEAVENLY_DEITY",
        displayName = "Thiên Đình Thần Chức",
        domainDescription = "Chấp pháp lôi lôi hình phạt, diệt trừ ma tà quấy nhiễu nhân gian, phụng hành thiên mệnh.",
        coreIncenseModifier = 1.00f,
        prayerBonusType = "Sát thương Lôi phạt diệt ma cực thịnh"
    ),
    UNDERWORLD_DEITY(
        id = "UNDERWORLD_DEITY",
        displayName = "Âm Ti Thần Hệ",
        domainDescription = "Trấn thủ u minh quỷ môn quan, nhiếp phục oán linh tử hồn, duy trì trật tự âm dương luân hồi.",
        coreIncenseModifier = 1.25f,
        prayerBonusType = "Miễn nhiễm đoạt xá & khắc chế âm hồn tà linh"
    );

    companion object {
        fun fromId(id: String): DivineSphere = entries.find { it.id.equals(id, ignoreCase = true) } ?: EARTH_DEITY
    }
}

/**
 * Cửu Phẩm Thần Giai (Từ Cửu Phẩm lên Nhất Phẩm, Cổ Thần, Chí Cao Thần Chủ).
 */
@Stable
enum class DivineRank(
    val gradeNumber: Int,
    val rankName: String,
    val requiredFaithPoints: Long,
    val devoteesThreshold: Long,
    val templeLevelRequired: Int,
    val divinePowerMultiplier: Float
) {
    RANK_9_VILLAGE(
        gradeNumber = 9,
        rankName = "Cửu Phẩm Hương Hỏa Sơ Khởi (Thôn Xã Chi Thần)",
        requiredFaithPoints = 50L,
        devoteesThreshold = 100L,
        templeLevelRequired = 1,
        divinePowerMultiplier = 1.0f
    ),
    RANK_8_COUNTY(
        gradeNumber = 8,
        rankName = "Bát Phẩm Huyện Trấn Thần Vị",
        requiredFaithPoints = 300L,
        devoteesThreshold = 500L,
        templeLevelRequired = 2,
        divinePowerMultiplier = 1.4f
    ),
    RANK_7_PREFECTURE(
        gradeNumber = 7,
        rankName = "Thất Phẩm Phủ Thành Thần Quan",
        requiredFaithPoints = 1_000L,
        devoteesThreshold = 2_000L,
        templeLevelRequired = 3,
        divinePowerMultiplier = 2.0f
    ),
    RANK_6_PROVINCE(
        gradeNumber = 6,
        rankName = "Lục Phẩm Châu Đô Đô Đốc Thần Vị",
        requiredFaithPoints = 3_500L,
        devoteesThreshold = 8_000L,
        templeLevelRequired = 4,
        divinePowerMultiplier = 3.2f
    ),
    RANK_5_KINGDOM(
        gradeNumber = 5,
        rankName = "Ngũ Phẩm Hoàng Triều Chính Thần",
        requiredFaithPoints = 12_000L,
        devoteesThreshold = 30_000L,
        templeLevelRequired = 5,
        divinePowerMultiplier = 5.0f
    ),
    RANK_4_REGION(
        gradeNumber = 4,
        rankName = "Tứ Phẩm Thiên Đạo Khâm Sai Thần Sứ",
        requiredFaithPoints = 45_000L,
        devoteesThreshold = 100_000L,
        templeLevelRequired = 6,
        divinePowerMultiplier = 8.5f
    ),
    RANK_3_CONTINENT(
        gradeNumber = 3,
        rankName = "Tam Phẩm Cửu Châu Trấn Quốc Đại Thần",
        requiredFaithPoints = 150_000L,
        devoteesThreshold = 500_000L,
        templeLevelRequired = 7,
        divinePowerMultiplier = 15.0f
    ),
    RANK_2_PILLAR(
        gradeNumber = 2,
        rankName = "Nhị Phẩm Thái Cổ Kình Thiên Thần Tướng",
        requiredFaithPoints = 600_000L,
        devoteesThreshold = 2_000_000L,
        templeLevelRequired = 8,
        divinePowerMultiplier = 30.0f
    ),
    RANK_1_CELESTIAL(
        gradeNumber = 1,
        rankName = "Nhất Phẩm Thiên Đình Thượng Thần",
        requiredFaithPoints = 2_500_000L,
        devoteesThreshold = 10_000_000L,
        templeLevelRequired = 9,
        divinePowerMultiplier = 65.0f
    ),
    RANK_ANCIENT_PRIMORDIAL(
        gradeNumber = 0,
        rankName = "Cực Phẩm Cổ Thần Vô Cực (Tự Tại Chi Tôn)",
        requiredFaithPoints = 10_000_000L,
        devoteesThreshold = 50_000_000L,
        templeLevelRequired = 10,
        divinePowerMultiplier = 150.0f
    ),
    RANK_SUPREME_ANCESTOR(
        gradeNumber = -1,
        rankName = "Chí Cao Thần Chủ (Vạn Giới Tín Ngưỡng Đạo Tổ)",
        requiredFaithPoints = 50_000_000L,
        devoteesThreshold = 200_000_000L,
        templeLevelRequired = 12,
        divinePowerMultiplier = 400.0f
    );

    companion object {
        fun fromGrade(grade: Int): DivineRank = entries.find { it.gradeNumber == grade } ?: RANK_9_VILLAGE
    }
}

/**
 * Đơn Sớ Cầu Nguyện của Dân Chúng (Mortal Prayer Item)
 */
@Stable
data class MortalPrayerItem(
    val prayerId: String,
    val devoteeName: String,
    val prayerType: String,
    val content: String,
    val faithOffered: Long,
    val staminaCost: Float,
    val meritReward: Long,
    val successRate: Float = 0.95f
)

/**
 * Ma trận xử lý đơn sớ và hiển linh Thần đạo
 */
object DivineSphereMatrix {

    fun generateSamplePrayers(sphere: DivineSphere, randSeed: Long): ImmutableList<MortalPrayerItem> {
        val rand = kotlin.random.Random(randSeed)
        val names = listOf("Lý Lão Hán", "Vương Thẩm", "Trần Điển Sử", "Triệu Tiều Phu", "Tôn Ngư Phu", "Liễu Tú Tài")
        val prayers = when (sphere) {
            DivineSphere.EARTH_DEITY -> listOf(
                Pair("Cầu Mùa Màng", "Lúa mạch năm nay gặp sâu bệnh, kính cầu Thổ Địa Gia bảo hộ vụ mùa tươi tốt."),
                Pair("Cầu Bình An", "Gia đạo bất an gà chó kinh hãi, kính xin Thổ Địa hiển linh phù hộ gia trạch an khang."),
                Pair("Cầu Thọ Duyên", "Lão mẫu bệnh nặng liệt giường, dâng hương khấn nguyện thần ân che chở.")
            )
            DivineSphere.MOUNTAIN_DEITY -> listOf(
                Pair("Trừ Yêu Sơn Lâm", "Bầy sói hoang quấy nhiễu đường lên núi hái thuốc, cầu Sơn Thần trừng trị ác thú."),
                Pair("Cầu Đi Lại Thông Suốt", "Sạt lở vách đá nghẽn lối thông thương, cầu uy linh dẹp yên chấn động sấm sét."),
                Pair("Tạ Ơn Sơn Linh", "Thợ săn bắt được thú quý, dâng tế lễ tạ ơn Sơn Thần che chở bình an.")
            )
            DivineSphere.WATER_DEITY -> listOf(
                Pair("Cầu Mưa Thuận", "Ba tháng đại hạn đồng khô cỏ cháy, kính bái Hà Thần giáng cam lâm cứu độ vạn dân."),
                Pair("Hộ Trì Xuất Hải", "Đoàn thuyền chuẩn bị ra khơi giông bão, cầu Thủy Phủ Long Vương che chở sóng yên biển lặng."),
                Pair("Trấn Áp Thủy Quái", "Dưới đáy sông có giao long tác quái đánh chìm đò ngang, kính cầu thần linh trừ họa.")
            )
            DivineSphere.HEAVENLY_DEITY -> listOf(
                Pair("Trảm Ma Cầu An", "Tà tu ma đạo hút máu tế luyện ma khí quanh thành, xin Thiên Tướng giáng sấm sét tru diệt."),
                Pair("Thỉnh Lôi Trừ Hạn", "Lôi đình giáng thế thanh tẩy âm khí u ám đang tích tụ trên trời."),
                Pair("Kính Cáo Thiên Quy", "Bá tánh lập đàn tế trời, ngưỡng vọng thiên uy phổ chiếu cửu châu.")
            )
            DivineSphere.UNDERWORLD_DEITY -> listOf(
                Pair("Siêu Độ Vong Hồn", "Thân nhân tử nạn nơi chiến trường phiêu dạt, cầu Âm Ty tiếp dẫn hồn phách siêu sinh."),
                Pair("Đuổi Trừ Oán Quỷ", "Trong nhà nửa đêm có tiếng khóc ai oán, cầu Minh Quan áp giải tà linh về âm phủ."),
                Pair("Hóa Giải Nghiệp Chướng", "Cầu sám hối oan khiên kiếp trước, nguyện tích công đức hồi hướng gia tộc.")
            )
        }

        return prayers.mapIndexed { idx, (pType, pContent) ->
            val devName = names[(idx + rand.nextInt(names.size)) % names.size]
            val faithGained = (25L + rand.nextInt(40)) * sphere.coreIncenseModifier
            MortalPrayerItem(
                prayerId = "prayer_${sphere.id}_${idx}_$randSeed",
                devoteeName = devName,
                prayerType = pType,
                content = pContent,
                faithOffered = faithGained.toLong(),
                staminaCost = 15f + rand.nextInt(10),
                meritReward = 10L + rand.nextInt(15)
            )
        }.let { persistentListOf(*it.toTypedArray()) }
    }
}
