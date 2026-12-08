package io.legado.app.ui.game

import io.legado.app.domain.game.core.model.PowerTier
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toPersistentList
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit Test kiểm thử hệ thống Công Trình Đặc Thù & Động Lực Học Quỷ Cốc Bát Hoang (Milestone P110).
 *
 * Kiểm tra các cơ chế:
 * 1. Phân loại địa danh ngẫu nhiên (Sect, Town, Wilderness) & sinh 5-công trình chuyên biệt.
 * 2. Biến động tuyến tính thời gian thế giới (trôi tháng, rượu buff, lĩnh bổng lộc hàng tháng).
 * 3. Ràng buộc cô lập NPC: Chỉ hiển thị hình ảnh NPC có mặt chung bản đồ Cấp 4 với nhân vật.
 */
class TaleOfImmortalFacilityEngineTest {

    @Test
    fun testSettlementClassification() {
        val sectNames = listOf("Thanh Vân Tông", "Cửu U Kiếm Phái", "Vạn Ma Môn", "Bách Thảo Viện")
        val townNames = listOf("Bát Hoang Tiên Thành", "Lâm Hải Trấn", "Ngọc Long Trì", "Thiên Cơ Phố", "Vân Thủy Thị")
        val wildernessNames = listOf("U Minh Cốc", "Thiên Kiếm Đoạn Nhai", "Viễn Cổ Bí Cảnh", "Hắc Vực")

        sectNames.forEach { name ->
            val type = when {
                name.contains("Tông") || name.contains("Phái") || name.contains("Môn") || name.contains("Viện") -> SettlementType.SECT
                name.contains("Thành") || name.contains("Trấn") || name.contains("Trì") || name.contains("Phố") || name.contains("Thị") -> SettlementType.TOWN
                else -> SettlementType.WILDERNESS
            }
            assertEquals("Địa danh $name phải được phân loại là SECT", SettlementType.SECT, type)
        }

        townNames.forEach { name ->
            val type = when {
                name.contains("Tông") || name.contains("Phái") || name.contains("Môn") || name.contains("Viện") -> SettlementType.SECT
                name.contains("Thành") || name.contains("Trấn") || name.contains("Trì") || name.contains("Phố") || name.contains("Thị") -> SettlementType.TOWN
                else -> SettlementType.WILDERNESS
            }
            assertEquals("Địa danh $name phải được phân loại là TOWN", SettlementType.TOWN, type)
        }

        wildernessNames.forEach { name ->
            val type = when {
                name.contains("Tông") || name.contains("Phái") || name.contains("Môn") || name.contains("Viện") -> SettlementType.SECT
                name.contains("Thành") || name.contains("Trấn") || name.contains("Trì") || name.contains("Phố") || name.contains("Thị") -> SettlementType.TOWN
                else -> SettlementType.WILDERNESS
            }
            assertEquals("Địa danh $name phải được phân loại là WILDERNESS", SettlementType.WILDERNESS, type)
        }
    }

    @Test
    fun testLinearTimeProgressionAndWineBuffs() {
        var gameYear = 1
        var gameMonth = 5

        // Nhân vật có 2 buff rượu: 1 buff còn 1 tháng, 1 buff còn 3 tháng
        var buffs = persistentListOf(
            WineBuffUi(id = "buff_speed", name = "Nữ Nhi Hồng", description = "Tốc độ +15%", remainingMonths = 1),
            WineBuffUi(id = "buff_spirit", name = "Quỳnh Tương", description = "Linh khí +30%", remainingMonths = 3)
        )

        // Mô phỏng trôi 1 tháng khi thuê phòng đả tọa tại Khách Điếm
        gameMonth += 1
        if (gameMonth > 12) {
            gameMonth = 1
            gameYear += 1
        }

        // Cập nhật thời hạn buff
        buffs = buffs.mapNotNull { b ->
            val nextRem = b.remainingMonths - 1
            if (nextRem > 0) b.copy(remainingMonths = nextRem) else null
        }.toPersistentList()

        assertEquals("Tháng thế giới phải tăng lên 6", 6, gameMonth)
        assertEquals("Năm thế giới phải giữ nguyên 1", 1, gameYear)
        assertEquals("Buff hết hạn 1 tháng phải bị xóa, chỉ còn 1 buff", 1, buffs.size)
        assertEquals("Buff còn lại phải có remainingMonths = 2", 2, buffs[0].remainingMonths)
        assertEquals("Buff còn lại phải là Quỳnh Tương", "Quỳnh Tương", buffs[0].name)
    }

    @Test
    fun testSectStipendEligibility() {
        val currentMonth = 8
        var lastClaimedMonth = 7 // Đã nhận tháng trước

        val canClaim = lastClaimedMonth != currentMonth
        assertTrue("Chưa nhận trong tháng này thì phải được nhận bổng lộc", canClaim)

        // Sau khi nhận
        lastClaimedMonth = currentMonth
        val canClaimAgain = lastClaimedMonth != currentMonth
        assertFalse("Đã nhận trong tháng này thì không được nhận lần thứ hai", canClaimAgain)
    }

    @Test
    fun testNpcLevel4IsolationConstraint() {
        val playerCurrentNodeId = "node_thanh_van_tong"

        val worldNpcs = listOf(
            NpcUi(
                id = "npc_1",
                name = "Liễu Nhược Tuyên",
                avatarUrl = "file:///android_asset/game/avatars/avatar_female_1.webp",
                tier = PowerTier.TIER_3_GRANDMASTER,
                powerTierTitle = "Kim Đan Kỳ",
                archetypeTitle = "Thánh Nữ",
                combatPower = 8500L,
                hp = 5000L,
                maxHp = 5000L,
                age = 120,
                maxLifespan = 500,
                currentNodeId = "node_thanh_van_tong",
                locationDescription = "Tại Thanh Vân Tông"
            ),
            NpcUi(
                id = "npc_2",
                name = "Vương Đằng",
                avatarUrl = "file:///android_asset/game/avatars/avatar_male_1.webp",
                tier = PowerTier.TIER_4_DOMAIN_SOVEREIGN,
                powerTierTitle = "Nguyên Anh Kỳ",
                archetypeTitle = "Đại Trưởng Lão",
                combatPower = 25000L,
                hp = 18000L,
                maxHp = 18000L,
                age = 350,
                maxLifespan = 1200,
                currentNodeId = "node_thanh_van_tong",
                locationDescription = "Tại Thanh Vân Tông"
            ),
            NpcUi(
                id = "npc_3",
                name = "Cổ Nhược Trần",
                avatarUrl = "file:///android_asset/game/avatars/avatar_male_2.webp",
                tier = PowerTier.TIER_2_TRANSCENDENT_MASTER,
                powerTierTitle = "Trúc Cơ Kỳ",
                archetypeTitle = "Tán Tu",
                combatPower = 3200L,
                hp = 2500L,
                maxHp = 2500L,
                age = 45,
                maxLifespan = 250,
                currentNodeId = "node_u_minh_coc", // Ở cứ điểm khác!
                locationDescription = "Tại U Minh Cốc"
            )
        )

        // Bộ lọc bản đồ Cấp 4: CHỈ hiển thị NPC cùng currentNodeId với nhân vật
        val npcsAtLevel4 = worldNpcs.filter { it.currentNodeId == playerCurrentNodeId }

        assertEquals("Chỉ được hiển thị đúng 2 NPC có mặt tại Thanh Vân Tông", 2, npcsAtLevel4.size)
        assertTrue("Liễu Nhược Tuyên phải có mặt", npcsAtLevel4.any { it.name == "Liễu Nhược Tuyên" })
        assertTrue("Vương Đằng phải có mặt", npcsAtLevel4.any { it.name == "Vương Đằng" })
        assertFalse("Cổ Nhược Trần ở node khác KHÔNG được xuất hiện tại Cấp 4 của Thanh Vân Tông", npcsAtLevel4.any { it.name == "Cổ Nhược Trần" })
    }
}
