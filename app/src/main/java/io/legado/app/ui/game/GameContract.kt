package io.legado.app.ui.game

import androidx.compose.runtime.Stable
import io.legado.app.domain.game.core.algorithm.OrganicTerrainEngine
import io.legado.app.domain.game.core.model.AiArchetype
import io.legado.app.domain.game.core.model.EpochType
import io.legado.app.domain.game.core.model.PowerTier
import io.legado.app.domain.game.core.model.UniverseType
import io.legado.app.domain.game.core.model.WorldGeography
import io.legado.app.domain.game.east.model.CultivatedPath
import io.legado.app.domain.game.east.model.DaoFruit
import io.legado.app.domain.game.east.model.EastBranch
import io.legado.app.domain.game.east.model.EastBreakthroughGrade
import io.legado.app.domain.game.east.model.EastOrigin
import io.legado.app.domain.game.east.model.EastRealm
import io.legado.app.domain.game.east.model.EastTownOption
import io.legado.app.domain.game.east.model.IncarnationType
import io.legado.app.domain.game.east.model.LifeChronicle
import io.legado.app.domain.game.east.model.MonsterRace
import io.legado.app.domain.game.east.model.SixRealms
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

enum class GameScreenMode {
    MULTIVERSE_MANDALA,
    WORLD_MAP
}

@Stable
enum class MapTier(val title: String, val level: Int) {
    MULTIVERSE_LEVEL_1("Đa Vũ Trụ", 1),
    UNIVERSE_OVERVIEW_LEVEL_2("Toàn Cảnh Bát Hoang", 2),
    REGION_LEVEL_3("Bản Đồ Khu Vực", 3),
    LOCAL_FACILITY_LEVEL_4("Nội Viện Công Trình", 4)
}

typealias FacilityActionUi = io.legado.app.domain.game.core.model.FacilityActionUi
typealias SettlementType = io.legado.app.domain.game.core.model.SettlementType
typealias FacilityType = io.legado.app.domain.game.core.model.FacilityType
typealias WineBuffUi = io.legado.app.domain.game.core.model.WineBuffUi
typealias BountyMissionUi = io.legado.app.domain.game.core.model.BountyMissionUi
typealias AlchemyRecipeUi = io.legado.app.domain.game.core.model.AlchemyRecipeUi
typealias SectRank = io.legado.app.domain.game.core.model.SectRank
typealias PleasureCompanionRank = io.legado.app.domain.game.core.model.PleasureCompanionRank
typealias PleasureServiceType = io.legado.app.domain.game.core.model.PleasureServiceType
typealias PleasureCompanionUi = io.legado.app.domain.game.core.model.PleasureCompanionUi
typealias DiceBetType = io.legado.app.domain.game.core.model.DiceBetType
typealias StoneOreGrade = io.legado.app.domain.game.core.model.StoneOreGrade
typealias StoneOreUi = io.legado.app.domain.game.core.model.StoneOreUi
typealias CaveDwellingTier = io.legado.app.domain.game.core.model.CaveDwellingTier
typealias RentedCaveUi = io.legado.app.domain.game.core.model.RentedCaveUi
typealias WeaponType = io.legado.app.domain.game.core.model.WeaponType
typealias ForgingRecipeUi = io.legado.app.domain.game.core.model.ForgingRecipeUi
typealias TalismanType = io.legado.app.domain.game.core.model.TalismanType
typealias TalismanRecipeUi = io.legado.app.domain.game.core.model.TalismanRecipeUi
typealias ArrayFormationType = io.legado.app.domain.game.core.model.ArrayFormationType
typealias ArrayFormationUi = io.legado.app.domain.game.core.model.ArrayFormationUi
typealias InteractionResultUi = io.legado.app.domain.game.core.model.InteractionResultUi
typealias FacilityFortuitousEventUi = io.legado.app.domain.game.core.model.FacilityFortuitousEventUi
typealias FortuitousChoiceUi = io.legado.app.domain.game.core.model.FortuitousChoiceUi
typealias ItemCategory = io.legado.app.domain.game.core.model.ItemCategory
typealias ItemGrade = io.legado.app.domain.game.core.model.ItemGrade
typealias ItemEffectType = io.legado.app.domain.game.core.model.ItemEffectType
typealias StorageArtifactUi = io.legado.app.domain.game.core.model.StorageArtifactUi
typealias InventoryItemUi = io.legado.app.domain.game.core.model.InventoryItemUi
typealias FacilityInstanceUi = io.legado.app.domain.game.core.model.FacilityInstanceUi
typealias AllocatableAttribute = io.legado.app.domain.game.core.model.AllocatableAttribute
typealias CultivatedKungfuUi = io.legado.app.domain.game.core.model.CultivatedKungfuUi
typealias CharacterUi = io.legado.app.domain.game.core.model.CharacterUi
typealias NpcUi = io.legado.app.domain.game.core.model.NpcUi
fun createDefaultKungfuList() = io.legado.app.domain.game.core.model.createDefaultKungfuList()

@Stable
enum class NodeFogState {
    VISITED,   // Đã từng đặt chân đến, hiển thị 100% chi tiết
    REVEALED,  // Có thông tin/phong thanh (tiếp giáp hoặc thám thính), hiển thị bán mờ
    HIDDEN     // Sương mù che phủ hoàn toàn, bí ẩn
}

@Stable
data class MapNodeUi(
    val id: String,
    val name: String,
    val x: Float,
    val y: Float,
    val biomeName: String,
    val dangerLevel: Int,
    val colorHex: Long,
    val isCurrent: Boolean = false,
    val isSelected: Boolean = false,
    val isVisited: Boolean = true,
    val fogState: NodeFogState = NodeFogState.VISITED,
    val npcCount: Int = 0,
    val spiritualDensity: Int = 5,
    val facilityName: String? = null,
    val neighborIds: ImmutableList<String> = persistentListOf(),
)

@Stable
sealed interface GameSheet {
    data object TownInteract : GameSheet
    data object NpcList : GameSheet
    @Stable
    data class CombatDuel(
        val enemyName: String,
        val enemyRealm: String,
        val enemyHp: Long,
        val enemyMaxHp: Long,
        val playerHp: Long,
        val playerMaxHp: Long,
        val playerAvatarUrl: String = "file:///android_asset/game/avatars/avatar_male_1.webp",
        val enemyAvatarUrl: String = "file:///android_asset/game/avatars/avatar_male_8.webp",
        val combatLogs: ImmutableList<String> = persistentListOf(),
        val isFinished: Boolean = false,
    ) : GameSheet
    data object Breakthrough : GameSheet
    @Stable
    data class EncounterDestiny(
        val availableBranches: ImmutableList<EastBranch> = persistentListOf()
    ) : GameSheet
    @Stable
    data class SamsaraTemple(
        val chronicle: LifeChronicle
    ) : GameSheet
    @Stable
    data class CharacterProfile(val selectedTab: Int = 0) : GameSheet
    @Stable
    data class CultivationPanel(val selectedTab: Int = 0) : GameSheet
    data object Chronicle : GameSheet
    data object Settings : GameSheet
    data object SaveSlots : GameSheet
}

@Stable
sealed interface GameDialog {
    @Stable
    data class ConfirmMove(
        val targetNodeId: String,
        val destinationName: String,
        val steps: Int,
        val staminaCost: Float,
        val lifespanMonths: Int,
    ) : GameDialog

    @Stable
    data class NodeInfo(
        val nodeId: String,
        val name: String,
        val biomeName: String,
        val dangerLevel: Int,
        val fogState: NodeFogState,
        val spiritualDensity: Int,
        val npcCount: Int,
        val facilityName: String?,
        val isCurrent: Boolean,
        val distanceSteps: Int?,
        val estimatedStamina: Float?,
        val canTravelDirectly: Boolean,
    ) : GameDialog

    @Stable
    data class EventPopup(
        val title: String,
        val description: String,
    ) : GameDialog

    @Stable
    data class ConfirmReroll(
        val currentName: String
    ) : GameDialog

    @Stable
    data class FacilityActionPopup(
        val facility: FacilityInstanceUi
    ) : GameDialog

    @Stable
    data class UniverseInfoPopup(
        val universe: UniverseType
    ) : GameDialog

    @Stable
    data class MonthlyChronicle(
        val year: Int,
        val month: Int,
        val events: ImmutableList<String>,
        val cultivationGain: Long
    ) : GameDialog

    @Stable
    data class InventoryItemDetailPopup(
        val item: InventoryItemUi,
    ) : GameDialog

    @Stable
    data class StorageArtifactManagePopup(
        val artifact: StorageArtifactUi,
    ) : GameDialog

    // Các Dialog mới cho P106: Quản lý Ngoại hình, Điểm tiềm năng & Kỳ ngộ
    @Stable
    data class AllocatePointsDialog(
        val character: CharacterUi
    ) : GameDialog

    @Stable
    data class RespecPointsDialog(
        val character: CharacterUi
    ) : GameDialog

    @Stable
    data class CharmAppraisalDialog(
        val character: CharacterUi
    ) : GameDialog

    @Stable
    data class RenameDaoTitleDialog(
        val currentTitle: String
    ) : GameDialog

    @Stable
    data class FortuitousLogDialog(
        val logs: ImmutableList<String>
    ) : GameDialog

    @Stable
    data class AttributeDetailDialog(
        val character: CharacterUi
    ) : GameDialog

    // Dialog mới cho P108: Pop-up Lập Hội Chân Dung Quỷ Cốc Bát Hoang
    // Dialogs mới cho Công Trình Quỷ Cốc Bát Hoang (P110)
    @Stable
    data class TavernDialog(
        val facility: FacilityInstanceUi,
        val availableWines: ImmutableList<WineBuffUi>,
        val rumors: ImmutableList<String>
    ) : GameDialog

    @Stable
    data class InnDialog(
        val facility: FacilityInstanceUi,
        val roomCost: Long = 20L
    ) : GameDialog

    @Stable
    data class MarketDialog(
        val facility: FacilityInstanceUi,
        val itemsForSale: ImmutableList<InventoryItemUi>
    ) : GameDialog

    @Stable
    data class AlchemyDialog(
        val facility: FacilityInstanceUi,
        val recipes: ImmutableList<AlchemyRecipeUi>
    ) : GameDialog

    @Stable
    data class SectHallDialog(
        val facility: FacilityInstanceUi,
        val canClaimStipend: Boolean
    ) : GameDialog

    @Stable
    data class BountyBoardDialog(
        val facility: FacilityInstanceUi,
        val bounties: ImmutableList<BountyMissionUi>
    ) : GameDialog

    @Stable
    data class NpcInteractDialog(
        val npc: NpcUi
    ) : GameDialog

    @Stable
    data class CharacterPortraitShowcase(
        val character: CharacterUi,
        val isHeresyMode: Boolean = false,
    ) : GameDialog

    // Các Dialogs mới cho P111: Thế tục, Dịch vụ & Tứ Đại Bách Nghệ
    @Stable
    data class PleasurePavilionDialog(
        val facility: FacilityInstanceUi,
        val companions: kotlinx.collections.immutable.ImmutableList<PleasureCompanionUi>
    ) : GameDialog

    @Stable
    data class GamblingDenDialog(
        val facility: FacilityInstanceUi,
        val stoneOres: kotlinx.collections.immutable.ImmutableList<StoneOreUi>,
        val playerSpiritStones: Long,
        val lastDiceRoll: kotlinx.collections.immutable.ImmutableList<Int> = kotlinx.collections.immutable.persistentListOf(1, 2, 3)
    ) : GameDialog

    @Stable
    data class RentalCaveDwellingDialog(
        val facility: FacilityInstanceUi,
        val currentRent: RentedCaveUi?,
        val playerSpiritStones: Long
    ) : GameDialog

    @Stable
    data class ForgeSmithyDialog(
        val facility: FacilityInstanceUi,
        val recipes: kotlinx.collections.immutable.ImmutableList<ForgingRecipeUi>
    ) : GameDialog

    @Stable
    data class TalismanHallDialog(
        val facility: FacilityInstanceUi,
        val recipes: kotlinx.collections.immutable.ImmutableList<TalismanRecipeUi>
    ) : GameDialog

    @Stable
    data class ArraySanctumDialog(
        val facility: FacilityInstanceUi,
        val formations: kotlinx.collections.immutable.ImmutableList<ArrayFormationUi>
    ) : GameDialog

    @Stable
    data class InteractionResultDialog(
        val result: InteractionResultUi
    ) : GameDialog

    @Stable
    data class FacilityEncounterDialog(
        val event: FacilityFortuitousEventUi
    ) : GameDialog

    @Stable
    data class SectHerbGardenDialog(
        val facility: FacilityInstanceUi
    ) : GameDialog

    @Stable
    data class SectScriptureDialog(
        val facility: FacilityInstanceUi
    ) : GameDialog

    @Stable
    data class SectSpiritArrayDialog(
        val facility: FacilityInstanceUi
    ) : GameDialog

    @Stable
    data class SectMissionDialog(
        val facility: FacilityInstanceUi
    ) : GameDialog
}

@Stable
data class GameUiState(
    val screenMode: GameScreenMode = GameScreenMode.WORLD_MAP,
    val currentMapTier: MapTier = MapTier.REGION_LEVEL_3,
    val selectedUniverse: UniverseType = UniverseType.EASTERN_ANCIENT,
    val compassAngleDegrees: Float = -60f,
    val character: CharacterUi = CharacterUi(),
    val isFirstReincarnation: Boolean = true,
    val isAutoMode: Boolean = false,
    val gameYear: Int = 1,
    val gameMonth: Int = 1,
    val epoch: EpochType = EpochType.NORMAL_BALANCE,
    val epochTitle: String = "Kỷ Nguyên: Thiên Địa Bình Hòa",
    val epochDescription: String = "Linh khí dồi dào, Tiên - Võ - Thần đạo phát triển quân bình, không có dị tượng cực đoan.",
    val mapNodes: ImmutableList<MapNodeUi> = persistentListOf(),
    val geography: WorldGeography = OrganicTerrainEngine.createDefaultEasternGeography(),
    val currentNodeId: String = "",
    val selectedNodeId: String? = null,
    val movementPath: ImmutableList<String> = persistentListOf(),
    val isMoving: Boolean = false,
    val npcsAtCurrentNode: ImmutableList<NpcUi> = persistentListOf(),
    val totalWorldNpcCount: Int = 30,
    val journeyLogs: ImmutableList<String> = persistentListOf(),
    val samsaraKarmaPoints: Int = 0,
    val selectedDaoFruitIds: ImmutableList<String> = persistentListOf(),
    val availableDaoFruits: ImmutableList<DaoFruit> = persistentListOf(),
    val activeUniversePopup: UniverseType? = null,
    val selectedFacility: FacilityInstanceUi? = null,
    val facilitiesAtCurrentNode: ImmutableList<FacilityInstanceUi> = persistentListOf(),
    val baseInventoryCapacity: Int = 5,
    val equippedStorageArtifact: StorageArtifactUi? = null,
    val inventoryItems: ImmutableList<InventoryItemUi> = persistentListOf(),
    val activeSheet: GameSheet? = null,
    val activeDialog: GameDialog? = null,
    val playerFacilityX: Float = 0.5f,
    val playerFacilityY: Float = 0.85f,
    val isPlayerMovingInFacility: Boolean = false,
    val saveSlots: ImmutableList<io.legado.app.domain.gateway.GameSaveSlotMeta> = persistentListOf(),
) {
    val totalInventoryCapacity: Int
        get() = baseInventoryCapacity + (equippedStorageArtifact?.capacityBonus ?: 0)
}

sealed interface GameIntent {
    data class SelectUniverse(val universe: UniverseType) : GameIntent
    data class ConfirmUniverse(val universe: UniverseType) : GameIntent
    data object SwitchToMandala : GameIntent
    data class SelectNode(val nodeId: String) : GameIntent
    data class DoubleClickNode(val nodeId: String) : GameIntent
    data class TravelToNodeDirectly(val nodeId: String) : GameIntent
    data object ConfirmMovePath : GameIntent
    data object OpenBreakthrough : GameIntent
    data class AttemptBreakthrough(val grade: EastBreakthroughGrade) : GameIntent
    data object OpenTown : GameIntent
    data class SelectTownOption(val option: EastTownOption) : GameIntent
    data object OpenNpcList : GameIntent
    data class ChallengeNpc(val npcId: String) : GameIntent
    data object RequestRerollCharacter : GameIntent
    data object ConfirmRerollCharacter : GameIntent
    data object OpenCombat : GameIntent
    data class ExecuteCombatSkill(val slotIndex: Int) : GameIntent
    data object RestAndRecover : GameIntent

    // Các Intent mới cho Lục Đạo, Đồng Tu & Luân Hồi Điện
    data object OpenDestinyChoice : GameIntent
    data class ChooseBranch(val branch: EastBranch) : GameIntent
    data class ToggleDaoFruit(val fruitId: String) : GameIntent
    data object ExecuteAutoReincarnation : GameIntent
    data object PlantSurvivalTick : GameIntent
    data object BeastHuntingTick : GameIntent

    // Các Intent mới cho Bản đồ 4 Cấp, Auto Mode & Thanh Điều Hướng Đáy
    data class SwitchMapTier(val tier: MapTier, val targetId: String? = null) : GameIntent
    data class SelectUniversePopup(val universe: UniverseType?) : GameIntent
    data class DoubleClickUniverse(val universe: UniverseType) : GameIntent
    data class ToggleAutoMode(val enabled: Boolean) : GameIntent
    data object AutoTick : GameIntent
    data class OpenCharacterProfile(val tab: Int = 0) : GameIntent
    data class OpenCultivationPanel(val tab: Int = 0) : GameIntent
    data object OpenChronicle : GameIntent
    data object OpenSettings : GameIntent
    data object OpenSaveSlots : GameIntent
    data class SaveGameToSlot(val slotId: String, val label: String) : GameIntent
    data class LoadGameFromSlot(val slotId: String) : GameIntent
    data class DeleteGameSaveSlot(val slotId: String) : GameIntent
    data class ClickFacility(val facility: FacilityInstanceUi) : GameIntent
    data class ExecuteFacilityAction(val facilityId: String, val actionId: String) : GameIntent
    data object EnterCurrentNodeFacilityMap : GameIntent
    data object ExitFacilityMapToRegion : GameIntent
    data object OpenUniverseOverview : GameIntent
    data object CloseUniverseOverview : GameIntent
    data object PassMonth : GameIntent

    // Các Intent cho Hệ thống Trữ Vật Giới & Túi Đồ
    data class ClickInventoryItem(val item: InventoryItemUi) : GameIntent
    data class UseInventoryItem(val item: InventoryItemUi) : GameIntent
    data class DiscardInventoryItem(val item: InventoryItemUi) : GameIntent
    data class EquipStorageArtifact(val artifact: StorageArtifactUi) : GameIntent
    data object RemoveStorageArtifact : GameIntent
    data class BuyStorageArtifactFromMarket(val artifact: StorageArtifactUi) : GameIntent
    data object OpenStorageManageDialog : GameIntent
    data object SortInventory : GameIntent
    data class MoveInventoryItem(val fromSlot: Int, val toSlot: Int) : GameIntent
    data class ChangeCharacterPersonality(val personality: AiArchetype) : GameIntent

    // Các Intent mới cho P106: Phân phối tiềm năng, Tẩy tủy, Đạo hiệu & Kỳ ngộ
    data object OpenAllocatePointsDialog : GameIntent
    data object OpenRespecPointsDialog : GameIntent
    data object OpenCharmAppraisalDialog : GameIntent
    data object OpenRenameDaoTitleDialog : GameIntent
    data object OpenFortuitousLogDialog : GameIntent
    data object OpenAttributeDetailDialog : GameIntent
    data class ConfirmAllocatePoints(
        val hpDelta: Int = 0,
        val mpDelta: Int = 0,
        val mindDelta: Int = 0,
        val attackDelta: Int = 0,
        val defenseDelta: Int = 0,
        val rootBoneDelta: Int = 0,
        val comprehensionDelta: Int = 0,
    ) : GameIntent
    data object ExecuteRespecPoints : GameIntent
    data class ConfirmRenameDaoTitle(val newTitle: String) : GameIntent
    data class ConsumeFortuitousEncounterItem(val itemId: String) : GameIntent

    // Các Intent mới cho P108: Pop-up Lập Hội & Đổi Phong Cách Hào Quang Đạo / Ma
    data class OpenPortraitShowcase(val character: CharacterUi? = null) : GameIntent
    data object TogglePortraitAuraStyle : GameIntent

    // Các Intent mới cho Công Trình & Tương Tác Quỷ Cốc (P110)
    data class DrinkWine(val wine: WineBuffUi) : GameIntent
    data class RestAtInn(val cost: Long) : GameIntent
    data class BuyMarketItem(val item: InventoryItemUi) : GameIntent
    data class SellInventoryItem(val item: InventoryItemUi) : GameIntent
    data class RefineElixir(val recipe: AlchemyRecipeUi) : GameIntent
    data object ClaimSectStipend : GameIntent
    data object PromoteSectRank : GameIntent
    data object MeditateInSectArray : GameIntent
    data class AcceptBounty(val bountyId: String) : GameIntent
    data class ClaimBountyReward(val bountyId: String) : GameIntent
    data class MovePlayerInFacility(val targetX: Float, val targetY: Float, val targetFacility: FacilityInstanceUi? = null) : GameIntent
    data class InteractNpcInFacility(val npcId: String) : GameIntent
    data class TalkWithNpc(val npcId: String) : GameIntent

    // Các Intent mới cho P111: Thế tục, Dịch vụ & Tứ Đại Bách Nghệ
    data class UsePleasureService(val companionId: String, val serviceType: PleasureServiceType) : GameIntent
    data class PlayDice(val betType: DiceBetType, val wagerAmount: Long) : GameIntent
    data class CutStone(val oreId: String) : GameIntent
    data class RentCave(val tier: CaveDwellingTier, val months: Int) : GameIntent
    data class MeditateInCave(val months: Int) : GameIntent
    data object HarvestCaveHerb : GameIntent
    data class CraftEquipment(val recipeId: String) : GameIntent
    data class CraftTalisman(val recipeId: String) : GameIntent
    data class CraftArrayPlate(val formationId: String) : GameIntent
    data class ChooseFacilityEncounterOption(val eventId: String, val choiceIndex: Int) : GameIntent

    // Các Intent cho 4 Công Trình Tông Môn (P112)
    data object CareForSectHerbs : GameIntent
    data object ClaimMonthlyHerbs : GameIntent
    data class LearnSectScripture(val scriptureId: String, val costContribution: Int) : GameIntent
    data class CultivateInSectArray(val costContribution: Int) : GameIntent

    data object DismissSheet : GameIntent
    data object DismissDialog : GameIntent
}

sealed interface GameEffect {
    data class ShowToast(val message: String) : GameEffect
    data object Vibrate : GameEffect
    data object NavigateBack : GameEffect
}
