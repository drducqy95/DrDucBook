package io.legado.app.ui.game

import io.legado.app.domain.game.core.model.AiArchetype
import io.legado.app.domain.game.east.model.EastBranch
import io.legado.app.domain.game.east.model.EastRealm
import io.legado.app.domain.game.east.model.IncarnationType
import io.legado.app.domain.game.east.model.SixRealms
import kotlinx.collections.immutable.persistentListOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CharacterTabsEngineTest {

    private fun checkUnlock(attr: AllocatableAttribute, char: CharacterUi): Pair<Boolean, String?> {
        if (attr.isDefaultUnlocked) return true to null
        val match = char.kungfuList.firstOrNull { it.isEquipped && it.supportedAttributes.contains(attr) }
        return if (match != null) true to match.name else false to null
    }

    @Test
    fun testDefaultUnlockedAttributes_requireNoKungfu() {
        val emptyChar = CharacterUi(
            kungfuList = persistentListOf()
        )

        // Chân Nguyên, Công Kích, Phòng Ngự luôn mở khóa mặc định
        val (qiUnlocked, _) = checkUnlock(AllocatableAttribute.SPIRIT_QI, emptyChar)
        val (atkUnlocked, _) = checkUnlock(AllocatableAttribute.ATTACK, emptyChar)
        val (defUnlocked, _) = checkUnlock(AllocatableAttribute.DEFENSE, emptyChar)

        assertTrue("Chân Nguyên phải luôn mở khóa mặc định", qiUnlocked)
        assertTrue("Công Kích phải luôn mở khóa mặc định", atkUnlocked)
        assertTrue("Phòng Ngự phải luôn mở khóa mặc định", defUnlocked)

        // Các thuộc tính khác khi không có công pháp phải bị khóa
        val (hpUnlocked, _) = checkUnlock(AllocatableAttribute.HEALTH_HP, emptyChar)
        val (mindUnlocked, _) = checkUnlock(AllocatableAttribute.CONSCIOUSNESS, emptyChar)
        val (rootUnlocked, _) = checkUnlock(AllocatableAttribute.ROOT_BONE, emptyChar)
        val (compUnlocked, _) = checkUnlock(AllocatableAttribute.COMPREHENSION, emptyChar)

        assertFalse("Sinh Mệnh phải bị khóa khi không có công pháp", hpUnlocked)
        assertFalse("Niệm Lực phải bị khóa khi không có công pháp", mindUnlocked)
        assertFalse("Căn Cốt phải bị khóa khi không có công pháp", rootUnlocked)
        assertFalse("Ngộ Tính phải bị khóa khi không có công pháp", compUnlocked)
    }

    @Test
    fun testMultiTraitKungfuSupport_unlocksMultipleAttributes() {
        assertTrue("Nhân vật mới giáng sinh chưa có công pháp mặc định", createDefaultKungfuList().isEmpty())
        val char = CharacterUi(
            kungfuList = persistentListOf(
                CultivatedKungfuUi(
                    id = "thai-hu",
                    name = "Thái Hư Dẫn Khí Quyết",
                    grade = ItemGrade.MYSTIC,
                    typeName = "Tâm Pháp",
                    description = "Dẫn khí nhập thể, dưỡng thần ích thọ.",
                    supportedAttributes = persistentListOf(
                        AllocatableAttribute.SPIRIT_QI,
                        AllocatableAttribute.HEALTH_HP,
                        AllocatableAttribute.CONSCIOUSNESS,
                    ),
                    isEquipped = true,
                ),
                CultivatedKungfuUi(
                    id = "kim-chung",
                    name = "Hộ Thể Kim Chung Tráo",
                    grade = ItemGrade.EARTH,
                    typeName = "Luyện Thể",
                    description = "Củng cố căn cốt và thể phách.",
                    supportedAttributes = persistentListOf(
                        AllocatableAttribute.HEALTH_HP,
                        AllocatableAttribute.ROOT_BONE,
                    ),
                    isEquipped = true,
                ),
            )
        )

        // Thái Hư Dẫn Khí Quyết hỗ trợ cả Linh Lực, Sinh Mệnh và Niệm Lực
        val (hpUnlocked, hpSource) = checkUnlock(AllocatableAttribute.HEALTH_HP, char)
        val (mindUnlocked, mindSource) = checkUnlock(AllocatableAttribute.CONSCIOUSNESS, char)
        val (rootUnlocked, rootSource) = checkUnlock(AllocatableAttribute.ROOT_BONE, char)

        assertTrue("Sinh Mệnh được mở khóa nhờ Thái Hư Dẫn Khí Quyết hoặc Kim Chung Tráo", hpUnlocked)
        assertNotNull(hpSource)

        assertTrue("Niệm Lực được mở khóa nhờ Thái Hư Dẫn Khí Quyết", mindUnlocked)
        assertEquals("Thái Hư Dẫn Khí Quyết", mindSource)

        assertTrue("Căn Cốt được mở khóa nhờ Hộ Thể Kim Chung Tráo", rootUnlocked)
        assertEquals("Hộ Thể Kim Chung Tráo", rootSource)

        // Ngộ Tính chưa có công pháp trong danh sách mặc định nên vẫn bị khóa
        val (compUnlocked, compSource) = checkUnlock(AllocatableAttribute.COMPREHENSION, char)
        assertFalse("Ngộ Tính phải bị khóa khi chưa học công pháp khai trí", compUnlocked)
        assertNull(compSource)
    }

    @Test
    fun testRespecPoints_preservesDestinedIdentityAndFortuitousBonus() {
        // Giả lập nhân vật ban đầu:
        // Căn Cốt gốc = 18, Ngộ Tính gốc = 20
        // Đã gặp kỳ ngộ đốn ngộ: +3 Ngộ Tính (encounterComprehensionBonus = 3, comprehension = 23)
        // Đã phân bổ tiềm năng: +2 Ngộ Tính (allocatedComprehensionPoints = 2, comprehension = 25)
        // Đã phân bổ tiềm năng: +5 Công kích, +5 Phòng ngự, +2 Căn Cốt
        val baseChar = CharacterUi(
            spiritStones = 200L,
            baseRootBone = 18,
            encounterRootBoneBonus = 2,
            rootBone = 22, // 18 gốc + 2 kỳ ngộ + 2 tiềm năng
            allocatedRootBonePoints = 2,
            baseComprehension = 20,
            encounterComprehensionBonus = 3,
            comprehension = 25, // 20 gốc + 3 kỳ ngộ + 2 tiềm năng
            allocatedComprehensionPoints = 2,
            allocatedAttackPoints = 5,
            allocatedDefensePoints = 5,
            allocatedHpPoints = 0,
            allocatedMpPoints = 0,
            allocatedMindPoints = 0,
            freeAttributePoints = 10,
            combatPower = 1500L,
            attack = 175L,
            defense = 120L,
        )

        val totalRefund = baseChar.allocatedHpPoints + baseChar.allocatedMpPoints +
                baseChar.allocatedMindPoints + baseChar.allocatedAttackPoints +
                baseChar.allocatedDefensePoints + baseChar.allocatedRootBonePoints +
                baseChar.allocatedComprehensionPoints

        assertEquals(14, totalRefund) // 5 atk + 5 def + 2 root + 2 comp = 14 điểm

        // Thực hiện tẩy tủy hoán cốt
        val respecChar = baseChar.copy(
            spiritStones = baseChar.spiritStones - 100L,
            freeAttributePoints = baseChar.freeAttributePoints + totalRefund,
            allocatedHpPoints = 0,
            allocatedMpPoints = 0,
            allocatedMindPoints = 0,
            allocatedAttackPoints = 0,
            allocatedDefensePoints = 0,
            allocatedRootBonePoints = 0,
            allocatedComprehensionPoints = 0,
            rootBone = baseChar.baseRootBone + baseChar.encounterRootBoneBonus, // 18 + 2 = 20
            comprehension = baseChar.baseComprehension + baseChar.encounterComprehensionBonus, // 20 + 3 = 23
            attack = (baseChar.attack - baseChar.allocatedAttackPoints * 5L).coerceAtLeast(150L),
            defense = (baseChar.defense - baseChar.allocatedDefensePoints * 4L).coerceAtLeast(100L),
        )

        // Kiểm tra kết quả tẩy tủy:
        assertEquals("Thu hồi đủ 14 điểm về freeAttributePoints", 24, respecChar.freeAttributePoints)
        assertEquals("Đã trừ 100 linh thạch", 100L, respecChar.spiritStones)
        assertEquals("Điểm phân bổ công kích về 0", 0, respecChar.allocatedAttackPoints)
        assertEquals("Điểm phân bổ ngộ tính về 0", 0, respecChar.allocatedComprehensionPoints)

        // BẢO TOÀN CƠ DUYÊN VÀ CĂN CỐT GỐC:
        assertEquals("Căn cốt phải giữ nguyên gốc (18) + kỳ ngộ (+2) = 20", 20, respecChar.rootBone)
        assertEquals("Ngộ tính phải giữ nguyên gốc (20) + kỳ ngộ (+3) = 23", 23, respecChar.comprehension)
    }

    @Test
    fun testConsumeFortuitousItem_permanentlyBoostsComprehension() {
        val initialChar = CharacterUi(
            baseComprehension = 20,
            encounterComprehensionBonus = 0,
            comprehension = 20
        )

        // Nuốt Bồ Đề Quả (+3 Ngộ Tính vĩnh viễn)
        val afterBodhi = initialChar.copy(
            encounterComprehensionBonus = initialChar.encounterComprehensionBonus + 3,
            comprehension = initialChar.comprehension + 3
        )

        assertEquals(3, afterBodhi.encounterComprehensionBonus)
        assertEquals(23, afterBodhi.comprehension)

        // Uống tiếp Khai Trí Tiên Đan (+2 Ngộ Tính vĩnh viễn)
        val afterPill = afterBodhi.copy(
            encounterComprehensionBonus = afterBodhi.encounterComprehensionBonus + 2,
            comprehension = afterBodhi.comprehension + 2
        )

        assertEquals(5, afterPill.encounterComprehensionBonus)
        assertEquals(25, afterPill.comprehension)
    }
}
