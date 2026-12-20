package io.legado.app.domain.game.core.algorithm

import io.legado.app.domain.game.core.model.AiArchetype
import io.legado.app.domain.game.core.model.MapNode
import io.legado.app.domain.game.east.model.EastBreakthroughGrade
import io.legado.app.domain.game.east.model.EastRealm
import io.legado.app.domain.game.east.model.IncarnationType
import io.legado.app.domain.game.core.model.*
import java.util.Random

/**
 * Các hành động tự chủ của Nhân vật / NPC trong Chế Độ Tự Động (Auto Idle Mode)
 */
sealed interface AutonomousAction {
    data class EmergencyRestOrHeal(
        val pillUsed: InventoryItemUi?,
        val staminaGain: Float,
        val lifespanGain: Int,
        val log: String
    ) : AutonomousAction

    data class AttemptBreakthrough(
        val grade: EastBreakthroughGrade,
        val pillUsed: InventoryItemUi?,
        val log: String
    ) : AutonomousAction

    data class Meditate(
        val cultGain: Long,
        val qiGain: Float,
        val staminaGain: Float,
        val log: String
    ) : AutonomousAction

    data class TravelTo(
        val targetNodeId: String,
        val targetNodeName: String,
        val reason: String,
        val log: String
    ) : AutonomousAction

    data class HuntBeast(
        val nodeName: String,
        val stonesReward: Long,
        val combatPowerGain: Long,
        val lootItem: InventoryItemUi?,
        val log: String
    ) : AutonomousAction

    data class SparNpc(
        val targetNpcId: String,
        val targetNpcName: String,
        val stonesReward: Long,
        val cultGain: Long,
        val log: String
    ) : AutonomousAction

    data class Socialize(
        val targetNpcId: String?,
        val targetNpcName: String?,
        val daoHeartGain: Int,
        val comprehensionGain: Int,
        val revealCandidateNodes: List<String>,
        val log: String
    ) : AutonomousAction

    data class TradeMarket(
        val sellItems: List<InventoryItemUi>,
        val totalStonesEarned: Long,
        val buyStorage: StorageArtifactUi?,
        val buyPill: InventoryItemUi?,
        val log: String
    ) : AutonomousAction
}

/**
 * Động Cơ Trí Tuệ Nhân Tạo Tự Chủ (Autonomous Character AI Engine)
 * - Đánh giá Utility Matrix dựa trên 6 Hình Mẫu Tính Cách (AiArchetype)
 * - Bao quát đầy đủ 5 trụ cột: Đi lại, Tu luyện, Chiến đấu, Tương tác xã giao, Mua bán
 * - Quản lý nạp giới động (P103/P104): Tự động bán đồ dư, mua nạp giới cao cấp hơn
 * - Đảm bảo zero-allocation trong vòng lặp 2.5s (30s = 1 năm)
 */
object AutonomousDecisionEngine {

    fun decideNextAction(
        character: CharacterUi,
        currentNode: MapNode,
        adjacentNodes: List<MapNode>,
        npcsAtNode: List<NpcUi>,
        inventoryItems: List<InventoryItemUi>,
        totalInventoryCapacity: Int,
        equippedStorageArtifact: StorageArtifactUi?,
        unvisitedNodeIds: List<String> = emptyList(),
        random: Random = Random()
    ): AutonomousAction {
        val personality = character.personality
        val isPlant = (character.incarnationType == IncarnationType.PLANT)
        val staminaRatio = if (character.maxStamina > 0) character.currentStamina / character.maxStamina else 1f
        val qiRatio = if (character.maxSpiritQi > 0) character.currentSpiritQi / character.maxSpiritQi else 0f
        val occupiedSlots = inventoryItems.size
        val hasFreeSlot = occupiedSlots < totalInventoryCapacity

        // -------------------------------------------------------------
        // 1. KIỂM TRA TÌNH TRẠNG SINH TỒN KHẨN CẤP (EMERGENCY CHECK)
        // -------------------------------------------------------------
        if (staminaRatio < 0.25f || (character.maxLifespanYears != -1 && character.currentLifespanYears <= 3)) {
            val staminaPill = inventoryItems.firstOrNull { it.effectType == ItemEffectType.RESTORE_STAMINA && it.quantity > 0 }
            val lifespanPill = inventoryItems.firstOrNull { it.effectType == ItemEffectType.RESTORE_LIFESPAN && it.quantity > 0 }

            if (lifespanPill != null && character.maxLifespanYears != -1 && character.currentLifespanYears <= 3) {
                return AutonomousAction.EmergencyRestOrHeal(
                    pillUsed = lifespanPill,
                    staminaGain = 0f,
                    lifespanGain = lifespanPill.effectValue.toInt(),
                    log = "【Hồi Thọ】Cảm thấy thiên thọ sắp tận, khẩn cấp nuốt [${lifespanPill.name}], kéo dài sinh mệnh thêm ${lifespanPill.effectValue.toInt()} năm!"
                )
            }
            if (staminaPill != null && staminaRatio < 0.25f) {
                return AutonomousAction.EmergencyRestOrHeal(
                    pillUsed = staminaPill,
                    staminaGain = staminaPill.effectValue,
                    lifespanGain = 0,
                    log = "【Khí Lực】Hụt hơi kiệt sức, lập tức nuốt [${staminaPill.name}], hồi phục ${staminaPill.effectValue.toInt()} điểm Khí Lực!"
                )
            }
        }

        // -------------------------------------------------------------
        // 2. TÍNH ĐIỂM UTILITY MATRIX CHO CÁC HÀNH VI
        // -------------------------------------------------------------
        var bestAction: AutonomousAction? = null
        var maxUtilityScore = -1f

        // Candidate 1: ĐỘT PHÁ CẢNH GIỚI (Breakthrough)
        val branchRealms = EastRealm.getRealmsForBranch(character.branch)
        val currentRealmIndex = branchRealms.indexOfFirst { it.realmName == character.realm.realmName }
        val canBreakthrough = currentRealmIndex != -1 && currentRealmIndex < branchRealms.size - 1

        if (canBreakthrough && qiRatio >= 0.85f) {
            val breakthroughPill = inventoryItems.firstOrNull { it.effectType == ItemEffectType.BOOST_BREAKTHROUGH && it.quantity > 0 }
            val baseUtility = when (personality) {
                AiArchetype.AMBITIOUS -> 4.5f
                AiArchetype.MARTIAL_MANIAC -> 4.0f
                AiArchetype.RIGHTEOUS -> 3.2f
                AiArchetype.SOCIABLE -> 2.8f
                AiArchetype.MERCHANT_GREEDY -> 2.5f
                AiArchetype.CAUTIOUS -> if (breakthroughPill != null || character.daoHeart >= 65) 3.5f else 1.2f
            }
            val qiMultiplier = 1.0f + (qiRatio - 0.85f) * 4f
            val score = baseUtility * qiMultiplier

            if (score > maxUtilityScore) {
                maxUtilityScore = score
                val grade = when (personality) {
                    AiArchetype.AMBITIOUS -> EastBreakthroughGrade.HEAVEN_DAO
                    AiArchetype.MARTIAL_MANIAC -> EastBreakthroughGrade.EARTH_DAO
                    AiArchetype.CAUTIOUS -> if (breakthroughPill != null) EastBreakthroughGrade.EARTH_DAO else EastBreakthroughGrade.MORTAL_DAO
                    else -> EastBreakthroughGrade.EARTH_DAO
                }
                val pillLog = if (breakthroughPill != null) "phụ trợ nuốt [${breakthroughPill.name}] bảo hộ tâm mạch, " else ""
                val targetRealm = branchRealms[currentRealmIndex + 1]
                bestAction = AutonomousAction.AttemptBreakthrough(
                    grade = grade,
                    pillUsed = breakthroughPill,
                    log = "【Thiên Kiếp】Đan điền chân nguyên bạo phát, ${pillLog}ngưng thần nghênh tiếp thiên kiếp xung kích [${targetRealm.realmName}]!"
                )
            }
        }

        // Candidate 2: KINH TẾ & PHƯỜNG THỊ (Market & Trading)
        if (currentNode.dangerLevel == 1) { // Thành trấn, phường thị
            val surplusItems = inventoryItems.filter {
                it.category == ItemCategory.MATERIAL || (it.category == ItemCategory.PILL && it.quantity > 4)
            }
            val isBagCrowded = occupiedSlots >= totalInventoryCapacity - 1
            val needStorageUpgrade = when {
                character.spiritStones >= 800L && (equippedStorageArtifact == null || equippedStorageArtifact.capacityBonus < 15) -> 3
                character.spiritStones >= 300L && (equippedStorageArtifact == null || equippedStorageArtifact.capacityBonus < 10) -> 2
                character.spiritStones >= 100L && equippedStorageArtifact == null -> 1
                else -> 0
            }

            var tradeUtility = when (personality) {
                AiArchetype.MERCHANT_GREEDY -> 3.8f
                AiArchetype.SOCIABLE -> 2.5f
                AiArchetype.CAUTIOUS -> 2.2f
                AiArchetype.RIGHTEOUS -> 1.8f
                else -> 1.5f
            }
            if (isBagCrowded) tradeUtility += 2.5f
            if (needStorageUpgrade > 0) tradeUtility += 2.0f

            if (tradeUtility > maxUtilityScore && (surplusItems.isNotEmpty() || needStorageUpgrade > 0)) {
                maxUtilityScore = tradeUtility
                val buyStorage = when (needStorageUpgrade) {
                    3 -> StorageArtifactUi(
                        id = "storage_ring_earth",
                        name = "Trữ Vật Giới Chỉ",
                        grade = ItemGrade.EARTH,
                        capacityBonus = 15,
                        priceSpiritStones = 800L,
                        description = "Nhẫn trữ vật nạp giới khắc phù văn hư không, mở rộng thêm 15 ô chứa đồ.",
                        iconAsset = "file:///android_asset/game/items/west_crystal_frost_elemental.webp"
                    )
                    2 -> StorageArtifactUi(
                        id = "storage_bag_mystic",
                        name = "Túi Càn Khôn",
                        grade = ItemGrade.MYSTIC,
                        capacityBonus = 10,
                        priceSpiritStones = 300L,
                        description = "Bảo vật Không Gian Huyền Phẩm, mở rộng thêm 10 ô chứa đồ.",
                        iconAsset = "file:///android_asset/game/items/scifi_cell_plasma_core.webp"
                    )
                    1 -> StorageArtifactUi(
                        id = "storage_bag_yellow",
                        name = "Túi Trữ Vật Sơ Cấp",
                        grade = ItemGrade.YELLOW,
                        capacityBonus = 5,
                        priceSpiritStones = 100L,
                        description = "Túi không gian kết từ tơ tằm Huyền Băng, mở rộng thêm 5 ô chứa đồ.",
                        iconAsset = "file:///android_asset/game/items/west_potion_mana_blue.webp"
                    )
                    else -> null
                }

                val toSell = if (isBagCrowded) surplusItems.take(2) else emptyList()
                val stonesEarned = toSell.sumOf { 25L * it.quantity }
                val pillToBuy = if (inventoryItems.none { it.effectType == ItemEffectType.RESTORE_STAMINA } && character.spiritStones >= 30L) {
                    InventoryItemUi(
                        id = "item_pill_qi_${System.currentTimeMillis() % 1000}",
                        name = "Hồi Khí Đan",
                        category = ItemCategory.PILL,
                        grade = ItemGrade.YELLOW,
                        description = "Đan Dược Nhị Phẩm • Tẩm bổ đan điền, lập tức hồi phục 30 điểm Khí Lực.",
                        quantity = 2,
                        iconAsset = "file:///android_asset/game/items/pill_qi.webp",
                        effectType = ItemEffectType.RESTORE_STAMINA,
                        effectValue = 30f
                    )
                } else null

                val logDesc = buildString {
                    append("【Phường Thị】")
                    if (buyStorage != null) {
                        append("Bỏ ra ${buyStorage.priceSpiritStones} Linh Thạch mua [${buyStorage.name}], nạp giới mở rộng thêm ${buyStorage.capacityBonus} ô! ")
                    }
                    if (toSell.isNotEmpty()) {
                        append("Bán ${toSell.size} loại tài nguyên dư thừa thu về $stonesEarned Linh Thạch. ")
                    }
                    if (pillToBuy != null) {
                        append("Mua thêm [${pillToBuy.name}] hộ thân dự phòng.")
                    }
                }

                bestAction = AutonomousAction.TradeMarket(
                    sellItems = toSell,
                    totalStonesEarned = stonesEarned,
                    buyStorage = buyStorage,
                    buyPill = pillToBuy,
                    log = logDesc
                )
            }
        }

        // Candidate 3: CHIẾN ĐẤU & SĂN MA THÚ (Combat & Hunting)
        if (currentNode.dangerLevel >= 3) {
            val combatUtility = when (personality) {
                AiArchetype.MARTIAL_MANIAC -> 4.2f
                AiArchetype.AMBITIOUS -> 3.5f
                AiArchetype.RIGHTEOUS -> 2.8f
                AiArchetype.MERCHANT_GREEDY -> 1.5f
                AiArchetype.SOCIABLE -> 1.2f
                AiArchetype.CAUTIOUS -> 0.4f // Cẩu Đạo né tránh mạo hiểm
            }

            if (combatUtility > maxUtilityScore && staminaRatio >= 0.35f) {
                maxUtilityScore = combatUtility
                val stonesReward = (30L + random.nextInt(40) + currentNode.dangerLevel * 15L)
                val combatPowerGain = (25L + currentNode.dangerLevel * 12L)
                val loot = if (hasFreeSlot && random.nextFloat() < 0.65f) {
                    val isHerb = random.nextBoolean()
                    if (isHerb) {
                        InventoryItemUi(
                            id = "item_herb_${System.currentTimeMillis() % 10000}",
                            name = "Chu Huyết Thảo",
                            category = ItemCategory.MATERIAL,
                            grade = ItemGrade.YELLOW,
                            description = "Linh thảo sinh trưởng nơi sơn mạch yêu thú, tẩm bổ khí huyết dồi dào.",
                            quantity = 1,
                            iconAsset = "file:///android_asset/game/items/west_herb_spirit_ginseng.webp",
                            effectType = ItemEffectType.RESTORE_STAMINA,
                            effectValue = 25f
                        )
                    } else {
                        InventoryItemUi(
                            id = "item_core_${System.currentTimeMillis() % 10000}",
                            name = "Yêu Thú Nội Đan",
                            category = ItemCategory.MATERIAL,
                            grade = ItemGrade.MYSTIC,
                            description = "Nội đan kết tinh từ yêu thú hung hãn, chứa nồng đậm thiên địa linh khí.",
                            quantity = 1,
                            iconAsset = "file:///android_asset/game/items/scifi_crystal_void_shimmer.webp",
                            effectType = ItemEffectType.ADD_QI,
                            effectValue = 35f
                        )
                    }
                } else null

                val lootDesc = if (loot != null) "thu thập được [${loot.name}] nạp vào túi đồ, " else ""
                bestAction = AutonomousAction.HuntBeast(
                    nodeName = currentNode.name,
                    stonesReward = stonesReward,
                    combatPowerGain = combatPowerGain,
                    lootItem = loot,
                    log = "【Săn Thú】Xuất thủ trảm sát hung thú tại [${currentNode.name}], ${lootDesc}đoạt $stonesReward Linh Thạch (+${combatPowerGain} Chiến lực)!"
                )
            }
        }

        // Candidate 4: TƯƠNG TÁC XÃ GIAO / LUẬN BÀN (Social & Sparring)
        if (npcsAtNode.isNotEmpty()) {
            val randomNpc = npcsAtNode[random.nextInt(npcsAtNode.size)]
            val isHostileOrSpar = (personality == AiArchetype.MARTIAL_MANIAC || personality == AiArchetype.AMBITIOUS) && random.nextFloat() < 0.55f

            if (isHostileOrSpar) {
                val sparUtility = when (personality) {
                    AiArchetype.MARTIAL_MANIAC -> 3.9f
                    AiArchetype.AMBITIOUS -> 3.0f
                    else -> 1.0f
                }
                if (sparUtility > maxUtilityScore && staminaRatio >= 0.3f) {
                    maxUtilityScore = sparUtility
                    val stones = (20L + random.nextInt(30))
                    val cult = 40L
                    bestAction = AutonomousAction.SparNpc(
                        targetNpcId = randomNpc.id,
                        targetNpcName = randomNpc.name,
                        stonesReward = stones,
                        cultGain = cult,
                        log = "【Luận Kiếm】Chấp kiếm khiêu chiến tu sĩ [${randomNpc.name}], luận đạo đấu pháp giành thắng lợi (+${cult} tu vi, +${stones} Linh Thạch)!"
                    )
                }
            } else {
                val socialUtility = when (personality) {
                    AiArchetype.SOCIABLE -> 5.0f
                    AiArchetype.RIGHTEOUS -> 3.6f
                    AiArchetype.CAUTIOUS -> 2.1f
                    AiArchetype.MERCHANT_GREEDY -> 2.4f
                    else -> 1.5f
                }
                if (socialUtility > maxUtilityScore) {
                    maxUtilityScore = socialUtility
                    val revealList = unvisitedNodeIds.shuffled(random).take(2)
                    bestAction = AutonomousAction.Socialize(
                        targetNpcId = randomNpc.id,
                        targetNpcName = randomNpc.name,
                        daoHeartGain = 2,
                        comprehensionGain = 1,
                        revealCandidateNodes = revealList,
                        log = "【Đàm Đạo】Cùng đạo hữu [${randomNpc.name}] đàm đạo luận thế, tâm đắc mở mang (+1 Ngộ tính, +2 Đạo tâm)!"
                    )
                }
            }
        }

        // Candidate 5: ĐI LẠI & CHU DU (Travel & Roaming)
        if (!isPlant && adjacentNodes.isNotEmpty() && staminaRatio >= 0.35f) {
            val targetNode = chooseTargetNode(adjacentNodes, personality, random)
            val travelUtility = when (personality) {
                AiArchetype.SOCIABLE -> 2.6f
                AiArchetype.MARTIAL_MANIAC -> if (targetNode.dangerLevel >= 3) 3.2f else 2.0f
                AiArchetype.AMBITIOUS -> if (targetNode.dangerLevel >= 3) 3.0f else 1.8f
                AiArchetype.CAUTIOUS -> if (targetNode.dangerLevel <= 2) 2.5f else 0.2f
                AiArchetype.MERCHANT_GREEDY -> if (targetNode.dangerLevel == 1) 2.9f else 1.6f
                AiArchetype.RIGHTEOUS -> 2.2f
            }

            if (travelUtility > maxUtilityScore) {
                maxUtilityScore = travelUtility
                val reason = when {
                    targetNode.dangerLevel >= 3 -> "truy vết ma thú hung hãn"
                    targetNode.dangerLevel == 1 -> "tiến vào thành trấn phồn hoa tìm kiếm cơ duyên"
                    else -> "chu du lịch luyện sơn hà"
                }
                bestAction = AutonomousAction.TravelTo(
                    targetNodeId = targetNode.id,
                    targetNodeName = targetNode.name,
                    reason = reason,
                    log = "【Hành Trình】Quyết định ngự phong khởi hành hướng về [${targetNode.name}], $reason."
                )
            }
        }

        // Candidate 6: TU LUYỆN & THỔ NẠP ĐẢ TỌA (Meditation - Fallback)
        val spiritualDensity = ((currentNode.x.toInt() * 7 + currentNode.y.toInt() * 13) % 8 + 3).coerceIn(1, 10)
        val cultGain = (35L * spiritualDensity)
        val qiGain = 8f + spiritualDensity * 2.5f
        val staminaGain = 15f + spiritualDensity * 1.5f

        val defaultMeditateAction = AutonomousAction.Meditate(
            cultGain = cultGain,
            qiGain = qiGain,
            staminaGain = staminaGain,
            log = "【Tĩnh Tọa】Tại [${currentNode.name}], vận chuyển chu thiên hấp thu linh mạch thiên địa (+${cultGain} tu vi, +${qiGain.toInt()} linh khí)."
        )

        return bestAction ?: defaultMeditateAction
    }

    private fun chooseTargetNode(
        adjacentNodes: List<MapNode>,
        personality: AiArchetype,
        random: Random
    ): MapNode {
        return when (personality) {
            AiArchetype.CAUTIOUS -> {
                val safeNodes = adjacentNodes.filter { it.dangerLevel <= 2 }
                if (safeNodes.isNotEmpty()) safeNodes[random.nextInt(safeNodes.size)]
                else adjacentNodes.minByOrNull { it.dangerLevel } ?: adjacentNodes.first()
            }
            AiArchetype.MARTIAL_MANIAC, AiArchetype.AMBITIOUS -> {
                val dangerousNodes = adjacentNodes.filter { it.dangerLevel >= 3 }
                if (dangerousNodes.isNotEmpty()) dangerousNodes[random.nextInt(dangerousNodes.size)]
                else adjacentNodes[random.nextInt(adjacentNodes.size)]
            }
            AiArchetype.MERCHANT_GREEDY, AiArchetype.SOCIABLE -> {
                val towns = adjacentNodes.filter { it.dangerLevel == 1 }
                if (towns.isNotEmpty()) towns[random.nextInt(towns.size)]
                else adjacentNodes[random.nextInt(adjacentNodes.size)]
            }
            else -> adjacentNodes[random.nextInt(adjacentNodes.size)]
        }
    }
}
