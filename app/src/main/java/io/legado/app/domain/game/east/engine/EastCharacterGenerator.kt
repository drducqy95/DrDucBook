package io.legado.app.domain.game.east.engine

import androidx.compose.runtime.Stable
import io.legado.app.domain.game.core.algorithm.CultivationMathEngine
import io.legado.app.domain.game.core.model.AiArchetype
import io.legado.app.domain.game.core.model.CultivationStats
import io.legado.app.domain.game.core.model.PowerTier
import io.legado.app.domain.game.east.model.CultivatedPath
import io.legado.app.domain.game.east.model.DaoFruit
import io.legado.app.domain.game.east.model.EastBranch
import io.legado.app.domain.game.east.model.EastOrigin
import io.legado.app.domain.game.east.model.EastRealm
import io.legado.app.domain.game.east.model.IncarnationType
import io.legado.app.domain.game.east.model.InnateTalent
import io.legado.app.domain.game.east.model.MonsterRace
import io.legado.app.domain.game.east.model.MonsterRaceCatalog
import io.legado.app.domain.game.east.model.SixRealms
import java.util.Random

/**
 * Hồ sơ Nhân Vật Người Chơi Khởi Tạo Thuật Toán Theo Lục Đạo & Kế Thừa Túc Mệnh
 */
@Stable
data class GeneratedPlayerProfile(
    val name: String,
    val daoTitle: String,
    val isMale: Boolean,
    val personality: AiArchetype = AiArchetype.CAUTIOUS,
    val realmOfSamsara: SixRealms,
    val incarnationType: IncarnationType,
    val monsterRace: MonsterRace? = null,
    val innateTalent: InnateTalent? = null,
    val origin: EastOrigin,
    val branch: EastBranch,
    val realm: EastRealm,
    val cultivatedPaths: List<CultivatedPath>,
    val stats: CultivationStats,
    val currentAge: Int,
    val maxLifespanYears: Int, // -1 nếu vô cực (cây cỏ)
    val currentLifespanYears: Int,
    val combatPower: Long,
    val spiritStones: Long,
    val startingItem: String,
    val initialNarrativeLog: String,
    val merit: Long = 0L,
    val karmaDebt: Long = 0L,
)

/**
 * Động cơ Sinh Nhân Vật & Căn Cốt Theo Lục Đạo Luân Hồi
 */
object EastCharacterGenerator {

    fun generateRandomPlayer(
        destinedRealm: SixRealms = SixRealms.HUMAN,
        previousProfile: GeneratedPlayerProfile? = null,
        activeDaoFruits: List<DaoFruit> = emptyList(),
        random: Random = Random()
    ): GeneratedPlayerProfile {
        val isMale = random.nextBoolean()
        val baseName = EastNameGenerator.generateCharacterName(isMale, random)

        // Tính bonus kế thừa túc mệnh từ kiếp trước (15% thuộc tính kiếp trước)
        val inheritedRoot = (previousProfile?.stats?.rootBone?.times(0.15f))?.toInt() ?: 0
        val inheritedComp = (previousProfile?.stats?.comprehension?.times(0.15f))?.toInt() ?: 0
        val inheritedFortune = (previousProfile?.stats?.fortune?.times(0.15f))?.toInt() ?: 0
        val inheritedDaoHeart = (previousProfile?.stats?.daoHeart?.times(0.15f))?.toInt() ?: 0

        // Tính bonus từ Đạo Quả mang theo
        val fruitRoot = activeDaoFruits.sumOf { it.rootBoneBonus }
        val fruitComp = activeDaoFruits.sumOf { it.comprehensionBonus }
        val fruitFortune = activeDaoFruits.sumOf { it.fortuneBonus }
        val fruitDaoHeart = activeDaoFruits.sumOf { it.daoHeartBonus }
        val fruitLifespan = activeDaoFruits.sumOf { it.lifespanYearsBonus }
        val fruitStones = activeDaoFruits.sumOf { it.spiritStonesBonus }

        val origins = EastOrigin.entries
        val origin = origins[random.nextInt(origins.size)]

        return when (destinedRealm) {
            // 1. THIÊN NHÂN ĐẠO: Con cái đại năng Tier 6+, sinh ra ở vạch đích
            SixRealms.DEVA -> {
                val rootBone = (85 + random.nextInt(12) + inheritedRoot + fruitRoot).coerceIn(80, 100)
                val comprehension = (85 + random.nextInt(12) + inheritedComp + fruitComp).coerceIn(80, 100)
                val fortune = (88 + random.nextInt(12) + inheritedFortune + fruitFortune).coerceIn(80, 100)
                val daoHeart = (80 + random.nextInt(15) + inheritedDaoHeart + fruitDaoHeart).coerceIn(70, 100)
                val age = 16
                val maxLifespan = 250 + fruitLifespan
                val branch = EastBranch.IMMORTAL_QI
                val realm = EastRealm.QI_LUYEN_KHI

                val stats = CultivationStats(
                    hp = 1500L, maxHp = 1500L, spiritualPower = 300L, maxSpiritualPower = 500L,
                    stamina = 120f, maxStamina = 120f, attack = 90L, defense = 80L, speed = 80L,
                    rootBone = rootBone, comprehension = comprehension, fortune = fortune,
                    daoHeart = daoHeart, innerDemon = 0, injuryLevel = 0
                )
                val combatPower = 850L
                val stones = 1000L + fruitStones
                val log = "【Thiên Nhân Giáng Sinh】Chân Linh phúc báo vô lượng, chuyển sinh làm đích tử của Tiên Nhân Tier 6! Mang thân Tiên Thiên Linh Thể, Căn cốt $rootBone điểm, Ngộ tính $comprehension điểm, khởi đầu linh thạch dồi dào!"

                GeneratedPlayerProfile(
                    name = "Tiên Tử $baseName",
                    daoTitle = "Thiên Nhân Linh Đồng",
                    isMale = isMale,
                    realmOfSamsara = destinedRealm,
                    incarnationType = IncarnationType.DEVA_CELESTIAL,
                    origin = origin,
                    branch = branch,
                    realm = realm,
                    cultivatedPaths = listOf(CultivatedPath(branch, realm, isPrimary = true)),
                    stats = stats,
                    currentAge = age,
                    maxLifespanYears = maxLifespan,
                    currentLifespanYears = maxLifespan - age,
                    combatPower = combatPower,
                    spiritStones = stones,
                    startingItem = "Thông Thiên Tiên Ngọc",
                    initialNarrativeLog = log,
                    merit = 100L
                )
            }

            // 2. NHÂN ĐẠO: Người bình thường, tiềm năng ngẫu nhiên, tự do tầm đạo
            SixRealms.HUMAN -> {
                val rootBone = (12 + random.nextInt(12) + origin.rootBoneBonus + inheritedRoot + fruitRoot).coerceIn(10, 45)
                val comprehension = (10 + random.nextInt(15) + inheritedComp + fruitComp).coerceIn(10, 45)
                val fortune = (10 + random.nextInt(15) + origin.fortuneBonus + inheritedFortune + fruitFortune).coerceIn(10, 45)
                val daoHeart = (50 + random.nextInt(30) + inheritedDaoHeart + fruitDaoHeart).coerceIn(40, 95)
                val age = 16 + random.nextInt(4)
                val maxLifespan = 80 + fruitLifespan
                val branch = EastBranch.UNCOMMITTED
                val realm = EastRealm.MORTAL

                val baseHp = 600L + rootBone * 15L
                val stats = CultivationStats(
                    hp = baseHp, maxHp = baseHp, spiritualPower = 0L, maxSpiritualPower = 50L,
                    stamina = 100f, maxStamina = 100f, attack = 30L + rootBone, defense = 20L + rootBone / 2,
                    speed = 30L + comprehension / 2, rootBone = rootBone, comprehension = comprehension,
                    fortune = fortune, daoHeart = daoHeart, innerDemon = random.nextInt(8), injuryLevel = 0
                )
                val combatPower = 180L
                val stones = (origin.initialSpiritStones + fruitStones + random.nextInt(30)).coerceAtLeast(30L)
                val log = "【Nhân Đạo Khởi Sinh】Chân Linh giáng sinh thành người phàm: [$baseName] (${origin.title}), thân mang huyết nhục phàm thai, tự do tầm đạo, căn cốt $rootBone điểm, ngộ tính $comprehension điểm."

                GeneratedPlayerProfile(
                    name = baseName,
                    daoTitle = "Phàm Thai Tự Do",
                    isMale = isMale,
                    realmOfSamsara = destinedRealm,
                    incarnationType = IncarnationType.HUMAN,
                    origin = origin,
                    branch = branch,
                    realm = realm,
                    cultivatedPaths = listOf(CultivatedPath(branch, realm, isPrimary = true)),
                    stats = stats,
                    currentAge = age,
                    maxLifespanYears = maxLifespan,
                    currentLifespanYears = maxLifespan - age,
                    combatPower = combatPower,
                    spiritStones = stones,
                    startingItem = origin.startingItem,
                    initialNarrativeLog = log
                )
            }

            // 3. SÚC SINH ĐẠO: Dã thú (60%) hoặc Cây cỏ (40%)
            SixRealms.ANIMAL_PLANT -> {
                val isPlant = random.nextFloat() < 0.40f
                if (isPlant) {
                    val plantRaces = MonsterRaceCatalog.getPlantRaces()
                    val race = plantRaces[random.nextInt(plantRaces.size)]
                    val rootBone = (20 + random.nextInt(15) + inheritedRoot + fruitRoot).coerceIn(15, 50)
                    val age = 1 + random.nextInt(80) // Cây mầm non mới mọc
                    val maxLifespan = -1 // VÔ CỰC THỌ MỆNH

                    val stats = CultivationStats(
                        hp = 1200L, maxHp = 1200L, spiritualPower = 50L, maxSpiritualPower = 150L,
                        stamina = 100f, maxStamina = 100f, attack = 15L, defense = 60L, speed = 0L,
                        rootBone = rootBone, comprehension = 20, fortune = 20, daoHeart = 80,
                        innerDemon = 0, injuryLevel = 0
                    )
                    val log = "【Súc Sinh Đạo - Cây Cỏ】Chân Linh chuyển sinh thành [${race.name}], cắm rễ bất động ngàn trượng, sở hữu thiên phú [${race.talent.name}]. Không có trần thọ nguyên, kiên trì ngàn năm để đắc đạo khai mở linh trí!"

                    GeneratedPlayerProfile(
                        name = race.name,
                        daoTitle = "Thảo Mộc Mầm Non",
                        isMale = isMale,
                        realmOfSamsara = destinedRealm,
                        incarnationType = IncarnationType.PLANT,
                        monsterRace = race,
                        innateTalent = race.talent,
                        origin = origin,
                        branch = EastBranch.MONSTER_DAO,
                        realm = EastRealm.MORTAL,
                        cultivatedPaths = listOf(CultivatedPath(EastBranch.MONSTER_DAO, EastRealm.MORTAL, isPrimary = true)),
                        stats = stats,
                        currentAge = age,
                        maxLifespanYears = maxLifespan,
                        currentLifespanYears = 999999,
                        combatPower = 150L,
                        spiritStones = 0L,
                        startingItem = "Mộc Linh Chi Căn",
                        initialNarrativeLog = log
                    )
                } else {
                    val beastRaces = MonsterRaceCatalog.getBeastRaces()
                    val race = beastRaces[random.nextInt(beastRaces.size)]
                    val rootBone = (18 + random.nextInt(15) + inheritedRoot + fruitRoot).coerceIn(15, 50)
                    val age = 2 + random.nextInt(4)
                    val maxLifespan = race.defaultLifespan + fruitLifespan

                    val stats = CultivationStats(
                        hp = 900L, maxHp = 900L, spiritualPower = 30L, maxSpiritualPower = 100L,
                        stamina = 120f, maxStamina = 120f, attack = 45L, defense = 35L, speed = 50L,
                        rootBone = rootBone, comprehension = 15, fortune = 18, daoHeart = 60,
                        innerDemon = 5, injuryLevel = 0
                    )
                    val log = "【Súc Sinh Đạo - Dã Thú】Chân Linh chuyển sinh thành [${race.name}], bẩm sinh mang theo Thiên Phú [${race.talent.name}]. Chu du sơn dã săn mồi sinh tồn, tìm linh thảo hóa hoành cốt!"

                    GeneratedPlayerProfile(
                        name = "${race.name} $baseName",
                        daoTitle = "Sơn Lâm Dị Thú",
                        isMale = isMale,
                        realmOfSamsara = destinedRealm,
                        incarnationType = IncarnationType.BEAST,
                        monsterRace = race,
                        innateTalent = race.talent,
                        origin = origin,
                        branch = EastBranch.MONSTER_DAO,
                        realm = EastRealm.MORTAL,
                        cultivatedPaths = listOf(CultivatedPath(EastBranch.MONSTER_DAO, EastRealm.MORTAL, isPrimary = true)),
                        stats = stats,
                        currentAge = age,
                        maxLifespanYears = maxLifespan,
                        currentLifespanYears = maxLifespan - age,
                        combatPower = 280L,
                        spiritStones = 20L + fruitStones,
                        startingItem = "Dã Thú Chi Trảo",
                        initialNarrativeLog = log
                    )
                }
            }

            // 4. A TU LA ĐẠO: Chiến Binh Tu La huyết sát
            SixRealms.ASURA -> {
                val rootBone = (25 + random.nextInt(15) + inheritedRoot + fruitRoot).coerceIn(20, 60)
                val stats = CultivationStats(
                    hp = 1100L, maxHp = 1100L, spiritualPower = 50L, maxSpiritualPower = 100L,
                    stamina = 140f, maxStamina = 140f, attack = 80L, defense = 40L, speed = 60L,
                    rootBone = rootBone, comprehension = 20, fortune = 15, daoHeart = 50,
                    innerDemon = 40, injuryLevel = 0
                )
                val log = "【A Tu La Giáng Thế】Chân Linh chuyển sinh thành Chiến Binh Tu La giữa huyết hải! Sát thương bạo liệt, tu luyện Sát Đạo Tu La lấy chiến nuôi chiến!"

                GeneratedPlayerProfile(
                    name = "Tu La $baseName",
                    daoTitle = "Huyết Sát Chiến Binh",
                    isMale = isMale,
                    realmOfSamsara = destinedRealm,
                    incarnationType = IncarnationType.ASURA_WARRIOR,
                    origin = origin,
                    branch = EastBranch.ASURA_SLAUGHTER,
                    realm = EastRealm.ASURA_TU_LA_BINH,
                    cultivatedPaths = listOf(CultivatedPath(EastBranch.ASURA_SLAUGHTER, EastRealm.ASURA_TU_LA_BINH, isPrimary = true)),
                    stats = stats,
                    currentAge = 18,
                    maxLifespanYears = 100 + fruitLifespan,
                    currentLifespanYears = 82,
                    combatPower = 450L,
                    spiritStones = 50L,
                    startingItem = "Huyết Sát Đoản Đao",
                    initialNarrativeLog = log,
                    karmaDebt = 50L
                )
            }

            // 5. NGẠ QUỶ ĐẠO: Ngạ Quỷ thôn phệ âm khí
            SixRealms.PRETA -> {
                val stats = CultivationStats(
                    hp = 700L, maxHp = 700L, spiritualPower = 80L, maxSpiritualPower = 200L,
                    stamina = 80f, maxStamina = 80f, attack = 40L, defense = 50L, speed = 70L,
                    rootBone = 15, comprehension = 15, fortune = 10, daoHeart = 40,
                    innerDemon = 25, injuryLevel = 0
                )
                val log = "【Ngạ Quỷ Nhập Thế】Chân Linh đày ải vào Ngạ Quỷ Đạo, thân hình khô quắt đói khát, kháng 50% sát thương vật lý, tìm kiếm mộ địa thôn phệ âm khí!"

                GeneratedPlayerProfile(
                    name = "Dạ Xoa $baseName",
                    daoTitle = "Khô Cốt Ngạ Quỷ",
                    isMale = isMale,
                    realmOfSamsara = destinedRealm,
                    incarnationType = IncarnationType.PRETA_GHOST,
                    origin = origin,
                    branch = EastBranch.GHOST_DEVOUR,
                    realm = EastRealm.GHOST_NGA_QUY,
                    cultivatedPaths = listOf(CultivatedPath(EastBranch.GHOST_DEVOUR, EastRealm.GHOST_NGA_QUY, isPrimary = true)),
                    stats = stats,
                    currentAge = 25,
                    maxLifespanYears = 120 + fruitLifespan,
                    currentLifespanYears = 95,
                    combatPower = 260L,
                    spiritStones = 10L,
                    startingItem = "U Hồn Linh",
                    initialNarrativeLog = log,
                    karmaDebt = 80L
                )
            }

            // 6. ĐỊA NGỤC ĐẠO: U Hồn khổ tu hỏa hàn ngục
            SixRealms.NARAKA -> {
                val stats = CultivationStats(
                    hp = 800L, maxHp = 800L, spiritualPower = 120L, maxSpiritualPower = 300L,
                    stamina = 100f, maxStamina = 100f, attack = 50L, defense = 80L, speed = 60L,
                    rootBone = 20, comprehension = 25, fortune = 10, daoHeart = 70,
                    innerDemon = 10, injuryLevel = 0
                )
                val log = "【Địa Ngục Rèn Hồn】Chân Linh rơi vào ngục tối, lấy thân u hồn chịu khổ ải rèn giũa chân linh tiêu trừ tội nghiệt, miễn nhiễm đòn đánh vật lý phàm trần!"

                GeneratedPlayerProfile(
                    name = "U Hồn $baseName",
                    daoTitle = "Minh Giới Khổ Hồn",
                    isMale = isMale,
                    realmOfSamsara = destinedRealm,
                    incarnationType = IncarnationType.NARAKA_SOUL,
                    origin = origin,
                    branch = EastBranch.NETHER_CULTIVATION,
                    realm = EastRealm.NETHER_U_HON,
                    cultivatedPaths = listOf(CultivatedPath(EastBranch.NETHER_CULTIVATION, EastRealm.NETHER_U_HON, isPrimary = true)),
                    stats = stats,
                    currentAge = 30,
                    maxLifespanYears = 150 + fruitLifespan,
                    currentLifespanYears = 120,
                    combatPower = 300L,
                    spiritStones = 0L,
                    startingItem = "Nghiệt Kính Tàn Phiến",
                    initialNarrativeLog = log,
                    karmaDebt = 150L
                )
            }
        }
    }
}
