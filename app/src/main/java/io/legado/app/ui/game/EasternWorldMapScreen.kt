package io.legado.app.ui.game

import androidx.compose.animation.core.*
import io.legado.app.ui.game.dialog.TavernModalDialog
import io.legado.app.ui.game.dialog.InnModalDialog
import io.legado.app.ui.game.dialog.MarketTradingDialog
import io.legado.app.ui.game.dialog.AlchemyModalDialog
import io.legado.app.ui.game.dialog.SectHallModalDialog
import io.legado.app.ui.game.dialog.BountyBoardDialog
import io.legado.app.ui.game.dialog.NpcInteractDialog
import io.legado.app.ui.game.dialog.PleasurePavilionDialog
import io.legado.app.ui.game.dialog.GamblingDenDialog
import io.legado.app.ui.game.dialog.RentalCaveDwellingDialog
import io.legado.app.ui.game.dialog.ForgeSmithyDialog
import io.legado.app.ui.game.dialog.TalismanHallDialog
import io.legado.app.ui.game.dialog.ArraySanctumDialog
import io.legado.app.ui.game.dialog.InteractionResultModalDialog
import io.legado.app.ui.game.dialog.FacilityEncounterDialog
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bed
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Fort
import androidx.compose.material.icons.filled.Healing
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.LocalPharmacy
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.drducbook.app.R
import io.legado.app.domain.game.core.algorithm.OrganicTerrainEngine
import io.legado.app.domain.game.core.model.MountainState
import io.legado.app.domain.game.core.model.PowerTier
import io.legado.app.domain.game.core.model.WorldGeography
import io.legado.app.domain.game.east.model.EastBreakthroughGrade
import io.legado.app.domain.game.east.model.EastTownOption
import io.legado.app.domain.game.east.model.IncarnationType
import io.legado.app.domain.game.east.model.SixRealms
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import io.legado.app.ui.game.sheet.CharacterProfileSheet
import io.legado.app.ui.game.sheet.CultivationPanelSheet
import io.legado.app.ui.game.sheet.ChronicleSheet
import io.legado.app.ui.game.sheet.SettingsSheet
import io.legado.app.ui.game.dialog.FacilityActionDialog
import io.legado.app.ui.game.dialog.InventoryItemDetailDialog
import io.legado.app.ui.game.dialog.StorageArtifactManageDialog
import io.legado.app.ui.game.dialog.AllocatePointsDialog
import io.legado.app.ui.game.dialog.RespecPointsDialog
import io.legado.app.ui.game.dialog.CharmAppraisalDialog
import io.legado.app.ui.game.dialog.RenameDaoTitleDialog
import io.legado.app.ui.game.dialog.FortuitousLogDialog
import io.legado.app.ui.game.dialog.AttributeDetailDialog
import io.legado.app.ui.game.dialog.CharacterPortraitDialog
import io.legado.app.ui.game.dialog.SectHerbGardenDialog
import io.legado.app.ui.game.dialog.SectScriptureDialog
import io.legado.app.ui.game.dialog.SectSpiritArrayDialog
import io.legado.app.ui.game.dialog.SectMissionDialog
import io.legado.app.ui.game.widget.GameAvatar
import io.legado.app.ui.game.LocalFacilityCanvas
import io.legado.app.ui.game.UniverseOverviewOverlay
import io.legado.app.ui.game.asset.GameAssetManager
import io.legado.app.ui.game.asset.rememberGameMapSprites
import io.legado.app.ui.game.sheet.EncounterDestinyBottomSheet
import io.legado.app.ui.game.sheet.SamsaraTempleBottomSheet
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.widget.components.card.NormalCard
import io.legado.app.ui.widget.components.text.AppText
import kotlinx.collections.immutable.toImmutableList
import kotlin.math.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EasternWorldMapScreen(
    state: GameUiState,
    onIntent: (GameIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val char = state.character
    val currentNode = state.mapNodes.firstOrNull { it.id == state.currentNodeId }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0A0F1D))
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 1. Header: HUD Nhân Vật & Thanh Trạng Thái & Niên Hiệu
            WorldTopHeader(
                character = char,
                epochTitle = state.epochTitle,
                currentNodeName = currentNode?.name ?: "Chưa rõ",
                gameYear = state.gameYear,
                gameMonth = state.gameMonth,
                isAutoMode = state.isAutoMode,
                currentMapTier = state.currentMapTier,
                onBackToMandala = { onIntent(GameIntent.SwitchToMandala) },
                onOpenUniverseOverview = { onIntent(GameIntent.OpenUniverseOverview) },
                onEnterCurrentNodeFacility = { onIntent(GameIntent.EnterCurrentNodeFacilityMap) },
                onOpenPortraitShowcase = { onIntent(GameIntent.OpenPortraitShowcase()) },
            )

            // 2. Center: Bản Đồ Đa Cấp (Cấp 2 Toàn Cảnh, Cấp 3 Phân Vực Mặc Định, Cấp 4 Tiểu Khu Vực)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when (state.currentMapTier) {
                    MapTier.LOCAL_FACILITY_LEVEL_4 -> {
                        LocalFacilityCanvas(
                            facilities = state.facilitiesAtCurrentNode,
                            currentNodeName = currentNode?.name ?: "Cứ Điểm",
                            character = char,
                            npcsAtNode = state.npcsAtCurrentNode,
                            onSelectFacility = { onIntent(GameIntent.ClickFacility(it)) },
                            onSelectNpc = { onIntent(GameIntent.InteractNpcInFacility(it.id)) },
                            onExitToRegion = { onIntent(GameIntent.ExitFacilityMapToRegion) },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    MapTier.UNIVERSE_OVERVIEW_LEVEL_2 -> {
                        UniverseOverviewOverlay(
                            currentNodeName = currentNode?.name ?: "Cứ Điểm",
                            onClose = { onIntent(GameIntent.CloseUniverseOverview) },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    else -> {
                        EasternMapCanvas(
                            nodes = state.mapNodes,
                            geography = state.geography,
                            currentNodeId = state.currentNodeId,
                            selectedNodeId = state.selectedNodeId,
                            movementPath = state.movementPath,
                            character = char,
                            onSelectNode = { onIntent(GameIntent.SelectNode(it)) },
                            onDoubleClickNode = { onIntent(GameIntent.DoubleClickNode(it)) },
                            modifier = Modifier.fillMaxSize()
                        )

                        // Hướng dẫn thao tác nhanh ở góc trên bản đồ
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFF0F172A).copy(alpha = 0.85f),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF334155)),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(12.dp)
                        ) {
                            AppText(
                                text = if (char.incarnationType == IncarnationType.PLANT) "Cây cỏ cắm rễ • Không thể di chuyển" else "Chạm: Xem khu vực • Nhấp đúp: Phi thân ngay",
                                style = LegadoTheme.typography.labelSmall,
                                color = if (char.incarnationType == IncarnationType.PLANT) Color(0xFF4ADE80) else Color(0xFFFFD700),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // 3. Bottom: Thanh 4 Nút Điều Hướng Chuẩn Bát Hoang
            BottomNavigationDeck(
                recentLog = state.journeyLogs.firstOrNull(),
                isAutoMode = state.isAutoMode,
                onOpenCharacter = { onIntent(GameIntent.OpenCharacterProfile()) },
                onOpenCultivation = { onIntent(GameIntent.OpenCultivationPanel()) },
                onOpenChronicle = { onIntent(GameIntent.OpenChronicle) },
                onOpenSettings = { onIntent(GameIntent.OpenSettings) },
                modifier = Modifier.fillMaxWidth()
            )
        }

        // --- Dialogs & Sheets ---
        state.activeDialog?.let { dialog ->
            when (dialog) {
                is GameDialog.FacilityActionPopup -> {
                    FacilityActionDialog(
                        facility = dialog.facility,
                        onExecuteAction = { action ->
                            onIntent(GameIntent.ExecuteFacilityAction(dialog.facility.facilityId, action.actionId))
                        },
                        onDismiss = { onIntent(GameIntent.DismissDialog) }
                    )
                }
                is GameDialog.NodeInfo -> {
                    NodeInfoDialog(
                        dialog = dialog,
                        onTravel = { onIntent(GameIntent.TravelToNodeDirectly(it)) },
                        onEnterTown = { onIntent(GameIntent.EnterCurrentNodeFacilityMap) },
                        onDismiss = { onIntent(GameIntent.DismissDialog) }
                    )
                }
                is GameDialog.ConfirmMove -> {
                    ConfirmMoveDialog(
                        dialog = dialog,
                        onConfirm = { onIntent(GameIntent.ConfirmMovePath) },
                        onDismiss = { onIntent(GameIntent.DismissDialog) }
                    )
                }
                is GameDialog.EventPopup -> {
                    EventPopupDialog(
                        dialog = dialog,
                        onDismiss = { onIntent(GameIntent.DismissDialog) }
                    )
                }
                is GameDialog.ConfirmReroll -> {
                    ConfirmRerollDialog(
                        currentName = dialog.currentName,
                        onConfirm = { onIntent(GameIntent.ConfirmRerollCharacter) },
                        onDismiss = { onIntent(GameIntent.DismissDialog) }
                    )
                }
                is GameDialog.InventoryItemDetailPopup -> {
                    InventoryItemDetailDialog(
                        item = dialog.item,
                        onUse = { onIntent(GameIntent.UseInventoryItem(dialog.item)) },
                        onDiscard = { onIntent(GameIntent.DiscardInventoryItem(dialog.item)) },
                        onDismiss = { onIntent(GameIntent.DismissDialog) }
                    )
                }
                is GameDialog.StorageArtifactManagePopup -> {
                    StorageArtifactManageDialog(
                        artifact = dialog.artifact,
                        currentItemsCount = state.inventoryItems.size,
                        baseCapacity = state.baseInventoryCapacity,
                        onRemove = { onIntent(GameIntent.RemoveStorageArtifact) },
                        onDismiss = { onIntent(GameIntent.DismissDialog) }
                    )
                }
                is GameDialog.AllocatePointsDialog -> {
                    AllocatePointsDialog(
                        character = dialog.character,
                        onConfirm = { hp, mp, mind, atk, def, root, comp ->
                            onIntent(GameIntent.ConfirmAllocatePoints(hp, mp, mind, atk, def, root, comp))
                        },
                        onDismiss = { onIntent(GameIntent.DismissDialog) }
                    )
                }
                is GameDialog.RespecPointsDialog -> {
                    RespecPointsDialog(
                        character = dialog.character,
                        onConfirm = { onIntent(GameIntent.ExecuteRespecPoints) },
                        onDismiss = { onIntent(GameIntent.DismissDialog) }
                    )
                }
                is GameDialog.CharmAppraisalDialog -> {
                    CharmAppraisalDialog(
                        character = dialog.character,
                        onDismiss = { onIntent(GameIntent.DismissDialog) }
                    )
                }
                is GameDialog.RenameDaoTitleDialog -> {
                    RenameDaoTitleDialog(
                        currentTitle = dialog.currentTitle,
                        onConfirm = { onIntent(GameIntent.ConfirmRenameDaoTitle(it)) },
                        onDismiss = { onIntent(GameIntent.DismissDialog) }
                    )
                }
                is GameDialog.FortuitousLogDialog -> {
                    FortuitousLogDialog(
                        logs = dialog.logs,
                        onDismiss = { onIntent(GameIntent.DismissDialog) }
                    )
                }
                is GameDialog.AttributeDetailDialog -> {
                    AttributeDetailDialog(
                        character = dialog.character,
                        onDismiss = { onIntent(GameIntent.DismissDialog) }
                    )
                }
                is GameDialog.CharacterPortraitShowcase -> {
                    CharacterPortraitDialog(
                        character = dialog.character,
                        isHeresyMode = dialog.isHeresyMode,
                        onToggleHeresyMode = { onIntent(GameIntent.TogglePortraitAuraStyle) },
                        onDismiss = { onIntent(GameIntent.DismissDialog) }
                    )
                }
                is GameDialog.TavernDialog -> {
                    TavernModalDialog(
                        facility = dialog.facility,
                        availableWines = dialog.availableWines,
                        rumors = dialog.rumors,
                        currentBuffs = char.activeBuffs,
                        playerSpiritStones = char.spiritStones,
                        onDrinkWine = { onIntent(GameIntent.DrinkWine(it)) },
                        onHearRumor = { /* Tin tức phong thanh đã được nạp tự động */ },
                        onDismiss = { onIntent(GameIntent.DismissDialog) }
                    )
                }
                is GameDialog.InnDialog -> {
                    InnModalDialog(
                        facility = dialog.facility,
                        roomCost = dialog.roomCost,
                        playerSpiritStones = char.spiritStones,
                        currentYear = state.gameYear,
                        currentMonth = state.gameMonth,
                        onRestAtInn = { onIntent(GameIntent.RestAtInn(it)) },
                        onDismiss = { onIntent(GameIntent.DismissDialog) }
                    )
                }
                is GameDialog.MarketDialog -> {
                    MarketTradingDialog(
                        facility = dialog.facility,
                        itemsForSale = dialog.itemsForSale,
                        playerInventory = state.inventoryItems,
                        playerSpiritStones = char.spiritStones,
                        inventoryUsed = state.inventoryItems.size,
                        inventoryMax = state.totalInventoryCapacity,
                        onBuyItem = { onIntent(GameIntent.BuyMarketItem(it)) },
                        onSellItem = { onIntent(GameIntent.SellInventoryItem(it)) },
                        onDismiss = { onIntent(GameIntent.DismissDialog) }
                    )
                }
                is GameDialog.AlchemyDialog -> {
                    AlchemyModalDialog(
                        facility = dialog.facility,
                        recipes = dialog.recipes,
                        playerInventory = state.inventoryItems,
                        playerStamina = char.currentStamina,
                        onRefineElixir = { onIntent(GameIntent.RefineElixir(it)) },
                        onDismiss = { onIntent(GameIntent.DismissDialog) }
                    )
                }
                is GameDialog.SectHallDialog -> {
                    SectHallModalDialog(
                        facility = dialog.facility,
                        sectName = currentNode?.name ?: "Bổn Tông",
                        sectRank = char.sectRank,
                        sectContribution = char.sectContribution,
                        canClaimStipend = dialog.canClaimStipend,
                        onClaimStipend = { onIntent(GameIntent.ClaimSectStipend) },
                        onPromoteRank = { onIntent(GameIntent.PromoteSectRank) },
                        onMeditateInArray = { onIntent(GameIntent.MeditateInSectArray) },
                        onDismiss = { onIntent(GameIntent.DismissDialog) }
                    )
                }
                is GameDialog.BountyBoardDialog -> {
                    BountyBoardDialog(
                        facility = dialog.facility,
                        bounties = dialog.bounties,
                        activeBounties = char.activeBounties,
                        onAcceptBounty = { onIntent(GameIntent.AcceptBounty(it)) },
                        onClaimReward = { onIntent(GameIntent.ClaimBountyReward(it)) },
                        onDismiss = { onIntent(GameIntent.DismissDialog) }
                    )
                }
                is GameDialog.NpcInteractDialog -> {
                    NpcInteractDialog(
                        npc = dialog.npc,
                        onTalkWithNpc = { onIntent(GameIntent.TalkWithNpc(it)) },
                        onChallengeNpc = { onIntent(GameIntent.ChallengeNpc(it)) },
                        onDismiss = { onIntent(GameIntent.DismissDialog) }
                    )
                }
                is GameDialog.PleasurePavilionDialog -> {
                    PleasurePavilionDialog(
                        facility = dialog.facility,
                        companions = dialog.companions,
                        playerSpiritStones = char.spiritStones,
                        onUseService = { compId, sType -> onIntent(GameIntent.UsePleasureService(compId, sType)) },
                        onDismiss = { onIntent(GameIntent.DismissDialog) }
                    )
                }
                is GameDialog.GamblingDenDialog -> {
                    GamblingDenDialog(
                        facility = dialog.facility,
                        ores = dialog.stoneOres,
                        playerSpiritStones = char.spiritStones,
                        onPlayDice = { betType, wager -> onIntent(GameIntent.PlayDice(betType, wager)) },
                        onCutStone = { oreId -> onIntent(GameIntent.CutStone(oreId)) },
                        onDismiss = { onIntent(GameIntent.DismissDialog) }
                    )
                }
                is GameDialog.RentalCaveDwellingDialog -> {
                    RentalCaveDwellingDialog(
                        facility = dialog.facility,
                        rentedCave = char.rentedCave,
                        playerSpiritStones = char.spiritStones,
                        onRentCave = { tier, months -> onIntent(GameIntent.RentCave(tier, months)) },
                        onMeditate = { months -> onIntent(GameIntent.MeditateInCave(months)) },
                        onHarvestHerbs = { onIntent(GameIntent.HarvestCaveHerb) },
                        onDismiss = { onIntent(GameIntent.DismissDialog) }
                    )
                }
                is GameDialog.ForgeSmithyDialog -> {
                    ForgeSmithyDialog(
                        facility = dialog.facility,
                        recipes = dialog.recipes,
                        playerSpiritStones = char.spiritStones,
                        onCraftEquipment = { recipeId -> onIntent(GameIntent.CraftEquipment(recipeId)) },
                        onDismiss = { onIntent(GameIntent.DismissDialog) }
                    )
                }
                is GameDialog.TalismanHallDialog -> {
                    TalismanHallDialog(
                        facility = dialog.facility,
                        recipes = dialog.recipes,
                        playerSpiritStones = char.spiritStones,
                        onCraftTalisman = { recipeId -> onIntent(GameIntent.CraftTalisman(recipeId)) },
                        onDismiss = { onIntent(GameIntent.DismissDialog) }
                    )
                }
                is GameDialog.ArraySanctumDialog -> {
                    ArraySanctumDialog(
                        facility = dialog.facility,
                        formations = dialog.formations,
                        playerSpiritStones = char.spiritStones,
                        onCraftArrayPlate = { formId -> onIntent(GameIntent.CraftArrayPlate(formId)) },
                        onDismiss = { onIntent(GameIntent.DismissDialog) }
                    )
                }
                is GameDialog.InteractionResultDialog -> {
                    InteractionResultModalDialog(
                        result = dialog.result,
                        onDismiss = { onIntent(GameIntent.DismissDialog) }
                    )
                }
                is GameDialog.FacilityEncounterDialog -> {
                    FacilityEncounterDialog(
                        event = dialog.event,
                        onChooseOption = { eventId, choiceIdx -> onIntent(GameIntent.ChooseFacilityEncounterOption(eventId, choiceIdx)) },
                        onDismiss = { onIntent(GameIntent.DismissDialog) }
                    )
                }
                is GameDialog.SectHerbGardenDialog -> {
                    SectHerbGardenDialog(
                        facility = dialog.facility,
                        character = char,
                        onCareForHerbs = { onIntent(GameIntent.CareForSectHerbs) },
                        onClaimMonthlyHerbs = { onIntent(GameIntent.ClaimMonthlyHerbs) },
                        onDismiss = { onIntent(GameIntent.DismissDialog) }
                    )
                }
                is GameDialog.SectScriptureDialog -> {
                    SectScriptureDialog(
                        facility = dialog.facility,
                        character = char,
                        onLearnScripture = { scripId -> onIntent(GameIntent.LearnSectScripture(scripId, 50)) },
                        onDismiss = { onIntent(GameIntent.DismissDialog) }
                    )
                }
                is GameDialog.SectSpiritArrayDialog -> {
                    SectSpiritArrayDialog(
                        facility = dialog.facility,
                        character = char,
                        onCultivateInArray = { cost -> onIntent(GameIntent.CultivateInSectArray(cost)) },
                        onDismiss = { onIntent(GameIntent.DismissDialog) }
                    )
                }
                is GameDialog.SectMissionDialog -> {
                    SectMissionDialog(
                        facility = dialog.facility,
                        character = char,
                        onAcceptMission = { missionId -> onIntent(GameIntent.AcceptBounty(missionId)) },
                        onCompleteMission = { missionId -> onIntent(GameIntent.ClaimBountyReward(missionId)) },
                        onDismiss = { onIntent(GameIntent.DismissDialog) }
                    )
                }
                else -> Unit
            }
        }

        state.activeSheet?.let { sheet ->
            androidx.compose.runtime.key(sheet::class) {
                when (sheet) {
                    is GameSheet.CharacterProfile -> {
                        CharacterProfileSheet(
                            character = char,
                            inventoryItems = state.inventoryItems,
                            equippedStorageArtifact = state.equippedStorageArtifact,
                            baseInventoryCapacity = state.baseInventoryCapacity,
                            totalInventoryCapacity = state.totalInventoryCapacity,
                            initialTab = sheet.selectedTab,
                            onItemClick = { item -> onIntent(GameIntent.ClickInventoryItem(item)) },
                            onManageStorageArtifact = { onIntent(GameIntent.OpenStorageManageDialog) },
                            onRemoveStorageArtifact = { onIntent(GameIntent.RemoveStorageArtifact) },
                            onSortInventory = { onIntent(GameIntent.SortInventory) },
                            onMoveItem = { from, to -> onIntent(GameIntent.MoveInventoryItem(from, to)) },
                            onOpenAllocatePoints = { onIntent(GameIntent.OpenAllocatePointsDialog) },
                            onOpenRespecPoints = { onIntent(GameIntent.OpenRespecPointsDialog) },
                            onOpenCharmAppraisal = { onIntent(GameIntent.OpenCharmAppraisalDialog) },
                            onOpenRenameDaoTitle = { onIntent(GameIntent.OpenRenameDaoTitleDialog) },
                            onOpenFortuitousLog = { onIntent(GameIntent.OpenFortuitousLogDialog) },
                            onOpenAttributeDetail = { onIntent(GameIntent.OpenAttributeDetailDialog) },
                            onOpenPortraitShowcase = { onIntent(GameIntent.OpenPortraitShowcase()) },
                            onDismiss = { onIntent(GameIntent.DismissSheet) }
                        )
                    }
                    is GameSheet.CultivationPanel -> {
                        CultivationPanelSheet(
                            character = char,
                            initialTab = sheet.selectedTab,
                            onAttemptBreakthrough = { onIntent(GameIntent.OpenBreakthrough) },
                            onMeditateOneMonth = { onIntent(GameIntent.PassMonth) },
                            onDismiss = { onIntent(GameIntent.DismissSheet) }
                        )
                    }
                    is GameSheet.Chronicle -> {
                        ChronicleSheet(
                            journeyLogs = state.journeyLogs,
                            gameYear = state.gameYear,
                            gameMonth = state.gameMonth,
                            onPassMonth = { onIntent(GameIntent.PassMonth) },
                            onDismiss = { onIntent(GameIntent.DismissSheet) }
                        )
                    }
                    is GameSheet.Settings -> {
                        SettingsSheet(
                            isAutoMode = state.isAutoMode,
                            gameYear = state.gameYear,
                            gameMonth = state.gameMonth,
                            onToggleAutoMode = { onIntent(GameIntent.ToggleAutoMode(it)) },
                            onBackToMandala = { onIntent(GameIntent.SwitchToMandala) },
                            onDismiss = { onIntent(GameIntent.DismissSheet) }
                        )
                    }
                    is GameSheet.Breakthrough -> {
                        BreakthroughBottomSheet(
                            character = char,
                            onAttempt = { onIntent(GameIntent.AttemptBreakthrough(it)) },
                            onDismiss = { onIntent(GameIntent.DismissSheet) }
                        )
                    }
                    is GameSheet.TownInteract -> {
                        // Bỏ menu tương tác cấp 3 theo chuẩn Quỷ Cốc Bát Hoang, chuyển thẳng vào Cấp 4
                        LaunchedEffect(Unit) {
                            onIntent(GameIntent.EnterCurrentNodeFacilityMap)
                        }
                    }
                    is GameSheet.NpcList -> {
                        // Không mở danh sách NPC ở Cấp 3; NPC chỉ hiển thị ở Cấp 4
                        LaunchedEffect(Unit) {
                            onIntent(GameIntent.EnterCurrentNodeFacilityMap)
                        }
                    }
                    is GameSheet.CombatDuel -> {
                        CombatDuelBottomSheet(
                            sheet = sheet,
                            onExecuteSkill = { onIntent(GameIntent.ExecuteCombatSkill(it)) },
                            onDismiss = { onIntent(GameIntent.DismissSheet) }
                        )
                    }
                    is GameSheet.EncounterDestiny -> {
                        EncounterDestinyBottomSheet(
                            availableBranches = sheet.availableBranches,
                            currentBranches = char.cultivatedPaths.map { it.branch }.toImmutableList(),
                            onChooseBranch = { onIntent(GameIntent.ChooseBranch(it)) },
                            onDismiss = { onIntent(GameIntent.DismissSheet) }
                        )
                    }
                    is GameSheet.SamsaraTemple -> {
                        SamsaraTempleBottomSheet(
                            chronicle = sheet.chronicle,
                            availableDaoFruits = state.availableDaoFruits,
                            selectedFruitIds = state.selectedDaoFruitIds,
                            totalKarmaPoints = state.samsaraKarmaPoints,
                            onToggleFruit = { onIntent(GameIntent.ToggleDaoFruit(it)) },
                            onExecuteReincarnation = { onIntent(GameIntent.ExecuteAutoReincarnation) },
                            onDismiss = { /* Không cho đóng khi đang ở Luân Hồi Điện */ }
                        )
                    }
                    GameSheet.SaveSlots -> Unit
                }
            }
        }
    }
}

@Composable
private fun WorldTopHeader(
    character: CharacterUi,
    epochTitle: String,
    currentNodeName: String,
    gameYear: Int,
    gameMonth: Int,
    isAutoMode: Boolean,
    currentMapTier: MapTier,
    onBackToMandala: () -> Unit,
    onOpenUniverseOverview: () -> Unit,
    onEnterCurrentNodeFacility: () -> Unit,
    onOpenPortraitShowcase: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    Surface(
        color = Color(0xFF111827),
        tonalElevation = 6.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Hàng 1: Avatar, Tên, Cảnh giới, Năm/Tháng, Linh thạch
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = onBackToMandala,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.TravelExplore,
                            contentDescription = stringResource(R.string.game_back_to_mandala),
                            tint = Color(0xFFFFD700)
                        )
                    }

                    // Avatar Chân Dung Nhân Vật theo Cảnh Giới
                    val realmBorderColor = when (character.realm.powerTier) {
                        PowerTier.TIER_0_MORTAL -> Color(0xFF94A3B8)
                        PowerTier.TIER_1_SUPERHUMAN_NOVICE -> Color(0xFF81C784)
                        PowerTier.TIER_2_TRANSCENDENT_MASTER -> Color(0xFF38BDF8)
                        PowerTier.TIER_3_GRANDMASTER -> Color(0xFFFFD700)
                        PowerTier.TIER_4_DOMAIN_SOVEREIGN -> Color(0xFFA855F7)
                        PowerTier.TIER_5_APEX_MORTAL -> Color(0xFFFF3D00)
                        else -> Color(0xFFFF007F)
                    }
                    GameAvatar(
                        avatarUrl = character.avatarUrl,
                        modifier = Modifier.size(38.dp),
                        contentDescription = "Avatar ${character.name}",
                        borderColor = realmBorderColor,
                        borderWidth = 2.dp,
                        onClick = onOpenPortraitShowcase
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AppText(
                            text = character.name,
                            style = LegadoTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFF8FAFC)
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = realmBorderColor.copy(alpha = 0.2f),
                            border = androidx.compose.foundation.BorderStroke(1.dp, realmBorderColor.copy(alpha = 0.5f))
                        ) {
                            AppText(
                                text = character.realm.realmName,
                                style = LegadoTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = realmBorderColor,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Niên Lịch Bát Hoang: Năm & Tháng
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color(0xFF1E293B),
                        border = androidx.compose.foundation.BorderStroke(0.5.dp, Color(0xFFFFD700).copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            AppText(
                                text = "Năm $gameYear • T$gameMonth",
                                style = LegadoTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFFFD700)
                            )
                            if (isAutoMode) {
                                Surface(
                                    shape = RoundedCornerShape(3.dp),
                                    color = Color(0xFF10B981).copy(alpha = 0.2f)
                                ) {
                                    AppText(
                                        text = "AUTO",
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF10B981),
                                        modifier = Modifier.padding(horizontal = 2.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Linh thạch
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color(0xFF1E293B)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            AppText(
                                text = "💎",
                                fontSize = 11.sp
                            )
                            AppText(
                                text = "${character.spiritStones}",
                                style = LegadoTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF38BDF8)
                            )
                        }
                    }
                }
            }

            // Hàng 2: Vị trí hiện tại & Nút Cấp 2 / Cấp 4
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = Color(0xFF0F172A),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Navigation,
                            contentDescription = null,
                            tint = Color(0xFFFFD700),
                            modifier = Modifier.size(13.dp)
                        )
                        AppText(
                            text = "Vị trí: ",
                            style = LegadoTheme.typography.labelSmall,
                            color = Color(0xFF94A3B8)
                        )
                        AppText(
                            text = currentNodeName,
                            style = LegadoTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFFD700)
                        )
                        AppText(
                            text = "• ${character.branch.displayName}",
                            style = LegadoTheme.typography.labelSmall,
                            color = Color(0xFF38BDF8)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (currentMapTier == MapTier.REGION_LEVEL_3) {
                            FilledTonalButton(
                                onClick = onOpenUniverseOverview,
                                modifier = Modifier.height(26.dp),
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 1.dp),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                AppText("Bát Hoang (C2)", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = onEnterCurrentNodeFacility,
                                modifier = Modifier.height(26.dp),
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 1.dp),
                                shape = RoundedCornerShape(6.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981), contentColor = Color.White)
                            ) {
                                AppText("Vào Cứ Điểm (C4)", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        } else if (currentMapTier == MapTier.LOCAL_FACILITY_LEVEL_4) {
                            Surface(shape = RoundedCornerShape(4.dp), color = Color(0xFF10B981).copy(alpha = 0.2f)) {
                                AppText("Tiểu Khu Vực (C4)", color = Color(0xFF10B981), fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                            }
                        } else if (currentMapTier == MapTier.UNIVERSE_OVERVIEW_LEVEL_2) {
                            Surface(shape = RoundedCornerShape(4.dp), color = Color(0xFF38BDF8).copy(alpha = 0.2f)) {
                                AppText("Toàn Cảnh Bát Hoang (C2)", color = Color(0xFF38BDF8), fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                            }
                        }
                    }
                }
            }

            // Thanh Căn Cốt & Thọ Nguyên & Khí Lực
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Thọ nguyên
                Column(modifier = Modifier.weight(1f)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        AppText("Thọ nguyên", style = LegadoTheme.typography.labelSmall, color = Color(0xFF94A3B8))
                        if (character.maxLifespanYears == -1) {
                            AppText("${character.currentLifespanYears} năm / ∞", style = LegadoTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color(0xFF4ADE80))
                        } else {
                            AppText("${character.currentLifespanYears}/${character.maxLifespanYears} năm", style = LegadoTheme.typography.labelSmall, color = Color(0xFFF1F5F9))
                        }
                    }
                    LinearProgressIndicator(
                        progress = {
                            if (character.maxLifespanYears == -1) 1f
                            else (character.currentLifespanYears.toFloat() / character.maxLifespanYears.coerceAtLeast(1)).coerceIn(0f, 1f)
                        },
                        modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                        color = if (character.maxLifespanYears == -1) Color(0xFF4ADE80) else Color(0xFF10B981),
                        trackColor = Color(0xFF334155),
                    )
                }
                // Khí lực
                Column(modifier = Modifier.weight(1f)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        AppText("Khí lực", style = LegadoTheme.typography.labelSmall, color = Color(0xFF94A3B8))
                        AppText("${character.currentStamina.toInt()}/${character.maxStamina.toInt()}", style = LegadoTheme.typography.labelSmall, color = Color(0xFFF1F5F9))
                    }
                    LinearProgressIndicator(
                        progress = { (character.currentStamina / character.maxStamina.coerceAtLeast(1f)).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                        color = Color(0xFFF59E0B),
                        trackColor = Color(0xFF334155),
                    )
                }
                // Căn cốt / Chiến lực tóm tắt
                Column(modifier = Modifier.weight(1f)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        AppText("Chiến lực", style = LegadoTheme.typography.labelSmall, color = Color(0xFF94A3B8))
                        AppText("${character.combatPower}", style = LegadoTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color(0xFFFFD700))
                    }
                    LinearProgressIndicator(
                        progress = { (character.rootBone / 30f).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                        color = Color(0xFFA855F7),
                        trackColor = Color(0xFF334155),
                    )
                }
            }
        }
    }
}

@Composable
private fun EasternMapCanvas(
    nodes: List<MapNodeUi>,
    geography: WorldGeography,
    currentNodeId: String,
    selectedNodeId: String?,
    movementPath: List<String>,
    character: CharacterUi,
    onSelectNode: (String) -> Unit,
    onDoubleClickNode: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val worldW = geography.worldWidth
    val worldH = geography.worldHeight

    var zoomScale by remember { mutableFloatStateOf(0.85f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var canvasSize by remember { mutableStateOf(androidx.compose.ui.geometry.Size.Zero) }

    val mapSprites = rememberGameMapSprites()

    val infiniteTransition = rememberInfiniteTransition(label = "playerMapAura")
    val auraScale by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "auraScale"
    )
    val floatOffset by infiniteTransition.animateFloat(
        initialValue = -3f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "floatOffset"
    )

    // 1. Bộ bút vẽ thư pháp tương phản cao (Dual-Pass Calligraphy Paints)
    val textOutlinePaint = remember {
        android.graphics.Paint().apply {
            color = android.graphics.Color.BLACK
            textSize = 27f
            isAntiAlias = true
            textAlign = android.graphics.Paint.Align.CENTER
            style = android.graphics.Paint.Style.STROKE
            strokeWidth = 5f
            strokeJoin = android.graphics.Paint.Join.ROUND
            isFakeBoldText = true
        }
    }
    val sectTextPaint = remember {
        android.graphics.Paint().apply {
            color = android.graphics.Color.rgb(0, 229, 255) // Cyan Thiên Thanh (#00E5FF)
            textSize = 27f
            isAntiAlias = true
            textAlign = android.graphics.Paint.Align.CENTER
            style = android.graphics.Paint.Style.FILL
            isFakeBoldText = true
        }
    }
    val cityTextPaint = remember {
        android.graphics.Paint().apply {
            color = android.graphics.Color.rgb(255, 215, 0) // Hoàng Kim (#FFD700)
            textSize = 27f
            isAntiAlias = true
            textAlign = android.graphics.Paint.Align.CENTER
            style = android.graphics.Paint.Style.FILL
            isFakeBoldText = true
        }
    }
    val townTextPaint = remember {
        android.graphics.Paint().apply {
            color = android.graphics.Color.rgb(248, 250, 252) // Bạch Ngọc (#F8FAFC)
            textSize = 26f
            isAntiAlias = true
            textAlign = android.graphics.Paint.Align.CENTER
            style = android.graphics.Paint.Style.FILL
            isFakeBoldText = true
        }
    }
    val dangerTextPaint = remember {
        android.graphics.Paint().apply {
            color = android.graphics.Color.rgb(251, 146, 60) // Chu Sa Cam (#FB923C)
            textSize = 26f
            isAntiAlias = true
            textAlign = android.graphics.Paint.Align.CENTER
            style = android.graphics.Paint.Style.FILL
            isFakeBoldText = true
        }
    }
    val facilitySubTextPaint = remember {
        android.graphics.Paint().apply {
            color = android.graphics.Color.rgb(253, 224, 71)
            textSize = 20f
            isAntiAlias = true
            textAlign = android.graphics.Paint.Align.CENTER
            setShadowLayer(5f, 0f, 1f, android.graphics.Color.BLACK)
        }
    }
    val waterLabelTextPaint = remember {
        android.graphics.Paint().apply {
            color = android.graphics.Color.rgb(186, 230, 253)
            textSize = 24f
            isAntiAlias = true
            textAlign = android.graphics.Paint.Align.CENTER
            setShadowLayer(6f, 0f, 2f, android.graphics.Color.BLACK)
            isFakeBoldText = true
        }
    }
    val mountainLabelTextPaint = remember {
        android.graphics.Paint().apply {
            color = android.graphics.Color.rgb(241, 245, 249)
            textSize = 25f
            isAntiAlias = true
            textAlign = android.graphics.Paint.Align.CENTER
            setShadowLayer(7f, 0f, 2f, android.graphics.Color.BLACK)
            isFakeBoldText = true
        }
    }
    val bridgeLabelTextPaint = remember {
        android.graphics.Paint().apply {
            color = android.graphics.Color.rgb(226, 232, 240)
            textSize = 18f
            isAntiAlias = true
            textAlign = android.graphics.Paint.Align.CENTER
            setShadowLayer(4f, 0f, 1f, android.graphics.Color.BLACK)
        }
    }
    val quadrantWatermarkPaint = remember {
        android.graphics.Paint().apply {
            color = android.graphics.Color.argb(40, 203, 213, 225)
            textSize = 38f
            isAntiAlias = true
            textAlign = android.graphics.Paint.Align.CENTER
            isFakeBoldText = true
            setShadowLayer(8f, 0f, 2f, android.graphics.Color.argb(90, 0, 0, 0))
        }
    }

    // Tự động căn giữa vị trí nhân vật khi lần đầu mở bản đồ
    LaunchedEffect(canvasSize, currentNodeId) {
        if (canvasSize.width > 0 && panOffset == Offset.Zero) {
            val playerNode = nodes.firstOrNull { it.id == currentNodeId }
            val targetX = playerNode?.x ?: (worldW / 2f)
            val targetY = playerNode?.y ?: (worldH / 2f)
            val initialZoom = (canvasSize.width / worldW * 1.15f).coerceIn(0.75f, 1.25f)
            zoomScale = initialZoom
            panOffset = Offset(
                x = canvasSize.width / 2f - targetX * initialZoom,
                y = canvasSize.height / 2f - targetY * initialZoom
            )
        }
    }

    // Giới hạn Pan Clamping mượt mà, triệt tiêu hoàn toàn khoảng xám trống
    val effectivePanX = if (canvasSize.width > 0) {
        if (worldW * zoomScale <= canvasSize.width) {
            (canvasSize.width - worldW * zoomScale) / 2f
        } else {
            panOffset.x.coerceIn(canvasSize.width - worldW * zoomScale - 120f, 120f)
        }
    } else panOffset.x

    val effectivePanY = if (canvasSize.height > 0) {
        if (worldH * zoomScale <= canvasSize.height) {
            (canvasSize.height - worldH * zoomScale) / 2f
        } else {
            panOffset.y.coerceIn(canvasSize.height - worldH * zoomScale - 120f, 120f)
        }
    } else panOffset.y

    Box(modifier = modifier.clipToBounds()) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        zoomScale = (zoomScale * zoom).coerceIn(0.40f, 3.5f)
                        panOffset = Offset(
                            x = panOffset.x + pan.x,
                            y = panOffset.y + pan.y
                        )
                    }
                }
                .pointerInput(nodes, zoomScale, effectivePanX, effectivePanY) {
                    detectTapGestures(
                        onTap = { offset ->
                            val mapX = (offset.x - effectivePanX) / zoomScale
                            val mapY = (offset.y - effectivePanY) / zoomScale
                            val clicked = nodes.firstOrNull { node ->
                                val dist = sqrt((mapX - node.x) * (mapX - node.x) + (mapY - node.y) * (mapY - node.y))
                                dist <= (36.dp.toPx() / zoomScale).coerceAtLeast(24.dp.toPx())
                            }
                            clicked?.let { onSelectNode(it.id) }
                        },
                        onDoubleTap = { offset ->
                            val mapX = (offset.x - effectivePanX) / zoomScale
                            val mapY = (offset.y - effectivePanY) / zoomScale
                            val clicked = nodes.firstOrNull { node ->
                                val dist = sqrt((mapX - node.x) * (mapX - node.x) + (mapY - node.y) * (mapY - node.y))
                                dist <= (36.dp.toPx() / zoomScale).coerceAtLeast(24.dp.toPx())
                            }
                            clicked?.let { onDoubleClickNode(it.id) }
                        }
                    )
                }
        ) {
            canvasSize = size
            val (w, h) = size.width to size.height

            // 1. NỀN VÔ TẬN TOÀN MÀN HÌNH (Infinite Parchment Canvas): Lấp kín 100% Viewport
            if (mapSprites.bgParchment != null) {
                drawImage(
                    image = mapSprites.bgParchment,
                    dstOffset = IntOffset.Zero,
                    dstSize = IntSize(w.toInt(), h.toInt())
                )
                // Overlay nhẹ giữ tông cổ phong nhưng KHÔNG che mất texture
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0x331A1510),  // 20% opacity tâm — giữ parchment rõ
                            Color(0x55170F0A),  // 33% opacity viền trong
                            Color(0x880D0906)   // 53% opacity rìa ngoài — tối dần nhẹ
                        ),
                        center = Offset(w / 2f, h / 2f),
                        radius = maxOf(w, h) * 0.95f
                    )
                )
            } else {
                // Fallback nâu cổ phong thay vì đen xanh
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF2A2318), Color(0xFF1A1510), Color(0xFF100D08)),
                        center = Offset(w / 2f, h / 2f),
                        radius = maxOf(w, h) * 0.95f
                    )
                )
            }

            // 2. KHÔNG GIAN THẾ GIỚI ĐỒNG DẠNG (ISOTROPIC WORLD SPACE) TRONG WITH_TRANSFORM
            withTransform({
                translate(left = effectivePanX, top = effectivePanY)
                scale(scaleX = zoomScale, scaleY = zoomScale, pivot = Offset.Zero)
            }) {
                val nodesMap = nodes.associateBy { it.id }

                // --- LỚP 1: BẢN ĐỒ ĐẠI LỤC BÁT HOANG & SẮC THÁI ĐỊA HÌNH VÙNG (REGIONAL WASHES) ---
                // Nền đất liền cổ kính
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF1E1A14), Color(0xFF24201A), Color(0xFF1A1610)),
                        startY = 0f,
                        endY = worldH
                    ),
                    topLeft = Offset.Zero,
                    size = androidx.compose.ui.geometry.Size(worldW, worldH)
                )

                // Vực Bắc Minh Băng Nguyên (Cực Bắc: Băng giá & Lôi vân tuyết sương)
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0x5588BDF8), Color(0x351E5A8F), Color.Transparent),
                        startY = 0f,
                        endY = 560f
                    ),
                    topLeft = Offset.Zero,
                    size = androidx.compose.ui.geometry.Size(worldW, 560f)
                )

                // Vực Tây Côn Lôn & Sa Mạc Hoang Vu (Phía Tây: Cát vàng hoàng thổ)
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color(0x55B08B50), Color(0x358C6B38), Color.Transparent),
                        startX = 0f,
                        endX = 750f
                    ),
                    topLeft = Offset(0f, 250f),
                    size = androidx.compose.ui.geometry.Size(750f, 1050f)
                )

                // Vực Nam Hoang Miêu Cương & Thập Vạn Thú Lâm (Phía Nam: Rừng rậm bích lục & Đầm lầy u minh)
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color(0x401A6B42), Color(0x550D4F2B)),
                        startY = 1350f,
                        endY = worldH
                    ),
                    topLeft = Offset(0f, 1350f),
                    size = androidx.compose.ui.geometry.Size(worldW, worldH - 1350f)
                )

                // Trung Nguyên Thần Châu (Phồn hoa ngọc bích trung tâm)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x2820C990), Color(0x1810B981), Color.Transparent),
                        center = Offset(1050f, 1050f),
                        radius = 450f
                    ),
                    radius = 450f,
                    center = Offset(1050f, 1050f)
                )

                // --- LỚP 2: ĐÔNG HẢI LAM NGỌC, BỜ BIỂN CÁT VÀNG & BỌT SÓNG VỖ BỜ (PAINTERLY COASTLINE) ---
                val coastPath = androidx.compose.ui.graphics.Path()
                val beachPath = androidx.compose.ui.graphics.Path()
                val seaSteps = 60
                val dy = worldH / seaSteps

                // Xây dựng đường bờ biển uốn lượn tự nhiên Catmull/Sine
                coastPath.moveTo(worldW + 200f, 0f)
                beachPath.moveTo(geography.coastLineX + 25f, 0f)

                for (step in 0..seaSteps) {
                    val currY = step * dy
                    val undulation = sin(currY.toDouble() * 0.0055).toFloat() * 85f +
                            cos(currY.toDouble() * 0.013).toFloat() * 50f +
                            sin(currY.toDouble() * 0.028).toFloat() * 20f
                    val coastX = geography.coastLineX + undulation
                    if (step == 0) {
                        coastPath.lineTo(coastX, currY)
                    } else {
                        coastPath.lineTo(coastX, currY)
                    }
                    beachPath.lineTo(coastX, currY)
                }
                coastPath.lineTo(worldW + 200f, worldH)
                coastPath.close()

                // Nước biển Đông Hải ngọc bích chuyển sắc dịu êm ra biển thẳm
                drawPath(
                    path = coastPath,
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xEE1E8B96), // Nước nông xanh lam ngọc sáng (Bright Turquoise)
                            Color(0xEE167180), // Biển trung hải
                            Color(0xFF0E5567), // Biển sâu lam
                            Color(0xFF083A4A)  // Thâm hải
                        ),
                        startX = geography.coastLineX - 60f,
                        endX = worldW
                    )
                )

                // Dải cát vàng duyên hải mềm mại (Sandy Coastline Beach)
                drawPath(
                    path = beachPath,
                    color = Color(0xBBE8D5A8),
                    style = Stroke(width = 22f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                )
                drawPath(
                    path = beachPath,
                    color = Color(0x88D4B87C),
                    style = Stroke(width = 32f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                )

                // Dải bọt sóng trắng vỗ bờ biển Đông Hải
                drawPath(
                    path = beachPath,
                    color = Color(0xBBF0FDF4),
                    style = Stroke(
                        width = 4.5f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 14f), 0f)
                    )
                )

                // Các làn sóng biển cuộn trôi ngoài khơi xa
                for (waveIdx in 1..7) {
                    val wY = 160f + waveIdx * 240f
                    val waveStartX = geography.coastLineX + 110f + (waveIdx % 3) * 60f
                    val wavePath = androidx.compose.ui.graphics.Path().apply {
                        moveTo(waveStartX, wY)
                        cubicTo(
                            waveStartX + 40f, wY - 10f,
                            waveStartX + 80f, wY + 12f,
                            waveStartX + 140f, wY - 6f
                        )
                    }
                    drawPath(
                        path = wavePath,
                        color = Color(0x6668D5FF),
                        style = Stroke(width = 2.5f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                    )
                }

                // --- LỚP 3: HẢI NGOẠI TIÊN ĐẢO (BỒNG LAI, DOANH CHÂU, PHƯƠNG TRƯỢNG) BẰNG ASSET WEBP ---
                geography.islands.forEach { island ->
                    val isleX = island.centerX
                    val isleY = island.centerY
                    val isleR = island.radius
                    val islandSprite = mapSprites.islandFairy

                    if (islandSprite != null) {
                        val spriteW = isleR * 2.6f
                        val spriteH = isleR * 2.0f
                        drawImage(
                            image = islandSprite,
                            dstOffset = IntOffset((isleX - spriteW / 2f).toInt(), (isleY - spriteH / 2f).toInt()),
                            dstSize = IntSize(spriteW.toInt(), spriteH.toInt())
                        )
                    } else {
                        // Fallback
                        drawCircle(
                            color = Color(0xFFE8D5A8),
                            radius = isleR * 1.05f,
                            center = Offset(isleX, isleY)
                        )
                        drawCircle(
                            color = Color(0xFF1E5B45),
                            radius = isleR,
                            center = Offset(isleX, isleY)
                        )
                    }

                    // Nhãn Tiên Đảo
                    drawContext.canvas.nativeCanvas.drawText(
                        island.name,
                        isleX,
                        isleY + isleR + 24f,
                        waterLabelTextPaint
                    )
                }

                // --- LỚP 4: ĐẠI HỒ BÍCH BA & ĐỘNG ĐÌNH (LAKES) BẰNG ASSET WEBP ---
                geography.lakes.forEach { lake ->
                    val lakeX = lake.centerX
                    val lakeY = lake.centerY
                    val radX = lake.radiusX
                    val radY = lake.radiusY
                    val lakeSprite = mapSprites.lakeJade

                    if (lakeSprite != null) {
                        val spriteW = radX * 2.4f
                        val spriteH = radY * 2.4f
                        drawImage(
                            image = lakeSprite,
                            dstOffset = IntOffset((lakeX - spriteW / 2f).toInt(), (lakeY - spriteH / 2f).toInt()),
                            dstSize = IntSize(spriteW.toInt(), spriteH.toInt())
                        )
                    } else {
                        // Fallback
                        drawOval(
                            color = Color(0xAA1E8B96),
                            topLeft = Offset(lakeX - radX, lakeY - radY),
                            size = androidx.compose.ui.geometry.Size(radX * 2f, radY * 2f)
                        )
                    }

                    drawContext.canvas.nativeCanvas.drawText(
                        lake.name,
                        lakeX,
                        lakeY + radY + 22f,
                        waterLabelTextPaint
                    )
                }

                // --- LỚP 5: ĐẠI GIANG LƯU VỰC UỐN KHÚC NỞ RỘNG (TAPERED MEANDERING RIVERS) ---
                geography.rivers.forEach { river ->
                    val wps = river.waypoints
                    if (wps.size >= 2) {
                        // Tính chuỗi điểm spline mịn màng từ Catmull-Rom
                        val fullSpline = mutableListOf<Pair<Float, Float>>()
                        for (k in 0 until (wps.size - 1)) {
                            val p0 = if (k > 0) wps[k - 1] else wps[k]
                            val p1 = wps[k]
                            val p2 = wps[k + 1]
                            val p3 = if (k + 2 < wps.size) wps[k + 2] else wps[k + 1]
                            val segSpline = OrganicTerrainEngine.interpolateCatmullRom(p0, p1, p2, p3, steps = 12)
                            if (fullSpline.isNotEmpty() && segSpline.isNotEmpty()) {
                                fullSpline.addAll(segSpline.drop(1))
                            } else {
                                fullSpline.addAll(segSpline)
                            }
                        }

                        if (fullSpline.size >= 2) {
                            val riverPath = androidx.compose.ui.graphics.Path()
                            riverPath.moveTo(fullSpline.first().first, fullSpline.first().second)
                            for (idx in 1 until fullSpline.size) {
                                riverPath.lineTo(fullSpline[idx].first, fullSpline[idx].second)
                            }

                            // Sông có độ rộng nở dần từ thượng nguồn ra biển
                            val baseWidth = river.width
                            // 1. Viền thung lũng sông xanh mướt
                            drawPath(
                                path = riverPath,
                                color = Color(0x662E7D55),
                                style = Stroke(width = baseWidth + 8f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                            )
                            // 2. Lòng sông nước sâu xanh biếc
                            drawPath(
                                path = riverPath,
                                color = Color(0xDD2B7098),
                                style = Stroke(width = baseWidth, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                            )
                            // 3. Tâm dòng chảy cuồn cuộn phản chiếu ánh trời
                            drawPath(
                                path = riverPath,
                                color = Color(0x88C5EDFD),
                                style = Stroke(width = baseWidth * 0.35f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                            )

                            // Tên đại giang giữa dòng
                            val midPt = fullSpline[fullSpline.size / 2]
                            drawContext.canvas.nativeCanvas.drawText(
                                river.name,
                                midPt.first,
                                midPt.second - 16f,
                                waterLabelTextPaint
                            )
                        }
                    }
                }

                // --- LỚP 6: RẶNG NÚI SƠN THỦY BẰNG ASSET WEBP (SHANSHUI MOUNTAIN SPRITES) ---
                geography.mountains.forEach { mountain ->
                    val mX = mountain.peakX
                    val mY = mountain.peakY
                    val r = mountain.ridgeRadius
                    val isSnow = mY < 600f || mountain.name.contains("Tuyết") || mountain.name.contains("Bắc Minh")

                    val mountainSprite = when {
                        mountain.state == MountainState.FLOATING -> mapSprites.mountainFloating
                        isSnow -> mapSprites.mountainSnow
                        else -> mapSprites.mountainGreen
                    } ?: mapSprites.getSprite("node_mountain_peak")

                    if (mountainSprite != null) {
                        val spriteW = r * 2.4f
                        val spriteH = r * 1.8f
                        val dstLeft = (mX - spriteW / 2f).toInt()
                        val dstTop = (mY + r * 0.40f - spriteH).toInt()
                        drawImage(
                            image = mountainSprite,
                            dstOffset = IntOffset(dstLeft, dstTop),
                            dstSize = IntSize(spriteW.toInt(), spriteH.toInt())
                        )
                    }

                    // Tên Thần Sơn
                    val iconPrefix = if (mountain.state == MountainState.FLOATING) "☁" else "▲"
                    drawContext.canvas.nativeCanvas.drawText(
                        "$iconPrefix ${mountain.name}",
                        mX,
                        mY - r * 0.70f,
                        mountainLabelTextPaint
                    )
                }

                // --- LỚP 7: QUAN ĐẠO UỐN LƯỢN & CẦU ĐÁ VƯỢT SÔNG (SPLINE ROADS & BRIDGES) ---
                val drawnEdges = mutableSetOf<String>()
                val bridgeCrossings = mutableListOf<OrganicTerrainEngine.RiverCrossing>()

                for (nodeA in nodes) {
                    val pA = Pair(nodeA.x, nodeA.y)
                    for (nbId in nodeA.neighborIds) {
                        val edgeKey = if (nodeA.id < nbId) "${nodeA.id}_$nbId" else "${nbId}_${nodeA.id}"
                        if (drawnEdges.add(edgeKey)) {
                            val nodeB = nodesMap[nbId] ?: continue
                            if (nodeA.fogState == NodeFogState.HIDDEN && nodeB.fogState == NodeFogState.HIDDEN) {
                                continue
                            }
                            val pB = Pair(nodeB.x, nodeB.y)

                            // 1. Tính điểm uốn lượn tự nhiên men thung lũng (Bézier Curve)
                            val ctrl = OrganicTerrainEngine.computeRoadCurvedControlPoint(
                                pA, pB,
                                seed = nodeA.id.hashCode() xor nbId.hashCode()
                            )
                            val roadPath = androidx.compose.ui.graphics.Path().apply {
                                moveTo(pA.first, pA.second)
                                quadraticTo(ctrl.first, ctrl.second, pB.first, pB.second)
                            }

                            // 2. Màu sắc quan đạo theo độ thám hiểm
                            val roadColor = when {
                                nodeA.fogState == NodeFogState.HIDDEN || nodeB.fogState == NodeFogState.HIDDEN ->
                                    Color(0x336B5838)
                                nodeA.fogState == NodeFogState.REVEALED && nodeB.fogState == NodeFogState.REVEALED ->
                                    Color(0x778C7355)
                                else ->
                                    Color(0xBB9E814D) // Đã đi qua: Hoàng thổ ấm áp
                            }

                            drawPath(
                                path = roadPath,
                                color = roadColor,
                                style = Stroke(
                                    width = 2.4f,
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f), 0f)
                                )
                            )

                            // 3. Tìm giao cắt sông để cắm Cầu Đá
                            val crossings = OrganicTerrainEngine.findRiverCrossings(pA, pB, geography.rivers)
                            bridgeCrossings.addAll(crossings)
                        }
                    }
                }

                // Vẽ các Cầu Đá Cổ Phong tại điểm giao cắt sông (BẰNG ASSET WEBP)
                bridgeCrossings.forEach { bridge ->
                    val bx = bridge.x
                    val by = bridge.y
                    val bridgeSprite = mapSprites.stoneBridge

                    if (bridgeSprite != null) {
                        val bw = 48f
                        val bh = 28f
                        val deg = Math.toDegrees(bridge.roadAngleRad.toDouble()).toFloat()
                        withTransform({
                            translate(left = bx, top = by)
                            rotate(degrees = deg, pivot = Offset.Zero)
                        }) {
                            drawImage(
                                image = bridgeSprite,
                                dstOffset = IntOffset((-bw / 2f).toInt(), (-bh / 2f).toInt()),
                                dstSize = IntSize(bw.toInt(), bh.toInt())
                            )
                        }
                    } else {
                        val rad = bridge.roadAngleRad
                        val perpRad = rad + (PI / 2.0).toFloat()
                        val bridgeLen = 22f
                        val bridgeW = 10f
                        val cosPerp = cos(perpRad.toDouble()).toFloat()
                        val sinPerp = sin(perpRad.toDouble()).toFloat()
                        drawLine(
                            color = Color(0xFFE2E8F0),
                            start = Offset(bx - cosPerp * bridgeW, by - sinPerp * bridgeW),
                            end = Offset(bx + cosPerp * bridgeW, by + sinPerp * bridgeW),
                            strokeWidth = bridgeLen
                        )
                    }

                    drawContext.canvas.nativeCanvas.drawText(
                        "Cầu Đá",
                        bx,
                        by - 18f,
                        bridgeLabelTextPaint
                    )
                }

                // --- LỚP 8: LỘ TRÌNH DI CHUYỂN DỰ KIẾN (GOLDEN GLOW PATH) ---
                if (movementPath.size >= 2) {
                    for (idx in 0 until (movementPath.size - 1)) {
                        val p1 = nodesMap[movementPath[idx]]
                        val p2 = nodesMap[movementPath[idx + 1]]
                        if (p1 != null && p2 != null) {
                            val ctrl = OrganicTerrainEngine.computeRoadCurvedControlPoint(
                                Pair(p1.x, p1.y), Pair(p2.x, p2.y),
                                seed = p1.id.hashCode() xor p2.id.hashCode()
                            )
                            val pathCurve = androidx.compose.ui.graphics.Path().apply {
                                moveTo(p1.x, p1.y)
                                quadraticTo(ctrl.first, ctrl.second, p2.x, p2.y)
                            }
                            // Hào quang vàng rực tỏa rộng
                            drawPath(
                                path = pathCurve,
                                color = Color(0x55FFD700),
                                style = Stroke(width = 8f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                            )
                            // Tia sáng vàng kim dẫn lối
                            drawPath(
                                path = pathCurve,
                                color = Color(0xFFFFD700),
                                style = Stroke(width = 3f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                            )
                        }
                    }
                }

                // --- LỚP 9: 50+ CỨ ĐIỂM SƠN MÔN, THÀNH TRÌ & SƯƠNG MÙ THẦN THỨC ---
                nodes.forEach { node ->
                    val nX = node.x
                    val nY = node.y
                    val nodeCenter = Offset(nX, nY)
                    val isCurrent = (node.id == currentNodeId)
                    val isSelected = (node.id == selectedNodeId)

                    val spriteKey = GameAssetManager.getNodeSprite(
                        facilityName = node.facilityName,
                        biomeId = node.biomeName,
                        dangerLevel = node.dangerLevel,
                        nodeName = node.name
                    ).substringAfterLast("/").substringBeforeLast(".")

                    val spriteBmp = mapSprites.getSprite(spriteKey)
                    val spritePx = if (isCurrent || isSelected) 80f else 64f

                    when (node.fogState) {
                        NodeFogState.HIDDEN -> {
                            // SƯƠNG MÙ THẦN THỨC BẰNG ASSET CLOUD WEBP
                            val cloudBmp = mapSprites.fogCloud ?: mapSprites.getSprite("node_fog_cloud")
                            if (cloudBmp != null) {
                                val cloudSize = 88f
                                drawImage(
                                    image = cloudBmp,
                                    dstOffset = IntOffset((nX - cloudSize / 2f).toInt(), (nY - cloudSize / 2f).toInt()),
                                    dstSize = IntSize(cloudSize.toInt(), cloudSize.toInt()),
                                    alpha = 0.85f
                                )
                            } else {
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(Color(0x55E2E8F0), Color(0x2294A3B8), Color.Transparent),
                                        center = nodeCenter,
                                        radius = 36f
                                    ),
                                    radius = 36f,
                                    center = nodeCenter
                                )
                            }
                        }
                        NodeFogState.REVEALED -> {
                            val dangerColor = when (node.dangerLevel) {
                                1 -> Color(0xFF38BDF8)
                                2 -> Color(0xFF4ADE80)
                                3 -> Color(0xFFFBBF24)
                                else -> Color(0xFFEF4444)
                            }

                            if (isSelected) {
                                drawCircle(
                                    color = dangerColor.copy(alpha = 0.35f),
                                    radius = spritePx * 0.9f,
                                    center = nodeCenter
                                )
                            }

                            if (spriteBmp != null) {
                                drawImage(
                                    image = spriteBmp,
                                    dstOffset = IntOffset((nX - spritePx / 2f).toInt(), (nY - spritePx / 2f).toInt()),
                                    dstSize = IntSize(spritePx.toInt(), spritePx.toInt()),
                                    alpha = 0.75f
                                )
                            } else {
                                drawCircle(
                                    color = dangerColor.copy(alpha = 0.6f),
                                    radius = 18f,
                                    center = nodeCenter
                                )
                            }

                            drawCircle(
                                color = Color(0xFF94A3B8).copy(alpha = 0.8f),
                                radius = spritePx / 2f + 3f,
                                center = nodeCenter,
                                style = Stroke(width = 1.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)))
                            )
                        }
                        NodeFogState.VISITED -> {
                            val dangerColor = when (node.dangerLevel) {
                                1 -> Color(0xFF38BDF8)
                                2 -> Color(0xFF4ADE80)
                                3 -> Color(0xFFFBBF24)
                                else -> Color(0xFFEF4444)
                            }

                            // Hào quang tỏa rực rỡ khi nhân vật đang đứng hoặc chọn
                            if (isCurrent || isSelected) {
                                drawCircle(
                                    color = if (isCurrent) Color(0x66FFD700) else dangerColor.copy(alpha = 0.35f),
                                    radius = spritePx * 1.05f,
                                    center = nodeCenter
                                )
                            }

                            // Vòng viền nền thủy mặc
                            drawCircle(
                                color = Color(0xCC0F172A),
                                radius = spritePx / 2f + 3f,
                                center = nodeCenter
                            )

                            // Vẽ Sprite Icon Kiến Trúc
                            if (spriteBmp != null) {
                                drawImage(
                                    image = spriteBmp,
                                    dstOffset = IntOffset((nX - spritePx / 2f).toInt(), (nY - spritePx / 2f).toInt()),
                                    dstSize = IntSize(spritePx.toInt(), spritePx.toInt())
                                )
                            } else {
                                drawCircle(
                                    color = dangerColor,
                                    radius = 22f,
                                    center = nodeCenter
                                )
                            }

                            // Vòng viền nổi bật
                            drawCircle(
                                color = if (isCurrent) Color(0xFFFFD700) else if (isSelected) Color.White else dangerColor,
                                radius = spritePx / 2f + 2f,
                                center = nodeCenter,
                                style = Stroke(width = if (isCurrent) 2.8f else 1.6f)
                            )

                            // Điểm minh họa nhân vật với hào quang cảnh giới Bát Hoang ở Bản đồ Cấp 3
                            if (isCurrent) {
                                val realmColor = when (character.realm.powerTier) {
                                    PowerTier.TIER_0_MORTAL -> Color(0xFF94A3B8)
                                    PowerTier.TIER_1_SUPERHUMAN_NOVICE -> Color(0xFF38BDF8)
                                    PowerTier.TIER_2_TRANSCENDENT_MASTER -> Color(0xFF34D399)
                                    PowerTier.TIER_3_GRANDMASTER -> Color(0xFFFBBF24)
                                    PowerTier.TIER_4_DOMAIN_SOVEREIGN -> Color(0xFFA855F7)
                                    PowerTier.TIER_5_APEX_MORTAL -> Color(0xFFEF4444)
                                    else -> Color(0xFFFFD700)
                                }

                                // Hào quang sóng chân khí lan tỏa
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(realmColor.copy(alpha = 0.5f), realmColor.copy(alpha = 0.15f), Color.Transparent),
                                        center = nodeCenter,
                                        radius = spritePx * 1.15f * auraScale
                                    ),
                                    radius = spritePx * 1.15f * auraScale,
                                    center = nodeCenter
                                )

                                // Vòng bảo hộ trận pháp Bát Quái
                                drawCircle(
                                    color = realmColor.copy(alpha = 0.85f),
                                    radius = spritePx * 0.72f * auraScale,
                                    center = nodeCenter,
                                    style = Stroke(width = 2.2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f)))
                                )

                                // Điểm pin định vị với dao động lơ lửng ngự phong
                                val pinOffsetY = floatOffset
                                if (mapSprites.playerPin != null) {
                                    val pinSize = 48f
                                    drawImage(
                                        image = mapSprites.playerPin,
                                        dstOffset = IntOffset((nX - pinSize / 2f).toInt(), (nY - spritePx / 2f - pinSize * 0.95f + pinOffsetY).toInt()),
                                        dstSize = IntSize(pinSize.toInt(), pinSize.toInt())
                                    )
                                }

                                // Hồng tâm chân nguyên
                                drawCircle(
                                    color = realmColor,
                                    radius = 4.5f,
                                    center = nodeCenter
                                )

                                // Danh hiệu Đạo Hiệu / Cảnh giới bay phía trên định vị
                                val titleText = character.daoTitle.ifBlank { character.name }
                                val badgeY = nY - spritePx / 2f - 48f * 0.98f + pinOffsetY - 8f
                                drawContext.canvas.nativeCanvas.drawText(titleText, nX, badgeY, textOutlinePaint)
                                drawContext.canvas.nativeCanvas.drawText(titleText, nX, badgeY, sectTextPaint)
                            }

                            // Nhãn tên cứ điểm phân cấp sắc màu rực rỡ với Dual-Pass Outline
                            if (zoomScale >= 0.65f || isCurrent || isSelected) {
                                val fillPaint = when {
                                    node.name.contains("Tông") || node.name.contains("Môn") || node.name.contains("Phong") -> sectTextPaint
                                    node.name.contains("Thành") || node.name.contains("Trấn") || node.name.contains("Phường") -> cityTextPaint
                                    node.dangerLevel >= 3 || node.name.contains("Huyệt") || node.name.contains("Yêu") -> dangerTextPaint
                                    else -> townTextPaint
                                }

                                val labelY = nY + spritePx / 2f + 18f
                                // Pass 1: Outline Đen chống lóa
                                drawContext.canvas.nativeCanvas.drawText(node.name, nX, labelY, textOutlinePaint)
                                // Pass 2: Chữ màu phong cách cổ phong
                                drawContext.canvas.nativeCanvas.drawText(node.name, nX, labelY, fillPaint)

                                if (isSelected && node.facilityName != null) {
                                    drawContext.canvas.nativeCanvas.drawText(
                                        "[${node.facilityName}]",
                                        nX,
                                        labelY + 20f,
                                        facilitySubTextPaint
                                    )
                                }
                            }
                        }
                    }
                }

                // --- LỚP 10: CHỮ THỦY MẶC ĐỊNH VỊ 5 ĐẠI VỰC BÁT HOANG (CALLIGRAPHY WATERMARKS) ---
                drawContext.canvas.nativeCanvas.drawText("【BẮC MINH BĂNG NGUYÊN】", 0.50f * worldW, 0.08f * worldH, quadrantWatermarkPaint)
                drawContext.canvas.nativeCanvas.drawText("【TÂY CÔN LÔN & HOANG MẠC】", 0.22f * worldW, 0.28f * worldH, quadrantWatermarkPaint)
                drawContext.canvas.nativeCanvas.drawText("【TRUNG NGUYÊN THẦN CHÂU】", 0.50f * worldW, 0.50f * worldH, quadrantWatermarkPaint)
                drawContext.canvas.nativeCanvas.drawText("【ĐÔNG HẢI TIÊN CẢNH】", 0.82f * worldW, 0.50f * worldH, quadrantWatermarkPaint)
                drawContext.canvas.nativeCanvas.drawText("【NAM HOANG MIÊU CƯƠNG】", 0.45f * worldW, 0.94f * worldH, quadrantWatermarkPaint)
            }
        }

        // 11. Thanh Nút Nổi Điều Khiển Thu Phóng & Định Vị (Floating Map Controls)
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 12.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. Nút Định Vị Người Chơi
            Surface(
                shape = CircleShape,
                color = Color(0xFF1E293B).copy(alpha = 0.92f),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF475569)),
                modifier = Modifier.size(40.dp)
            ) {
                IconButton(
                    onClick = {
                        val playerNode = nodes.firstOrNull { it.id == currentNodeId }
                        if (playerNode != null && canvasSize.width > 0) {
                            zoomScale = 1.15f
                            panOffset = Offset(
                                x = canvasSize.width / 2f - playerNode.x * 1.15f,
                                y = canvasSize.height / 2f - playerNode.y * 1.15f
                            )
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                ) {
                    Icon(
                        imageVector = Icons.Default.Navigation,
                        contentDescription = "Định vị người chơi",
                        tint = Color(0xFFFFD700),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // 2. Nút Toàn Cảnh Bát Hoang (Fit full map)
            Surface(
                shape = CircleShape,
                color = Color(0xFF1E293B).copy(alpha = 0.92f),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF475569)),
                modifier = Modifier.size(40.dp)
            ) {
                IconButton(
                    onClick = {
                        if (canvasSize.width > 0 && canvasSize.height > 0) {
                            val fitZoom = (canvasSize.width / worldW).coerceAtMost(canvasSize.height / worldH) * 0.95f
                            zoomScale = fitZoom.coerceIn(0.40f, 1.0f)
                            panOffset = Offset(
                                x = (canvasSize.width - worldW * zoomScale) / 2f,
                                y = (canvasSize.height - worldH * zoomScale) / 2f
                            )
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                ) {
                    Icon(
                        imageVector = Icons.Default.TravelExplore,
                        contentDescription = "Toàn cảnh Bát Hoang",
                        tint = Color(0xFF38BDF8),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // 3. Nút Phóng To
            Surface(
                shape = CircleShape,
                color = Color(0xFF1E293B).copy(alpha = 0.92f),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF475569)),
                modifier = Modifier.size(38.dp)
            ) {
                IconButton(
                    onClick = { zoomScale = (zoomScale + 0.25f).coerceAtMost(3.5f) },
                    modifier = Modifier.fillMaxSize()
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Phóng to",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // 4. Hiển thị % Thu Phóng
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color(0xFF0F172A).copy(alpha = 0.88f),
                border = androidx.compose.foundation.BorderStroke(0.5.dp, Color(0xFF334155)),
                modifier = Modifier.padding(vertical = 1.dp)
            ) {
                AppText(
                    text = "${(zoomScale * 100).toInt()}%",
                    style = LegadoTheme.typography.labelSmall,
                    fontSize = 9.sp,
                    color = Color(0xFF94A3B8),
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }

            // 5. Nút Thu Nhỏ
            Surface(
                shape = CircleShape,
                color = Color(0xFF1E293B).copy(alpha = 0.92f),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF475569)),
                modifier = Modifier.size(38.dp)
            ) {
                IconButton(
                    onClick = { zoomScale = (zoomScale - 0.25f).coerceAtLeast(0.40f) },
                    modifier = Modifier.fillMaxSize()
                ) {
                    Icon(
                        imageVector = Icons.Default.Remove,
                        contentDescription = "Thu nhỏ",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun BottomNavigationDeck(
    recentLog: String?,
    isAutoMode: Boolean,
    onOpenCharacter: () -> Unit,
    onOpenCultivation: () -> Unit,
    onOpenChronicle: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = Color(0xFF111827),
        tonalElevation = 8.dp,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Thanh nhật ký vắn tắt (Mini Log Bar)
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color(0xFF0B101E),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF1E293B)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenChronicle() }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    AppText(
                        text = recentLog ?: "Đang tĩnh tâm ngưng thần tại đại hoang...",
                        style = LegadoTheme.typography.bodySmall,
                        color = Color(0xFFCBD5E1),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (isAutoMode) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = Color(0xFF10B981).copy(alpha = 0.2f),
                            border = androidx.compose.foundation.BorderStroke(0.5.dp, Color(0xFF10B981))
                        ) {
                            AppText(
                                text = "⚡ AUTO",
                                style = LegadoTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF10B981),
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                fontSize = 9.sp
                            )
                        }
                    }
                }
            }

            // Thanh 4 Nút Điều Hướng Chuẩn Bát Hoang: [Nhân Vật] [Tu Luyện] [Nhật Ký] [Cài Đặt]
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // 1. Nhân Vật
                Button(
                    onClick = onOpenCharacter,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E293B), contentColor = Color(0xFFF8FAFC))
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(imageVector = Icons.Default.Face, contentDescription = null, tint = Color(0xFFFFD700), modifier = Modifier.size(18.dp))
                        AppText("Nhân Vật", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                }

                // 2. Tu Luyện
                Button(
                    onClick = onOpenCultivation,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E293B), contentColor = Color(0xFFF8FAFC))
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(imageVector = Icons.Default.SelfImprovement, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(18.dp))
                        AppText("Tu Luyện", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                }

                // 3. Nhật Ký
                Button(
                    onClick = onOpenChronicle,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E293B), contentColor = Color(0xFFF8FAFC))
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(imageVector = Icons.Default.MenuBook, contentDescription = null, tint = Color(0xFF4ADE80), modifier = Modifier.size(18.dp))
                        AppText("Nhật Ký", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                }

                // 4. Cài Đặt
                Button(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isAutoMode) Color(0xFF14532D) else Color(0xFF1E293B),
                        contentColor = if (isAutoMode) Color(0xFF86EFAC) else Color(0xFFF8FAFC)
                    )
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = null,
                            tint = if (isAutoMode) Color(0xFF4ADE80) else Color(0xFF94A3B8),
                            modifier = Modifier.size(18.dp)
                        )
                        AppText("Cài Đặt", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun NodeInfoDialog(
    dialog: GameDialog.NodeInfo,
    onTravel: (String) -> Unit,
    onEnterTown: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        NormalCard(
            cornerRadius = 20.dp,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
        ) {
            Column(
                modifier = Modifier
                    .background(Color(0xFF1E293B))
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header với icon và tên cứ điểm
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = when (dialog.fogState) {
                                NodeFogState.VISITED -> Color(0xFF38BDF8).copy(alpha = 0.2f)
                                NodeFogState.REVEALED -> Color(0xFFFBBF24).copy(alpha = 0.2f)
                                NodeFogState.HIDDEN -> Color(0xFF64748B).copy(alpha = 0.2f)
                            },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = when (dialog.fogState) {
                                        NodeFogState.VISITED -> if (dialog.isCurrent) Icons.Default.Navigation else Icons.Default.Fort
                                        NodeFogState.REVEALED -> Icons.Default.TravelExplore
                                        NodeFogState.HIDDEN -> Icons.Default.Cloud
                                    },
                                    contentDescription = null,
                                    tint = when (dialog.fogState) {
                                        NodeFogState.VISITED -> if (dialog.isCurrent) Color(0xFFFFD700) else Color(0xFF38BDF8)
                                        NodeFogState.REVEALED -> Color(0xFFFBBF24)
                                        NodeFogState.HIDDEN -> Color(0xFF94A3B8)
                                    },
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        Column {
                            AppText(
                                text = dialog.name,
                                style = LegadoTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFF8FAFC)
                            )
                            val statusDesc = when (dialog.fogState) {
                                NodeFogState.VISITED -> if (dialog.isCurrent) "📍 Vị Trí Hiện Tại" else "👁️ Đã Khai Phá"
                                NodeFogState.REVEALED -> "🌫️ Có Phong Thanh Tin Tức"
                                NodeFogState.HIDDEN -> "🌑 Vùng Sương Mù Bí Ẩn"
                            }
                            AppText(
                                text = statusDesc,
                                style = LegadoTheme.typography.labelSmall,
                                color = when (dialog.fogState) {
                                    NodeFogState.VISITED -> if (dialog.isCurrent) Color(0xFFFFD700) else Color(0xFF4ADE80)
                                    NodeFogState.REVEALED -> Color(0xFFFBBF24)
                                    NodeFogState.HIDDEN -> Color(0xFF94A3B8)
                                }
                            )
                        }
                    }

                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Đóng", tint = Color(0xFF94A3B8))
                    }
                }

                HorizontalDivider(color = Color(0xFF334155))

                // Nội dung chi tiết theo trạng thái Sương Mù
                when (dialog.fogState) {
                    NodeFogState.HIDDEN -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFF0F172A),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF334155)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(imageVector = Icons.Default.VisibilityOff, contentDescription = null, tint = Color(0xFF94A3B8), modifier = Modifier.size(16.dp))
                                    AppText(
                                        text = "Sương Mù Thượng Cổ Bao Phủ",
                                        style = LegadoTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFE2E8F0)
                                    )
                                }
                                AppText(
                                    text = "Vùng sơn hà mịt mùng cấm chế viễn cổ, chưa từng có tu sĩ nào lập thành địa đồ. Ngươi có thể phi thân đến các cứ điểm lân cận để vén màn sương, hoặc đến Trà Lâu / Phường Thị nghe ngóng phong thanh mua ngọc giản bản đồ.",
                                    style = LegadoTheme.typography.bodySmall,
                                    color = Color(0xFF94A3B8),
                                    lineHeight = 18.sp
                                )
                            }
                        }
                    }
                    NodeFogState.REVEALED -> {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            // Địa hình & Độ nguy hiểm
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFF0F172A),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        AppText("Địa hình phong thổ", style = LegadoTheme.typography.labelSmall, color = Color(0xFF94A3B8))
                                        AppText(dialog.biomeName, style = LegadoTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = Color.White)
                                    }
                                    val dangerText = when (dialog.dangerLevel) {
                                        1 -> "An Toàn (Cấp 1)"
                                        2 -> "Ngoại Vi (Cấp 2)"
                                        3 -> "Hiểm Địa (Cấp 3)"
                                        else -> "Cực Hiểm (Cấp 4)"
                                    }
                                    val dangerColor = when (dialog.dangerLevel) {
                                        1 -> Color(0xFF38BDF8)
                                        2 -> Color(0xFF4ADE80)
                                        3 -> Color(0xFFFBBF24)
                                        else -> Color(0xFFEF4444)
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = dangerColor.copy(alpha = 0.2f),
                                        border = androidx.compose.foundation.BorderStroke(1.dp, dangerColor.copy(alpha = 0.5f))
                                    ) {
                                        AppText(
                                            text = dangerText,
                                            style = LegadoTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = dangerColor,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }

                            // Khoảng cách & lộ trình
                            if (dialog.distanceSteps != null && dialog.estimatedStamina != null) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xFF0F172A),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            AppText("Khoảng cách dự tính", style = LegadoTheme.typography.labelSmall, color = Color(0xFF94A3B8))
                                            AppText("${dialog.distanceSteps} chặng sơn hà", style = LegadoTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = Color(0xFFFFD700))
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            AppText("Hao phí khí lực", style = LegadoTheme.typography.labelSmall, color = Color(0xFF94A3B8))
                                            AppText("~${dialog.estimatedStamina.toInt()} Điểm", style = LegadoTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = Color(0xFFF59E0B))
                                        }
                                    }
                                }
                            }
                        }
                    }
                    NodeFogState.VISITED -> {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            // Địa hình & Linh khí
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFF0F172A),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        AppText("Địa hình sơn hà", style = LegadoTheme.typography.labelSmall, color = Color(0xFF94A3B8))
                                        AppText(dialog.biomeName, style = LegadoTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = Color.White)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        AppText("Mật độ linh khí", style = LegadoTheme.typography.labelSmall, color = Color(0xFF94A3B8))
                                        AppText("${dialog.spiritualDensity}/10 Cấp", style = LegadoTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = Color(0xFF4ADE80))
                                    }
                                }
                            }

                            // Công trình cứ điểm & Tu sĩ hiện diện
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFF0F172A),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        AppText("Công trình tông môn", style = LegadoTheme.typography.labelSmall, color = Color(0xFF94A3B8))
                                        AppText(dialog.facilityName ?: "Sơn Môn Trấn Thủ", style = LegadoTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = Color(0xFF38BDF8))
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        AppText("Tu sĩ hiện diện", style = LegadoTheme.typography.labelSmall, color = Color(0xFF94A3B8))
                                        AppText("${dialog.npcCount} Vị Đồng Đạo", style = LegadoTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = Color(0xFFFFD700))
                                    }
                                }
                            }

                            // Khoảng cách nếu không phải cứ điểm hiện tại
                            if (!dialog.isCurrent && dialog.distanceSteps != null && dialog.estimatedStamina != null) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xFF0F172A),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            AppText("Lộ trình di chuyển", style = LegadoTheme.typography.labelSmall, color = Color(0xFF94A3B8))
                                            AppText("${dialog.distanceSteps} chặng sơn hà", style = LegadoTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = Color(0xFFFFD700))
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            AppText("Hao phí khí lực", style = LegadoTheme.typography.labelSmall, color = Color(0xFF94A3B8))
                                            AppText("~${dialog.estimatedStamina.toInt()} Điểm", style = LegadoTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = Color(0xFFF59E0B))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Hàng nút hành động
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f).height(44.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF94A3B8))
                    ) {
                        AppText("Đóng", fontWeight = FontWeight.Medium)
                    }

                    if (dialog.isCurrent) {
                        Button(
                            onClick = {
                                onDismiss()
                                onEnterTown()
                            },
                            modifier = Modifier.weight(1.3f).height(44.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF38BDF8), contentColor = Color(0xFF0F172A))
                        ) {
                            Icon(imageVector = Icons.Default.Storefront, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            AppText("Vào Cứ Điểm (Cấp 4)", fontWeight = FontWeight.Bold)
                        }
                    } else if (dialog.canTravelDirectly) {
                        Button(
                            onClick = {
                                onDismiss()
                                onTravel(dialog.nodeId)
                            },
                            modifier = Modifier.weight(1.3f).height(44.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFD700), contentColor = Color(0xFF0F172A))
                        ) {
                            Icon(imageVector = Icons.Default.DirectionsWalk, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            AppText("Phi Thân Đi Tới", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ConfirmMoveDialog(
    dialog: GameDialog.ConfirmMove,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        NormalCard(cornerRadius = 16.dp) {
            Column(
                modifier = Modifier
                    .background(Color(0xFF1E293B))
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(imageVector = Icons.Default.DirectionsWalk, contentDescription = null, tint = Color(0xFFFFD700))
                    AppText(
                        text = "Khởi Hành Đến Cứ Điểm",
                        style = LegadoTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                AppText(
                    text = "Ngươi có chắc chắn muốn khởi hành tiến tới [${dialog.destinationName}] qua ${dialog.steps} chặng đường?",
                    style = LegadoTheme.typography.bodyMedium,
                    color = Color(0xFFCBD5E1)
                )

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFF0F172A),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        AppText("• Tiêu hao khí lực ước tính: ${dialog.staminaCost.toInt()} điểm", style = LegadoTheme.typography.bodySmall, color = Color(0xFFF59E0B))
                        AppText("• Tiêu hao thọ nguyên: ${dialog.lifespanMonths} tháng", style = LegadoTheme.typography.bodySmall, color = Color(0xFF38BDF8))
                        AppText("• Lộ trình có thể gặp kỳ ngộ hoặc ma vật phục kích!", style = LegadoTheme.typography.labelSmall, color = Color(0xFF94A3B8))
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        AppText("Hủy")
                    }
                    Button(
                        onClick = onConfirm,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFD700), contentColor = Color(0xFF0F172A))
                    ) {
                        AppText("Khởi Hành", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ConfirmRerollDialog(
    currentName: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        NormalCard(cornerRadius = 16.dp) {
            Column(
                modifier = Modifier
                    .background(Color(0xFF1E293B))
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(imageVector = Icons.Default.Refresh, contentDescription = null, tint = Color(0xFFF59E0B))
                    AppText(
                        text = "Luân Hồi Chuyển Kiếp",
                        style = LegadoTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                AppText(
                    text = "Ngươi có chắc chắn muốn kết thúc kiếp này của [$currentName] để bước vào Luân Hồi Điện?\n\nChân linh sẽ chuyển sinh kiếp mới với Căn cốt, Ngộ tính, Khí vận, Xuất thân, Phân nhánh tu luyện, Bản đồ thế giới và Quần thể NPC hoàn toàn ngẫu nhiên!",
                    style = LegadoTheme.typography.bodyMedium,
                    color = Color(0xFFCBD5E1)
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        AppText("Hủy")
                    }
                    Button(
                        onClick = onConfirm,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF59E0B), contentColor = Color(0xFF0F172A))
                    ) {
                        AppText("Chuyển Kiếp", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun EventPopupDialog(
    dialog: GameDialog.EventPopup,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        NormalCard(cornerRadius = 16.dp) {
            Column(
                modifier = Modifier
                    .background(Color(0xFF1E293B))
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AppText(
                    text = dialog.title,
                    style = LegadoTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFFFD700)
                )
                AppText(
                    text = dialog.description,
                    style = LegadoTheme.typography.bodyMedium,
                    color = Color(0xFFE2E8F0)
                )
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF38BDF8))
                ) {
                    AppText("Thu Nhận Kỳ Ngộ", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BreakthroughBottomSheet(
    character: CharacterUi,
    onAttempt: (EastBreakthroughGrade) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF111827)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                AppText("Nghịch Thiên Đột Phá", style = LegadoTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color(0xFFFFD700))
                IconButton(onClick = onDismiss) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = null, tint = Color.White)
                }
            }

            AppText(
                text = "Cảnh giới hiện tại: ${character.realm.realmName} (${character.branch.displayName})",
                style = LegadoTheme.typography.bodyMedium,
                color = Color(0xFFCBD5E1)
            )

            HorizontalDivider(color = Color(0xFF1E293B))

            EastBreakthroughGrade.entries.forEach { grade ->
                val (color, desc) = when (grade) {
                    EastBreakthroughGrade.HEAVEN_DAO -> Color(0xFFFFD700) to "Thiên Đạo Trúc Cơ: Thọ nguyên +200%, chiến lực x2.5, cần thiên đạo khí vận!"
                    EastBreakthroughGrade.EARTH_DAO -> Color(0xFF38BDF8) to "Địa Đạo Trúc Cơ: Thọ nguyên +150%, chiến lực x1.8, ổn định tiến cấp."
                    EastBreakthroughGrade.MORTAL_DAO -> Color(0xFF94A3B8) to "Nhân Đạo Trúc Cơ: Thọ nguyên +100%, chiến lực x1.2, tỉ lệ thành công cao."
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF1E293B),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onAttempt(grade) }
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(imageVector = Icons.Default.AutoAwesome, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
                            AppText(grade.displayName, fontWeight = FontWeight.Bold, color = color, style = LegadoTheme.typography.titleSmall)
                        }
                        AppText(desc, style = LegadoTheme.typography.bodySmall, color = Color(0xFF94A3B8))
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TownInteractionBottomSheet(
    townName: String,
    onSelectOption: (EastTownOption) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF111827)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                AppText("Cứ Điểm: $townName", style = LegadoTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color(0xFF38BDF8))
                IconButton(onClick = onDismiss) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = null, tint = Color.White)
                }
            }

            EastTownOption.entries.forEach { option ->
                val (iconVector, iconColor, assetIcon) = when (option) {
                    EastTownOption.INQUIRE_FOLK -> Triple(Icons.Default.DirectionsWalk, Color(0xFF38BDF8), "file:///android_asset/game/icons/icon_player_pin.webp")
                    EastTownOption.TEA_HOUSE -> Triple(Icons.Default.Bed, Color(0xFFE2E8F0), "file:///android_asset/game/nodes/node_bamboo_forest.webp")
                    EastTownOption.INN_REST -> Triple(Icons.Default.Shield, Color(0xFFF59E0B), "file:///android_asset/game/nodes/node_cave_dwelling.webp")
                    EastTownOption.MARKET_BAZAAR -> Triple(Icons.Default.Storefront, Color(0xFFFFD700), "file:///android_asset/game/items/pill_core.webp")
                    EastTownOption.CASINO_GAMBLE -> Triple(Icons.Default.SportsEsports, Color(0xFFEF4444), "file:///android_asset/game/nodes/node_dragon_gate.webp")
                    EastTownOption.CLINIC_HEAL -> Triple(Icons.Default.Healing, Color(0xFF4ADE80), "file:///android_asset/game/nodes/node_herb_garden.webp")
                    EastTownOption.BOUNTY_BOARD -> Triple(Icons.Default.AutoAwesome, Color(0xFFA855F7), "file:///android_asset/game/nodes/node_forbidden_tower.webp")
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF1E293B),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectOption(option) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(iconColor.copy(alpha = 0.15f))
                                .border(1.dp, iconColor.copy(alpha = 0.4f), RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            AsyncImage(
                                model = assetIcon,
                                contentDescription = option.title,
                                modifier = Modifier.size(24.dp),
                                contentScale = ContentScale.Fit
                            )
                        }
                        Column {
                            AppText(option.title, fontWeight = FontWeight.Bold, color = Color.White, style = LegadoTheme.typography.bodyMedium)
                            AppText(option.description, style = LegadoTheme.typography.bodySmall, color = Color(0xFF94A3B8))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NpcListBottomSheet(
    townName: String,
    npcs: List<NpcUi>,
    onChallengeNpc: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF111827)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    AppText("Đồng Đạo Tu Sĩ", style = LegadoTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color(0xFFA855F7))
                    AppText("Tại cứ điểm: $townName (${npcs.size} vị tu sĩ)", style = LegadoTheme.typography.bodySmall, color = Color(0xFF94A3B8))
                }
                IconButton(onClick = onDismiss) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = null, tint = Color.White)
                }
            }

            if (npcs.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF1E293B),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.padding(24.dp), contentAlignment = Alignment.Center) {
                        AppText(
                            text = "Hiện tại không có vị tu sĩ đồng đạo nào dừng chân tại cứ điểm này.\nHãy thám hiểm các Thành Trấn hoặc Sơn Môn lớn!",
                            style = LegadoTheme.typography.bodyMedium,
                            color = Color(0xFF94A3B8),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().height(320.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(npcs) { npc ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFF1E293B),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                GameAvatar(
                                    avatarUrl = npc.avatarUrl,
                                    modifier = Modifier.size(42.dp),
                                    contentDescription = npc.name,
                                    borderColor = Color(0xFFA855F7),
                                    borderWidth = 1.5.dp,
                                    backgroundColor = Color(0xFF0F172A)
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        AppText(npc.name, fontWeight = FontWeight.Bold, color = Color.White, style = LegadoTheme.typography.bodyMedium)
                                        Surface(
                                            shape = RoundedCornerShape(4.dp),
                                            color = Color(0xFFA855F7).copy(alpha = 0.2f)
                                        ) {
                                            AppText(
                                                text = npc.powerTierTitle,
                                                style = LegadoTheme.typography.labelSmall,
                                                color = Color(0xFFC084FC),
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    AppText(
                                        text = "Tâm tính: ${npc.archetypeTitle} • Tuổi: ${npc.age}/${npc.maxLifespan} • Chiến lực: ${npc.combatPower}",
                                        style = LegadoTheme.typography.bodySmall,
                                        color = Color(0xFF94A3B8)
                                    )
                                }

                                Button(
                                    onClick = { onChallengeNpc(npc.id) },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    AppText("Khiêu Chiến", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CombatDuelBottomSheet(
    sheet: GameSheet.CombatDuel,
    onExecuteSkill: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF111827)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                AppText("Đấu Pháp Sinh Tử", style = LegadoTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color(0xFFEF4444))
                IconButton(onClick = onDismiss) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = null, tint = Color.White)
                }
            }

            // 1. Versus Arena Face-Off Banner
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Bên Trái: Bản Thân
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GameAvatar(
                        avatarUrl = sheet.playerAvatarUrl,
                        modifier = Modifier.size(52.dp),
                        contentDescription = "Bản thân",
                        borderColor = Color(0xFF4ADE80),
                        borderWidth = 2.dp,
                        backgroundColor = Color(0xFF0F172A)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        AppText("Bản Thân", style = LegadoTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = Color(0xFF4ADE80))
                        LinearProgressIndicator(
                            progress = { (sheet.playerHp.toFloat() / sheet.playerMaxHp.coerceAtLeast(1L)).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                            color = Color(0xFF4ADE80),
                            trackColor = Color(0xFF334155)
                        )
                        AppText("${sheet.playerHp}/${sheet.playerMaxHp} HP", style = LegadoTheme.typography.labelSmall, color = Color(0xFF94A3B8))
                    }
                }

                // Giữa: VS Badge
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFFEF4444).copy(alpha = 0.2f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.5f)),
                    modifier = Modifier.padding(horizontal = 6.dp)
                ) {
                    AppText("⚔️ VS", fontWeight = FontWeight.Bold, color = Color(0xFFEF4444), fontSize = 12.sp, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                }

                // Bên Phải: Kẻ Địch
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                        AppText(sheet.enemyName, style = LegadoTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = Color(0xFFEF4444), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        LinearProgressIndicator(
                            progress = { (sheet.enemyHp.toFloat() / sheet.enemyMaxHp.coerceAtLeast(1L)).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                            color = Color(0xFFEF4444),
                            trackColor = Color(0xFF334155)
                        )
                        AppText("${sheet.enemyHp}/${sheet.enemyMaxHp} HP", style = LegadoTheme.typography.labelSmall, color = Color(0xFF94A3B8))
                    }
                    GameAvatar(
                        avatarUrl = sheet.enemyAvatarUrl,
                        modifier = Modifier.size(52.dp),
                        contentDescription = sheet.enemyName,
                        borderColor = Color(0xFFEF4444),
                        borderWidth = 2.dp,
                        backgroundColor = Color(0xFF0F172A)
                    )
                }
            }

            // Nhật Ký Trận Đấu
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color(0xFF0B101E),
                modifier = Modifier.fillMaxWidth().height(100.dp)
            ) {
                LazyColumn(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(sheet.combatLogs) { log ->
                        AppText(log, style = LegadoTheme.typography.bodySmall, color = Color(0xFFE2E8F0))
                    }
                }
            }

            // 4 Slot Kỹ Năng Đấu Pháp Huyền Ảo
            if (!sheet.isFinished) {
                AppText("Thi triển kỹ năng đạo thuật:", style = LegadoTheme.typography.labelMedium, color = Color(0xFF94A3B8))
                val skills = listOf(
                    Triple("Phi Kiếm", GameAssetManager.SKILL_FLY_SWORD, "-20 Qi"),
                    Triple("Lôi Quyền", GameAssetManager.SKILL_THUNDER_FIST, "-30 Qi"),
                    Triple("Hộ Thể", GameAssetManager.SKILL_GOLDEN_SHIELD, "-25 Qi"),
                    Triple("Tịch Diệt", GameAssetManager.SKILL_VOID_OBLIVION, "-50 Qi")
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    skills.take(2).forEachIndexed { index, (name, icon, cost) ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFF1E293B),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF334155)),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onExecuteSkill(index) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color(0xFF0F172A)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    AsyncImage(
                                        model = icon,
                                        contentDescription = name,
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Fit
                                    )
                                }
                                Column {
                                    AppText(name, fontWeight = FontWeight.Bold, color = Color.White, fontSize = 12.sp)
                                    AppText(cost, color = Color(0xFF38BDF8), fontSize = 10.sp)
                                }
                            }
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    skills.drop(2).forEachIndexed { relIndex, (name, icon, cost) ->
                        val index = relIndex + 2
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFF1E293B),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF334155)),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onExecuteSkill(index) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color(0xFF0F172A)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    AsyncImage(
                                        model = icon,
                                        contentDescription = name,
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Fit
                                    )
                                }
                                Column {
                                    AppText(name, fontWeight = FontWeight.Bold, color = Color.White, fontSize = 12.sp)
                                    AppText(cost, color = if (index == 3) Color(0xFFF43F5E) else Color(0xFFFBBF24), fontSize = 10.sp)
                                }
                            }
                        }
                    }
                }
            } else {
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981))
                ) {
                    AppText("Thu Dọn Chiến Trường", fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
