package io.legado.app.domain.game.east

import io.legado.app.domain.game.core.model.PowerTier
import io.legado.app.domain.game.core.model.UniversalCultivationHierarchy
import io.legado.app.domain.game.east.engine.AsymmetricBreakthroughEngine
import io.legado.app.domain.game.east.engine.BranchInitiationEngine
import io.legado.app.domain.game.east.engine.EpiphanyEngine
import io.legado.app.domain.game.east.engine.EpiphanyResult
import io.legado.app.domain.game.east.engine.InitiationResult
import io.legado.app.domain.game.east.engine.KarmicCausalityEngine
import io.legado.app.domain.game.east.engine.KungfuCompatibilityEngine
import io.legado.app.domain.game.east.engine.SubPathCombatModifierEngine
import io.legado.app.domain.game.east.model.CultivationSubPath
import io.legado.app.domain.game.east.model.DivineRank
import io.legado.app.domain.game.east.model.DivineSphere
import io.legado.app.domain.game.east.model.DivineSphereMatrix
import io.legado.app.domain.game.east.model.EastBranch
import io.legado.app.domain.game.east.model.EastRealm
import io.legado.app.ui.game.AllocatableAttribute
import io.legado.app.ui.game.CharacterUi
import io.legado.app.ui.game.CultivatedKungfuUi
import io.legado.app.ui.game.GameUiState
import io.legado.app.ui.game.ItemGrade
import io.legado.app.ui.game.avatar.AvatarDna
import io.legado.app.ui.game.avatar.ProceduralAvatarGenerator
import kotlinx.collections.immutable.persistentListOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Bộ Kiểm Thử Tự Động Toàn Diện Master Plan P112 - P120
 *
 * Kiểm tra:
 * 1. Khởi đầu Phàm nhân 100% (0 công pháp, MORTAL_UNCOMMITTED, Tier 0).
 * 2. Hệ thống cảnh giới bất đối xứng đến Đạo Tổ (UniversalCultivationHierarchy).
 * 3. Động cơ thẩm định & nhập môn 7 Đại Đạo Thống (BranchInitiationEngine).
 * 4. Ma trận Thần Đạo Cửu Phẩm & tiếp nhận sớ nguyện (DivineSphereMatrix).
 * 5. Đột phá bất đối xứng 7 đạo thống lên Đạo Tổ (AsymmetricBreakthroughEngine).
 * 6. Khóa cứng đạo thống (Ngự Thi vào Ma Đạo) & Ngoại lệ Đạo Điển Song Tu (KungfuCompatibilityEngine).
 * 7. Cơ chế Đốn Ngộ theo Ngộ Tính (EpiphanyEngine).
 * 8. Hiệu số bổ trợ chiến đấu theo Chi Nhánh Chuyên Tu (SubPathCombatModifierEngine).
 * 9. Chuỗi nhân quả thiện duyên vs báo ứng ác nghiệp (KarmicCausalityEngine).
 * 10. Sinh Avatar Động Phân Lớp 14 Z-index không crash (ProceduralAvatarGenerator).
 */
class MasterCultivationP112P120Test {

    // -------------------------------------------------------------
    // 1. KHỞI ĐẦU PHÀM NHÂN 100%
    // -------------------------------------------------------------
    @Test
    fun testMortalInitialization_pureMortalStart() {
        val gameState = GameUiState()
        val character = gameState.character

        // 1. Phải không có bất kỳ công pháp nào lúc mới sinh
        assertTrue("Khởi đầu phàm nhân danh sách công pháp phải rỗng", character.kungfuList.isEmpty())

        // 2. Thuộc nhánh Phàm Nhân Tự Do
        assertEquals(EastBranch.MORTAL_UNCOMMITTED, character.branch)

        // 3. Cảnh giới Phàm Nhân
        assertEquals(EastRealm.MORTAL, character.realm)

        // 4. PowerTier bậc 0
        assertEquals(PowerTier.TIER_0_MORTAL, character.realm.powerTier)
        assertEquals("Tier 0: Phàm Trần", character.powerTierLabel)
    }

    // -------------------------------------------------------------
    // 2. ĐỐI CHIẾU CẢNH GIỚI BẤT ĐỐI XỨNG LÊN CẤP ĐẠO TỔ
    // -------------------------------------------------------------
    @Test
    fun testUniversalCultivationHierarchy_toDaoAncestor() {
        // Kiểm tra tất cả các bậc PowerTier đều có mapping hợp lệ
        for (tier in PowerTier.entries) {
            val mapping = UniversalCultivationHierarchy.getMappingForTier(tier)
            assertNotNull("Mỗi bậc tier phải có mapping chi tiết", mapping)
        }

        // Kiểm tra đối chiếu tại đỉnh phong Tier 8B (Đạo Tổ)
        val daoAncestorMapping = UniversalCultivationHierarchy.getMappingForTier(PowerTier.TIER_8B_DAO_ANCESTOR)
        assertTrue(daoAncestorMapping.immortalQiRealm.contains("ĐẠO TỔ"))
        assertTrue(daoAncestorMapping.buddhistMeritRealm.contains("VẠN PHẬT CHI CHỦ"))
        assertTrue(daoAncestorMapping.divineFaithRealm.contains("CHÍ CAO THẦN TỔ"))
        assertTrue(daoAncestorMapping.primalBodyRealm.contains("VÔ THƯỢNG VÕ TỔ"))
        assertTrue(daoAncestorMapping.demonicBloodRealm.contains("VÔ THƯỢNG MA TỔ"))
        assertTrue(daoAncestorMapping.confucianRighteousRealm.contains("VĂN ĐẠO THỦY TỔ"))
        assertTrue(daoAncestorMapping.monsterBloodlineRealm.contains("YÊU ĐẠO THỦY TỔ"))

        // Kiểm tra hàm tra cứu theo nhánh
        val daoName = UniversalCultivationHierarchy.getRealmNameForBranch(
            EastBranch.IMMORTAL_QI,
            PowerTier.TIER_8B_DAO_ANCESTOR
        )
        assertTrue(daoName.contains("ĐẠO TỔ"))
    }

    // -------------------------------------------------------------
    // 3. THẨM ĐỊNH & NHẬP MÔN 7 ĐẠI ĐẠO THỐNG
    // -------------------------------------------------------------
    @Test
    fun testBranchInitiationEngine_conditionsAndOutcomes() {
        // Phàm nhân yếu ớt không đủ tư chất Tiên gia
        val weakMortal = CharacterUi(
            rootBone = 8,
            comprehension = 8,
            branch = EastBranch.MORTAL_UNCOMMITTED
        )
        val reqImmortal = BranchInitiationEngine.checkInitiationRequirement(weakMortal, EastBranch.IMMORTAL_QI)
        assertFalse("Phàm nhân tư chất kém không thể nhập môn Tiên Đạo", reqImmortal.isMet)
        val failResult = BranchInitiationEngine.executeInitiation(weakMortal, EastBranch.IMMORTAL_QI)
        assertTrue(failResult is InitiationResult.Failed)

        // Phàm nhân có tư chất kỳ tài nhập môn Tiên Đạo thành công
        val talentedMortal = CharacterUi(
            rootBone = 18,
            comprehension = 20,
            branch = EastBranch.MORTAL_UNCOMMITTED
        )
        val successImmortal = BranchInitiationEngine.executeInitiation(talentedMortal, EastBranch.IMMORTAL_QI)
        assertTrue(successImmortal is InitiationResult.Success)
        val successData = successImmortal as InitiationResult.Success
        assertEquals(EastBranch.IMMORTAL_QI, successData.newBranch)
        assertEquals(EastRealm.QI_LUYEN_KHI, successData.newRealm)
        assertNotNull(successData.starterKungfu)

        // Kiểm tra nhập môn Phật Đạo đòi hỏi Công Đức >= 100 và Tâm Ma thấp
        val piousMortal = CharacterUi(
            meritPoints = 150L,
            daoHeart = 60,
            innerDemon = 5f,
            branch = EastBranch.MORTAL_UNCOMMITTED
        )
        val successBuddha = BranchInitiationEngine.executeInitiation(piousMortal, EastBranch.BUDDHIST_MERIT)
        assertTrue("Đủ công đức từ bi phải nhập môn Phật Đạo thành công", successBuddha is InitiationResult.Success)
    }

    // -------------------------------------------------------------
    // 4. MA TRẬN THẦN ĐẠO CỬU PHẨM & SỚ NGUYỆN PHÀM TRẦN
    // -------------------------------------------------------------
    @Test
    fun testDivineSphereMatrix_ranksAndPrayers() {
        // 5 Thần Hệ
        assertEquals(5, DivineSphere.entries.size)
        val earthSphere = DivineSphere.EARTH_DEITY
        assertEquals("Thổ Địa Thần Hệ", earthSphere.displayName)

        // Cửu Phẩm Thần Vị
        val rank9 = DivineRank.fromGrade(9)
        assertEquals("Cửu Phẩm Hương Hỏa Sơ Khởi (Thôn Xã Chi Thần)", rank9.rankName)
        assertEquals(50L, rank9.requiredFaithPoints)

        val rankAncestor = DivineRank.RANK_SUPREME_ANCESTOR
        assertTrue(rankAncestor.rankName.contains("Chí Cao Thần Chủ"))

        // Sinh sớ nguyện chúng sinh
        val prayers = DivineSphereMatrix.generateSamplePrayers(earthSphere, 12345L)
        assertFalse("Danh sách sớ nguyện không được rỗng", prayers.isEmpty())
        val firstPrayer = prayers.first()
        assertTrue(firstPrayer.faithOffered > 0)
        assertNotNull(firstPrayer.devoteeName)
    }

    // -------------------------------------------------------------
    // 5. ĐỘT PHÁ BẤT ĐỐI XỨNG LÊN ĐẠO TỔ
    // -------------------------------------------------------------
    @Test
    fun testAsymmetricBreakthroughEngine_progression() {
        // Kiểm tra chuỗi cảnh giới Tiên Đạo: Luyện Khí -> Trúc Cơ -> ... -> Đạo Tổ
        val nextAfterLuyenKhi = AsymmetricBreakthroughEngine.getNextRealm(
            EastRealm.QI_LUYEN_KHI,
            EastBranch.IMMORTAL_QI
        )
        assertNotNull(nextAfterLuyenKhi)
        assertEquals(EastRealm.QI_TRUC_CO.realmName, nextAfterLuyenKhi?.realmName)

        // Đỉnh phong Đạo Tổ không còn cảnh giới tiếp theo
        val nextAfterDaoAncestor = AsymmetricBreakthroughEngine.getNextRealm(
            EastRealm.QI_DAO_TO,
            EastBranch.IMMORTAL_QI
        )
        assertNull("Đạo Tổ là cực hạn của vũ trụ, không còn cảnh giới kế tiếp", nextAfterDaoAncestor)

        // Thẩm định điều kiện đột phá
        val cultivator = CharacterUi(
            branch = EastBranch.IMMORTAL_QI,
            realm = EastRealm.QI_LUYEN_KHI,
            currentSpiritQi = 5000f,
            spiritStones = 2000L
        )
        val req = AsymmetricBreakthroughEngine.evaluateBreakthrough(cultivator)
        assertEquals(EastRealm.QI_TRUC_CO.realmName, req.nextRealm?.realmName)
    }

    // -------------------------------------------------------------
    // 6. KHÓA CỨNG ĐẠO THỐNG & NGOẠI LỆ ĐẠO ĐIỂN SONG TU
    // -------------------------------------------------------------
    @Test
    fun testKungfuCompatibilityEngine_exclusiveSubPathAndDualDao() {
        // Chi nhánh Ngự Thi khóa cứng vào Ma Đạo
        val corpsePath = CultivationSubPath.CORPSE_REFINING
        assertEquals(EastBranch.DEMONIC_BLOOD, corpsePath.exclusiveBranch)

        // Đệ tử Tiên Đạo không có công pháp Song Tu cố tình học Ngự Thi -> Bị cấm & Phản phệ
        val orthodoxChar = CharacterUi(
            branch = EastBranch.IMMORTAL_QI,
            kungfuList = persistentListOf()
        )
        val checkFail = KungfuCompatibilityEngine.checkSubPathCompatibility(orthodoxChar, corpsePath)
        assertFalse("Chính phái không được tùy tiện học Ngự Thi", checkFail.isCompatible)
        assertTrue(checkFail.backlashInnerDemonIncrease > 0f)

        // Đệ tử Ma Đạo học Ngự Thi -> Hoàn toàn tương thích
        val demonicChar = CharacterUi(
            branch = EastBranch.DEMONIC_BLOOD
        )
        val checkDemonicSuccess = KungfuCompatibilityEngine.checkSubPathCompatibility(demonicChar, corpsePath)
        assertTrue("Ma Đạo học Ngự Thi tương thích 100%", checkDemonicSuccess.isCompatible)

        // Đệ tử Tiên Đạo lĩnh hội Đạo Điển Song Tu "Nhất Niệm Ma Phật" -> Giải trừ khóa cứng!
        val dualDaoChar = CharacterUi(
            branch = EastBranch.IMMORTAL_QI,
            kungfuList = persistentListOf(
                CultivatedKungfuUi(
                    id = "kf_nhat_niem_ma_phat",
                    name = "Nhất Niệm Ma Phật Chân Kinh",
                    grade = ItemGrade.HEAVEN,
                    typeName = "Song Tu Đạo Điển",
                    description = "Dung hợp chính ma, vạn pháp bất xâm",
                    supportedAttributes = persistentListOf(AllocatableAttribute.SPIRIT_QI, AllocatableAttribute.ATTACK)
                )
            )
        )
        val checkDualSuccess = KungfuCompatibilityEngine.checkSubPathCompatibility(dualDaoChar, corpsePath)
        assertTrue("Đạo Điển Song Tu phải giải trừ khóa cứng đạo thống", checkDualSuccess.isCompatible)
        assertTrue(checkDualSuccess.isCrossDaoException)
    }

    // -------------------------------------------------------------
    // 7. CƠ CHẾ ĐỐN NGỘ THEO NGỘ TÍNH (EPIPHANY ENGINE)
    // -------------------------------------------------------------
    @Test
    fun testEpiphanyEngine_comprehensionDriven() {
        val highComprehensionChar = CharacterUi(
            comprehension = 80,
            branch = EastBranch.IMMORTAL_QI
        )

        // Thử nghiệm đốn ngộ với seed cố định
        val epiphany = EpiphanyEngine.rollEpiphany(
            character = highComprehensionChar,
            activityContext = "Quan sát thiên địa phong lôi",
            randSeed = 42L
        )

        assertNotNull("Đốn ngộ phải trả về kết quả hợp lệ", epiphany)
        // Kết quả có thể là NewKungfuLearned, CultivationInsight hoặc NoEpiphany
        assertTrue(
            epiphany is EpiphanyResult.NewKungfuLearned ||
                epiphany is EpiphanyResult.CultivationInsight ||
                epiphany is EpiphanyResult.NoEpiphany
        )
    }

    // -------------------------------------------------------------
    // 8. BỔ TRỢ CHIẾN ĐẤU THEO CHI NHÁNH CHUYÊN TU
    // -------------------------------------------------------------
    @Test
    fun testSubPathCombatModifierEngine_modifiers() {
        val swordMaster = CharacterUi(branch = EastBranch.IMMORTAL_QI)
        val swordModifiers = SubPathCombatModifierEngine.calculateModifiers(
            character = swordMaster,
            activeSubPath = CultivationSubPath.SWORD
        )

        // Kiếm tu nhận gia tăng sát thương, bạo kích và xuyên giáp
        assertTrue("Kiếm tu sát thương phải lớn hơn 1.0", swordModifiers.damageMultiplier > 1.0f)
        assertTrue("Kiếm tu có thêm tỷ lệ bạo kích", swordModifiers.bonusCritChance > 0f)
        assertTrue("Kiếm tu có thêm tỷ lệ xuyên giáp", swordModifiers.bonusPenetrationPercent > 0f)
        assertFalse(swordModifiers.specialTriggerEffects.isEmpty())
    }

    // -------------------------------------------------------------
    // 9. CHUỖI NHÂN QUẢ: THIỆN DUYÊN VS BÁO ỨNG
    // -------------------------------------------------------------
    @Test
    fun testKarmicCausalityEngine_karmaAndRetribution() {
        // Ác tu nghiệp chướng nặng nề (KarmaDebt >= 200) -> Kích hoạt ác nghiệp tầm thù
        val evilCultivator = CharacterUi(
            karmaDebt = 500L,
            meritPoints = 0L
        )
        // Chạy nhiều lần để kiểm tra xác suất kích hoạt
        var hasRetributionTriggered = false
        for (seed in 1L..20L) {
            val outcome = KarmicCausalityEngine.checkKarmicRipple(evilCultivator, randSeed = seed)
            if (outcome != null && outcome.isRetribution) {
                hasRetributionTriggered = true
                assertTrue(outcome.innerDemonChange > 0f)
                break
            }
        }
        assertTrue("Nghiệp chướng cao phải có khả năng kích hoạt quả báo", hasRetributionTriggered)

        // Thiện tu công đức sâu dày (Merit >= 300) -> Kích hoạt thiện duyên kỳ ngộ
        val goodCultivator = CharacterUi(
            karmaDebt = 0L,
            meritPoints = 1000L
        )
        var hasBlessingTriggered = false
        for (seed in 1L..20L) {
            val outcome = KarmicCausalityEngine.checkKarmicRipple(goodCultivator, randSeed = seed)
            if (outcome != null && !outcome.isRetribution) {
                hasBlessingTriggered = true
                assertNotNull(outcome.rewardItem)
                break
            }
        }
        assertTrue("Công đức cao phải có khả năng kích hoạt phúc duyên kỳ ngộ", hasBlessingTriggered)
    }

    // -------------------------------------------------------------
    // 10. SINH AVATAR ĐỘNG PHÂN LỚP 14 Z-INDEX
    // -------------------------------------------------------------
    @Test
    fun testProceduralAvatarGenerator_generateAndDeserialize() {
        val avatarDna = ProceduralAvatarGenerator.generateDna(
            seed = 99999L,
            isMale = true,
            age = 22,
            branch = EastBranch.IMMORTAL_QI,
            powerTier = PowerTier.TIER_2_TRANSCENDENT_MASTER
        )

        assertNotNull("AvatarDna sinh ra không được null", avatarDna)
        assertTrue("Phải đúng giới tính nam", avatarDna.isMale)
        assertNotNull(avatarDna.faceShapeId)
        assertNotNull(avatarDna.frontHairId)
        assertNotNull(avatarDna.costumeId)

        val dnaString = avatarDna.serialize()
        assertTrue("Chuỗi DNA serialize phải có dữ liệu", dnaString.isNotEmpty())

        val deserialized = AvatarDna.deserialize(dnaString)
        assertNotNull("Deserialize DNA phải thành công", deserialized)
        assertEquals(avatarDna.isMale, deserialized.isMale)
        assertEquals(avatarDna.faceShapeId, deserialized.faceShapeId)
        assertEquals(avatarDna.costumeId, deserialized.costumeId)
    }
}
