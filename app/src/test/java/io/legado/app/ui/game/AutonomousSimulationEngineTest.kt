package io.legado.app.ui.game

import io.legado.app.domain.game.core.algorithm.AutonomousAction
import io.legado.app.domain.game.core.algorithm.AutonomousDecisionEngine
import io.legado.app.domain.game.core.model.AiArchetype
import io.legado.app.domain.game.core.model.MapNode
import io.legado.app.domain.game.core.model.PowerTier
import io.legado.app.domain.game.core.model.TerrainBiome
import io.legado.app.domain.game.east.model.EastBranch
import io.legado.app.domain.game.east.model.EastBreakthroughGrade
import io.legado.app.domain.game.east.model.EastRealm
import io.legado.app.domain.game.east.model.IncarnationType
import org.junit.Assert.*
import org.junit.Test
import java.util.Random

class AutonomousSimulationEngineTest {

    private fun createDummyNode(id: String, name: String, dangerLevel: Int): MapNode {
        return MapNode(
            id = id,
            universeId = "univ_east",
            name = name,
            x = 500f,
            y = 500f,
            elevation = 0.5f,
            moisture = 0.5f,
            biome = TerrainBiome.GRASSLAND,
            dangerLevel = dangerLevel
        )
    }

    private fun createDummyNpc(id: String, name: String, archetype: String): NpcUi {
        return NpcUi(
            id = id,
            name = name,
            tier = PowerTier.TIER_1_SUPERHUMAN_NOVICE,
            powerTierTitle = "Luyện Khí Viên Mãn",
            archetypeTitle = archetype,
            combatPower = 800L,
            hp = 1000L,
            maxHp = 1000L,
            age = 25,
            maxLifespan = 120,
            currentNodeId = "node_town"
        )
    }

    private fun createDummyItem(
        id: String,
        name: String,
        category: ItemCategory = ItemCategory.MATERIAL,
        quantity: Int = 1,
        effectType: ItemEffectType = ItemEffectType.SPECIAL,
        effectValue: Float = 0f
    ): InventoryItemUi {
        return InventoryItemUi(
            id = id,
            name = name,
            category = category,
            grade = ItemGrade.YELLOW,
            description = "Vật phẩm mô phỏng",
            quantity = quantity,
            iconAsset = "file:///android_asset/game/items/pill_qi.webp",
            effectType = effectType,
            effectValue = effectValue
        )
    }

    @Test
    fun emergencyHeal_whenStaminaCriticallyLow_consumesPillImmediately() {
        val char = CharacterUi(
            personality = AiArchetype.CAUTIOUS,
            currentStamina = 15f,
            maxStamina = 100f
        )
        val pill = createDummyItem(
            id = "pill_stamina",
            name = "Hồi Khí Đan",
            category = ItemCategory.PILL,
            quantity = 2,
            effectType = ItemEffectType.RESTORE_STAMINA,
            effectValue = 30f
        )
        val currentNode = createDummyNode("node_1", "Thanh Phong Lĩnh", 2)

        val action = AutonomousDecisionEngine.decideNextAction(
            character = char,
            currentNode = currentNode,
            adjacentNodes = emptyList(),
            npcsAtNode = emptyList(),
            inventoryItems = listOf(pill),
            totalInventoryCapacity = 5,
            equippedStorageArtifact = null
        )

        assertTrue("Hành vi khẩn cấp phải là EmergencyRestOrHeal", action is AutonomousAction.EmergencyRestOrHeal)
        val healAction = action as AutonomousAction.EmergencyRestOrHeal
        assertEquals("pill_stamina", healAction.pillUsed?.id)
        assertEquals(30f, healAction.staminaGain, 0.01f)
    }

    @Test
    fun cautiousArchetype_prefersSafeNodesAndAvoidsDanger() {
        val char = CharacterUi(
            personality = AiArchetype.CAUTIOUS,
            currentStamina = 90f,
            maxStamina = 100f
        )
        val currentNode = createDummyNode("node_safe", "Thường Lạc Thôn", 1)
        val adjacent = listOf(
            createDummyNode("node_town", "Bình Dương Thành", 1),
            createDummyNode("node_mountain", "Hắc Ma Lĩnh", 4)
        )

        val action = AutonomousDecisionEngine.decideNextAction(
            character = char,
            currentNode = currentNode,
            adjacentNodes = adjacent,
            npcsAtNode = emptyList(),
            inventoryItems = emptyList(),
            totalInventoryCapacity = 5,
            equippedStorageArtifact = null,
            random = Random(42)
        )

        if (action is AutonomousAction.TravelTo) {
            assertEquals("node_town", action.targetNodeId)
            assertNotEquals("node_mountain", action.targetNodeId)
        }
    }

    @Test
    fun martialManiac_huntsBeastsInDangerousWilds() {
        val char = CharacterUi(
            personality = AiArchetype.MARTIAL_MANIAC,
            currentStamina = 80f,
            maxStamina = 100f
        )
        val currentNode = createDummyNode("node_wilds", "Vạn Yêu Sơn Mạch", 4)

        val action = AutonomousDecisionEngine.decideNextAction(
            character = char,
            currentNode = currentNode,
            adjacentNodes = emptyList(),
            npcsAtNode = emptyList(),
            inventoryItems = emptyList(),
            totalInventoryCapacity = 5,
            equippedStorageArtifact = null,
            random = Random(123)
        )

        assertTrue("Võ Si tại cứ điểm nguy hiểm >= 3 phải săn quái", action is AutonomousAction.HuntBeast)
        val huntAction = action as AutonomousAction.HuntBeast
        assertTrue(huntAction.stonesReward > 0)
        assertTrue(huntAction.combatPowerGain > 0)
    }

    @Test
    fun merchantGreedy_atTownWithCrowdedInventory_sellsSurplusItemsAndUpgradesStorage() {
        val char = CharacterUi(
            personality = AiArchetype.MERCHANT_GREEDY,
            spiritStones = 450L,
            currentStamina = 80f,
            maxStamina = 100f
        )
        val currentNode = createDummyNode("node_market", "Cửu Châu Tiên Phố", 1)
        val crowdedItems = listOf(
            createDummyItem(id = "item_1", name = "Chu Huyết Thảo", quantity = 3),
            createDummyItem(id = "item_2", name = "Thiềm Thừ Bì", quantity = 2),
            createDummyItem(id = "item_3", name = "Thanh Tâm Thảo", quantity = 1),
            createDummyItem(id = "item_4", name = "Tụ Khí Đan", category = ItemCategory.PILL, quantity = 2)
        )

        val action = AutonomousDecisionEngine.decideNextAction(
            character = char,
            currentNode = currentNode,
            adjacentNodes = emptyList(),
            npcsAtNode = emptyList(),
            inventoryItems = crowdedItems,
            totalInventoryCapacity = 5,
            equippedStorageArtifact = null
        )

        assertTrue("Thương nhân tại thị trấn đầy đồ phải giao dịch thị trường", action is AutonomousAction.TradeMarket)
        val trade = action as AutonomousAction.TradeMarket
        assertNotNull("Đủ 300 linh thạch phải tự động mua Túi Càn Khôn (+10 ô)", trade.buyStorage)
        assertEquals("Túi Càn Khôn", trade.buyStorage?.name)
        assertTrue("Phải bán dược liệu dư thừa", trade.sellItems.isNotEmpty())
    }

    @Test
    fun sociableArchetype_withNpcAtNode_socializesAndDiscoversHiddenNodes() {
        val char = CharacterUi(
            personality = AiArchetype.SOCIABLE,
            currentStamina = 80f,
            maxStamina = 100f
        )
        val currentNode = createDummyNode("node_town", "Vân Thủy Tiên Trấn", 1)
        val npcs = listOf(createDummyNpc("npc_1", "Lý Thanh Phong", "Chính Đạo Trượng Nghĩa"))
        val unvisited = listOf("node_hidden_cave", "node_ancient_ruin")

        val action = AutonomousDecisionEngine.decideNextAction(
            character = char,
            currentNode = currentNode,
            adjacentNodes = emptyList(),
            npcsAtNode = npcs,
            inventoryItems = emptyList(),
            totalInventoryCapacity = 5,
            equippedStorageArtifact = null,
            unvisitedNodeIds = unvisited,
            random = Random(77)
        )

        assertTrue("Quảng Giao gặp NPC đồng node phải đàm đạo xã giao", action is AutonomousAction.Socialize)
        val soc = action as AutonomousAction.Socialize
        assertEquals("npc_1", soc.targetNpcId)
        assertTrue(soc.daoHeartGain > 0)
        assertTrue(soc.comprehensionGain > 0)
    }

    @Test
    fun breakthroughAttempt_whenQiFullAndAmbitious_attemptsHeavenBreakthrough() {
        val char = CharacterUi(
            personality = AiArchetype.AMBITIOUS,
            realm = EastRealm.QI_LUYEN_KHI,
            branch = EastBranch.IMMORTAL_QI,
            currentSpiritQi = 95f,
            maxSpiritQi = 100f,
            currentStamina = 90f,
            maxStamina = 100f
        )
        val currentNode = createDummyNode("node_1", "Linh Đan Đỉnh", 2)

        val action = AutonomousDecisionEngine.decideNextAction(
            character = char,
            currentNode = currentNode,
            adjacentNodes = emptyList(),
            npcsAtNode = emptyList(),
            inventoryItems = emptyList(),
            totalInventoryCapacity = 5,
            equippedStorageArtifact = null
        )

        assertTrue("Dã tâm khi linh khí đầy phải xung kích đột phá", action is AutonomousAction.AttemptBreakthrough)
        val bt = action as AutonomousAction.AttemptBreakthrough
        assertEquals(EastBreakthroughGrade.HEAVEN_DAO, bt.grade)
    }

    @Test
    fun plantIncarnation_neverTravels_alwaysMeditatesOrSurvives() {
        val char = CharacterUi(
            incarnationType = IncarnationType.PLANT,
            personality = AiArchetype.MARTIAL_MANIAC,
            currentStamina = 100f,
            maxStamina = 100f
        )
        val currentNode = createDummyNode("node_cliff", "Thiên Diệp Nhai", 2)
        val adjacent = listOf(createDummyNode("node_adjacent", "Hạ Phân Vực", 2))

        val action = AutonomousDecisionEngine.decideNextAction(
            character = char,
            currentNode = currentNode,
            adjacentNodes = adjacent,
            npcsAtNode = emptyList(),
            inventoryItems = emptyList(),
            totalInventoryCapacity = 5,
            equippedStorageArtifact = null
        )

        assertFalse("Thảo mộc cắm rễ tuyệt đối không được di chuyển", action is AutonomousAction.TravelTo)
        assertTrue("Thảo mộc phải đả tọa tĩnh tọa hấp thu linh mạch", action is AutonomousAction.Meditate)
    }
}
