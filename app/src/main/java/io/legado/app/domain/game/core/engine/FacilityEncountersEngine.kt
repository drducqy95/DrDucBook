package io.legado.app.domain.game.core.engine

import io.legado.app.domain.game.core.model.ItemGrade
import io.legado.app.domain.game.core.model.ArrayFormationType
import io.legado.app.domain.game.core.model.ArrayFormationUi
import io.legado.app.domain.game.core.model.CaveDwellingTier
import io.legado.app.domain.game.core.model.DiceBetType
import io.legado.app.domain.game.core.model.FacilityFortuitousEventUi
import io.legado.app.domain.game.core.model.FacilityType
import io.legado.app.domain.game.core.model.ForgingRecipeUi
import io.legado.app.domain.game.core.model.FortuitousChoiceUi
import io.legado.app.domain.game.core.model.InteractionResultUi
import io.legado.app.domain.game.core.model.PleasureCompanionRank
import io.legado.app.domain.game.core.model.PleasureCompanionUi
import io.legado.app.domain.game.core.model.PleasureServiceType
import io.legado.app.domain.game.core.model.StoneOreGrade
import io.legado.app.domain.game.core.model.StoneOreUi
import io.legado.app.domain.game.core.model.TalismanRecipeUi
import io.legado.app.domain.game.core.model.TalismanType
import io.legado.app.domain.game.core.model.WeaponType
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import io.legado.app.domain.game.core.algorithm.ProceduralVocabularyPools
import kotlin.random.Random

/**
 * Hạt nhân tính toán Động Lực Giá, Tỷ Lệ Cơ Duyên & Giải Mã Thần Bí (P111).
 *
 * Tuân thủ 2 nguyên tắc thiết kế:
 * 1. Giá cả dao động linh hoạt theo cấp bậc / danh tiếng / phẩm chất và hiển thị từ đầu.
 * 2. Chi tiết phần thưởng được ẩn hoàn toàn trước khi tương tác (???) và chỉ lộ diện sau khi tương tác.
 */
object FacilityEncountersEngine {

    /**
     * Sinh danh sách mỹ nhân Thanh Lâu cho thành trấn với giá cả dao động hiển thị từ đầu.
     */
    fun generateCompanionsForTown(townSeed: Long, townName: String): ImmutableList<PleasureCompanionUi> {
        val rand = Random(townSeed xor 0x5A1E2AL)

        // 1. Kỹ Nữ Phổ Thông (Luyện Khí / Phàm Nhân)
        val ordRank = PleasureCompanionRank.ORDINARY
        val ordName = ProceduralVocabularyPools.generateCompanionName(rand, ordRank)
        val ordPersonality = ProceduralVocabularyPools.getRandomPersonality(rand)
        val ordSpec = ProceduralVocabularyPools.SPECIALTIES_ORDINARY[rand.nextInt(ProceduralVocabularyPools.SPECIALTIES_ORDINARY.size)]
        val ordGreeting = ProceduralVocabularyPools.getPersonalityGreeting(ordPersonality, rand)
        val ordDesc = "Nữ tử ${ordPersonality.displayName} hồng trần. \"$ordGreeting\""
        val ordMusic = ProceduralVocabularyPools.calculateServicePrice(35L, ordRank, townSeed, 101)
        val ordDual = ProceduralVocabularyPools.calculateServicePrice(120L, ordRank, townSeed, 102)
        val ordSecret = ProceduralVocabularyPools.calculateServicePrice(70L, ordRank, townSeed, 103)

        // 2. Danh Cơ Tuyệt Nghệ (Trúc Cơ Kỳ)
        val talRank = PleasureCompanionRank.TALENTED
        val talName = ProceduralVocabularyPools.generateCompanionName(rand, talRank)
        val talPersonality = ProceduralVocabularyPools.getRandomPersonality(rand)
        val talSpec = ProceduralVocabularyPools.SPECIALTIES_TALENTED[rand.nextInt(ProceduralVocabularyPools.SPECIALTIES_TALENTED.size)]
        val talGreeting = ProceduralVocabularyPools.getPersonalityGreeting(talPersonality, rand)
        val talDesc = "Tán tu Trúc Cơ ${talPersonality.displayName}, phong tư yểu điệu. \"$talGreeting\""
        val talMusic = ProceduralVocabularyPools.calculateServicePrice(40L, talRank, townSeed, 201)
        val talDual = ProceduralVocabularyPools.calculateServicePrice(120L, talRank, townSeed, 202)
        val talSecret = ProceduralVocabularyPools.calculateServicePrice(75L, talRank, townSeed, 203)

        // 3. Bát Hoang Hoa Khôi (Kim Đan Kỳ)
        val huaRank = PleasureCompanionRank.HUA_KUI_HOA_KHOI
        val huaName = ProceduralVocabularyPools.generateCompanionName(rand, huaRank)
        val huaPersonality = ProceduralVocabularyPools.getRandomPersonality(rand)
        val huaSpec = ProceduralVocabularyPools.SPECIALTIES_HUAKUI[rand.nextInt(ProceduralVocabularyPools.SPECIALTIES_HUAKUI.size)]
        val huaGreeting = ProceduralVocabularyPools.getPersonalityGreeting(huaPersonality, rand)
        val huaDesc = "Bát Hoang Hoa Khôi Kim Đan, ${huaPersonality.displayName}, tuyệt sắc khuynh thành. \"$huaGreeting\""
        val huaMusic = ProceduralVocabularyPools.calculateServicePrice(40L, huaRank, townSeed, 301)
        val huaDual = ProceduralVocabularyPools.calculateServicePrice(110L, huaRank, townSeed, 302)
        val huaSecret = ProceduralVocabularyPools.calculateServicePrice(65L, huaRank, townSeed, 303)

        return persistentListOf(
            PleasureCompanionUi(
                id = "comp_ordinary_${townSeed and 0xFFFF}",
                name = ordName,
                rank = ordRank,
                avatarUrl = "file:///android_asset/game/avatars/avatar_female_2.webp",
                specialty = ordSpec,
                description = ordDesc,
                musicPrice = ordMusic,
                dualCultivationPrice = ordDual,
                secretPrice = ordSecret,
                rewardMysteryHint = "??? (Giải tỏa tâm ma sơ cấp, tẩm bổ thần thức)"
            ),
            PleasureCompanionUi(
                id = "comp_talented_${townSeed and 0xFFFF}",
                name = talName,
                rank = talRank,
                avatarUrl = "file:///android_asset/game/avatars/avatar_female_1.webp",
                specialty = talSpec,
                description = talDesc,
                musicPrice = talMusic,
                dualCultivationPrice = talDual,
                secretPrice = talSecret,
                rewardMysteryHint = "??? (Dẫn khí quán đan điền, trừ tâm ma, tăng tốc tu vi)"
            ),
            PleasureCompanionUi(
                id = "comp_huakui_${townSeed and 0xFFFF}",
                name = huaName,
                rank = huaRank,
                avatarUrl = "file:///android_asset/game/avatars/avatar_female_1.webp",
                specialty = huaSpec,
                description = huaDesc,
                musicPrice = huaMusic,
                dualCultivationPrice = huaDual,
                secretPrice = huaSecret,
                rewardMysteryHint = "??? (Âm dương giao hòa thượng thừa, đốn ngộ công pháp bí truyền)"
            )
        )
    }

        fun generateStoneOresForTown(townSeed: Long): ImmutableList<StoneOreUi> {
        val rand = Random(townSeed xor 0x7E3D12L)

        val commonPrice = 50L + rand.nextInt(35)   // 50 ~ 84
        val crystalPrice = 180L + rand.nextInt(75) // 180 ~ 254
        val meteoritePrice = 600L + rand.nextInt(400) // 600 ~ 999

        return persistentListOf(
            StoneOreUi(
                id = "ore_common_1",
                name = "Thanh Mãng Cổ Khoáng Thạch",
                grade = StoneOreGrade.COMMON_ROUGH,
                priceSpiritStones = commonPrice,
                auraHint = "Vỏ ngoài xù xì, thấu quang yếu ớt, linh khí dao động thất thường.",
                rewardMysteryHint = "??? (Xác suất 50% ra Linh thạch, 10% ra Trung phẩm thạch)"
            ),
            StoneOreUi(
                id = "ore_crystal_1",
                name = "Bích Lân Thủy Tinh Khối",
                grade = StoneOreGrade.CRYSTAL_JADE,
                priceSpiritStones = crystalPrice,
                auraHint = "Lân quang lấp lánh như vảy rồng, thần thức chạm vào có cảm giác băng hàn.",
                rewardMysteryHint = "??? (Xác suất 60% Thượng phẩm ngọc, 25% Khoáng thạch Luyện Khí)"
            ),
            StoneOreUi(
                id = "ore_meteorite_1",
                name = "Thái Cổ Tinh Thần Thiết Phôi",
                grade = StoneOreGrade.CELESTIAL_METEORITE,
                priceSpiritStones = meteoritePrice,
                auraHint = "Trọng lượng ngàn cân, ẩn chứa tinh hỏa viễn cổ, bài xích thần thức dò xét.",
                rewardMysteryHint = "??? (Xác suất 40% Cực Phẩm Tiên Tinh / Thần Binh Phôi Cốt)"
            )
        )
    }

    /**
     * Đổ xúc xắc Đạo Lục Cửu (3D pseudo-random).
     */
    fun rollDice(): Triple<Int, Int, Int> {
        val d1 = Random.nextInt(1, 7)
        val d2 = Random.nextInt(1, 7)
        val d3 = Random.nextInt(1, 7)
        return Triple(d1, d2, d3)
    }

    /**
     * Giải quyết cược xúc xắc và công bố kết quả lộ diện.
     */
    fun resolveDiceBet(betType: DiceBetType, wager: Long, dice: Triple<Int, Int, Int>): InteractionResultUi {
        val total = dice.first + dice.second + dice.third
        val isTriple = (dice.first == dice.second && dice.second == dice.third)

        val won = when (betType) {
            DiceBetType.TRIPLE -> isTriple
            DiceBetType.BIG -> !isTriple && total in 11..17
            DiceBetType.SMALL -> !isTriple && total in 4..10
        }

        val payout = if (won) (wager * betType.payoutMultiplier).toLong() else 0L

        return if (won) {
            InteractionResultUi(
                title = "Thắng Cược Kim Lục Hào!",
                subtitle = "Xúc xắc: [${dice.first}, ${dice.second}, ${dice.third}] - Tổng: $total (${if (total >= 11) "Tài" else "Xỉu"})",
                narrative = "Bát ngọc mở ra, kim quang rực rỡ! Đạo hữu liệu sự như thần, sòng bạc lập tức chung chi.",
                gainedSpiritStones = payout,
                lostSpiritStones = 0L,
                gainedExp = 15L,
                statBonusSummary = "Tâm trạng hưng phấn, khí vận dâng trào!",
                isSuccess = true
            )
        } else {
            InteractionResultUi(
                title = "Thua Cược Sòng Bạc!",
                subtitle = "Xúc xắc: [${dice.first}, ${dice.second}, ${dice.third}] - Tổng: $total (${if (total >= 11) "Tài" else "Xỉu"})",
                narrative = "Tiếng thở dài vang lên khắp sòng bạc. Toàn bộ tiền cược đã thuộc về nhà cái.",
                gainedSpiritStones = 0L,
                lostSpiritStones = wager,
                gainedExp = 5L,
                statBonusSummary = "Rút kinh nghiệm sâu sắc, cẩn trọng tâm ma dục vọng.",
                isSuccess = false
            )
        }
    }

    /**
     * Giải quyết Đổ Thạch Giám Bảo và lộ diện phần thưởng ẩn.
     */
    fun resolveStoneCut(ore: StoneOreUi, playerFortune: Int): InteractionResultUi {
        // Tỷ lệ may mắn dựa trên phẩm chất đá và khí vận người chơi
        val roll = Random.nextInt(100) + (playerFortune / 10)

        return when (ore.grade) {
            StoneOreGrade.COMMON_ROUGH -> {
                when {
                    roll >= 50 -> {
                        val returnStones = (ore.priceSpiritStones * (1.5f + Random.nextFloat() * 1.5f)).toLong()
                        InteractionResultUi(
                            title = "Đổ Thạch Phát Tài: Mở Ra Ô Kim Sa!",
                            subtitle = "Khoáng thạch bình thường lộ ra tinh sa quý giá",
                            narrative = "Lưỡi đao vừa hạ, lớp vỏ xám tro bong tróc, bên trong phát xuất ánh sáng ô kim lấp lánh!",
                            gainedSpiritStones = returnStones,
                            gainedExp = 30L,
                            statBonusSummary = "Thu hoạch dồi dào, tăng thêm tự tin giám bảo.",
                            isSuccess = true
                        )
                    }
                    else -> {
                        InteractionResultUi(
                            title = "Đổ Thạch Thất Bại: Đá Phế Rỗng Ruột!",
                            subtitle = "Bên trong chỉ toàn cát vàng vô dụng",
                            narrative = "Cắt đôi phiến đá, chỉ thấy bùn đất rỗng tuếch, hoàn toàn không có chút linh khí nào.",
                            gainedSpiritStones = 0L,
                            gainedExp = 10L,
                            statBonusSummary = "Hao tổn tiền của, coi như mua một bài học phong sương.",
                            isSuccess = false
                        )
                    }
                }
            }
            StoneOreGrade.CRYSTAL_JADE -> {
                when {
                    roll >= 40 -> {
                        val returnStones = (ore.priceSpiritStones * (2.0f + Random.nextFloat() * 3.0f)).toLong()
                        InteractionResultUi(
                            title = "Kỳ Ngọc Xuất Thế: Băng Tinh Phỉ Thúy!",
                            subtitle = "Khối ngọc bích cực phẩm thấu triệt tâm can",
                            narrative = "Một đạo thanh quang xông thiên! Giám định sư sòng bạc kinh hô: 'Băng Tinh Phỉ Thúy vạn năm!'",
                            gainedSpiritStones = returnStones,
                            gainedExp = 80L,
                            statBonusSummary = "Thần thức được thanh lọc (+1 Thần Thức vĩnh viễn).",
                            gainedItemName = "Băng Tinh Phỉ Thúy Khối",
                            isSuccess = true
                        )
                    }
                    else -> {
                        val returnStones = (ore.priceSpiritStones * 0.3f).toLong()
                        InteractionResultUi(
                            title = "Đổ Thạch Bị Lỗ: Phỉ Thúy Tạp Chất",
                            subtitle = "Ngọc có vết nứt và đốm đen, mất giá nghiêm trọng",
                            narrative = "Khối ngọc nứt nẻ nhiều đường, linh khí tiêu tán gần hết, chỉ bán vội được chút linh thạch an ủi.",
                            gainedSpiritStones = returnStones,
                            gainedExp = 20L,
                            isSuccess = false
                        )
                    }
                }
            }
            StoneOreGrade.CELESTIAL_METEORITE -> {
                when {
                    roll >= 35 -> {
                        val returnStones = (ore.priceSpiritStones * (4.0f + Random.nextFloat() * 6.0f)).toLong()
                        InteractionResultUi(
                            title = "ĐẠI NGHỊCH THIÊN: Thái Cổ Tinh Hạch Bộc Phát!",
                            subtitle = "Toàn trường chấn động, dị tượng thiên địa giáng lâm!",
                            narrative = "Đá nứt ra một luồng tinh quang chói lòa chiếu rọi cửu tiêu! Bên trong thế mà là Tinh Thần Thiết Tủy viễn cổ vô giá!",
                            gainedSpiritStones = returnStones,
                            gainedExp = 250L,
                            statBonusSummary = "Đốn ngộ thiên địa tạo hóa (+2 Căn Cốt, +2 Ngộ Tính vĩnh viễn)!",
                            gainedItemName = "Thái Cổ Tinh Thần Thiết Tủy",
                            fortuitousEventSummary = "Danh tiếng truyền khắp phường thị, chúng tu sĩ trầm trồ thán phục.",
                            isSuccess = true
                        )
                    }
                    else -> {
                        InteractionResultUi(
                            title = "Đổ Thạch Tổn Thất: Thiết Quặng Đóng Băng",
                            subtitle = "Linh tính đã khô cạn qua hàng vạn năm",
                            narrative = "Thạch tâm đã bị năm tháng bào mòn, chỉ còn lại sắt vụn lạnh lẽo không thể làm pháp bảo.",
                            gainedSpiritStones = (ore.priceSpiritStones * 0.15f).toLong(),
                            gainedExp = 35L,
                            isSuccess = false
                        )
                    }
                }
            }
        }
    }

    /**
     * Giải quyết tương tác tại Thanh Lâu (Tiên Lạc Phường) và lộ diện phần thưởng ẩn.
     */
    fun resolvePleasureService(companion: PleasureCompanionUi, serviceType: PleasureServiceType, playerFortune: Int): InteractionResultUi {
        val rand = Random.nextInt(100) + (playerFortune / 15)

        return when (serviceType) {
            PleasureServiceType.LISTEN_MUSIC -> {
                val exp = when (companion.rank) {
                    PleasureCompanionRank.ORDINARY -> 30L
                    PleasureCompanionRank.TALENTED -> 75L
                    PleasureCompanionRank.HUA_KUI_HOA_KHOI -> 180L
                }
                InteractionResultUi(
                    title = "Thưởng Nhạc Phẩm Trà: Thần Hồn Tĩnh Lặng",
                    subtitle = "Giai điệu du dương cùng ${companion.name}",
                    narrative = "Ngồi nghe tiếng đàn trong trẻo như suối reo đầu non, tâm ma tiêu tán, tạp niệm lắng xuống, thức hải mở rộng.",
                    gainedExp = exp,
                    statBonusSummary = "Giải trừ 15% Tâm Ma, hồi phục 100% Khí lực.",
                    isSuccess = true
                )
            }
            PleasureServiceType.DUAL_CULTIVATION -> {
                val exp = when (companion.rank) {
                    PleasureCompanionRank.ORDINARY -> 120L
                    PleasureCompanionRank.TALENTED -> 320L
                    PleasureCompanionRank.HUA_KUI_HOA_KHOI -> 850L
                }
                val luckyEncounter = (rand >= 60 && companion.rank == PleasureCompanionRank.HUA_KUI_HOA_KHOI)
                InteractionResultUi(
                    title = "Song Tu Đàm Đạo: Âm Dương Tế Độ",
                    subtitle = "Hòa quyện chân nguyên cùng ${companion.name}",
                    narrative = if (luckyEncounter) {
                        "Đêm xuân ngắn ngủi, nhưng Huyền Âm chi khí của Bạch Lạc Tuyết bổ trợ cực thịnh cho đan điền, đốn ngộ ra tàn thiên Song Tu Thần Pháp!"
                    } else {
                        "Khí tức lưu chuyển tuần hoàn châu thiên, chân khí được tôi luyện thuần hậu, tâm cảnh bình lặng như nước hồ mùa thu."
                    },
                    gainedExp = exp,
                    statBonusSummary = if (luckyEncounter) "Giải trừ 35% Tâm Ma, +1 Ngộ Tính vĩnh viễn!" else "Giải trừ 20% Tâm Ma, kinh mạch lưu thông.",
                    fortuitousEventSummary = if (luckyEncounter) "Kỳ Ngộ: Bạch Lạc Tuyết tặng kèm một khối Tụ Âm Ngọc Bội." else null,
                    isSuccess = true
                )
            }
            PleasureServiceType.HEAR_SECRETS -> {
                val secretTexts = listOf(
                    "Nghe được tin: Có tàn tích cổ tu sĩ mới lộ diện ở vùng sơn mạch phía tây.",
                    "Phong thanh: Trưởng lão môn phái lân cận vừa luyện chế thành công Thượng Phẩm Trúc Cơ Đan.",
                    "Bí văn: Phường thị sắp nhập về một lô Thái Cổ Khoáng Thạch hiếm thấy."
                )
                val chosenSecret = secretTexts[Random.nextInt(secretTexts.size)]
                InteractionResultUi(
                    title = "Thám Thính Mật Văn Thành Công",
                    subtitle = "Tin tức từ ${companion.name}",
                    narrative = "Nhấp chén rượu nồng, nàng khẽ thì thầm vào tai đạo hữu tin mật đắt giá chốn giang hồ: \"$chosenSecret\"",
                    gainedExp = 45L,
                    fortuitousEventSummary = "Cập nhật phong thanh bí văn vào sổ tay giang hồ.",
                    isSuccess = true
                )
            }
        }
    }

    /**
     * Giải quyết Bế Quan tại Động Phủ Cho Thuê và lộ diện phần thưởng ẩn.
     */
    fun resolveCaveMeditation(tier: CaveDwellingTier, months: Int, playerFortune: Int): InteractionResultUi {
        val baseMonthlyExp = 150L
        val totalExp = (baseMonthlyExp * months * tier.expMultiplier).toLong()
        val herbYield = tier.herbPlotsCount * months

        val luckyRoll = Random.nextInt(100) + (playerFortune / 10)
        val discoveredSpring = (luckyRoll >= 75 && tier == CaveDwellingTier.HEAVEN)

        return InteractionResultUi(
            title = "Bế Quan Hoàn Mãn: ${tier.title}",
            subtitle = "Trôi qua $months tháng khổ tu tĩnh mịch",
            narrative = if (discoveredSpring) {
                "Trong lúc đả tọa, đạo hữu đục thông một nhánh linh mạch địa hạ ẩn sâu, linh tuyền phun trào giúp chân nguyên tăng vọt!"
            } else {
                "Cửa đá khép lại, cách biệt hồng trần huyên náo. $months tháng đả tọa hấp thu thiên địa linh khí, đạo cơ ngày càng vững chắc."
            },
            gainedExp = if (discoveredSpring) (totalExp * 1.5f).toLong() else totalExp,
            statBonusSummary = if (discoveredSpring) "Hấp thu Địa Mạch Linh Tuyền (+100 Khí Huyết vĩnh viễn)!" else "Khí tức ổn định, đan điền sung mãn.",
            gainedItemName = if (herbYield > 0) "$herbYield x Ngân Linh Thảo (Thu hoạch linh điền)" else null,
            isSuccess = true
        )
    }

    /**
     * Sinh danh sách công thức Luyện Khí.
     */
    fun generateForgingRecipes(): ImmutableList<ForgingRecipeUi> {
        return persistentListOf(
            ForgingRecipeUi(
                id = "forge_sword_1",
                name = "Thanh Trúc Phong Vân Kiếm",
                weaponType = WeaponType.FLYING_SWORD,
                grade = ItemGrade.MYSTIC,
                costSpiritStones = 120L,
                requiredMaterialDesc = "5x Hàn Thiết Khoáng + 1x Phong Tinh Thạch",
                baseStatDesc = "Công Kích +85, Tốc Độ Ngự Kiếm +15%"
            ),
            ForgingRecipeUi(
                id = "forge_armor_1",
                name = "Huyền Giáp Quy Lân Bào",
                weaponType = WeaponType.DEFENSE_ARMOR,
                grade = ItemGrade.MYSTIC,
                costSpiritStones = 150L,
                requiredMaterialDesc = "3x Yêu Thú Quy Giáp + 4x Thanh Đồng",
                baseStatDesc = "Phòng Ngự +60, Khí Huyết +300"
            ),
            ForgingRecipeUi(
                id = "forge_ring_1",
                name = "Tử Hư Giới Chỉ (Túi Trữ Vật)",
                weaponType = WeaponType.STORAGE_RING,
                grade = ItemGrade.EARTH,
                costSpiritStones = 300L,
                requiredMaterialDesc = "2x Không Gian Tinh Thạch + 5x Tinh Ngân",
                baseStatDesc = "Mở rộng túi đồ +12 ô, Thức Hải +50"
            )
        )
    }

    /**
     * Sinh danh sách công thức Chế Phù.
     */
    fun generateTalismanRecipes(): ImmutableList<TalismanRecipeUi> {
        return persistentListOf(
            TalismanRecipeUi(
                id = "tal_lightning_1",
                name = "Cửu Thiên Lôi Kích Phù",
                talismanType = TalismanType.OFFENSIVE,
                grade = ItemGrade.YELLOW,
                costSpiritStones = 40L,
                materialsDesc = "1x Hoàng Chỉ + 1x Chu Sa Tinh Dầu",
                baseEffectDesc = "Triệu hoán cuồng lôi gây 350 sát thương Lôi hệ tức thì"
            ),
            TalismanRecipeUi(
                id = "tal_diamond_1",
                name = "Kim Cương Hộ Mệnh Phù",
                talismanType = TalismanType.DEFENSIVE,
                grade = ItemGrade.YELLOW,
                costSpiritStones = 45L,
                materialsDesc = "1x Hoàng Chỉ + 1x Thạch Giáp Phấn",
                baseEffectDesc = "Tạo kết giới hộ thân chặn 500 sát thương trong 3 hiệp"
            ),
            TalismanRecipeUi(
                id = "tal_escape_1",
                name = "Thiên Lý Độn Thần Phù",
                talismanType = TalismanType.UTILITY_ESCAPE,
                grade = ItemGrade.MYSTIC,
                costSpiritStones = 90L,
                materialsDesc = "1x Ngân Chỉ + 1x Phong Chu Sa",
                baseEffectDesc = "Dịch chuyển tức thời thoát ly khỏi vòng nguy hiểm"
            )
        )
    }

    /**
     * Sinh danh sách Trận Pháp Viện.
     */
    fun generateArrayFormations(): ImmutableList<ArrayFormationUi> {
        return persistentListOf(
            ArrayFormationUi(
                id = "array_spirit_1",
                name = "Bát Quái Tụ Linh Trận Bàn",
                arrayType = ArrayFormationType.SPIRIT_GATHERING,
                grade = ItemGrade.MYSTIC,
                costSpiritStones = 200L,
                materialsDesc = "1x Trận Bàn Thô + 4x Ngũ Hành Linh Thạch",
                baseEffectDesc = "Đặt tại dã ngoại tăng 80% tốc độ tu vi khi đả tọa (duy trì 6 tháng)"
            ),
            ArrayFormationUi(
                id = "array_illusion_1",
                name = "Cửu Cung Mê Hồn Trận Kỳ",
                arrayType = ArrayFormationType.ILLUSION_DEFENSE,
                grade = ItemGrade.MYSTIC,
                costSpiritStones = 250L,
                materialsDesc = "4x Trận Kỳ + 2x Huyễn Vụ Sa",
                baseEffectDesc = "Bảo vệ vị trí dừng chân, giảm 90% tỷ lệ bị yêu thú phục kích"
            ),
            ArrayFormationUi(
                id = "array_sword_1",
                name = "Tru Tiên Diệt Ma Kiếm Trận Bàn",
                arrayType = ArrayFormationType.SWORD_STRIKE,
                grade = ItemGrade.EARTH,
                costSpiritStones = 600L,
                materialsDesc = "1x Kim Cương Trận Bàn + 8x Kiếm Khí Phù",
                baseEffectDesc = "Kích hoạt trong chiến đấu phóng vạn đạo kiếm mang sát thương cực lớn"
            )
        )
    }

    /**
     * Giải quyết Luyện Khí (Rèn Pháp Bảo) và lộ diện phần thưởng ẩn.
     */
    fun resolveForging(recipe: ForgingRecipeUi, playerFortune: Int): InteractionResultUi {
        val roll = Random.nextInt(100) + (playerFortune / 10)
        val awakenedSpirit = (roll >= 70)

        return if (roll >= 20) {
            InteractionResultUi(
                title = "Luyện Khí Đại Thành: ${recipe.name}",
                subtitle = if (awakenedSpirit) "Thức tỉnh Khí Linh sơ khai!" else "Pháp bảo tôi rèn hoàn mỹ",
                narrative = if (awakenedSpirit) {
                    "Lò rèn bùng phát kim quang chói lòa, binh khí phát xuất tiếng rên vang dội, thế mà tự sinh ra một sợi Khí Linh linh tính nhận chủ!"
                } else {
                    "Ngọn lửa dịu dần, thanh âm đe búa vang rền. Pháp bảo mới đúc sắc bén vô song, linh khí tuần hoàn hoàn mỹ."
                },
                gainedExp = 120L,
                statBonusSummary = if (awakenedSpirit) "${recipe.baseStatDesc} (+15% sát thương thức tỉnh Khí Linh)!" else recipe.baseStatDesc,
                gainedItemName = recipe.name,
                isSuccess = true
            )
        } else {
            InteractionResultUi(
                title = "Luyện Khí Thất Bại: Phế Phôi!",
                subtitle = "Hỏa hầu mất kiểm soát làm nứt phôi",
                narrative = "Nhiệt độ hỏa diễm quá cao khiến phôi khoáng thạch bị cháy sém nứt gãy. Chỉ thu hồi lại được một ít phế liệu xỉ sắt.",
                gainedExp = 25L,
                gainedSpiritStones = (recipe.costSpiritStones * 0.2f).toLong(),
                isSuccess = false
            )
        }
    }

    /**
     * Giải quyết Chế Phù và lộ diện phần thưởng ẩn.
     */
    fun resolveTalisman(recipe: TalismanRecipeUi, playerFortune: Int): InteractionResultUi {
        val roll = Random.nextInt(100) + (playerFortune / 10)
        val isCelestial = (roll >= 80)

        return if (roll >= 25) {
            InteractionResultUi(
                title = if (isCelestial) "Xuất Thần Nhập Hóa: Tiên Thiên Thần Phù!" else "Vẽ Phù Thành Công: ${recipe.name}",
                subtitle = if (isCelestial) "Phù văn tỏa hào quang kim sắc dị tượng!" else "Linh phù phong ấn trọn vẹn thần thông",
                narrative = if (isCelestial) {
                    "Ngòi bút thần thức lướt như rồng bay phượng múa, thiên địa linh khí đột ngột hội tụ vào mặt bùa, sinh ra Tiên Thiên Thần Phù cực hiếm có thể dùng nhiều lần!"
                } else {
                    "Chu sa thấm đều trên nền giấy phù, phù chú hoàn thành phát sáng nhạt rồi thu liễm linh khí, sẵn sàng sử dụng khi hữu sự."
                },
                gainedExp = 60L,
                statBonusSummary = if (isCelestial) "${recipe.baseEffectDesc} (Uy lực tăng gấp đôi x2)!" else recipe.baseEffectDesc,
                gainedItemName = if (isCelestial) "Tiên Thiên ${recipe.name}" else recipe.name,
                isSuccess = true
            )
        } else {
            InteractionResultUi(
                title = "Vẽ Phù Thất Bại: Cháy Phù Chỉ",
                subtitle = "Thần thức gián đoạn làm phù văn đứt gãy",
                narrative = "Một tia chân khí đi chệch đường nét, ngọn lửa chu sa bùng lên thiêu rụi tấm giấy phù thành tro tàn.",
                gainedExp = 15L,
                isSuccess = false
            )
        }
    }

    /**
     * Giải quyết Khắc Chế Trận Bàn / Trận Kỳ và lộ diện phần thưởng ẩn.
     */
    fun resolveArrayCrafting(formation: ArrayFormationUi, playerFortune: Int): InteractionResultUi {
        val roll = Random.nextInt(100) + (playerFortune / 10)

        return if (roll >= 20) {
            InteractionResultUi(
                title = "Bố Khắc Trận Đạo Hoàn Thành",
                subtitle = "Khắc chế thành công: ${formation.name}",
                narrative = "Từng đạo trận văn ngũ hành bát quái được khắc sâu vào trận bàn. Khi kích hoạt, trận pháp lập tức câu thông địa mạch linh khí.",
                gainedExp = 150L,
                statBonusSummary = formation.baseEffectDesc,
                gainedItemName = formation.name,
                isSuccess = true
            )
        } else {
            InteractionResultUi(
                title = "Khắc Trận Thất Bại: Vỡ Trận Bàn",
                subtitle = "Trận văn xung đột nguyên tố",
                narrative = "Các đường vân phong - lôi xung đột dữ dội, một tiếng nổ nhỏ vang lên làm rạn nứt trận bàn.",
                gainedExp = 30L,
                gainedSpiritStones = (formation.costSpiritStones * 0.15f).toLong(),
                isSuccess = false
            )
        }
    }

    /**
     * Tính toán cơ duyên ngẫu nhiên tại công trình theo Khí Vận.
     */
    fun checkFacilityFortuitousEvent(facilityType: FacilityType, playerFortune: Int, seed: Long): FacilityFortuitousEventUi? {
        val rand = Random(seed xor 0x3F91A2L)
        val triggerChance = 18 + (playerFortune / 12) // ~20% - 28%
        if (rand.nextInt(100) >= triggerChance) return null

        return when (facilityType) {
            FacilityType.PLEASURE_PAVILION -> FacilityFortuitousEventUi(
                id = "enc_pleasure_1",
                facilityType = facilityType,
                title = "Kỳ Ngộ: Khúc Nhạc Nghê Thường",
                storyNarrative = "Đang lúc phẩm trà, bỗng một nữ tử che khăn lụa trắng mang theo hương hoa nhài tiến đến, khẽ nghiêng mình hỏi đạo hữu có nhã hứng thưởng thức một khúc nhạc cổ xưa thất truyền?",
                choices = persistentListOf(
                    FortuitousChoiceUi(0, "Hân hoan lắng nghe và tặng 50 Linh thạch", "??? (Cơ duyên đốn ngộ âm luật đạo)"),
                    FortuitousChoiceUi(1, "Lịch sự từ chối để giữ tâm cảnh thanh tịnh", "??? (Tăng định lực tâm ma)")
                )
            )
            FacilityType.GAMBLING_DEN -> FacilityFortuitousEventUi(
                id = "enc_gambling_1",
                facilityType = facilityType,
                title = "Biến Cố: Lão Giả Thần Bí Đổ Thạch",
                storyNarrative = "Bên góc sòng bạc, một lão già rách rưới cầm một viên đá đen sì gạ bán: 'Tiểu hữu, lão phu nhìn thấy ngươi có duyên, viên đá này giá chỉ 100 linh thạch!'",
                choices = persistentListOf(
                    FortuitousChoiceUi(0, "Tin tưởng lão giả, bỏ 100 Linh thạch mua đá", "??? (Có thể là bảo vật hoặc đá phế)"),
                    FortuitousChoiceUi(1, "Vạch trần trò lừa bịp và rời đi", "??? (Tránh rủi ro)")
                )
            )
            FacilityType.RENTAL_CAVE_DWELLING -> FacilityFortuitousEventUi(
                id = "enc_cave_1",
                facilityType = facilityType,
                title = "Kỳ Ngộ: Di Vật Dưới Lòng Động Phủ",
                storyNarrative = "Trong lúc đả tọa, đạo hữu phát hiện vách đá phía sau rung chuyển nhè nhẹ, lộ ra một hốc đá phong ấn cổ xưa từ thời viễn cổ.",
                choices = persistentListOf(
                    FortuitousChoiceUi(0, "Dùng chân khí phá phong ấn thăm dò", "??? (Nhận di vật hoặc kích hoạt cấm chế)"),
                    FortuitousChoiceUi(1, "Gia cố phong ấn, chuyên tâm tu luyện", "??? (Bình an vô sự)")
                )
            )
            else -> null
        }
    }
}
