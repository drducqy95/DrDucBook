package io.legado.app.ui.game

import androidx.lifecycle.ViewModel
import io.legado.app.domain.game.core.algorithm.AutonomousAction
import io.legado.app.domain.game.core.algorithm.AutonomousDecisionEngine
import io.legado.app.domain.game.core.algorithm.CultivationMathEngine
import io.legado.app.domain.game.core.algorithm.MovementExecutionEngine
import io.legado.app.domain.game.core.algorithm.OrganicTerrainEngine
import io.legado.app.domain.game.core.engine.FacilityEncountersEngine
import io.legado.app.domain.game.core.model.AiArchetype
import io.legado.app.domain.game.core.model.CultivationStats
import io.legado.app.domain.game.core.model.EpochType
import io.legado.app.domain.game.core.model.GameEntityDomain
import io.legado.app.domain.game.core.model.MapNode
import io.legado.app.domain.game.core.model.MovementHaltReason
import io.legado.app.domain.game.core.model.PowerTier
import io.legado.app.domain.game.core.model.UniverseType
import io.legado.app.domain.game.core.model.WorldGeography
import io.legado.app.domain.game.east.engine.DynamicCultivationStatsEngine
import io.legado.app.domain.game.east.engine.EastBreakthroughEngine
import io.legado.app.domain.game.east.engine.EastCharacterGenerator
import io.legado.app.domain.game.east.engine.EastLinearEvolutionEngine
import io.legado.app.domain.game.east.engine.EastMapGenerator
import io.legado.app.domain.game.east.engine.EastNpcGenerator
import io.legado.app.domain.game.east.engine.EastSamsaraEngine
import io.legado.app.domain.game.east.engine.EastTownInteractionEngine
import io.legado.app.domain.game.east.engine.GeneratedPlayerProfile
import io.legado.app.domain.game.east.engine.PlantLifeCycleEngine
import io.legado.app.domain.game.east.model.CombatSkill
import io.legado.app.domain.game.east.model.CultivatedPath
import io.legado.app.domain.game.east.model.DaoFruit
import io.legado.app.domain.game.east.model.EastBranch
import io.legado.app.domain.game.east.model.EastBreakthroughGrade
import io.legado.app.domain.game.east.model.EastCombatLoadout
import io.legado.app.domain.game.east.model.EastRealm
import io.legado.app.domain.game.east.model.EastTownOption
import io.legado.app.domain.game.east.model.IncarnationType
import io.legado.app.domain.game.east.model.SixRealms
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import com.google.gson.reflect.TypeToken
import io.legado.app.data.entities.game.GameSaveSlotEntity
import io.legado.app.domain.game.save.GameSaveSnapshotCodec
import io.legado.app.domain.game.save.GameWorldSaveSnapshot
import io.legado.app.domain.gateway.GameSaveGateway
import io.legado.app.domain.gateway.GameSaveSlotMeta
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.Random

@OptIn(FlowPreview::class)
class GameViewModel(
    private val gameSaveGateway: GameSaveGateway? = null,
) : ViewModel() {

    private var autoSaveArmed = false

    private val random = Random()
    private var currentSeed = random.nextLong()
    private var worldGeography: WorldGeography = OrganicTerrainEngine.createDefaultEasternGeography(currentSeed)
    private var rawMapNodes: List<MapNode> = emptyList()
    private var rawMapNodesMap: Map<String, MapNode> = emptyMap()
    private var autoModeJob: Job? = null
    private var worldNpcEntities: List<GameEntityDomain> = emptyList()
    private var playerProfile: GeneratedPlayerProfile? = null

    // Bộ nhớ thống kê đời này để tính thành tựu và điểm Luân Hồi
    private var nodesExploredCount = 1
    private var battlesWonCount = 0
    private var breakthroughsAchievedCount = 0
    private var accumulatedSpiritStones = 150L

    // Tập hợp theo dõi Sương Mù Chiến Tranh (Fog of War)
    private val visitedNodeIds = mutableSetOf<String>()
    private val revealedNodeIds = mutableSetOf<String>()

    private fun getNeighbors(nodeId: String): List<String> {
        return rawMapNodesMap[nodeId]?.neighborIds ?: emptyList()
    }

    private fun getFacilityName(node: MapNode): String {
        val facilities = listOf(
            "Tàng Kinh Các", "Bách Dược Đường", "Linh Đan Lô", "Kiếm Khí Trì",
            "Trận Pháp Nhãn", "Luyện Khí Điện", "Thần Binh Các", "Thiên Cơ Lâu",
            "Y Quán Tu Chân", "Tụ Linh Đài", "Vạn Bảo Phường", "Vấn Đạo Phong"
        )
        val idx = kotlin.math.abs(node.id.hashCode()) % facilities.size
        return facilities[idx]
    }

    private fun buildMapNodeUis(
        currentNodeId: String,
        selectedNodeId: String?,
    ): kotlinx.collections.immutable.ImmutableList<MapNodeUi> {
        val npcCountMap = worldNpcEntities.groupingBy { it.currentNodeId }.eachCount()
        return rawMapNodes.map { node ->
            val fog = when {
                node.id in visitedNodeIds -> NodeFogState.VISITED
                node.id in revealedNodeIds -> NodeFogState.REVEALED
                else -> NodeFogState.HIDDEN
            }
            val isVisited = (fog == NodeFogState.VISITED)
            MapNodeUi(
                id = node.id,
                name = if (fog == NodeFogState.HIDDEN) "Vùng Sương Mù Bí Ẩn" else node.name,
                x = node.x,
                y = node.y,
                biomeName = if (fog == NodeFogState.HIDDEN) "Chưa Khai Phá" else node.biome.displayName,
                dangerLevel = node.dangerLevel,
                colorHex = node.biome.colorHex,
                isCurrent = (node.id == currentNodeId),
                isSelected = (node.id == selectedNodeId),
                isVisited = isVisited,
                fogState = fog,
                npcCount = if (fog == NodeFogState.VISITED) (npcCountMap[node.id] ?: 0) else 0,
                spiritualDensity = ((node.x.toInt() * 7 + node.y.toInt() * 13) % 8 + 3).coerceIn(1, 10),
                facilityName = if (fog == NodeFogState.VISITED) getFacilityName(node) else null,
                neighborIds = node.neighborIds.toImmutableList(),
            )
        }.toImmutableList()
    }

    private val _uiState = MutableStateFlow(buildInitialWorldState(initialScreenMode = GameScreenMode.MULTIVERSE_MANDALA))
    val uiState = _uiState.asStateFlow()

    private val _effects = MutableSharedFlow<GameEffect>(extraBufferCapacity = 16)
    val effects = _effects.asSharedFlow()

    init {
        initSavePersistence()
    }

    private fun buildInitialWorldState(
        seed: Long = currentSeed,
        destinedRealm: SixRealms = SixRealms.HUMAN,
        activeDaoFruits: List<DaoFruit> = emptyList(),
        initialScreenMode: GameScreenMode = GameScreenMode.MULTIVERSE_MANDALA,
        universe: UniverseType = UniverseType.EASTERN_ANCIENT
    ): GameUiState {
        currentSeed = seed
        worldGeography = OrganicTerrainEngine.createDefaultEasternGeography(currentSeed)
        rawMapNodes = EastMapGenerator.generateEastWorldMap(currentSeed, worldGeography)
        rawMapNodesMap = rawMapNodes.associateBy { it.id }

        // Chọn cứ điểm xuất phát an toàn (dangerLevel = 1)
        val startNode = rawMapNodes.firstOrNull { it.dangerLevel == 1 } ?: rawMapNodes.first()

        // Sinh nhân vật người chơi theo Lục Đạo và túc mệnh
        val profile = EastCharacterGenerator.generateRandomPlayer(
            destinedRealm = destinedRealm,
            previousProfile = playerProfile,
            activeDaoFruits = activeDaoFruits,
            random = random
        )
        playerProfile = profile

        // Reset bộ đếm thống kê kiếp mới
        nodesExploredCount = 1
        battlesWonCount = 0
        breakthroughsAchievedCount = 0
        accumulatedSpiritStones = profile.spiritStones

        // Sinh 30 NPC rải đều trên bản đồ
        worldNpcEntities = EastNpcGenerator.generateWorldNpcList(rawMapNodes, 30, random)

        val npcsAtStart = worldNpcEntities
            .filter { it.currentNodeId == startNode.id }
            .map { it.toUi() }
            .toImmutableList()

        // Khởi tạo Sương Mù Chiến Tranh (Fog of War)
        visitedNodeIds.clear()
        visitedNodeIds.add(startNode.id)
        revealedNodeIds.clear()
        revealedNodeIds.addAll(getNeighbors(startNode.id))

        val mapNodeUis = buildMapNodeUis(startNode.id, null)

        val initialLogs = persistentListOf(
            profile.initialNarrativeLog,
            "【Vạn Giới Khởi Nguyên】Chân Linh ngưng tụ tại [${startNode.name}] (${startNode.biome.displayName}).",
            if (npcsAtStart.isNotEmpty()) "Tại [${startNode.name}] hiện có ${npcsAtStart.size} vị đồng đạo tu sĩ đang cư ngụ hoặc đàm đạo."
            else "Khu vực tịch mịch hoang sơ, thích hợp tĩnh tọa thổ nạp hoặc chuẩn bị hành trang lịch luyện thiên hạ."
        )

        val charUi = CharacterUi(
            name = profile.name,
            daoTitle = profile.daoTitle,
            personality = profile.personality,
            realmOfSamsara = profile.realmOfSamsara,
            incarnationType = profile.incarnationType,
            monsterRaceName = profile.monsterRace?.name,
            innateTalentName = profile.innateTalent?.name,
            realm = profile.realm,
            branch = profile.branch,
            cultivatedPaths = profile.cultivatedPaths.toImmutableList(),
            origin = profile.origin,
            combatPower = profile.combatPower,
            powerTierLabel = profile.realm.powerTier.title,
            currentLifespanYears = profile.currentLifespanYears,
            maxLifespanYears = profile.maxLifespanYears,
            currentStamina = profile.stats.stamina,
            maxStamina = profile.stats.maxStamina,
            currentSpiritQi = profile.stats.spiritualPower.toFloat(),
            maxSpiritQi = profile.stats.maxSpiritualPower.toFloat(),
            spiritStones = profile.spiritStones,
            rootBone = profile.stats.rootBone,
            comprehension = profile.stats.comprehension,
            fortune = profile.stats.fortune,
            daoHeart = profile.stats.daoHeart,
            innerDemon = profile.stats.innerDemon.toFloat(),
            startingItem = profile.startingItem,
            meritPoints = profile.merit,
            karmaDebt = profile.karmaDebt,
        )

        return GameUiState(
            screenMode = GameScreenMode.WORLD_MAP,
            currentMapTier = MapTier.REGION_LEVEL_3,
            selectedUniverse = universe,
            compassAngleDegrees = -60f,
            character = charUi,
            baseInventoryCapacity = 5,
            equippedStorageArtifact = null,
            inventoryItems = createDefaultInventory(),
            epoch = EpochType.NORMAL_BALANCE,
            epochTitle = "Kỷ Nguyên: Thiên Địa Bình Hòa",
            epochDescription = "Linh khí dồi dào, Tiên - Võ - Thần đạo phát triển quân bình, không có dị tượng cực đoan.",
            mapNodes = mapNodeUis,
            geography = worldGeography,
            currentNodeId = startNode.id,
            npcsAtCurrentNode = npcsAtStart,
            totalWorldNpcCount = worldNpcEntities.size,
            journeyLogs = initialLogs,
            availableDaoFruits = EastSamsaraEngine.defaultDaoFruits.toImmutableList(),
        )
    }

    fun onIntent(intent: GameIntent) {
        when (intent) {
            is GameIntent.SelectUniverse -> selectUniverse(intent.universe)
            is GameIntent.ConfirmUniverse -> confirmUniverse(intent.universe)
            GameIntent.SwitchToMandala -> switchToMandala()
            is GameIntent.SelectNode -> selectNode(intent.nodeId)
            is GameIntent.DoubleClickNode -> doubleClickNode(intent.nodeId)
            is GameIntent.TravelToNodeDirectly -> travelToNodeDirectly(intent.nodeId)
            GameIntent.ConfirmMovePath -> confirmMovePath()
            GameIntent.OpenBreakthrough -> openBreakthrough()
            is GameIntent.AttemptBreakthrough -> attemptBreakthrough(intent.grade)
            GameIntent.OpenTown -> openTown()
            is GameIntent.SelectTownOption -> selectTownOption(intent.option)
            GameIntent.OpenNpcList -> openNpcList()
            is GameIntent.ChallengeNpc -> challengeNpc(intent.npcId)
            GameIntent.RequestRerollCharacter -> requestRerollCharacter()
            GameIntent.ConfirmRerollCharacter -> confirmRerollCharacter()
            GameIntent.OpenCombat -> openCombat()
            is GameIntent.ExecuteCombatSkill -> executeCombatSkill(intent.slotIndex)
            GameIntent.RestAndRecover -> restAndRecover()

            // Các tính năng mới cho Lục Đạo, Đồng Tu & Luân Hồi
            GameIntent.OpenDestinyChoice -> openDestinyChoice()
            is GameIntent.ChooseBranch -> chooseBranch(intent.branch)
            is GameIntent.ToggleDaoFruit -> toggleDaoFruit(intent.fruitId)
            GameIntent.ExecuteAutoReincarnation -> executeAutoReincarnation()
            GameIntent.PlantSurvivalTick -> plantSurvivalTick()
            GameIntent.BeastHuntingTick -> beastHuntingTick()

            // Các tính năng mới cho Bản đồ 4 Cấp, Auto Mode & Thanh Điều Hướng Đáy
            is GameIntent.SwitchMapTier -> switchMapTier(intent.tier, intent.targetId)
            is GameIntent.SelectUniversePopup -> selectUniversePopup(intent.universe)
            is GameIntent.DoubleClickUniverse -> doubleClickUniverse(intent.universe)
            is GameIntent.ToggleAutoMode -> toggleAutoMode(intent.enabled)
            GameIntent.AutoTick -> performAutoTick()
            is GameIntent.OpenCharacterProfile -> _uiState.update { it.copy(activeSheet = GameSheet.CharacterProfile(intent.tab)) }
            is GameIntent.OpenCultivationPanel -> _uiState.update { it.copy(activeSheet = GameSheet.CultivationPanel(intent.tab)) }
            GameIntent.OpenChronicle -> _uiState.update { it.copy(activeSheet = GameSheet.Chronicle) }
            GameIntent.OpenSettings -> _uiState.update { it.copy(activeSheet = GameSheet.Settings) }
            GameIntent.OpenSaveSlots -> _uiState.update { it.copy(activeSheet = GameSheet.SaveSlots) }
            is GameIntent.SaveGameToSlot -> saveGameToSlot(intent.slotId, intent.label)
            is GameIntent.LoadGameFromSlot -> loadGameFromSlot(intent.slotId)
            is GameIntent.DeleteGameSaveSlot -> deleteGameSaveSlot(intent.slotId)
            is GameIntent.ClickFacility -> clickFacility(intent.facility)
            is GameIntent.ExecuteFacilityAction -> executeFacilityAction(intent.facilityId, intent.actionId)
            GameIntent.EnterCurrentNodeFacilityMap -> switchMapTier(MapTier.LOCAL_FACILITY_LEVEL_4)
            GameIntent.ExitFacilityMapToRegion -> switchMapTier(MapTier.REGION_LEVEL_3)
            GameIntent.OpenUniverseOverview -> switchMapTier(MapTier.UNIVERSE_OVERVIEW_LEVEL_2)
            GameIntent.CloseUniverseOverview -> switchMapTier(MapTier.REGION_LEVEL_3)
            GameIntent.PassMonth -> passMonth()

            // Các Intent mới cho Công Trình Quỷ Cốc (P110)
            is GameIntent.DrinkWine -> drinkWine(intent.wine)
            is GameIntent.RestAtInn -> restAtInn(intent.cost)
            is GameIntent.BuyMarketItem -> buyMarketItem(intent.item)
            is GameIntent.SellInventoryItem -> sellInventoryItem(intent.item)
            is GameIntent.RefineElixir -> refineElixir(intent.recipe)
            GameIntent.ClaimSectStipend -> claimSectStipend()
            GameIntent.PromoteSectRank -> promoteSectRank()
            GameIntent.MeditateInSectArray -> meditateInSectArray()
            is GameIntent.AcceptBounty -> acceptBounty(intent.bountyId)
            is GameIntent.ClaimBountyReward -> claimBountyReward(intent.bountyId)
            is GameIntent.MovePlayerInFacility -> movePlayerInFacility(intent.targetX, intent.targetY, intent.targetFacility)
            is GameIntent.InteractNpcInFacility -> interactNpcInFacility(intent.npcId)
            is GameIntent.TalkWithNpc -> talkWithNpc(intent.npcId)

            // Xử lý các Intent mới cho P111: Thế tục, Dịch vụ & Tứ Đại Bách Nghệ
            is GameIntent.UsePleasureService -> usePleasureService(intent.companionId, intent.serviceType)
            is GameIntent.PlayDice -> playDice(intent.betType, intent.wagerAmount)
            is GameIntent.CutStone -> cutStone(intent.oreId)
            is GameIntent.RentCave -> rentCave(intent.tier, intent.months)
            is GameIntent.MeditateInCave -> meditateInCave(intent.months)
            GameIntent.HarvestCaveHerb -> harvestCaveHerb()
            is GameIntent.CraftEquipment -> craftEquipment(intent.recipeId)
            is GameIntent.CraftTalisman -> craftTalisman(intent.recipeId)
            is GameIntent.CraftArrayPlate -> craftArrayPlate(intent.formationId)
            is GameIntent.ChooseFacilityEncounterOption -> chooseFacilityEncounterOption(intent.eventId, intent.choiceIndex)

            // Xử lý 4 Công Trình Tông Môn (P112)
            GameIntent.CareForSectHerbs -> careForSectHerbs()
            GameIntent.ClaimMonthlyHerbs -> claimMonthlyHerbs()
            is GameIntent.LearnSectScripture -> learnSectScripture(intent.scriptureId, intent.costContribution)
            is GameIntent.CultivateInSectArray -> cultivateInSectArray(intent.costContribution)

            // Xử lý các Intent cho Túi Đồ & Bảo Vật Không Gian
            is GameIntent.ClickInventoryItem -> clickInventoryItem(intent.item)
            is GameIntent.UseInventoryItem -> useInventoryItem(intent.item)
            is GameIntent.DiscardInventoryItem -> discardInventoryItem(intent.item)
            is GameIntent.EquipStorageArtifact -> equipStorageArtifact(intent.artifact)
            GameIntent.RemoveStorageArtifact -> removeStorageArtifact()
            is GameIntent.BuyStorageArtifactFromMarket -> buyStorageArtifactFromMarket(intent.artifact)
            GameIntent.OpenStorageManageDialog -> openStorageManageDialog()
            GameIntent.SortInventory -> sortInventory()
            is GameIntent.MoveInventoryItem -> moveInventoryItem(intent.fromSlot, intent.toSlot)
            is GameIntent.ChangeCharacterPersonality -> changePersonality(intent.personality)

            // Xử lý các Intent cho P106: Quản lý Ngoại hình, Điểm tiềm năng & Kỳ ngộ
            GameIntent.OpenAllocatePointsDialog -> openAllocatePointsDialog()
            GameIntent.OpenRespecPointsDialog -> openRespecPointsDialog()
            GameIntent.OpenCharmAppraisalDialog -> openCharmAppraisalDialog()
            GameIntent.OpenRenameDaoTitleDialog -> openRenameDaoTitleDialog()
            GameIntent.OpenFortuitousLogDialog -> openFortuitousLogDialog()
            GameIntent.OpenAttributeDetailDialog -> openAttributeDetailDialog()
            is GameIntent.ConfirmAllocatePoints -> confirmAllocatePoints(intent)
            GameIntent.ExecuteRespecPoints -> executeRespecPoints()
            is GameIntent.ConfirmRenameDaoTitle -> confirmRenameDaoTitle(intent.newTitle)
            is GameIntent.ConsumeFortuitousEncounterItem -> consumeFortuitousEncounterItem(intent.itemId)

            // Xử lý các Intent cho P108: Pop-up Lập Hội Quỷ Cốc Bát Hoang
            is GameIntent.OpenPortraitShowcase -> openPortraitShowcase(intent.character)
            GameIntent.TogglePortraitAuraStyle -> togglePortraitAuraStyle()

            GameIntent.DismissSheet -> _uiState.update { it.copy(activeSheet = null) }
            GameIntent.DismissDialog -> _uiState.update { it.copy(activeDialog = null) }
        }
    }

    private fun selectUniverse(universe: UniverseType) {
        val angle = when (universe) {
            UniverseType.EASTERN_ANCIENT -> -60f
            UniverseType.WESTERN_ANCIENT -> -120f
            UniverseType.SCIFI_SPACE -> 60f
            UniverseType.WARHAMMER_DARK -> 180f
            UniverseType.CTHULHU_HORROR -> 120f
            UniverseType.PRIMORDIAL_HONG_HOANG -> 0f
        }
        _uiState.update {
            it.copy(
                selectedUniverse = universe,
                compassAngleDegrees = angle,
            )
        }
    }

    private fun confirmUniverse(universe: UniverseType) {
        if (!universe.isStarterUniverse) {
            _effects.tryEmit(
                GameEffect.ShowToast(
                    "Khí vận chưa đủ, thiên địa chưa khai mở! Hãy luân hồi qua nhiều kiếp để phá giải bức màn sương trắng!"
                )
            )
            return
        }

        _uiState.update {
            it.copy(
                selectedUniverse = universe,
                screenMode = GameScreenMode.WORLD_MAP
            )
        }
        _effects.tryEmit(GameEffect.ShowToast("Chân Linh nhập thế: Đông Phương Cổ Đại!"))
    }

    private fun switchToMandala() {
        _uiState.update {
            it.copy(
                screenMode = GameScreenMode.MULTIVERSE_MANDALA,
                activeSheet = null,
                activeDialog = null
            )
        }
    }

    private fun selectNode(nodeId: String) {
        val node = rawMapNodesMap[nodeId] ?: return
        val currentNodeId = _uiState.value.currentNodeId
        val isCurrent = (nodeId == currentNodeId)

        // Tính toán trạng thái sương mù của cứ điểm
        val fog = when {
            nodeId in visitedNodeIds -> NodeFogState.VISITED
            nodeId in revealedNodeIds -> NodeFogState.REVEALED
            else -> NodeFogState.HIDDEN
        }

        // Tính khoảng cách và khí lực tiêu hao nếu cứ điểm đã được vén màn sương
        val path = if (!isCurrent && fog != NodeFogState.HIDDEN) {
            MovementExecutionEngine.findPathAStar(currentNodeId, nodeId, rawMapNodesMap)
        } else null

        val steps = path?.let { it.nodeSequence.size - 1 }
        val staminaCost = path?.estimatedStaminaCost
        val npcsAtNodeCount = worldNpcEntities.count { it.currentNodeId == nodeId }
        val canTravel = (_uiState.value.character.incarnationType != IncarnationType.PLANT) && (!isCurrent)

        val updatedNodes = buildMapNodeUis(currentNodeId, nodeId)

        _uiState.update { state ->
            state.copy(
                selectedNodeId = nodeId,
                mapNodes = updatedNodes,
                activeDialog = GameDialog.NodeInfo(
                    nodeId = nodeId,
                    name = if (fog == NodeFogState.HIDDEN) "Vùng Sương Mù Bí Ẩn" else node.name,
                    biomeName = if (fog == NodeFogState.HIDDEN) "Chưa Khai Phá" else node.biome.displayName,
                    dangerLevel = node.dangerLevel,
                    fogState = fog,
                    spiritualDensity = ((node.x.toInt() * 7 + node.y.toInt() * 13) % 8 + 3).coerceIn(1, 10),
                    npcCount = if (fog == NodeFogState.VISITED) npcsAtNodeCount else 0,
                    facilityName = if (fog == NodeFogState.VISITED) getFacilityName(node) else null,
                    isCurrent = isCurrent,
                    distanceSteps = steps,
                    estimatedStamina = staminaCost,
                    canTravelDirectly = canTravel,
                )
            )
        }
    }

    private fun doubleClickNode(targetNodeId: String) {
        executeTravelTo(targetNodeId)
    }

    private fun travelToNodeDirectly(targetNodeId: String) {
        _uiState.update { it.copy(activeDialog = null) }
        executeTravelTo(targetNodeId)
    }

    private fun executeTravelTo(targetNodeId: String) {
        // Nếu là cây cỏ, hoàn toàn không thể di chuyển
        if (_uiState.value.character.incarnationType == IncarnationType.PLANT) {
            _effects.tryEmit(GameEffect.ShowToast("Thân là thảo mộc, cắm rễ vào lòng đất ngàn trượng, không thể di chuyển!"))
            _uiState.update { state ->
                state.copy(
                    journeyLogs = (persistentListOf("【Bất Động】Thân là thảo mộc cắm rễ sâu vào linh mạch, không thể dời bước.") + state.journeyLogs).take(30).toImmutableList()
                )
            }
            return
        }

        val startNodeId = _uiState.value.currentNodeId
        if (targetNodeId == startNodeId) {
            openTown()
            return
        }

        val path = MovementExecutionEngine.findPathAStar(startNodeId, targetNodeId, rawMapNodesMap)
        if (path == null) {
            _effects.tryEmit(GameEffect.ShowToast("Không tìm thấy đường đi an toàn giữa 2 cứ điểm!"))
            return
        }

        val char = _uiState.value.character
        val result = MovementExecutionEngine.executeMovement(
            path = path,
            currentStamina = char.currentStamina,
            currentRemainingLifespanMonths = if (char.maxLifespanYears == -1) 9999999 else char.currentLifespanYears * 12,
            mapNodes = rawMapNodesMap,
        )

        val newStamina = result.remainingStamina.coerceAtLeast(0f)
        val newLifespanYears = if (char.maxLifespanYears == -1) -1 else (result.remainingLifespanMonths / 12)
        val finalNode = rawMapNodesMap[result.finalNodeId] ?: rawMapNodes.first()

        nodesExploredCount += (result.visitedNodes.size - 1).coerceAtLeast(0)

        // Vén màn sương mù cho các cứ điểm trên lộ trình và các cứ điểm lân cận
        result.visitedNodes.forEach { vId ->
            visitedNodeIds.add(vId)
            revealedNodeIds.addAll(getNeighbors(vId))
        }
        revealedNodeIds.removeAll(visitedNodeIds)

        // Kiểm tra nếu cạn kiệt thọ nguyên trong chuyến lữ hành
        if (char.maxLifespanYears != -1 && (newLifespanYears <= 0 || result.haltReason == MovementHaltReason.OUT_OF_LIFESPAN)) {
            triggerCharacterDeath("Thọ nguyên cạn kiệt trong chuyến lữ hành ngàn dặm")
            return
        }

        val npcsAtFinal = worldNpcEntities
            .filter { it.currentNodeId == result.finalNodeId }
            .map { it.toUi() }
            .toImmutableList()

        val logMessage = if (result.isCompleted) {
            val npcInfo = if (npcsAtFinal.isNotEmpty()) " Tại đây có ${npcsAtFinal.size} vị tu sĩ đồng đạo." else ""
            "【Hành Trình】Băng qua ${result.visitedNodes.size - 1} chặng đường hiểm trở, ngươi đã an toàn đặt chân đến [${finalNode.name}]!$npcInfo"
        } else {
            when (result.haltReason) {
                MovementHaltReason.EXHAUSTED ->
                    "【Dừng Chân】Khí lực kiệt quệ giữa đường! Buộc phải tạm dừng chân nghỉ ngơi tại [${finalNode.name}]."
                MovementHaltReason.EN_ROUTE_EVENT ->
                    "【Biến Cố】Trên đường phát hiện ma thú chặn đường hoặc kỳ ngộ bí cảnh tại [${finalNode.name}]!"
                else -> "【Tạm Dừng】Lộ trình bị gián đoạn tại [${finalNode.name}]."
            }
        }

        val monthsPassed = result.travelMonthsTaken.coerceAtLeast(1)
        val currentM = _uiState.value.gameMonth + monthsPassed
        val newYear = _uiState.value.gameYear + ((currentM - 1) / 12)
        val newMonth = ((currentM - 1) % 12) + 1
        val timeLog = "【Thời Gian Tuyến Tính】Hành trình qua các phân vực tiêu hao $monthsPassed tháng bôn ba (Hiện tại: Năm thứ $newYear, Tháng $newMonth)."

        val updatedNodes = buildMapNodeUis(result.finalNodeId, result.finalNodeId)

        _uiState.update { state ->
            state.copy(
                isMoving = false,
                activeDialog = null,
                currentNodeId = result.finalNodeId,
                selectedNodeId = result.finalNodeId,
                movementPath = persistentListOf(),
                npcsAtCurrentNode = npcsAtFinal,
                gameYear = newYear,
                gameMonth = newMonth,
                character = char.copy(
                    currentStamina = newStamina,
                    currentLifespanYears = newLifespanYears,
                ),
                mapNodes = updatedNodes,
                journeyLogs = (persistentListOf(logMessage, timeLog) + state.journeyLogs).take(30).toImmutableList(),
            )
        }

        _effects.tryEmit(GameEffect.Vibrate)
        if (result.isCompleted) {
            _effects.tryEmit(GameEffect.ShowToast("Đã đến cứ điểm: ${finalNode.name}!"))
        }
    }

    private fun confirmMovePath() {
        val dialog = _uiState.value.activeDialog as? GameDialog.ConfirmMove ?: return
        executeTravelTo(dialog.targetNodeId)
    }

    private fun openBreakthrough() {
        // Nếu là phàm nhân tự do, bấm nút này mở Cơ Duyên Tầm Đạo
        if (_uiState.value.character.branch == EastBranch.UNCOMMITTED) {
            openDestinyChoice()
            return
        }
        _uiState.update { it.copy(activeSheet = GameSheet.Breakthrough) }
    }

    private fun attemptBreakthrough(grade: EastBreakthroughGrade) {
        val state = _uiState.value
        val char = state.character
        val currentRealm = char.realm
        val branchRealms = EastRealm.getRealmsForBranch(char.branch)
        val currentIndex = branchRealms.indexOfFirst { it.realmName == currentRealm.realmName }

        if (currentIndex == -1 || currentIndex >= branchRealms.size - 1) {
            _effects.tryEmit(GameEffect.ShowToast("Đã đạt đỉnh phong cảnh giới của phân nhánh này!"))
            _uiState.update { it.copy(activeSheet = null) }
            return
        }

        val nextRealm = branchRealms[currentIndex + 1]

        val stats = CultivationStats(
            hp = 1000L, maxHp = 1000L, spiritualPower = char.currentSpiritQi.toLong(),
            maxSpiritualPower = char.maxSpiritQi.toLong(), stamina = char.currentStamina,
            attack = 150L, defense = 100L, speed = 100L, rootBone = char.rootBone,
            comprehension = char.comprehension, fortune = char.fortune, daoHeart = char.daoHeart,
            innerDemon = char.innerDemon.toInt(), injuryLevel = 0
        )

        val result = EastBreakthroughEngine.attemptEastBreakthrough(
            branch = char.branch,
            currentRealm = currentRealm,
            targetRealm = nextRealm,
            grade = grade,
            stats = stats,
            epoch = _uiState.value.epoch,
            random = random
        )

        if (result.isSuccess) {
            breakthroughsAchievedCount++
            val newPower = CultivationMathEngine.calculateCombatPower(
                tier = nextRealm.powerTier, subLevel = 1, rootBone = char.rootBone,
                baseAttack = 150L, baseDefense = 100L, baseHp = 1000L
            )
            val newMaxLifespan = if (char.maxLifespanYears == -1) -1 else nextRealm.baseLifespan
            val newCurrentLifespan = if (char.maxLifespanYears == -1) -1 else char.currentLifespanYears + (newMaxLifespan - char.maxLifespanYears).coerceAtLeast(30)

            val earnedPoints = when (grade) {
                EastBreakthroughGrade.HEAVEN_DAO -> 30
                EastBreakthroughGrade.EARTH_DAO -> 20
                EastBreakthroughGrade.MORTAL_DAO -> 10
            }
            val newFreePoints = char.freeAttributePoints + earnedPoints

            val logSuccess = "【Thiên Kiếp Đột Phá】Khai mở [${grade.displayName}] thành công! Cảnh giới thăng hoa lên [${nextRealm.realmName}], nhận được +$earnedPoints Điểm Tiềm Năng Tự Do!"
            _uiState.update { s ->
                s.copy(
                    activeSheet = null,
                    character = char.copy(
                        realm = nextRealm,
                        combatPower = newPower,
                        powerTierLabel = nextRealm.powerTier.title,
                        maxLifespanYears = newMaxLifespan,
                        currentLifespanYears = newCurrentLifespan,
                        freeAttributePoints = newFreePoints,
                    ),
                    journeyLogs = (persistentListOf(logSuccess) + s.journeyLogs).take(30).toImmutableList(),
                )
            }
            _effects.tryEmit(GameEffect.ShowToast("Đột phá ${nextRealm.realmName}! Nhận +$earnedPoints Điểm Tiềm Năng!"))
        } else {
            val logFail = "【Đột Phá Thất Bại】Gặp tâm ma phản phệ: ${result.narrativeLog}"
            _uiState.update { s ->
                s.copy(
                    activeSheet = null,
                    character = char.copy(
                        innerDemon = char.innerDemon + 6f,
                        currentStamina = (char.currentStamina - 25f).coerceAtLeast(10f),
                    ),
                    journeyLogs = (persistentListOf(logFail) + s.journeyLogs).take(30).toImmutableList(),
                )
            }
            _effects.tryEmit(GameEffect.ShowToast("Đột phá thất bại! Chân nguyên dao động."))
        }
    }

    private fun openTown() {
        val currentNode = rawMapNodesMap[_uiState.value.currentNodeId]
        if (currentNode == null) {
            _effects.tryEmit(GameEffect.ShowToast("Không xác định được vị trí cứ điểm hiện tại."))
            return
        }
        _uiState.update { it.copy(activeSheet = GameSheet.TownInteract) }
    }

    private fun selectTownOption(option: EastTownOption) {
        val currentNode = rawMapNodesMap[_uiState.value.currentNodeId] ?: return
        val char = _uiState.value.character

        val stats = CultivationStats(
            hp = 1000L, maxHp = 1000L, spiritualPower = char.currentSpiritQi.toLong(),
            maxSpiritualPower = char.maxSpiritQi.toLong(), stamina = char.currentStamina,
            attack = 150L, defense = 100L, speed = 100L, rootBone = char.rootBone,
            comprehension = char.comprehension, fortune = char.fortune, daoHeart = char.daoHeart,
            innerDemon = char.innerDemon.toInt(), injuryLevel = 0
        )

        val result = EastTownInteractionEngine.interactWithTown(
            node = currentNode,
            option = option,
            stats = stats,
            currentSpiritStones = char.spiritStones,
            random = random
        )

        var fogLog: String? = null
        if (option == EastTownOption.TEA_HOUSE || option == EastTownOption.INQUIRE_FOLK) {
            val hiddenNodes = rawMapNodes.filter { it.id !in visitedNodeIds && it.id !in revealedNodeIds }
            if (hiddenNodes.isNotEmpty()) {
                val toReveal = hiddenNodes.shuffled(random).take(3)
                toReveal.forEach { revealedNodeIds.add(it.id) }
                val names = toReveal.joinToString(", ") { "[${it.name}]" }
                fogLog = "【Vén Màn Sương】Từ cuộc đàm đạo, ngươi đã nghe ngóng được phong thanh vị trí của $names trên thiên hạ địa đồ!"
            }
        }

        _uiState.update { state ->
            val updatedChar = state.character.copy(
                spiritStones = (char.spiritStones + result.spiritStonesDelta).coerceAtLeast(0L),
                currentStamina = (char.currentStamina + result.staminaRecovered).coerceIn(0f, char.maxStamina),
            )
            accumulatedSpiritStones = maxOf(accumulatedSpiritStones, updatedChar.spiritStones)

            val baseLogs = (persistentListOf("【${option.title}】${result.narrativeLog}") + state.journeyLogs)
            val finalLogs = if (fogLog != null) (persistentListOf(fogLog) + baseLogs).take(30).toImmutableList()
                            else baseLogs.take(30).toImmutableList()

            state.copy(
                character = updatedChar,
                activeSheet = null,
                mapNodes = buildMapNodeUis(state.currentNodeId, state.selectedNodeId),
                journeyLogs = finalLogs,
            )
        }
        _effects.tryEmit(GameEffect.ShowToast(result.narrativeLog))
    }

    private fun openNpcList() {
        _uiState.update { it.copy(activeSheet = GameSheet.NpcList) }
    }

    private fun challengeNpc(npcId: String) {
        val npc = worldNpcEntities.firstOrNull { it.entityId == npcId } ?: return
        val playerHp = 1000L
        val enemyHp = npc.stats.hp.coerceAtLeast(200L)

        val playerAvatar = _uiState.value.character.avatarUrl
        val npcGender = if (npc.name.hashCode() % 2 == 0) 1 else 2
        val enemyAvatar = io.legado.app.ui.game.asset.GameAssetManager.getAvatarUrl(npcGender, kotlin.math.abs(npc.entityId.hashCode()) % 8 + 1)

        _uiState.update {
            it.copy(
                activeSheet = GameSheet.CombatDuel(
                    enemyName = npc.name,
                    enemyRealm = "${npc.powerTier.title} (Chiến lực: ${npc.combatPower})",
                    enemyHp = enemyHp,
                    enemyMaxHp = enemyHp,
                    playerHp = playerHp,
                    playerMaxHp = playerHp,
                    playerAvatarUrl = playerAvatar,
                    enemyAvatarUrl = enemyAvatar,
                    combatLogs = persistentListOf("【Luận Bàn】Ngươi tiến tới chấp tay hướng [${npc.name}] (${npc.aiArchetype.displayName}) khiêu chiến!"),
                )
            )
        }
    }

    // Luân Hồi chỉ khi tử vong - Bỏ nút luân hồi tự do
    private fun requestRerollCharacter() {
        _effects.tryEmit(
            GameEffect.ShowToast("Chân Linh chưa tận số, thân thể tráng kiện! Chỉ có thể luân hồi khi thọ nguyên cạn kiệt hoặc gặp kiếp nạn tử vong.")
        )
    }

    private fun confirmRerollCharacter() {
        requestRerollCharacter()
    }

    private fun openCombat() {
        val npcsHere = _uiState.value.npcsAtCurrentNode
        if (npcsHere.isNotEmpty()) {
            val randomNpc = npcsHere[random.nextInt(npcsHere.size)]
            challengeNpc(randomNpc.id)
            return
        }

        val currentNode = rawMapNodesMap[_uiState.value.currentNodeId]
        val danger = currentNode?.dangerLevel ?: 1
        val enemyName = when (danger) {
            1 -> "Sơn Tặc Lưu Manh"
            2 -> "Ngoại Vi Yêu Lang"
            3 -> "Hắc Phong Ma Tu"
            else -> "Thượng Cổ Ma Điêu"
        }
        val enemyHp = (400L * danger + random.nextInt(150)).coerceAtLeast(300L)

        val playerAvatar = _uiState.value.character.avatarUrl
        val enemyAvatar = io.legado.app.ui.game.asset.GameAssetManager.getAvatarUrl(gender = 1, index = danger.coerceIn(1, 8))

        _uiState.update {
            it.copy(
                activeSheet = GameSheet.CombatDuel(
                    enemyName = enemyName,
                    enemyRealm = "Hiểm Cấp $danger (Cứ điểm: ${currentNode?.name ?: "Hoang Dã"})",
                    enemyHp = enemyHp,
                    enemyMaxHp = enemyHp,
                    playerHp = 1000L,
                    playerMaxHp = 1000L,
                    playerAvatarUrl = playerAvatar,
                    enemyAvatarUrl = enemyAvatar,
                    combatLogs = persistentListOf("【Gặp Địch】[$enemyName] rít lên giận dữ, sát khí ngút trời bổ nhào tới!"),
                )
            )
        }
    }

    private fun executeCombatSkill(slotIndex: Int) {
        val sheet = _uiState.value.activeSheet as? GameSheet.CombatDuel ?: return
        if (sheet.isFinished) {
            _uiState.update { it.copy(activeSheet = null) }
            return
        }

        val loadout = EastCombatLoadout()
        val skills = listOf(
            loadout.slot1Basic,
            loadout.slot2Movement,
            loadout.slot3Divine,
            loadout.slot4Occult
        )
        val selectedSkill = skills.getOrElse(slotIndex) { skills[0] }

        val isOccult = (selectedSkill.slot == io.legado.app.domain.game.east.model.CombatSkillSlot.SLOT_4_OCCULT)
        val playerDamage = if (isOccult) 40L else (150 * selectedSkill.baseDamageMultiplier + random.nextInt(40)).toLong()
        val enemyDamage = if (isOccult) (550L + random.nextInt(100)) else (80 + random.nextInt(35)).toLong()

        val nextEnemyHp = (sheet.enemyHp - playerDamage).coerceAtLeast(0L)
        val nextPlayerHp = (sheet.playerHp - enemyDamage).coerceAtLeast(0L)

        val roundLog = "Ngươi thi triển [${selectedSkill.name}], trúng đích gây $playerDamage sát thương! Đối phương phản kích gây $enemyDamage sát thương."
        val updatedLogs = (persistentListOf(roundLog) + sheet.combatLogs).toImmutableList()

        // Nếu người chơi bị đánh bại (HP = 0) -> Tử trận, kích hoạt Luân Hồi Điện
        if (nextPlayerHp == 0L) {
            triggerCharacterDeath("Tử trận trước đại địch [${sheet.enemyName}] trong trận đấu pháp sinh tử")
            return
        }

        if (nextEnemyHp == 0L) {
            battlesWonCount++
            val winLog = "【Thắng Lợi】Ngươi đã kích bại [${sheet.enemyName}], đoạt được 50 Linh Thạch và 1 viên Tụ Khí Đan!"
            accumulatedSpiritStones += 50L
            _uiState.update { state ->
                val char = state.character
                state.copy(
                    character = char.copy(spiritStones = char.spiritStones + 50L),
                    activeSheet = sheet.copy(
                        enemyHp = 0L,
                        playerHp = nextPlayerHp,
                        combatLogs = (persistentListOf(winLog) + updatedLogs).toImmutableList(),
                        isFinished = true
                    )
                )
            }
            _effects.tryEmit(GameEffect.ShowToast("Đã đánh bại đối thủ!"))
            return
        }

        // Nếu người chơi bị đánh bại (HP = 0) -> Tử trận, kích hoạt Luân Hồi Điện
        if (nextPlayerHp == 0L) {
            triggerCharacterDeath("Tử trận trước đại địch [${sheet.enemyName}] trong trận đấu pháp sinh tử")
            return
        }

        _uiState.update { state ->
            state.copy(
                activeSheet = sheet.copy(
                    enemyHp = nextEnemyHp,
                    playerHp = nextPlayerHp,
                    combatLogs = updatedLogs,
                    isFinished = false
                )
            )
        }
    }

    private fun restAndRecover() {
        val char = _uiState.value.character
        val recoveredStamina = (char.currentStamina + 40f).coerceAtMost(char.maxStamina)
        val recoveredQi = (char.currentSpiritQi + 30f).coerceAtMost(char.maxSpiritQi)
        val restLog = "【Bế Quan Tĩnh Dưỡng】Ngươi tĩnh tọa thổ nạp 1 tháng, hồi phục 40 Khí Lực và 30 Chân Nguyên."

        _uiState.update { state ->
            state.copy(
                character = char.copy(
                    currentStamina = recoveredStamina,
                    currentSpiritQi = recoveredQi,
                ),
                journeyLogs = (persistentListOf(restLog) + state.journeyLogs).take(30).toImmutableList(),
            )
        }
        _effects.tryEmit(GameEffect.ShowToast("Khí lực đã hồi phục một phần!"))
    }

    // --- CÁC HÀM XỬ LÝ MỚI: TỬ VONG, LUÂN HỒI ĐIỆN, ĐỒNG TU, CÂY CỎ ---

    private fun triggerCharacterDeath(deathCause: String) {
        val char = _uiState.value.character
        val currentKarma = _uiState.value.samsaraKarmaPoints

        val chronicle = EastSamsaraEngine.generateLifeChronicle(
            characterName = char.name,
            daoTitle = char.daoTitle,
            originName = char.origin.title,
            currentRealmOfSamsara = char.realmOfSamsara,
            primaryBranchName = char.branch.displayName,
            highestRealmName = char.realm.realmName,
            peakCombatPower = char.combatPower,
            ageLivedYears = if (char.maxLifespanYears == -1) 120 else (char.maxLifespanYears - char.currentLifespanYears).coerceAtLeast(18),
            maxLifespanYears = char.maxLifespanYears,
            spiritStonesAccumulated = accumulatedSpiritStones,
            nodesExploredCount = nodesExploredCount,
            battlesWonCount = battlesWonCount,
            breakthroughsAchievedCount = breakthroughsAchievedCount,
            deathCause = deathCause,
            currentMerit = char.meritPoints,
            currentKarmaDebt = char.karmaDebt,
            previousTotalKarmaPoints = currentKarma
        )

        _uiState.update { state ->
            state.copy(
                activeSheet = GameSheet.SamsaraTemple(chronicle),
                samsaraKarmaPoints = chronicle.totalKarmaPoints,
                selectedDaoFruitIds = persistentListOf(),
                journeyLogs = (persistentListOf("【HÓA ĐẠO QUY TIÊN】$deathCause. Chân Linh nhập Luân Hồi Điện!") + state.journeyLogs).take(30).toImmutableList()
            )
        }
        _effects.tryEmit(GameEffect.ShowToast("Sinh mệnh tạ thế: Bước vào Luân Hồi Điện!"))
    }

    private fun openDestinyChoice() {
        // Danh sách các phân nhánh có thể bái nhập
        val branches = listOf(
            EastBranch.IMMORTAL_QI,
            EastBranch.MARTIAL_BODY,
            EastBranch.DIVINE_INCENSE,
            EastBranch.CONFUCIAN,
            EastBranch.BUDDHIST,
            EastBranch.SWORD_DAO,
        ).toImmutableList()

        _uiState.update {
            it.copy(activeSheet = GameSheet.EncounterDestiny(branches))
        }
    }

    private fun chooseBranch(branch: EastBranch) {
        val char = _uiState.value.character
        val initialRealms = EastRealm.getRealmsForBranch(branch)
        val firstRealm = initialRealms.firstOrNull() ?: EastRealm.MORTAL

        val currentPaths = char.cultivatedPaths.toMutableList()
        if (currentPaths.none { it.branch == branch }) {
            currentPaths.add(CultivatedPath(branch, firstRealm, isPrimary = (char.branch == EastBranch.UNCOMMITTED)))
        }

        // Tính toán lại chỉ số tổng hòa
        val calculated = DynamicCultivationStatsEngine.calculateStats(
            incarnationType = char.incarnationType,
            cultivatedPaths = currentPaths,
            rootBone = char.rootBone,
            comprehension = char.comprehension,
            fortune = char.fortune,
            daoHeart = char.daoHeart
        )

        val log = "【Cơ Duyên Giác Ngộ】Ngươi đã chính thức bái nhập [${branch.displayName}], đan điền khai mở cảnh giới [${firstRealm.realmName}]!"

        _uiState.update { state ->
            state.copy(
                activeSheet = null,
                character = char.copy(
                    branch = if (char.branch == EastBranch.UNCOMMITTED) branch else char.branch,
                    realm = if (char.branch == EastBranch.UNCOMMITTED) firstRealm else char.realm,
                    cultivatedPaths = currentPaths.toImmutableList(),
                    combatPower = calculated.combatPower,
                    maxLifespanYears = calculated.maxLifespanYears,
                    currentLifespanYears = if (calculated.maxLifespanYears == -1) -1 else calculated.maxLifespanYears - 18,
                    maxStamina = calculated.maxStamina,
                ),
                journeyLogs = (persistentListOf(log) + state.journeyLogs).take(30).toImmutableList()
            )
        }
        _effects.tryEmit(GameEffect.ShowToast("Bái nhập thành công: ${branch.displayName}!"))
    }

    private fun toggleDaoFruit(fruitId: String) {
        val state = _uiState.value
        val fruit = state.availableDaoFruits.firstOrNull { it.id == fruitId } ?: return
        val currentSelected = state.selectedDaoFruitIds.toMutableList()

        if (currentSelected.contains(fruitId)) {
            currentSelected.remove(fruitId)
            _uiState.update {
                it.copy(
                    selectedDaoFruitIds = currentSelected.toImmutableList(),
                    samsaraKarmaPoints = it.samsaraKarmaPoints + fruit.costPoints
                )
            }
        } else {
            if (state.samsaraKarmaPoints >= fruit.costPoints) {
                currentSelected.add(fruitId)
                _uiState.update {
                    it.copy(
                        selectedDaoFruitIds = currentSelected.toImmutableList(),
                        samsaraKarmaPoints = it.samsaraKarmaPoints - fruit.costPoints
                    )
                }
            } else {
                _effects.tryEmit(GameEffect.ShowToast("Điểm Luân Hồi không đủ để thỉnh Đạo Quả này!"))
            }
        }
    }

    private fun executeAutoReincarnation() {
        val sheet = _uiState.value.activeSheet as? GameSheet.SamsaraTemple
        val nextDestinedRealm = sheet?.chronicle?.nextDestinedRealm ?: SixRealms.HUMAN
        val selectedFruitIds = _uiState.value.selectedDaoFruitIds
        val activeFruits = _uiState.value.availableDaoFruits.filter { selectedFruitIds.contains(it.id) }

        val remainingKarma = _uiState.value.samsaraKarmaPoints

        // Tự động chuyển sinh, mở thẳng bản đồ vũ trụ
        val newState = buildInitialWorldState(
            seed = random.nextLong(),
            destinedRealm = nextDestinedRealm,
            activeDaoFruits = activeFruits,
            initialScreenMode = GameScreenMode.WORLD_MAP
        )

        _uiState.value = newState.copy(
            samsaraKarmaPoints = remainingKarma,
            selectedDaoFruitIds = persistentListOf()
        )

        _effects.tryEmit(
            GameEffect.ShowToast("Chuyển sinh thành công: [${newState.character.name}] giáng thế [${nextDestinedRealm.displayName}]!")
        )
    }

    private fun plantSurvivalTick() {
        val char = _uiState.value.character
        if (char.incarnationType != IncarnationType.PLANT) return

        val profile = playerProfile ?: return
        val isAlreadyAwakened = char.branch == EastBranch.MONSTER_DAO && char.realm != EastRealm.MORTAL

        val result = PlantLifeCycleEngine.processPlantCycle(
            currentAge = profile.currentAge,
            currentHp = 1000L,
            isAlreadyAwakened = isAlreadyAwakened,
            random = random
        )

        if (result.isPerished) {
            triggerCharacterDeath(result.deathReason ?: "Thân cây héo tàn rụng lá")
            return
        }

        val nextAge = profile.currentAge + result.yearsPassed
        playerProfile = profile.copy(currentAge = nextAge)

        val (evolvedGeo, geoLogs) = EastLinearEvolutionEngine.evolveWorldGeography(
            geography = worldGeography,
            currentYear = nextAge,
            yearsElapsed = result.yearsPassed,
            random = random
        )
        worldGeography = evolvedGeo
        val combinedLogs = (persistentListOf(result.narrativeLog) + geoLogs).toImmutableList()

        if (result.isAwakened && !isAlreadyAwakened) {
            // Đắc đạo khai mở linh trí
            val monsterRealms = EastRealm.getRealmsForBranch(EastBranch.MONSTER_DAO)
            val firstMonsterRealm = monsterRealms.first()

            val updatedPaths = persistentListOf(
                CultivatedPath(EastBranch.MONSTER_DAO, firstMonsterRealm, isPrimary = true)
            )

            _uiState.update { s ->
                s.copy(
                    character = s.character.copy(
                        branch = EastBranch.MONSTER_DAO,
                        realm = firstMonsterRealm,
                        cultivatedPaths = updatedPaths,
                        incarnationType = IncarnationType.BEAST // Thoát thai có thể di chuyển
                    ),
                    geography = worldGeography,
                    journeyLogs = (combinedLogs + s.journeyLogs).take(30).toImmutableList()
                )
            }
            _effects.tryEmit(GameEffect.ShowToast("Đắc Đạo Thức Tỉnh: Bước vào Yêu Tu!"))
        } else {
            _uiState.update { s ->
                s.copy(
                    character = s.character.copy(
                        currentSpiritQi = (s.character.currentSpiritQi + result.qiGained).coerceAtMost(s.character.maxSpiritQi + 200f)
                    ),
                    geography = worldGeography,
                    journeyLogs = (combinedLogs + s.journeyLogs).take(30).toImmutableList()
                )
            }
            _effects.tryEmit(GameEffect.ShowToast("Trôi qua ${result.yearsPassed} năm, tích lũy ${result.qiGained} mộc linh."))
        }
    }

    private fun beastHuntingTick() {
        val char = _uiState.value.character
        val log = "【Săn Mồi Sơn Dã】Ngươi lao vào rừng rậm săn đuổi linh thú, huyết khí dồi dào, thu được 30 Linh Thạch và tôi luyện hoành cốt!"
        _uiState.update { s ->
            s.copy(
                character = char.copy(
                    spiritStones = char.spiritStones + 30L,
                    currentStamina = (char.currentStamina - 15f).coerceAtLeast(10f)
                ),
                journeyLogs = (persistentListOf(log) + s.journeyLogs).take(30).toImmutableList()
            )
        }
        _effects.tryEmit(GameEffect.ShowToast("Săn mồi thành công, huyết khí tăng tiến!"))
    }

    private fun toggleAutoMode(enabled: Boolean) {
        _uiState.update { it.copy(isAutoMode = enabled) }
        autoModeJob?.cancel()
        if (enabled) {
            _effects.tryEmit(GameEffect.ShowToast("Đã BẬT Chế Độ Tự Động (30s = 1 năm)!"))
            autoModeJob = viewModelScope.launch {
                while (isActive) {
                    delay(2500L) // 2.5 giây thực = 1 tháng trong game (30s = 1 năm)
                    performAutoTick()
                }
            }
        } else {
            _effects.tryEmit(GameEffect.ShowToast("Đã TẮT Chế Độ Tự Động (Thủ công)."))
        }
    }

    private fun changePersonality(personality: AiArchetype) {
        _uiState.update { state ->
            val updatedChar = state.character.copy(personality = personality)
            val log = "【Tâm Tính】Đạo tâm chuyển biến, hình mẫu tu hành chuyển sang [${personality.displayName}]."
            state.copy(
                character = updatedChar,
                journeyLogs = (persistentListOf(log) + state.journeyLogs).take(30).toImmutableList()
            )
        }
        _effects.tryEmit(GameEffect.ShowToast("Đã chuyển tâm tính sang: ${personality.displayName}"))
    }

    private fun performAutoTick() {
        val currentState = _uiState.value
        val char = currentState.character
        val currentNode = rawMapNodesMap[currentState.currentNodeId] ?: return

        // 1. Tịnh tiến thời gian
        val totalMonths = currentState.gameMonth + 1
        val newYear = currentState.gameYear + ((totalMonths - 1) / 12)
        val newMonth = ((totalMonths - 1) % 12) + 1

        // 2. Thọ nguyên giảm 1 tháng
        val newRemainingMonths = if (char.maxLifespanYears == -1) -1 else (char.currentLifespanYears * 12 - 1)
        val newLifespanYears = if (newRemainingMonths == -1) -1 else (newRemainingMonths / 12)
        if (char.maxLifespanYears != -1 && newRemainingMonths <= 0) {
            autoModeJob?.cancel()
            triggerCharacterDeath("Thọ nguyên cạn kiệt trong dòng chảy thời gian vô tận")
            return
        }

        // 3. Đánh giá hành vi tự chủ qua AutonomousDecisionEngine
        val adjacentNodes = getNeighbors(currentState.currentNodeId).mapNotNull { rawMapNodesMap[it] }
        val npcsAtNode = currentState.npcsAtCurrentNode
        val unvisited = rawMapNodes.map { it.id }.filter { it !in visitedNodeIds && it !in revealedNodeIds }

        val action = AutonomousDecisionEngine.decideNextAction(
            character = char.copy(currentLifespanYears = newLifespanYears),
            currentNode = currentNode,
            adjacentNodes = adjacentNodes,
            npcsAtNode = npcsAtNode,
            inventoryItems = currentState.inventoryItems,
            totalInventoryCapacity = currentState.totalInventoryCapacity,
            equippedStorageArtifact = currentState.equippedStorageArtifact,
            unvisitedNodeIds = unvisited,
            random = random
        )

        // 4. Thực thi hành động tương ứng
        executeAutonomousAction(action, newYear, newMonth, newLifespanYears)
    }

    private fun executeAutonomousAction(
        action: AutonomousAction,
        newYear: Int,
        newMonth: Int,
        newLifespanYears: Int
    ) {
        val currentState = _uiState.value
        val char = currentState.character.copy(currentLifespanYears = newLifespanYears)
        val prefix = "【${char.personality.displayName.take(8)}】"

        when (action) {
            is AutonomousAction.EmergencyRestOrHeal -> {
                val updatedItems = if (action.pillUsed != null) {
                    val p = action.pillUsed
                    if (p.quantity > 1) {
                        currentState.inventoryItems.map { if (it.id == p.id) it.copy(quantity = it.quantity - 1) else it }.toImmutableList()
                    } else {
                        currentState.inventoryItems.filter { it.id != p.id }.toImmutableList()
                    }
                } else currentState.inventoryItems

                val newStamina = (char.currentStamina + action.staminaGain).coerceAtMost(char.maxStamina)
                val newLifespan = char.currentLifespanYears + action.lifespanGain

                _uiState.update { state ->
                    state.copy(
                        gameYear = newYear,
                        gameMonth = newMonth,
                        character = char.copy(currentStamina = newStamina, currentLifespanYears = newLifespan),
                        inventoryItems = updatedItems,
                        journeyLogs = (persistentListOf(prefix + action.log) + state.journeyLogs).take(30).toImmutableList()
                    )
                }
            }

            is AutonomousAction.AttemptBreakthrough -> {
                val updatedItems = if (action.pillUsed != null) {
                    val p = action.pillUsed
                    if (p.quantity > 1) {
                        currentState.inventoryItems.map { if (it.id == p.id) it.copy(quantity = it.quantity - 1) else it }.toImmutableList()
                    } else {
                        currentState.inventoryItems.filter { it.id != p.id }.toImmutableList()
                    }
                } else currentState.inventoryItems

                val branchRealms = EastRealm.getRealmsForBranch(char.branch)
                val currentIndex = branchRealms.indexOfFirst { it.realmName == char.realm.realmName }
                if (currentIndex != -1 && currentIndex < branchRealms.size - 1) {
                    val nextRealm = branchRealms[currentIndex + 1]
                    val stats = CultivationStats(
                        hp = 1000L, maxHp = 1000L, spiritualPower = char.currentSpiritQi.toLong(),
                        maxSpiritualPower = char.maxSpiritQi.toLong(), stamina = char.currentStamina,
                        attack = 150L, defense = 100L, speed = 100L, rootBone = char.rootBone,
                        comprehension = char.comprehension, fortune = char.fortune, daoHeart = char.daoHeart,
                        innerDemon = char.innerDemon.toInt(), injuryLevel = 0
                    )
                    val result = EastBreakthroughEngine.attemptEastBreakthrough(
                        branch = char.branch,
                        currentRealm = char.realm,
                        targetRealm = nextRealm,
                        grade = action.grade,
                        stats = stats,
                        epoch = currentState.epoch,
                        random = random
                    )

                    if (result.isSuccess) {
                        breakthroughsAchievedCount++
                        val newPower = CultivationMathEngine.calculateCombatPower(
                            tier = nextRealm.powerTier, subLevel = 1, rootBone = char.rootBone,
                            baseAttack = 150L, baseDefense = 100L, baseHp = 1000L
                        )
                        val newMaxLifespan = if (char.maxLifespanYears == -1) -1 else nextRealm.baseLifespan
                        val newCurrentLifespan = if (char.maxLifespanYears == -1) -1 else char.currentLifespanYears + (newMaxLifespan - char.maxLifespanYears).coerceAtLeast(30)
                        val earnedPoints = when (action.grade) {
                            EastBreakthroughGrade.HEAVEN_DAO -> 30
                            EastBreakthroughGrade.EARTH_DAO -> 20
                            EastBreakthroughGrade.MORTAL_DAO -> 10
                        }
                        val newFreePoints = char.freeAttributePoints + earnedPoints
                        val logSuccess = "$prefix【Thiên Kiếp Đột Phá】Khai mở [${action.grade.displayName}] thành công! Cảnh giới thăng hoa lên [${nextRealm.realmName}], nhận +$earnedPoints Điểm Tiềm Năng Tự Do!"

                        _uiState.update { s ->
                            s.copy(
                                gameYear = newYear,
                                gameMonth = newMonth,
                                inventoryItems = updatedItems,
                                character = char.copy(
                                    realm = nextRealm,
                                    combatPower = newPower,
                                    powerTierLabel = nextRealm.powerTier.title,
                                    maxLifespanYears = newMaxLifespan,
                                    currentLifespanYears = newCurrentLifespan,
                                    freeAttributePoints = newFreePoints,
                                    currentSpiritQi = 30f
                                ),
                                journeyLogs = (persistentListOf(logSuccess) + s.journeyLogs).take(30).toImmutableList()
                            )
                        }
                    } else {
                        val logFail = "$prefix【Đột Phá Thất Bại】Gặp tâm ma quấy nhiễu: ${result.narrativeLog}"
                        _uiState.update { s ->
                            s.copy(
                                gameYear = newYear,
                                gameMonth = newMonth,
                                inventoryItems = updatedItems,
                                character = char.copy(
                                    innerDemon = char.innerDemon + 5f,
                                    currentStamina = (char.currentStamina - 20f).coerceAtLeast(10f)
                                ),
                                journeyLogs = (persistentListOf(logFail) + s.journeyLogs).take(30).toImmutableList()
                            )
                        }
                    }
                }
            }

            is AutonomousAction.Meditate -> {
                val newQi = (char.currentSpiritQi + action.qiGain).coerceAtMost(char.maxSpiritQi)
                val newStamina = (char.currentStamina + action.staminaGain).coerceAtMost(char.maxStamina)
                val newCombatPower = char.combatPower + action.cultGain

                _uiState.update { s ->
                    s.copy(
                        gameYear = newYear,
                        gameMonth = newMonth,
                        character = char.copy(
                            currentSpiritQi = newQi,
                            currentStamina = newStamina,
                            combatPower = newCombatPower
                        ),
                        journeyLogs = (persistentListOf(prefix + action.log) + s.journeyLogs).take(30).toImmutableList()
                    )
                }
            }

            is AutonomousAction.TravelTo -> {
                executeTravelTo(action.targetNodeId)
                _uiState.update { s ->
                    s.copy(
                        gameYear = newYear,
                        gameMonth = newMonth,
                        journeyLogs = (persistentListOf(prefix + action.log) + s.journeyLogs).take(30).toImmutableList()
                    )
                }
            }

            is AutonomousAction.HuntBeast -> {
                battlesWonCount++
                val newCombatPower = char.combatPower + action.combatPowerGain
                val newStones = char.spiritStones + action.stonesReward
                accumulatedSpiritStones += action.stonesReward

                var updatedItems = currentState.inventoryItems
                if (action.lootItem != null) {
                    val usedSlots = updatedItems.map { it.slotIndex }.toSet()
                    val firstEmpty = (0 until currentState.totalInventoryCapacity).firstOrNull { it !in usedSlots }
                    if (firstEmpty != null) {
                        updatedItems = (updatedItems + action.lootItem.copy(slotIndex = firstEmpty)).toImmutableList()
                    }
                }

                _uiState.update { s ->
                    s.copy(
                        gameYear = newYear,
                        gameMonth = newMonth,
                        character = char.copy(
                            combatPower = newCombatPower,
                            spiritStones = newStones,
                            currentStamina = (char.currentStamina - 15f).coerceAtLeast(10f)
                        ),
                        inventoryItems = updatedItems,
                        journeyLogs = (persistentListOf(prefix + action.log) + s.journeyLogs).take(30).toImmutableList()
                    )
                }
            }

            is AutonomousAction.SparNpc -> {
                val newCombatPower = char.combatPower + action.cultGain
                val newStones = char.spiritStones + action.stonesReward
                accumulatedSpiritStones += action.stonesReward

                _uiState.update { s ->
                    s.copy(
                        gameYear = newYear,
                        gameMonth = newMonth,
                        character = char.copy(
                            combatPower = newCombatPower,
                            spiritStones = newStones,
                            daoHeart = (char.daoHeart + 1).coerceAtMost(100)
                        ),
                        journeyLogs = (persistentListOf(prefix + action.log) + s.journeyLogs).take(30).toImmutableList()
                    )
                }
            }

            is AutonomousAction.Socialize -> {
                action.revealCandidateNodes.forEach { revealedNodeIds.add(it) }
                revealedNodeIds.removeAll(visitedNodeIds)

                val newDaoHeart = (char.daoHeart + action.daoHeartGain).coerceAtMost(100)
                val newComp = (char.comprehension + action.comprehensionGain).coerceAtMost(100)

                _uiState.update { s ->
                    s.copy(
                        gameYear = newYear,
                        gameMonth = newMonth,
                        character = char.copy(
                            daoHeart = newDaoHeart,
                            comprehension = newComp
                        ),
                        mapNodes = buildMapNodeUis(s.currentNodeId, s.selectedNodeId),
                        journeyLogs = (persistentListOf(prefix + action.log) + s.journeyLogs).take(30).toImmutableList()
                    )
                }
            }

            is AutonomousAction.TradeMarket -> {
                var newStones = char.spiritStones + action.totalStonesEarned
                var updatedStorage = currentState.equippedStorageArtifact

                if (action.buyStorage != null && newStones >= action.buyStorage.priceSpiritStones) {
                    newStones -= action.buyStorage.priceSpiritStones
                    updatedStorage = action.buyStorage
                }

                val soldIds = action.sellItems.map { it.id }.toSet()
                var updatedItems = currentState.inventoryItems.filter { it.id !in soldIds }.toImmutableList()

                if (action.buyPill != null && newStones >= 30L) {
                    val currentCapacity = currentState.baseInventoryCapacity + (updatedStorage?.capacityBonus ?: 0)
                    val usedSlots = updatedItems.map { it.slotIndex }.toSet()
                    val firstEmpty = (0 until currentCapacity).firstOrNull { it !in usedSlots }
                    if (firstEmpty != null) {
                        newStones -= 30L
                        updatedItems = (updatedItems + action.buyPill.copy(slotIndex = firstEmpty)).toImmutableList()
                    }
                }

                accumulatedSpiritStones = maxOf(accumulatedSpiritStones, newStones)

                _uiState.update { s ->
                    s.copy(
                        gameYear = newYear,
                        gameMonth = newMonth,
                        character = char.copy(spiritStones = newStones),
                        equippedStorageArtifact = updatedStorage,
                        inventoryItems = updatedItems,
                        journeyLogs = (persistentListOf(prefix + action.log) + s.journeyLogs).take(30).toImmutableList()
                    )
                }
            }
        }
    }

    private fun passMonth() {
        performAutoTick()
        _effects.tryEmit(GameEffect.ShowToast("Đã qua 1 tháng tu hành!"))
    }

    private fun getSettlementType(node: MapNode): SettlementType {
        val name = node.name
        return when {
            name.endsWith("Tông") || name.endsWith("Phái") || name.endsWith("Môn") || name.endsWith("Viện") -> SettlementType.SECT
            name.endsWith("Thành") || name.endsWith("Trấn") || name.endsWith("Trì") || name.endsWith("Phố") || name.endsWith("Thị") -> SettlementType.TOWN
            else -> SettlementType.WILDERNESS
        }
    }

    private fun generateProceduralFacilities(nodeId: String, year: Int, month: Int): ImmutableList<FacilityInstanceUi> {
        val node = rawMapNodesMap[nodeId] ?: return persistentListOf()
        val settlementType = getSettlementType(node)
        val seed = kotlin.math.abs(nodeId.hashCode())

        return when (settlementType) {
            SettlementType.TOWN -> persistentListOf(
                FacilityInstanceUi(
                    facilityId = "fac_tavern_$nodeId",
                    name = "Tiên Nhân Tửu Quán",
                    facilityType = "TAVERN",
                    description = "Quán rượu tiên thơm lừng đàm đạo thế sự Bát Hoang, uống rượu nhận Buff chiến đấu.",
                    spriteAsset = "game/nodes/node_town_city.webp",
                    x = 0.28f,
                    y = 0.38f,
                    settlementType = SettlementType.TOWN,
                    typeEnum = FacilityType.TAVERN,
                    statusDescription = "Mở cửa ngày đêm",
                    cycleInfo = "Tin đồn tháng $month"
                ),
                FacilityInstanceUi(
                    facilityId = "fac_inn_$nodeId",
                    name = "Tiên Khách Điếm",
                    facilityType = "INN",
                    description = "Nhà trọ yên bình đả tọa hồi phục toàn diện Khí Lực & Thể Lực, tiêu hao 1 tháng.",
                    spriteAsset = "game/nodes/node_cave_dwelling.webp",
                    x = 0.72f,
                    y = 0.38f,
                    settlementType = SettlementType.TOWN,
                    typeEnum = FacilityType.INN,
                    statusDescription = "Phòng trọ sẵn sàng",
                    cycleInfo = "Trôi 1 tháng khi nghỉ"
                ),
                FacilityInstanceUi(
                    facilityId = "fac_market_$nodeId",
                    name = "Vạn Bảo Phường Thị",
                    facilityType = "MARKET",
                    description = "Phường thị giao thương đan dược, dược liệu và bảo vật không gian 2 chiều.",
                    spriteAsset = "game/nodes/node_town_city.webp",
                    x = 0.28f,
                    y = 0.70f,
                    settlementType = SettlementType.TOWN,
                    typeEnum = FacilityType.MARKET,
                    statusDescription = "Giao thương tấp nập",
                    cycleInfo = "Đợt hàng quý ${((year * 12 + month) / 3) % 4 + 1}"
                ),
                FacilityInstanceUi(
                    facilityId = "fac_alchemy_$nodeId",
                    name = "Lò Luyện Đan Luyện Khí",
                    facilityType = "ALCHEMY_FURNACE",
                    description = "Nơi các vị đan sư canh hỏa hầu luyện chế Tụ Khí Đan, Hồi Xuân Đan thành phẩm.",
                    spriteAsset = "game/nodes/node_sacred_altar.webp",
                    x = 0.72f,
                    y = 0.70f,
                    settlementType = SettlementType.TOWN,
                    typeEnum = FacilityType.ALCHEMY_FURNACE,
                    statusDescription = "Địa hỏa rực cháy",
                    cycleInfo = "Đan phương sẵn sàng"
                ),
                FacilityInstanceUi(
                    facilityId = "fac_bounty_$nodeId",
                    name = "Bảng Treo Thưởng Bát Hoang",
                    facilityType = "BOUNTY_BOARD",
                    description = "Nhiệm vụ ủy thác trảm yêu thú, trừ gian diệt bạo kiếm linh thạch và danh vọng.",
                    spriteAsset = "game/nodes/node_forbidden_tower.webp",
                    x = 0.50f,
                    y = 0.20f,
                    settlementType = SettlementType.TOWN,
                    typeEnum = FacilityType.BOUNTY_BOARD,
                    statusDescription = "Treo thưởng công khai",
                    cycleInfo = "Làm mới sau ${2 - (month % 2)} tháng"
                ),
                FacilityInstanceUi(
                    facilityId = "fac_pleasure_$nodeId",
                    name = "Tiên Lạc Phường",
                    facilityType = "PLEASURE_PAVILION",
                    description = "Thanh lâu đệ nhất Bát Hoang, nơi ca vũ tri âm, song tu tẩm bổ và hóa giải tâm ma.",
                    spriteAsset = "game/nodes/node_town_city.webp",
                    x = 0.12f,
                    y = 0.54f,
                    settlementType = SettlementType.TOWN,
                    typeEnum = FacilityType.PLEASURE_PAVILION,
                    statusDescription = "Đèn hoa rực rỡ",
                    cycleInfo = "Bát Hoang Hoa Khôi ghé thăm"
                ),
                FacilityInstanceUi(
                    facilityId = "fac_gambling_$nodeId",
                    name = "Kim Lục Hào",
                    facilityType = "GAMBLING_DEN",
                    description = "Sòng bạc tiên gia náo nhiệt, cược xí ngầu Đạo Lục Cửu và Đổ Thạch Giám Bảo phôi khoáng thạch.",
                    spriteAsset = "game/nodes/node_town_city.webp",
                    x = 0.88f,
                    y = 0.54f,
                    settlementType = SettlementType.TOWN,
                    typeEnum = FacilityType.GAMBLING_DEN,
                    statusDescription = "Sát phạt tài vận",
                    cycleInfo = "Đợt thạch khoáng mới nhập"
                ),
                FacilityInstanceUi(
                    facilityId = "fac_cave_$nodeId",
                    name = "Lạc Ấp Động Thiên",
                    facilityType = "RENTAL_CAVE_DWELLING",
                    description = "Khu động phủ biệt lập cho thuê theo tháng, bế quan tu luyện an toàn tuyệt đối.",
                    spriteAsset = "game/nodes/node_cave_dwelling.webp",
                    x = 0.50f,
                    y = 0.88f,
                    settlementType = SettlementType.TOWN,
                    typeEnum = FacilityType.RENTAL_CAVE_DWELLING,
                    statusDescription = "Động thiên tĩnh mịch",
                    cycleInfo = "Linh tuyền dồi dào"
                ),
                FacilityInstanceUi(
                    facilityId = "fac_forge_$nodeId",
                    name = "Thần Binh Các",
                    facilityType = "FORGE_SMITHY",
                    description = "Lò rèn tôi luyện pháp bảo thần binh, đúc kiếm hộ giáp và thức tỉnh Khí Linh linh tính.",
                    spriteAsset = "game/nodes/node_sacred_altar.webp",
                    x = 0.32f,
                    y = 0.88f,
                    settlementType = SettlementType.TOWN,
                    typeEnum = FacilityType.FORGE_SMITHY,
                    statusDescription = "Lửa rèn bốc cao",
                    cycleInfo = "Thần binh xuất thế"
                ),
                FacilityInstanceUi(
                    facilityId = "fac_talisman_$nodeId",
                    name = "Vạn Phù Đường",
                    facilityType = "TALISMAN_HALL",
                    description = "Điện đường chế tạo bùa chú thần thông, vẽ phù công kích, hộ thân và độn thuật thoát hiểm.",
                    spriteAsset = "game/nodes/node_forbidden_tower.webp",
                    x = 0.68f,
                    y = 0.88f,
                    settlementType = SettlementType.TOWN,
                    typeEnum = FacilityType.TALISMAN_HALL,
                    statusDescription = "Bút mực chu sa sẵn sàng",
                    cycleInfo = "Phù văn linh hiển"
                )
            )

            SettlementType.SECT -> persistentListOf(
                FacilityInstanceUi(
                    facilityId = "fac_sect_hall_$nodeId",
                    name = "Nghị Sự Đại Điện",
                    facilityType = "SECT_HALL",
                    description = "Đại điện tôn nghiêm môn phái, nơi lĩnh bổng lộc hàng tháng và khảo thí thăng chức đệ tử.",
                    spriteAsset = "game/nodes/node_sacred_altar.webp",
                    x = 0.50f,
                    y = 0.20f,
                    settlementType = SettlementType.SECT,
                    typeEnum = FacilityType.SECT_HALL,
                    statusDescription = "Trưởng lão chủ trì",
                    cycleInfo = "Bổng lộc tháng $month"
                ),
                FacilityInstanceUi(
                    facilityId = "fac_sect_scripture_$nodeId",
                    name = "Tàng Kinh Các Tông Môn",
                    facilityType = "SECT_SCRIPTURE",
                    description = "Bí tịch công pháp bí truyền, tâm pháp chủ tu đổi bằng điểm cống hiến môn phái.",
                    spriteAsset = "game/nodes/node_forbidden_tower.webp",
                    x = 0.25f,
                    y = 0.44f,
                    settlementType = SettlementType.SECT,
                    typeEnum = FacilityType.SECT_SCRIPTURE,
                    statusDescription = "Cấm chế bảo hộ",
                    cycleInfo = "Môn quy nghiêm ngặt"
                ),
                FacilityInstanceUi(
                    facilityId = "fac_sect_array_$nodeId",
                    name = "Tụ Linh Trận Luyện Công",
                    facilityType = "SECT_SPIRIT_ARRAY",
                    description = "Đại trận tụ hội thiên địa linh khí, bế quan đả tọa tăng vọt tu vi thần tốc.",
                    spriteAsset = "game/nodes/node_sacred_altar.webp",
                    x = 0.75f,
                    y = 0.44f,
                    settlementType = SettlementType.SECT,
                    typeEnum = FacilityType.SECT_SPIRIT_ARRAY,
                    statusDescription = "Linh khí nồng đậm",
                    cycleInfo = "Tiêu hao cống hiến"
                ),
                FacilityInstanceUi(
                    facilityId = "fac_sect_garden_$nodeId",
                    name = "Dược Viên Môn Phái",
                    facilityType = "SECT_HERB_GARDEN",
                    description = "Linh điền bách thảo tông môn, cung cấp thảo dược thượng phẩm luyện đan.",
                    spriteAsset = "game/nodes/node_herb_garden.webp",
                    x = 0.25f,
                    y = 0.72f,
                    settlementType = SettlementType.SECT,
                    typeEnum = FacilityType.SECT_HERB_GARDEN,
                    statusDescription = "Thảo dược xanh tốt",
                    cycleInfo = "Thu hoạch định kỳ"
                ),
                FacilityInstanceUi(
                    facilityId = "fac_sect_mission_$nodeId",
                    name = "Tông Môn Nhiệm Vụ Đường",
                    facilityType = "SECT_MISSION",
                    description = "Tiếp nhận nhiệm vụ tuần sơn, hộ tống, thảo phạt ma tu để tích lũy cống hiến.",
                    spriteAsset = "game/nodes/node_forbidden_tower.webp",
                    x = 0.75f,
                    y = 0.72f,
                    settlementType = SettlementType.SECT,
                    typeEnum = FacilityType.SECT_MISSION,
                    statusDescription = "Chấp sự phát lệnh",
                    cycleInfo = "Đổi mới liên tục"
                )
            )

            SettlementType.WILDERNESS -> persistentListOf(
                FacilityInstanceUi(
                    facilityId = "fac_wild_cave_$nodeId",
                    name = "Cổ Tu Động Phủ",
                    facilityType = "WILD_CAVE",
                    description = "Động phủ đại năng thời viễn cổ phong ấn giữa hoang sơn, ẩn chứa kỳ ngộ truyền thừa.",
                    spriteAsset = "game/nodes/node_cave_dwelling.webp",
                    x = 0.30f,
                    y = 0.38f,
                    settlementType = SettlementType.WILDERNESS,
                    typeEnum = FacilityType.WILD_CAVE,
                    statusDescription = "Cấm chế cổ xưa",
                    cycleInfo = "Khám phá di vật"
                ),
                FacilityInstanceUi(
                    facilityId = "fac_wild_spring_$nodeId",
                    name = "Thiên Địa Linh Tuyền",
                    facilityType = "WILD_SPRING",
                    description = "Mạch ngầm tiên tuyền tẩy tủy phạt mao, ngâm mình đả tọa gia tăng ngộ tính.",
                    spriteAsset = "game/nodes/node_sacred_altar.webp",
                    x = 0.70f,
                    y = 0.38f,
                    settlementType = SettlementType.WILDERNESS,
                    typeEnum = FacilityType.WILD_SPRING,
                    statusDescription = "Suối nguồn thanh khiết",
                    cycleInfo = "Tẩy tủy kinh mạch"
                ),
                FacilityInstanceUi(
                    facilityId = "fac_wild_altar_$nodeId",
                    name = "Thượng Cổ Tế Đàn",
                    facilityType = "WILD_ALTAR",
                    description = "Tế đàn hiến tế thiên địa phong thần, nhận chúc phúc hộ thể Bát Hoang.",
                    spriteAsset = "game/nodes/node_sacred_altar.webp",
                    x = 0.50f,
                    y = 0.72f,
                    settlementType = SettlementType.WILDERNESS,
                    typeEnum = FacilityType.WILD_ALTAR,
                    statusDescription = "Thần quang chớp lóe",
                    cycleInfo = "Hiến tế linh quả"
                )
            )
        }
    }

    private fun switchMapTier(tier: MapTier, targetId: String? = null) {
        _uiState.update { state ->
            val nodeId = targetId ?: state.currentNodeId
            val newFacilities = if (tier == MapTier.LOCAL_FACILITY_LEVEL_4) {
                generateProceduralFacilities(nodeId, state.gameYear, state.gameMonth)
            } else persistentListOf<FacilityInstanceUi>()

            // RÀNG BUỘC CHÍNH XÁC: Chỉ hiển thị hình ảnh NPC khi ở chung bản đồ cấp 4 với nhân vật
            val npcsHere = if (tier == MapTier.LOCAL_FACILITY_LEVEL_4) {
                worldNpcEntities.filter { it.currentNodeId == nodeId }.map { it.toUi() }.toImmutableList()
            } else persistentListOf<NpcUi>()

            state.copy(
                currentMapTier = tier,
                facilitiesAtCurrentNode = newFacilities,
                npcsAtCurrentNode = npcsHere,
                activeDialog = null,
                activeSheet = null,
                playerFacilityX = 0.5f,
                playerFacilityY = 0.82f
            )
        }
    }

    private fun clickFacility(facility: FacilityInstanceUi) {
        val state = _uiState.value
        when (facility.typeEnum) {
            FacilityType.TAVERN -> {
                _uiState.update {
                    it.copy(activeDialog = GameDialog.TavernDialog(facility, getAvailableWines(), getRumorsForMonth(state.gameYear, state.gameMonth)))
                }
            }
            FacilityType.INN -> {
                _uiState.update {
                    it.copy(activeDialog = GameDialog.InnDialog(facility))
                }
            }
            FacilityType.MARKET -> {
                _uiState.update {
                    it.copy(activeDialog = GameDialog.MarketDialog(facility, getMarketItemsForSale(state.gameYear, state.gameMonth)))
                }
            }
            FacilityType.ALCHEMY_FURNACE -> {
                _uiState.update {
                    it.copy(activeDialog = GameDialog.AlchemyDialog(facility, getAlchemyRecipes()))
                }
            }
            FacilityType.SECT_HALL -> {
                val canClaim = (state.gameYear * 12 + state.gameMonth) > state.character.lastClaimedStipendMonth
                _uiState.update {
                    it.copy(activeDialog = GameDialog.SectHallDialog(facility, canClaim))
                }
            }
            FacilityType.BOUNTY_BOARD -> {
                _uiState.update {
                    it.copy(activeDialog = GameDialog.BountyBoardDialog(facility, getBountiesForCycle(state.gameYear, state.gameMonth)))
                }
            }
            FacilityType.PLEASURE_PAVILION -> {
                val seed = (state.currentNodeId.hashCode().toLong() and 0xFFFFFFFFL) + state.gameMonth
                _uiState.update {
                    it.copy(activeDialog = GameDialog.PleasurePavilionDialog(facility, FacilityEncountersEngine.generateCompanionsForTown(seed, "Tiên Thành")))
                }
            }
            FacilityType.GAMBLING_DEN -> {
                val seed = (state.currentNodeId.hashCode().toLong() and 0xFFFFFFFFL) + state.gameMonth
                _uiState.update {
                    it.copy(activeDialog = GameDialog.GamblingDenDialog(facility, FacilityEncountersEngine.generateStoneOresForTown(seed), state.character.spiritStones))
                }
            }
            FacilityType.RENTAL_CAVE_DWELLING -> {
                _uiState.update {
                    it.copy(activeDialog = GameDialog.RentalCaveDwellingDialog(facility, state.character.rentedCave, state.character.spiritStones))
                }
            }
            FacilityType.FORGE_SMITHY -> {
                _uiState.update {
                    it.copy(activeDialog = GameDialog.ForgeSmithyDialog(facility, FacilityEncountersEngine.generateForgingRecipes()))
                }
            }
            FacilityType.TALISMAN_HALL -> {
                _uiState.update {
                    it.copy(activeDialog = GameDialog.TalismanHallDialog(facility, FacilityEncountersEngine.generateTalismanRecipes()))
                }
            }
            FacilityType.ARRAY_SANCTUM -> {
                _uiState.update {
                    it.copy(activeDialog = GameDialog.ArraySanctumDialog(facility, FacilityEncountersEngine.generateArrayFormations()))
                }
            }
            FacilityType.SECT_HERB_GARDEN -> {
                _uiState.update { it.copy(activeDialog = GameDialog.SectHerbGardenDialog(facility)) }
            }
            FacilityType.SECT_SCRIPTURE -> {
                _uiState.update { it.copy(activeDialog = GameDialog.SectScriptureDialog(facility)) }
            }
            FacilityType.SECT_SPIRIT_ARRAY -> {
                _uiState.update { it.copy(activeDialog = GameDialog.SectSpiritArrayDialog(facility)) }
            }
            FacilityType.SECT_MISSION -> {
                _uiState.update { it.copy(activeDialog = GameDialog.SectMissionDialog(facility)) }
            }
            else -> {
                _uiState.update { it.copy(activeDialog = GameDialog.FacilityActionPopup(facility)) }
            }
        }
    }

    private fun getAvailableWines(): ImmutableList<WineBuffUi> = persistentListOf(
        WineBuffUi(
            id = "wine_nu_nhi_hong",
            name = "Nữ Nhi Hồng (Trăm Năm)",
            description = "Rượu ủ dưới lòng đất trăm năm • Tăng 12% Sức Tấn Công trong 3 tháng.",
            attackBonusPercent = 0.12f,
            remainingMonths = 3,
            costSpiritStones = 15L
        ),
        WineBuffUi(
            id = "wine_truc_diep_thanh",
            name = "Trúc Diệp Thanh",
            description = "Nấu từ sương sớm lá trúc bích • Tăng 15% Sức Phòng Ngự, +100 Khí Huyết trong 3 tháng.",
            defenseBonusPercent = 0.15f,
            maxHpBonus = 100L,
            remainingMonths = 3,
            costSpiritStones = 20L
        ),
        WineBuffUi(
            id = "wine_quynh_tuong",
            name = "Quỳnh Tương Ngọc Dịch",
            description = "Rượu cống nạp của tiên gia • Tăng 15 Điểm May Mắn, +15% Tốc độ di chuyển trong 3 tháng.",
            fortuneBonus = 15,
            speedBonusPercent = 0.15f,
            remainingMonths = 3,
            costSpiritStones = 35L
        )
    )

    private fun getRumorsForMonth(year: Int, month: Int): ImmutableList<String> {
        val rumorsPool = listOf(
            "Nghe đồn tại Vạn Kiếp Lĩnh có Yêu Lang ngàn năm xuất thế, các môn phái đang rục rịch phái đệ tử vây trừ.",
            "Tụ Bảo Lâu tại Lạc Hà Thành vừa nhập về một lô đan dược thượng phẩm giá ưu đãi cho các tán tu.",
            "Tại Cổ Tu Di Chỉ hoang dã xuất hiện dị tượng hà quang chiếu rọi ngàn dặm, nghi là có bí bảo thức tỉnh.",
            "Trưởng lão Chấp Pháp Đường đang truy nã đạo tặc Hắc Phong cướp bóc thương nhân trên đường vận chuyển linh thạch.",
            "Tiên Khách Điếm gần đây tụ hội nhiều vị tán tu cao nhân đàm đạo bí pháp kết đan."
        )
        val idx1 = (year * 12 + month) % rumorsPool.size
        val idx2 = (year * 12 + month + 1) % rumorsPool.size
        val idx3 = (year * 12 + month + 2) % rumorsPool.size
        return persistentListOf(rumorsPool[idx1], rumorsPool[idx2], rumorsPool[idx3])
    }

    private fun getMarketItemsForSale(year: Int, month: Int): ImmutableList<InventoryItemUi> = persistentListOf(
        InventoryItemUi(
            id = "item_herb_uan_linh",
            name = "Uẩn Linh Thảo",
            category = ItemCategory.HERB,
            grade = ItemGrade.MORTAL,
            description = "Linh thảo hấp thu thiên địa linh khí, nguyên liệu cơ bản luyện chế Tụ Khí Đan.",
            quantity = 5,
            iconAsset = "file:///android_asset/game/items/west_crystal_frost_elemental.webp",
            effectType = ItemEffectType.SPECIAL,
            canUse = false
        ),
        InventoryItemUi(
            id = "item_herb_huyet_tinh",
            name = "Huyết Tinh Thảo",
            category = ItemCategory.HERB,
            grade = ItemGrade.YELLOW,
            description = "Thảo dược đỏ rực tẩm bổ khí huyết, nguyên liệu luyện chế Hồi Xuân Đan.",
            quantity = 3,
            iconAsset = "file:///android_asset/game/items/pill_breakthrough.webp",
            effectType = ItemEffectType.SPECIAL,
            canUse = false
        ),
        InventoryItemUi(
            id = "item_herb_thien_huyet",
            name = "Thiên Huyết Đằng",
            category = ItemCategory.HERB,
            grade = ItemGrade.MYSTIC,
            description = "Dây leo quý hiếm sinh trưởng bên vách đá linh mạch, nguyên liệu luyện Tẩy Tủy Đan.",
            quantity = 2,
            iconAsset = "file:///android_asset/game/items/herb_ginseng.webp",
            effectType = ItemEffectType.SPECIAL,
            canUse = false
        ),
        InventoryItemUi(
            id = "item_pill_tu_khi",
            name = "Tụ Khí Đan",
            category = ItemCategory.PILL,
            grade = ItemGrade.YELLOW,
            description = "Đan dược tinh thuần giúp cô đọng chân nguyên, tăng trực tiếp 150 điểm Tu Vi.",
            quantity = 2,
            iconAsset = "file:///android_asset/game/items/pill_qi.webp",
            effectType = ItemEffectType.ADD_QI,
            effectValue = 150f
        ),
        InventoryItemUi(
            id = "item_pill_hoi_xuan",
            name = "Hồi Xuân Đan",
            category = ItemCategory.PILL,
            grade = ItemGrade.YELLOW,
            description = "Linh đan chữa thương cấp tốc, lập tức hồi phục 100% Khí Huyết.",
            quantity = 2,
            iconAsset = "file:///android_asset/game/items/west_potion_mana_blue.webp",
            effectType = ItemEffectType.RESTORE_STAMINA,
            effectValue = 100f
        ),
        InventoryItemUi(
            id = "item_pill_tay_tuy",
            name = "Tẩy Tủy Đan",
            category = ItemCategory.PILL,
            grade = ItemGrade.MYSTIC,
            description = "Đan dược quý hoán cốt tẩy tủy, gia tăng 2 điểm Căn Cốt vĩnh viễn.",
            quantity = 1,
            iconAsset = "file:///android_asset/game/items/scifi_cell_plasma_core.webp",
            effectType = ItemEffectType.SPECIAL,
            effectValue = 2f
        )
    )

    private fun getAlchemyRecipes(): ImmutableList<AlchemyRecipeUi> = persistentListOf(
        AlchemyRecipeUi(
            id = "recipe_tu_khi",
            name = "Tụ Khí Đan Phương",
            resultPillName = "Tụ Khí Đan",
            resultPillGrade = ItemGrade.YELLOW,
            requiredHerbName1 = "Uẩn Linh Thảo",
            requiredHerbCount1 = 2,
            requiredHerbName2 = "Huyết Tinh Thảo",
            requiredHerbCount2 = 1,
            costStamina = 15f,
            successRate = 0.90f,
            description = "Luyện chế đan dược tăng tu vi đan điền từ Uẩn Linh Thảo và Huyết Tinh Thảo."
        ),
        AlchemyRecipeUi(
            id = "recipe_hoi_xuan",
            name = "Hồi Xuân Đan Phương",
            resultPillName = "Hồi Xuân Đan",
            resultPillGrade = ItemGrade.YELLOW,
            requiredHerbName1 = "Huyết Tinh Thảo",
            requiredHerbCount1 = 2,
            costStamina = 10f,
            successRate = 0.95f,
            description = "Luyện chế đan dược trị thương phục hồi 100% Khí Huyết từ 2 gốc Huyết Tinh Thảo."
        ),
        AlchemyRecipeUi(
            id = "recipe_tay_tuy",
            name = "Tẩy Tủy Đan Phương",
            resultPillName = "Tẩy Tủy Đan",
            resultPillGrade = ItemGrade.MYSTIC,
            requiredHerbName1 = "Thiên Huyết Đằng",
            requiredHerbCount1 = 2,
            requiredHerbName2 = "Uẩn Linh Thảo",
            requiredHerbCount2 = 2,
            costStamina = 25f,
            successRate = 0.80f,
            description = "Đan phương cổ truyền tẩy tủy hoán cốt gia tăng Căn Cốt vĩnh viễn."
        )
    )

    private fun getBountiesForCycle(year: Int, month: Int): ImmutableList<BountyMissionUi> = persistentListOf(
        BountyMissionUi(
            id = "bounty_hac_phong_${year}_$month",
            title = "Trảm Sát Hắc Phong Đạo Tặc",
            targetDescription = "Tiêu diệt toán cướp Hắc Phong đang quấy nhiễu con đường tơ lụa Bát Hoang.",
            difficultyStars = 3,
            rewardSpiritStones = 120L,
            rewardReputation = 20,
            expiresMonth = month + 2
        ),
        BountyMissionUi(
            id = "bounty_lang_vuong_${year}_$month",
            title = "Tru Diệt Huyết Lang Vương",
            targetDescription = "Săn trảm Lang Vương hung tợn tại khu rừng rậm lân cận bảo vệ dân lành.",
            difficultyStars = 2,
            rewardSpiritStones = 80L,
            rewardReputation = 15,
            expiresMonth = month + 2
        ),
        BountyMissionUi(
            id = "bounty_uan_linh_${year}_$month",
            title = "Thu Thập 3 Gốc Uẩn Linh Thảo",
            targetDescription = "Đan phòng thành trấn cần gấp dược liệu bách niên để luyện chế thuốc cứu thương.",
            difficultyStars = 1,
            rewardSpiritStones = 40L,
            rewardReputation = 10,
            expiresMonth = month + 2
        )
    )

    private fun drinkWine(wine: WineBuffUi) {
        val state = _uiState.value
        val char = state.character
        if (char.spiritStones < wine.costSpiritStones) {
            _effects.tryEmit(GameEffect.ShowToast("Không đủ linh thạch để mua rượu này!"))
            return
        }

        val updatedStones = char.spiritStones - wine.costSpiritStones
        val currentBuffs = char.activeBuffs.filter { it.id != wine.id }
        val newBuffs = (currentBuffs + wine).toImmutableList()

        val log = "【Tửu Quán】Ngươi thưởng thức một vò [${wine.name}], khí tức bừng bừng: ${wine.description}"
        _effects.tryEmit(GameEffect.ShowToast("Đã uống [${wine.name}]! Nhận hiệu ứng Buff ${wine.remainingMonths} tháng."))

        _uiState.update { s ->
            s.copy(
                character = char.copy(spiritStones = updatedStones, activeBuffs = newBuffs),
                activeDialog = null,
                journeyLogs = (persistentListOf(log) + s.journeyLogs).take(30).toImmutableList()
            )
        }
    }

    private fun restAtInn(cost: Long) {
        val state = _uiState.value
        val char = state.character
        if (char.spiritStones < cost) {
            _effects.tryEmit(GameEffect.ShowToast("Không đủ linh thạch thuê phòng!"))
            return
        }

        val updatedStones = char.spiritStones - cost
        val newStamina = char.maxStamina
        val newHp = char.maxHp

        val totalMonths = state.gameMonth + 1
        val newYear = state.gameYear + ((totalMonths - 1) / 12)
        val newMonth = ((totalMonths - 1) % 12) + 1

        val updatedBuffs = char.activeBuffs.mapNotNull {
            val remain = it.remainingMonths - 1
            if (remain > 0) it.copy(remainingMonths = remain) else null
        }.toImmutableList()

        val encounterLog = if (random.nextFloat() < 0.25f) {
            "【Kỳ Ngộ Đêm Trọ】Nửa đêm tại khách điếm, ngươi nghe thấy tiếng đàn tiên phiêu dật, ngộ tính bỗng chốc thông suốt (+5 Ngộ Tính)."
        } else null

        val finalChar = char.copy(
            spiritStones = updatedStones,
            currentStamina = newStamina,
            hp = newHp,
            activeBuffs = updatedBuffs,
            encounterComprehensionBonus = if (encounterLog != null) char.encounterComprehensionBonus + 5 else char.encounterComprehensionBonus,
            comprehension = if (encounterLog != null) char.comprehension + 5 else char.comprehension
        )

        val log = "【Khách Điếm】Ngươi đả tọa nghỉ ngơi 1 tháng. Khí Lực & Thể Phách hồi phục đỉnh phong!"
        val logs = if (encounterLog != null) persistentListOf(encounterLog, log) else persistentListOf(log)

        _effects.tryEmit(GameEffect.ShowToast("Đã nghỉ trọ hồi phục toàn diện! Thời gian trôi qua 1 tháng."))

        _uiState.update { s ->
            s.copy(
                character = finalChar,
                gameYear = newYear,
                gameMonth = newMonth,
                activeDialog = null,
                journeyLogs = (logs + s.journeyLogs).take(30).toImmutableList()
            )
        }
    }

    private fun buyMarketItem(item: InventoryItemUi) {
        val state = _uiState.value
        val char = state.character
        val cost = when (item.id) {
            "item_herb_uan_linh" -> 10L
            "item_herb_huyet_tinh" -> 15L
            "item_herb_thien_huyet" -> 25L
            "item_pill_tu_khi" -> 50L
            "item_pill_hoi_xuan" -> 30L
            "item_pill_tay_tuy" -> 150L
            else -> 40L
        }

        if (char.spiritStones < cost) {
            _effects.tryEmit(GameEffect.ShowToast("Không đủ linh thạch (Cần $cost)!"))
            return
        }
        if (state.inventoryItems.size >= state.totalInventoryCapacity) {
            _effects.tryEmit(GameEffect.ShowToast("Túi đồ đã đầy!"))
            return
        }

        val updatedStones = char.spiritStones - cost
        val existing = state.inventoryItems.firstOrNull { it.name == item.name }
        val updatedInventory = if (existing != null) {
            state.inventoryItems.map { if (it.id == existing.id) it.copy(quantity = it.quantity + 1) else it }.toImmutableList()
        } else {
            (state.inventoryItems + item.copy(id = "bought_${item.id}_${System.currentTimeMillis()}", quantity = 1)).toImmutableList()
        }

        val log = "【Phường Thị】Ngươi đã mua [${item.name}] với giá $cost Linh Thạch."
        _effects.tryEmit(GameEffect.ShowToast("Đã mua thành công [${item.name}]!"))

        _uiState.update { s ->
            s.copy(
                character = char.copy(spiritStones = updatedStones),
                inventoryItems = updatedInventory,
                journeyLogs = (persistentListOf(log) + s.journeyLogs).take(30).toImmutableList()
            )
        }
    }

    private fun sellInventoryItem(item: InventoryItemUi) {
        val state = _uiState.value
        val char = state.character
        val sellPrice = when (item.grade) {
            ItemGrade.MORTAL -> 5L
            ItemGrade.YELLOW -> 15L
            ItemGrade.MYSTIC -> 45L
            ItemGrade.EARTH -> 120L
            ItemGrade.HEAVEN -> 350L
            ItemGrade.APEX -> 1000L
        }

        val updatedStones = char.spiritStones + sellPrice
        val updatedInventory = if (item.quantity > 1) {
            state.inventoryItems.map { if (it.id == item.id) it.copy(quantity = it.quantity - 1) else it }.toImmutableList()
        } else {
            state.inventoryItems.filter { it.id != item.id }.toImmutableList()
        }

        val log = "【Phường Thị】Ngươi đã bán [${item.name}] thu về +$sellPrice Linh Thạch."
        _effects.tryEmit(GameEffect.ShowToast("Đã bán [${item.name}] (+${sellPrice} Linh Thạch)!"))

        _uiState.update { s ->
            s.copy(
                character = char.copy(spiritStones = updatedStones),
                inventoryItems = updatedInventory,
                journeyLogs = (persistentListOf(log) + s.journeyLogs).take(30).toImmutableList()
            )
        }
    }

    private fun refineElixir(recipe: AlchemyRecipeUi) {
        val state = _uiState.value
        val char = state.character

        if (char.currentStamina < recipe.costStamina) {
            _effects.tryEmit(GameEffect.ShowToast("Không đủ khí lực để luyện đan!"))
            return
        }

        val count1 = state.inventoryItems.firstOrNull { it.name == recipe.requiredHerbName1 }?.quantity ?: 0
        val count2 = if (recipe.requiredHerbName2.isNotBlank()) {
            state.inventoryItems.firstOrNull { it.name == recipe.requiredHerbName2 }?.quantity ?: 0
        } else 999

        if (count1 < recipe.requiredHerbCount1 || count2 < recipe.requiredHerbCount2) {
            _effects.tryEmit(GameEffect.ShowToast("Thiếu nguyên liệu thảo dược!"))
            return
        }

        var remaining1 = recipe.requiredHerbCount1
        var remaining2 = recipe.requiredHerbCount2
        val updatedInventory = state.inventoryItems.mapNotNull { item ->
            if (item.name == recipe.requiredHerbName1 && remaining1 > 0) {
                val take = minOf(item.quantity, remaining1)
                remaining1 -= take
                val left = item.quantity - take
                if (left > 0) item.copy(quantity = left) else null
            } else if (item.name == recipe.requiredHerbName2 && remaining2 > 0) {
                val take = minOf(item.quantity, remaining2)
                remaining2 -= take
                val left = item.quantity - take
                if (left > 0) item.copy(quantity = left) else null
            } else {
                item
            }
        }.toMutableList()

        val isSuccess = random.nextFloat() <= recipe.successRate
        val log = if (isSuccess) {
            val pillItem = InventoryItemUi(
                id = "pill_crafted_${System.currentTimeMillis()}",
                name = recipe.resultPillName,
                category = ItemCategory.PILL,
                grade = recipe.resultPillGrade,
                description = "Linh đan do chính tay ngươi luyện chế, dược lực tinh thuần.",
                quantity = 1,
                iconAsset = "file:///android_asset/game/items/pill_qi.webp",
                effectType = ItemEffectType.RESTORE_STAMINA,
                effectValue = 50f
            )
            updatedInventory.add(pillItem)
            _effects.tryEmit(GameEffect.ShowToast("🎉 Luyện đan thành công! Thu được [${recipe.resultPillName}]."))
            "【Luyện Đan】Địa hỏa bùng lên, đan hương ngào ngạt! Ngươi đã luyện thành [${recipe.resultPillName}]."
        } else {
            _effects.tryEmit(GameEffect.ShowToast("💥 Hỏa hầu bất ổn, luyện đan thất bại (Nổ lò)!"))
            "【Luyện Đan】Hỏa hầu thất thố, đan dược hóa thành tro bụi."
        }

        _uiState.update { s ->
            s.copy(
                character = char.copy(currentStamina = char.currentStamina - recipe.costStamina),
                inventoryItems = updatedInventory.toImmutableList(),
                activeDialog = null,
                journeyLogs = (persistentListOf(log) + s.journeyLogs).take(30).toImmutableList()
            )
        }
    }

    private fun claimSectStipend() {
        val state = _uiState.value
        val char = state.character
        val currentTotalMonths = state.gameYear * 12 + state.gameMonth
        if (currentTotalMonths <= char.lastClaimedStipendMonth) {
            _effects.tryEmit(GameEffect.ShowToast("Ngươi đã lĩnh bổng lộc tháng này rồi!"))
            return
        }

        val stipendStones = char.sectRank.monthlyStipendStones
        val stipendContribution = char.sectRank.monthlyStipendContribution
        val updatedChar = char.copy(
            spiritStones = char.spiritStones + stipendStones,
            sectContribution = char.sectContribution + stipendContribution,
            lastClaimedStipendMonth = currentTotalMonths
        )

        val log = "【Tông Môn】Ngươi đã lĩnh bổng lộc tháng: +$stipendStones Linh Thạch, +$stipendContribution Điểm Cống Hiến."
        _effects.tryEmit(GameEffect.ShowToast("Đã lĩnh bổng lộc: +$stipendStones Linh Thạch, +$stipendContribution Cống Hiến!"))

        _uiState.update { s ->
            s.copy(
                character = updatedChar,
                activeDialog = null,
                journeyLogs = (persistentListOf(log) + s.journeyLogs).take(30).toImmutableList()
            )
        }
    }

    private fun promoteSectRank() {
        val state = _uiState.value
        val char = state.character
        val nextRank = when (char.sectRank) {
            SectRank.DISCIPLE_HANDYMAN -> SectRank.DISCIPLE_OUTER
            SectRank.DISCIPLE_OUTER -> SectRank.DISCIPLE_INNER
            SectRank.DISCIPLE_INNER -> SectRank.DISCIPLE_CORE
            SectRank.DISCIPLE_CORE -> SectRank.ELDER
            SectRank.ELDER -> SectRank.SECT_MASTER
            SectRank.SECT_MASTER -> null
        } ?: return

        val requiredContribution = when (nextRank) {
            SectRank.DISCIPLE_OUTER -> 100
            SectRank.DISCIPLE_INNER -> 300
            SectRank.DISCIPLE_CORE -> 800
            SectRank.ELDER -> 2000
            SectRank.SECT_MASTER -> 5000
            else -> 0
        }

        if (char.sectContribution < requiredContribution) {
            _effects.tryEmit(GameEffect.ShowToast("Chưa đủ điểm cống hiến (Cần $requiredContribution)!"))
            return
        }

        val updatedChar = char.copy(
            sectRank = nextRank,
            sectContribution = char.sectContribution - requiredContribution
        )

        val log = "【Tông Môn】Chúc mừng! Ngươi đã vượt qua khảo thí môn quy, thăng cấp thành [${nextRank.title}]."
        _effects.tryEmit(GameEffect.ShowToast("Thăng cấp thành công: [${nextRank.title}]!"))

        _uiState.update { s ->
            s.copy(
                character = updatedChar,
                activeDialog = null,
                journeyLogs = (persistentListOf(log) + s.journeyLogs).take(30).toImmutableList()
            )
        }
    }

    private fun meditateInSectArray() {
        val state = _uiState.value
        val char = state.character
        if (char.sectContribution < 15) {
            _effects.tryEmit(GameEffect.ShowToast("Không đủ điểm cống hiến môn phái (Cần 15 điểm)!"))
            return
        }

        val updatedChar = char.copy(
            sectContribution = char.sectContribution - 15,
            combatPower = char.combatPower + 500L,
            currentStamina = (char.currentStamina - 20f).coerceAtLeast(0f)
        )

        val log = "【Tụ Linh Trận】Đả tọa bế quan trong đại trận tụ linh sơn môn, linh khí quán đính (+500 Tu Vi)."
        _effects.tryEmit(GameEffect.ShowToast("Bế quan Tụ Linh Trận thành công (+500 Tu Vi)!"))

        _uiState.update { s ->
            s.copy(
                character = updatedChar,
                activeDialog = null,
                journeyLogs = (persistentListOf(log) + s.journeyLogs).take(30).toImmutableList()
            )
        }
    }

    private fun acceptBounty(bountyId: String) {
        val state = _uiState.value
        val bounty = getBountiesForCycle(state.gameYear, state.gameMonth).firstOrNull { it.id == bountyId } ?: return
        if (state.character.activeBounties.any { it.id == bountyId }) {
            _effects.tryEmit(GameEffect.ShowToast("Ngươi đã tiếp nhận ủy thác này rồi!"))
            return
        }

        val updatedBounties = (state.character.activeBounties + bounty).toImmutableList()
        val log = "【Bảng Treo Thưởng】Ngươi đã tiếp nhận ủy thác: [${bounty.title}]."
        _effects.tryEmit(GameEffect.ShowToast("Đã tiếp nhận ủy thác: [${bounty.title}]."))

        _uiState.update { s ->
            s.copy(
                character = s.character.copy(activeBounties = updatedBounties),
                activeDialog = null,
                journeyLogs = (persistentListOf(log) + s.journeyLogs).take(30).toImmutableList()
            )
        }
    }

    private fun claimBountyReward(bountyId: String) {
        val state = _uiState.value
        val bounty = state.character.activeBounties.firstOrNull { it.id == bountyId } ?: return

        val updatedBounties = state.character.activeBounties.filter { it.id != bountyId }.toImmutableList()
        val updatedChar = state.character.copy(
            spiritStones = state.character.spiritStones + bounty.rewardSpiritStones,
            activeBounties = updatedBounties
        )

        val log = "【Bảng Treo Thưởng】Hoàn thành ủy thác [${bounty.title}], nhận thưởng: +${bounty.rewardSpiritStones} Linh Thạch, +${bounty.rewardReputation} Danh Vọng."
        _effects.tryEmit(GameEffect.ShowToast("Trả thưởng thành công: +${bounty.rewardSpiritStones} Linh Thạch!"))

        _uiState.update { s ->
            s.copy(
                character = updatedChar,
                activeDialog = null,
                journeyLogs = (persistentListOf(log) + s.journeyLogs).take(30).toImmutableList()
            )
        }
    }

    private fun movePlayerInFacility(targetX: Float, targetY: Float, targetFacility: FacilityInstanceUi?) {
        _uiState.update { s ->
            s.copy(playerFacilityX = targetX, playerFacilityY = targetY)
        }
        if (targetFacility != null) {
            clickFacility(targetFacility)
        }
    }

    private fun interactNpcInFacility(npcId: String) {
        val npc = _uiState.value.npcsAtCurrentNode.firstOrNull { it.id == npcId } ?: return
        _uiState.update { it.copy(activeDialog = GameDialog.NpcInteractDialog(npc)) }
    }

    private fun talkWithNpc(npcId: String) {
        val npc = _uiState.value.npcsAtCurrentNode.firstOrNull { it.id == npcId } ?: return
        val dialogs = listOf(
            "Đạo hữu quả là long phượng trong loài người, cốt cách bất phàm!",
            "Gần đây thiên địa linh khí dao động, chắc hẳn Bát Hoang sắp có đại sự xảy ra.",
            "Tại hạ kính đạo hữu một chén, chúc đạo hữu sớm ngày đắc đạo trường sinh!"
        )
        val msg = dialogs[random.nextInt(dialogs.size)]
        val log = "【Đàm Đạo】Ngươi cùng [${npc.name}] đàm đạo: \"$msg\""
        _effects.tryEmit(GameEffect.ShowToast("[${npc.name}]: \"$msg\""))

        _uiState.update { s ->
            s.copy(
                activeDialog = null,
                journeyLogs = (persistentListOf(log) + s.journeyLogs).take(30).toImmutableList()
            )
        }
    }

    private fun executeFacilityAction(facilityId: String, actionId: String) {
        val state = _uiState.value
        val char = state.character
        val facility = state.facilitiesAtCurrentNode.firstOrNull { it.facilityId == facilityId }
        val action = facility?.availableActions?.firstOrNull { it.actionId == actionId }
        if (action == null) {
            _uiState.update { it.copy(activeDialog = null) }
            return
        }

        if (char.currentStamina < action.costStamina) {
            _effects.tryEmit(GameEffect.ShowToast("Không đủ thể lực để thực hiện hành động này!"))
            return
        }
        if (char.spiritStones < action.costSpiritStones) {
            _effects.tryEmit(GameEffect.ShowToast("Không đủ linh thạch (Cần ${action.costSpiritStones})!"))
            return
        }

        if (action.actionId == "act_buy_storage_bag") {
            buyStorageArtifactFromMarket(
                StorageArtifactUi(
                    id = "storage_bag_yellow",
                    name = "Túi Trữ Vật Sơ Cấp",
                    grade = ItemGrade.YELLOW,
                    capacityBonus = 5,
                    priceSpiritStones = 100L,
                    description = "Túi không gian kết từ tơ tằm Huyền Băng, mở rộng thêm 5 ô chứa đồ.",
                    iconAsset = "file:///android_asset/game/items/west_potion_mana_blue.webp"
                )
            )
            return
        }
        if (action.actionId == "act_buy_storage_can_khon") {
            buyStorageArtifactFromMarket(
                StorageArtifactUi(
                    id = "storage_bag_mystic",
                    name = "Túi Càn Khôn",
                    grade = ItemGrade.MYSTIC,
                    capacityBonus = 10,
                    priceSpiritStones = 300L,
                    description = "Bảo vật Không Gian Huyền Phẩm, mở rộng thêm 10 ô chứa đồ.",
                    iconAsset = "file:///android_asset/game/items/scifi_cell_plasma_core.webp"
                )
            )
            return
        }
        if (action.actionId == "act_buy_storage_ring") {
            buyStorageArtifactFromMarket(
                StorageArtifactUi(
                    id = "storage_ring_earth",
                    name = "Trữ Vật Giới Chỉ",
                    grade = ItemGrade.EARTH,
                    capacityBonus = 15,
                    priceSpiritStones = 800L,
                    description = "Nhẫn trữ vật nạp giới khắc phù văn hư không, mở rộng thêm 15 ô chứa đồ.",
                    iconAsset = "file:///android_asset/game/items/west_crystal_frost_elemental.webp"
                )
            )
            return
        }

        val newStamina = char.currentStamina - action.costStamina
        val newStones = char.spiritStones - action.costSpiritStones
        val newCombatPower = char.combatPower + action.gainCultivation

        val log = "【Công Trình】Tại [${facility.name}], ngươi đã thực hiện [${action.title}] thành công."
        _effects.tryEmit(GameEffect.ShowToast("Đã thực hiện: ${action.title}"))

        _uiState.update { s ->
            s.copy(
                activeDialog = null,
                character = char.copy(
                    currentStamina = newStamina,
                    spiritStones = newStones,
                    combatPower = newCombatPower
                ),
                journeyLogs = (persistentListOf(log) + s.journeyLogs).take(30).toImmutableList()
            )
        }
    }

    private fun selectUniversePopup(universe: UniverseType?) {
        _uiState.update { state ->
            state.copy(
                selectedUniverse = universe ?: state.selectedUniverse,
                activeUniversePopup = universe,
                activeDialog = if (universe != null) GameDialog.UniverseInfoPopup(universe) else null
            )
        }
    }

    private fun doubleClickUniverse(universe: UniverseType) {
        confirmUniverse(universe)
    }

    private fun createDefaultInventory(): ImmutableList<InventoryItemUi> {
        return persistentListOf(
            InventoryItemUi(
                id = "item_pill_qi_1",
                name = "Hồi Khí Đan",
                category = ItemCategory.PILL,
                grade = ItemGrade.YELLOW,
                description = "Đan Dược Nhị Phẩm • Tẩm bổ đan điền, lập tức hồi phục 30 điểm Khí Lực.",
                quantity = 3,
                iconAsset = "file:///android_asset/game/items/pill_qi.webp",
                effectType = ItemEffectType.RESTORE_STAMINA,
                effectValue = 30f,
                slotIndex = 0
            ),
            InventoryItemUi(
                id = "item_pill_foundation_1",
                name = "Trúc Cơ Đan",
                category = ItemCategory.PILL,
                grade = ItemGrade.MYSTIC,
                description = "Cực Phẩm Đan Dược • Tẩy tủy phạt mao, tăng 50 điểm Linh Khí và 50 Chiến Lực.",
                quantity = 1,
                iconAsset = "file:///android_asset/game/items/pill_foundation.webp",
                effectType = ItemEffectType.ADD_QI,
                effectValue = 50f,
                slotIndex = 1
            ),
            InventoryItemUi(
                id = "item_sword_green_1",
                name = "Thanh Phong Kiếm",
                category = ItemCategory.ARTIFACT,
                grade = ItemGrade.YELLOW,
                description = "Hạ Phẩm Pháp Bảo • Rèn từ huyền thiết cùng phong tinh thạch, vĩnh viễn tăng 45 Chiến Lực.",
                quantity = 1,
                iconAsset = "file:///android_asset/game/items/sword_1.webp",
                effectType = ItemEffectType.BOOST_COMBAT_POWER,
                effectValue = 45f,
                slotIndex = 2
            ),
            InventoryItemUi(
                id = "item_herb_blood_1",
                name = "Huyết Linh Thảo",
                category = ItemCategory.HERB,
                grade = ItemGrade.MORTAL,
                description = "Linh Dược Ba Trăm Năm • Hấp thu tinh hoa nhật nguyệt, tăng 5 năm Thọ Nguyên.",
                quantity = 5,
                iconAsset = "file:///android_asset/game/items/herb_1.webp",
                effectType = ItemEffectType.RESTORE_LIFESPAN,
                effectValue = 5f,
                slotIndex = 3
            )
        )
    }

    private fun clickInventoryItem(item: InventoryItemUi) {
        _uiState.update { it.copy(activeDialog = GameDialog.InventoryItemDetailPopup(item)) }
    }

    private fun useInventoryItem(item: InventoryItemUi) {
        val currentState = _uiState.value
        val existingItem = currentState.inventoryItems.firstOrNull { it.id == item.id } ?: return
        if (existingItem.quantity <= 0) return

        var char = currentState.character
        val logDesc: String

        when (existingItem.effectType) {
            ItemEffectType.RESTORE_STAMINA -> {
                val newStamina = (char.currentStamina + existingItem.effectValue).coerceAtMost(char.maxStamina)
                char = char.copy(currentStamina = newStamina)
                logDesc = "hồi phục ${existingItem.effectValue.toInt()} Khí Lực"
            }
            ItemEffectType.RESTORE_LIFESPAN -> {
                val newLifespan = char.currentLifespanYears + existingItem.effectValue.toInt()
                char = char.copy(currentLifespanYears = newLifespan)
                logDesc = "gia tăng ${existingItem.effectValue.toInt()} năm Thọ Nguyên"
            }
            ItemEffectType.ADD_QI -> {
                val newQi = (char.currentSpiritQi + existingItem.effectValue).coerceAtMost(char.maxSpiritQi)
                val newCombatPower = char.combatPower + (existingItem.effectValue * 1.5f).toLong()
                char = char.copy(currentSpiritQi = newQi, combatPower = newCombatPower)
                logDesc = "tăng ${existingItem.effectValue.toInt()} Linh Khí và ${(existingItem.effectValue * 1.5f).toInt()} Chiến Lực"
            }
            ItemEffectType.BOOST_COMBAT_POWER -> {
                val newCombatPower = char.combatPower + existingItem.effectValue.toLong()
                char = char.copy(combatPower = newCombatPower)
                logDesc = "vĩnh viễn gia tăng ${existingItem.effectValue.toInt()} Chiến Lực"
            }
            ItemEffectType.BOOST_BREAKTHROUGH -> {
                val newDaoHeart = (char.daoHeart + existingItem.effectValue.toInt()).coerceAtMost(100)
                char = char.copy(daoHeart = newDaoHeart)
                logDesc = "củng cố Đạo Tâm thêm ${existingItem.effectValue.toInt()} điểm"
            }
            ItemEffectType.EXPAND_STORAGE -> {
                val payload = existingItem.storageArtifactPayload
                if (payload != null) {
                    equipStorageArtifact(payload)
                    return
                }
                logDesc = "mở rộng không gian"
            }
            ItemEffectType.SPECIAL -> {
                logDesc = "kích hoạt linh lực đặc thù"
            }
        }

        // Cập nhật số lượng hoặc xóa khỏi túi đồ nếu hết
        val updatedInventory = if (existingItem.quantity > 1) {
            currentState.inventoryItems.map {
                if (it.id == existingItem.id) it.copy(quantity = it.quantity - 1) else it
            }.toImmutableList()
        } else {
            currentState.inventoryItems.filter { it.id != existingItem.id }.toImmutableList()
        }

        val log = "【Sử Dụng】Đạo hữu đã sử dụng [${existingItem.name}], $logDesc."
        _effects.tryEmit(GameEffect.ShowToast("Đã sử dụng ${existingItem.name}!"))

        _uiState.update { state ->
            state.copy(
                character = char,
                inventoryItems = updatedInventory,
                activeDialog = null,
                journeyLogs = (persistentListOf(log) + state.journeyLogs).take(30).toImmutableList()
            )
        }
    }

    private fun discardInventoryItem(item: InventoryItemUi) {
        val currentState = _uiState.value
        val existingItem = currentState.inventoryItems.firstOrNull { it.id == item.id } ?: return

        val updatedInventory = currentState.inventoryItems.filter { it.id != existingItem.id }.toImmutableList()
        val log = "【Vứt Bỏ】Đã ném [${existingItem.name}] (x${existingItem.quantity}) ra ngoài sơn lâm."
        _effects.tryEmit(GameEffect.ShowToast("Đã ném ${existingItem.name}."))

        _uiState.update { state ->
            state.copy(
                inventoryItems = updatedInventory,
                activeDialog = null,
                journeyLogs = (persistentListOf(log) + state.journeyLogs).take(30).toImmutableList()
            )
        }
    }

    private fun equipStorageArtifact(artifact: StorageArtifactUi) {
        val oldCapacity = _uiState.value.totalInventoryCapacity
        val newCapacity = _uiState.value.baseInventoryCapacity + artifact.capacityBonus
        val log = "【Trữ Vật Giới】Đã dung hợp [${artifact.name}], mở rộng thêm ${artifact.capacityBonus} ô! (Tổng dung lượng: $newCapacity ô)."
        _effects.tryEmit(GameEffect.ShowToast("Đã trang bị ${artifact.name} (+${artifact.capacityBonus} ô)!"))

        _uiState.update { state ->
            state.copy(
                equippedStorageArtifact = artifact,
                activeDialog = null,
                journeyLogs = (persistentListOf(log) + state.journeyLogs).take(30).toImmutableList()
            )
        }
    }

    private fun removeStorageArtifact() {
        val currentState = _uiState.value
        val artifact = currentState.equippedStorageArtifact
        if (artifact == null) {
            _effects.tryEmit(GameEffect.ShowToast("Hiện không trang bị bảo vật không gian nào!"))
            return
        }

        // Kiểm tra an toàn: nếu số vật phẩm hiện tại vượt quá sức chứa cơ bản 5 ô thì không cho gỡ
        if (currentState.inventoryItems.size > currentState.baseInventoryCapacity) {
            _effects.tryEmit(GameEffect.ShowToast("Túi đồ đang chứa ${currentState.inventoryItems.size} món (vượt quá 5 ô cơ bản). Hãy dùng hoặc vứt bớt trước khi gỡ!"))
            return
        }

        // Tự động dồn các ô về 0..4 an toàn nếu có món đang nằm ở slot >= 5
        val compactedInventory = currentState.inventoryItems
            .sortedBy { it.slotIndex }
            .mapIndexed { idx, item -> item.copy(slotIndex = idx) }
            .toImmutableList()

        val removedArtifactName = artifact.name
        val log = "【Trữ Vật Giới】Đã tháo [$removedArtifactName]. Sức chứa túi đồ trở về mặc định 5 ô."
        _effects.tryEmit(GameEffect.ShowToast("Đã tháo $removedArtifactName, dung lượng về 5 ô."))

        _uiState.update { state ->
            state.copy(
                equippedStorageArtifact = null,
                inventoryItems = compactedInventory,
                activeDialog = null,
                journeyLogs = (persistentListOf(log) + state.journeyLogs).take(30).toImmutableList()
            )
        }
    }

    private fun sortInventory() {
        val currentState = _uiState.value
        if (currentState.inventoryItems.isEmpty()) {
            _effects.tryEmit(GameEffect.ShowToast("Túi đồ trống không!"))
            return
        }

        fun gradeWeight(grade: ItemGrade): Int = when (grade) {
            ItemGrade.APEX -> 6
            ItemGrade.HEAVEN -> 5
            ItemGrade.EARTH -> 4
            ItemGrade.MYSTIC -> 3
            ItemGrade.YELLOW -> 2
            ItemGrade.MORTAL -> 1
        }

        fun categoryWeight(category: ItemCategory): Int = when (category) {
            ItemCategory.PILL -> 6
            ItemCategory.ARTIFACT -> 5
            ItemCategory.HERB -> 4
            ItemCategory.MANUAL -> 3
            ItemCategory.MATERIAL -> 2
            ItemCategory.STORAGE -> 1
        }

        val sortedItems = currentState.inventoryItems
            .sortedWith(
                compareByDescending<InventoryItemUi> { gradeWeight(it.grade) }
                    .thenByDescending { categoryWeight(it.category) }
                    .thenBy { it.name }
            )
            .mapIndexed { index, item ->
                item.copy(slotIndex = index)
            }
            .toImmutableList()

        val log = "【Túi Đồ】Đã sắp xếp lại vật phẩm trong nạp giới ngăn nắp theo phẩm cấp và chủng loại."
        _effects.tryEmit(GameEffect.ShowToast("Đã sắp xếp lại túi đồ ngăn nắp!"))

        _uiState.update { state ->
            state.copy(
                inventoryItems = sortedItems,
                journeyLogs = (persistentListOf(log) + state.journeyLogs).take(30).toImmutableList()
            )
        }
    }

    private fun moveInventoryItem(fromSlot: Int, toSlot: Int) {
        val currentState = _uiState.value
        val capacity = currentState.totalInventoryCapacity

        if (fromSlot !in 0 until capacity || toSlot !in 0 until capacity || fromSlot == toSlot) {
            return
        }

        val currentItems = currentState.inventoryItems
        val itemFrom = currentItems.firstOrNull { it.slotIndex == fromSlot } ?: return
        val itemTo = currentItems.firstOrNull { it.slotIndex == toSlot }

        val updatedItems = if (itemTo == null) {
            // Di chuyển sang ô trống
            currentItems.map {
                if (it.id == itemFrom.id) it.copy(slotIndex = toSlot) else it
            }.toImmutableList()
        } else {
            // Hoán đổi vị trí giữa 2 vật phẩm
            currentItems.map {
                when (it.id) {
                    itemFrom.id -> it.copy(slotIndex = toSlot)
                    itemTo.id -> it.copy(slotIndex = fromSlot)
                    else -> it
                }
            }.toImmutableList()
        }

        _uiState.update { state ->
            state.copy(inventoryItems = updatedItems)
        }
    }

    private fun buyStorageArtifactFromMarket(artifact: StorageArtifactUi) {
        val currentState = _uiState.value
        val char = currentState.character
        if (char.spiritStones < artifact.priceSpiritStones) {
            _effects.tryEmit(GameEffect.ShowToast("Không đủ linh thạch (Cần ${artifact.priceSpiritStones} Linh Thạch)!"))
            return
        }

        val newStones = char.spiritStones - artifact.priceSpiritStones
        val newCapacity = currentState.baseInventoryCapacity + artifact.capacityBonus
        val log = "【Phường Thị】Bỏ ra ${artifact.priceSpiritStones} Linh Thạch mua [${artifact.name}], mở rộng sức chứa lên $newCapacity ô!"
        _effects.tryEmit(GameEffect.ShowToast("Đã mua ${artifact.name} (+${artifact.capacityBonus} ô)!"))

        _uiState.update { state ->
            state.copy(
                character = char.copy(spiritStones = newStones),
                equippedStorageArtifact = artifact,
                activeDialog = null,
                journeyLogs = (persistentListOf(log) + state.journeyLogs).take(30).toImmutableList()
            )
        }
    }

    private fun openStorageManageDialog() {
        val currentArtifact = _uiState.value.equippedStorageArtifact
        if (currentArtifact != null) {
            _uiState.update { it.copy(activeDialog = GameDialog.StorageArtifactManagePopup(currentArtifact)) }
        } else {
            _effects.tryEmit(GameEffect.ShowToast("Chưa có trang bị trữ vật. Mua tại Phường Thị để mở rộng!"))
        }
    }

    private fun openAllocatePointsDialog() {
        val char = _uiState.value.character
        _uiState.update { it.copy(activeDialog = GameDialog.AllocatePointsDialog(char)) }
    }

    private fun openRespecPointsDialog() {
        val char = _uiState.value.character
        _uiState.update { it.copy(activeDialog = GameDialog.RespecPointsDialog(char)) }
    }

    private fun openCharmAppraisalDialog() {
        val char = _uiState.value.character
        _uiState.update { it.copy(activeDialog = GameDialog.CharmAppraisalDialog(char)) }
    }

    private fun openRenameDaoTitleDialog() {
        val char = _uiState.value.character
        _uiState.update { it.copy(activeDialog = GameDialog.RenameDaoTitleDialog(char.daoTitle)) }
    }

    private fun openFortuitousLogDialog() {
        val char = _uiState.value.character
        _uiState.update { it.copy(activeDialog = GameDialog.FortuitousLogDialog(char.encounterLogs)) }
    }

    private fun openAttributeDetailDialog() {
        val char = _uiState.value.character
        _uiState.update { it.copy(activeDialog = GameDialog.AttributeDetailDialog(char)) }
    }

    fun isAttributeUnlocked(attr: AllocatableAttribute, char: CharacterUi): Pair<Boolean, String?> {
        if (attr.isDefaultUnlocked) {
            return true to null
        }
        val kungfu = char.kungfuList.firstOrNull { it.isEquipped && it.supportedAttributes.contains(attr) }
        return if (kungfu != null) {
            true to kungfu.name
        } else {
            false to null
        }
    }

    private fun confirmAllocatePoints(intent: GameIntent.ConfirmAllocatePoints) {
        val currentState = _uiState.value
        val char = currentState.character
        val totalPoints = intent.hpDelta + intent.mpDelta + intent.mindDelta + intent.attackDelta + intent.defenseDelta + intent.rootBoneDelta + intent.comprehensionDelta

        if (totalPoints <= 0) {
            _effects.tryEmit(GameEffect.ShowToast("Chưa phân bổ điểm nào!"))
            return
        }

        if (totalPoints > char.freeAttributePoints) {
            _effects.tryEmit(GameEffect.ShowToast("Không đủ điểm tiềm năng tự do (Hiện có: ${char.freeAttributePoints})!"))
            return
        }

        // Kiểm tra Gating từng thuộc tính theo công pháp hỗ trợ
        if (intent.hpDelta > 0 && !isAttributeUnlocked(AllocatableAttribute.HEALTH_HP, char).first) {
            _effects.tryEmit(GameEffect.ShowToast("Cần lĩnh ngộ Công Pháp Luyện Thể/Hộ Thân để cộng Sinh Mệnh!"))
            return
        }
        if (intent.mindDelta > 0 && !isAttributeUnlocked(AllocatableAttribute.CONSCIOUSNESS, char).first) {
            _effects.tryEmit(GameEffect.ShowToast("Cần lĩnh ngộ Công Pháp Luyện Thần để cộng Niệm Lực!"))
            return
        }
        if (intent.rootBoneDelta > 0 && !isAttributeUnlocked(AllocatableAttribute.ROOT_BONE, char).first) {
            _effects.tryEmit(GameEffect.ShowToast("Cần lĩnh ngộ Công Pháp Tẩy Tủy Hoán Cốt để cộng Căn Cốt!"))
            return
        }
        if (intent.comprehensionDelta > 0 && !isAttributeUnlocked(AllocatableAttribute.COMPREHENSION, char).first) {
            _effects.tryEmit(GameEffect.ShowToast("Cần lĩnh ngộ Công Pháp Khai Trí Ngộ Đạo để cộng Ngộ Tính!"))
            return
        }

        val newFree = char.freeAttributePoints - totalPoints
        val newAllocHp = char.allocatedHpPoints + intent.hpDelta
        val newAllocMp = char.allocatedMpPoints + intent.mpDelta
        val newAllocMind = char.allocatedMindPoints + intent.mindDelta
        val newAllocAtk = char.allocatedAttackPoints + intent.attackDelta
        val newAllocDef = char.allocatedDefensePoints + intent.defenseDelta
        val newAllocRoot = char.allocatedRootBonePoints + intent.rootBoneDelta
        val newAllocComp = char.allocatedComprehensionPoints + intent.comprehensionDelta

        val newMaxHp = char.maxHp + (intent.hpDelta * 50L)
        val newHp = char.hp + (intent.hpDelta * 50L)
        val newMaxQi = char.maxSpiritQi + (intent.mpDelta * 20f)
        val newQi = char.currentSpiritQi + (intent.mpDelta * 20f)
        val newMaxMind = char.maxConsciousness + (intent.mindDelta * 10)
        val newMind = char.consciousness + (intent.mindDelta * 10)
        val newAtk = char.attack + (intent.attackDelta * 5L)
        val newDef = char.defense + (intent.defenseDelta * 4L)
        val newRoot = char.rootBone + intent.rootBoneDelta
        val newComp = char.comprehension + intent.comprehensionDelta

        val cpGain = (intent.attackDelta * 8L) + (intent.defenseDelta * 6L) + (intent.hpDelta * 2L) + (intent.mpDelta * 2L) + (intent.rootBoneDelta * 10L) + (intent.comprehensionDelta * 10L)
        val newCp = char.combatPower + cpGain

        val log = "【Phân Phối Tiềm Năng】Tiêu hao $totalPoints điểm tiềm năng để đả thông kinh mạch, chiến lực tăng +$cpGain!"

        _effects.tryEmit(GameEffect.ShowToast("Phân phối thành công $totalPoints điểm tiềm năng!"))
        _uiState.update { state ->
            state.copy(
                character = char.copy(
                    freeAttributePoints = newFree,
                    allocatedHpPoints = newAllocHp,
                    allocatedMpPoints = newAllocMp,
                    allocatedMindPoints = newAllocMind,
                    allocatedAttackPoints = newAllocAtk,
                    allocatedDefensePoints = newAllocDef,
                    allocatedRootBonePoints = newAllocRoot,
                    allocatedComprehensionPoints = newAllocComp,
                    hp = newHp,
                    maxHp = newMaxHp,
                    currentSpiritQi = newQi,
                    maxSpiritQi = newMaxQi,
                    consciousness = newMind,
                    maxConsciousness = newMaxMind,
                    attack = newAtk,
                    defense = newDef,
                    rootBone = newRoot,
                    comprehension = newComp,
                    combatPower = newCp,
                ),
                activeDialog = null,
                journeyLogs = (persistentListOf(log) + state.journeyLogs).take(30).toImmutableList()
            )
        }
    }

    private fun executeRespecPoints() {
        val currentState = _uiState.value
        val char = currentState.character
        val totalRefund = char.allocatedHpPoints + char.allocatedMpPoints + char.allocatedMindPoints + char.allocatedAttackPoints + char.allocatedDefensePoints + char.allocatedRootBonePoints + char.allocatedComprehensionPoints

        if (totalRefund <= 0) {
            _effects.tryEmit(GameEffect.ShowToast("Chưa từng phân phối điểm tiềm năng, không cần tẩy tủy!"))
            return
        }

        if (char.spiritStones < 100L) {
            _effects.tryEmit(GameEffect.ShowToast("Không đủ linh thạch tẩy tủy (Cần 100 Linh Thạch)!"))
            return
        }

        val newStones = char.spiritStones - 100L
        val newFree = char.freeAttributePoints + totalRefund

        // Khôi phục chỉ số về gốc + điểm tích lũy kỳ ngộ (bảo toàn 100% cơ duyên)
        val newMaxHp = (char.maxHp - char.allocatedHpPoints * 50L).coerceAtLeast(1000L)
        val newHp = newMaxHp
        val newMaxQi = (char.maxSpiritQi - char.allocatedMpPoints * 20f).coerceAtLeast(100f)
        val newQi = newMaxQi
        val newMaxMind = (char.maxConsciousness - char.allocatedMindPoints * 10).coerceAtLeast(100)
        val newMind = newMaxMind
        val newAtk = (char.attack - char.allocatedAttackPoints * 5L).coerceAtLeast(150L)
        val newDef = (char.defense - char.allocatedDefensePoints * 4L).coerceAtLeast(100L)
        val newRoot = char.baseRootBone + char.encounterRootBoneBonus
        val newComp = char.baseComprehension + char.encounterComprehensionBonus

        val cpLost = (char.allocatedAttackPoints * 8L) + (char.allocatedDefensePoints * 6L) + (char.allocatedHpPoints * 2L) + (char.allocatedMpPoints * 2L) + (char.allocatedRootBonePoints * 10L) + (char.allocatedComprehensionPoints * 10L)
        val newCp = (char.combatPower - cpLost).coerceAtLeast(500L)

        val log = "【Tẩy Tủy Hoán Cốt】Tẩy sạch tạp chất kinh mạch, thu hồi $totalRefund điểm tiềm năng về trạng thái tự do. Bảo toàn 100% căn cốt và cơ duyên!"

        _effects.tryEmit(GameEffect.ShowToast("Tẩy tủy thành công! Thu hồi $totalRefund điểm tự do."))
        _uiState.update { state ->
            state.copy(
                character = char.copy(
                    spiritStones = newStones,
                    freeAttributePoints = newFree,
                    allocatedHpPoints = 0,
                    allocatedMpPoints = 0,
                    allocatedMindPoints = 0,
                    allocatedAttackPoints = 0,
                    allocatedDefensePoints = 0,
                    allocatedRootBonePoints = 0,
                    allocatedComprehensionPoints = 0,
                    hp = newHp,
                    maxHp = newMaxHp,
                    currentSpiritQi = newQi,
                    maxSpiritQi = newMaxQi,
                    consciousness = newMind,
                    maxConsciousness = newMaxMind,
                    attack = newAtk,
                    defense = newDef,
                    rootBone = newRoot,
                    comprehension = newComp,
                    combatPower = newCp,
                ),
                activeDialog = null,
                journeyLogs = (persistentListOf(log) + state.journeyLogs).take(30).toImmutableList()
            )
        }
    }

    private fun confirmRenameDaoTitle(newTitle: String) {
        val trimmed = newTitle.trim()
        if (trimmed.isBlank()) {
            _effects.tryEmit(GameEffect.ShowToast("Đạo hiệu không được để trống!"))
            return
        }

        val log = "【Thụ Phong Đạo Hiệu】Đạo hữu cải danh đạo hiệu thành [$trimmed]."
        _effects.tryEmit(GameEffect.ShowToast("Thụ phong Đạo Hiệu thành công!"))
        _uiState.update { state ->
            state.copy(
                character = state.character.copy(daoTitle = trimmed),
                activeDialog = null,
                journeyLogs = (persistentListOf(log) + state.journeyLogs).take(30).toImmutableList()
            )
        }
    }

    private fun consumeFortuitousEncounterItem(itemId: String) {
        val currentState = _uiState.value
        val char = currentState.character
        val log: String

        val updatedChar = when (itemId) {
            "bodhi_fruit" -> {
                val newBonus = char.encounterComprehensionBonus + 3
                log = "【Kỳ Ngộ Cơ Duyên】Nuốt trọn Bồ Đề Quả ngàn năm! Linh đài thông tuệ, tăng vĩnh viễn +3 Ngộ Tính!"
                char.copy(
                    encounterComprehensionBonus = newBonus,
                    comprehension = char.comprehension + 3,
                    encounterLogs = (persistentListOf(log) + char.encounterLogs).toImmutableList()
                )
            }
            "ancient_stalactite" -> {
                val newBonus = char.encounterRootBoneBonus + 3
                log = "【Kỳ Ngộ Cơ Duyên】Uống Vạn Niên Thạch Nhũ! Cường hóa gân cốt, tăng vĩnh viễn +3 Căn Cốt!"
                char.copy(
                    encounterRootBoneBonus = newBonus,
                    rootBone = char.rootBone + 3,
                    encounterLogs = (persistentListOf(log) + char.encounterLogs).toImmutableList()
                )
            }
            "wisdom_pill" -> {
                val newBonus = char.encounterComprehensionBonus + 2
                log = "【Kỳ Ngộ Cơ Duyên】Uống Khai Trí Tiên Đan! Khai mở linh trí, tăng vĩnh viễn +2 Ngộ Tính!"
                char.copy(
                    encounterComprehensionBonus = newBonus,
                    comprehension = char.comprehension + 2,
                    encounterLogs = (persistentListOf(log) + char.encounterLogs).toImmutableList()
                )
            }
            else -> {
                val newBonus = char.encounterFortuneBonus + 1
                log = "【Kỳ Ngộ Cơ Duyên】Duyên ngộ kỳ nhân dị sĩ, tăng +1 Khí Vận!"
                char.copy(
                    encounterFortuneBonus = newBonus,
                    fortune = char.fortune + 1,
                    encounterLogs = (persistentListOf(log) + char.encounterLogs).toImmutableList()
                )
            }
        }

        _effects.tryEmit(GameEffect.ShowToast(log))
        _uiState.update { state ->
            state.copy(
                character = updatedChar,
                activeDialog = null,
                journeyLogs = (persistentListOf(log) + state.journeyLogs).take(30).toImmutableList()
            )
        }
    }

    private fun openPortraitShowcase(character: CharacterUi? = null) {
        val targetChar = character ?: _uiState.value.character
        _uiState.update {
            it.copy(
                activeDialog = GameDialog.CharacterPortraitShowcase(
                    character = targetChar,
                    isHeresyMode = false
                )
            )
        }
    }

    private fun togglePortraitAuraStyle() {
        _uiState.update { state ->
            val currentDialog = state.activeDialog
            if (currentDialog is GameDialog.CharacterPortraitShowcase) {
                state.copy(
                    activeDialog = currentDialog.copy(isHeresyMode = !currentDialog.isHeresyMode)
                )
            } else {
                state
            }
        }
    }

    private fun GameEntityDomain.toUi(): NpcUi {
        val gender = if (name.hashCode() % 2 == 0) 1 else 2
        val avatarIdx = kotlin.math.abs(entityId.hashCode()) % 8 + 1
        return NpcUi(
            id = entityId,
            name = name,
            avatarUrl = io.legado.app.ui.game.asset.GameAssetManager.getAvatarUrl(gender, avatarIdx),
            tier = powerTier,
            powerTierTitle = powerTier.title,
            archetypeTitle = aiArchetype.displayName,
            combatPower = combatPower,
            hp = stats.hp,
            maxHp = stats.maxHp,
            age = currentAge,
            maxLifespan = lifespanMax,
            currentNodeId = currentNodeId,
        )
    }

    // ==========================================
    // CÁC HÀM XỬ LÝ NGHIỆP VỤ P111: THẾ TỤC, DỊCH VỤ & TỨ ĐẠI BÁCH NGHỆ
    // ==========================================
    private fun usePleasureService(companionId: String, serviceType: PleasureServiceType) {
        val state = _uiState.value
        val char = state.character
        val seed = (state.currentNodeId.hashCode().toLong() and 0xFFFFFFFFL) + state.gameMonth
        val companions = FacilityEncountersEngine.generateCompanionsForTown(seed, "Tiên Thành")
        val companion = companions.firstOrNull { it.id == companionId } ?: return

        val price = when (serviceType) {
            PleasureServiceType.LISTEN_MUSIC -> companion.musicPrice
            PleasureServiceType.DUAL_CULTIVATION -> companion.dualCultivationPrice
            PleasureServiceType.HEAR_SECRETS -> companion.secretPrice
        }

        if (char.spiritStones < price) {
            _effects.tryEmit(GameEffect.ShowToast("Không đủ linh thạch! Cần $price Linh thạch."))
            return
        }

        val result = FacilityEncountersEngine.resolvePleasureService(companion, serviceType, char.fortune)
        val nextStones = (char.spiritStones - price).coerceAtLeast(0L)
        val nextExp = char.cultivationProgressExp + result.gainedExp

        _uiState.update { s ->
            s.copy(
                character = s.character.copy(
                    spiritStones = nextStones,
                    cultivationProgressExp = nextExp
                ),
                activeDialog = GameDialog.InteractionResultDialog(result)
            )
        }
        _effects.tryEmit(GameEffect.ShowToast(result.title))
    }

    private fun playDice(betType: DiceBetType, wagerAmount: Long) {
        val state = _uiState.value
        val char = state.character
        if (char.spiritStones < wagerAmount) {
            _effects.tryEmit(GameEffect.ShowToast("Không đủ linh thạch để đặt cược!"))
            return
        }

        val dice = FacilityEncountersEngine.rollDice()
        val result = FacilityEncountersEngine.resolveDiceBet(betType, wagerAmount, dice)

        val nextStones = if (result.isSuccess) {
            char.spiritStones - wagerAmount + result.gainedSpiritStones
        } else {
            char.spiritStones - wagerAmount
        }

        _uiState.update { s ->
            s.copy(
                character = s.character.copy(
                    spiritStones = nextStones,
                    cultivationProgressExp = s.character.cultivationProgressExp + result.gainedExp
                ),
                activeDialog = GameDialog.InteractionResultDialog(result)
            )
        }
    }

    private fun cutStone(oreId: String) {
        val state = _uiState.value
        val char = state.character
        val seed = (state.currentNodeId.hashCode().toLong() and 0xFFFFFFFFL) + state.gameMonth
        val ores = FacilityEncountersEngine.generateStoneOresForTown(seed)
        val ore = ores.firstOrNull { it.id == oreId } ?: return

        if (char.spiritStones < ore.priceSpiritStones) {
            _effects.tryEmit(GameEffect.ShowToast("Không đủ linh thạch để mua phôi đá này!"))
            return
        }

        val result = FacilityEncountersEngine.resolveStoneCut(ore, char.fortune)
        val nextStones = char.spiritStones - ore.priceSpiritStones + result.gainedSpiritStones

        _uiState.update { s ->
            s.copy(
                character = s.character.copy(
                    spiritStones = nextStones,
                    cultivationProgressExp = s.character.cultivationProgressExp + result.gainedExp
                ),
                activeDialog = GameDialog.InteractionResultDialog(result)
            )
        }
    }

    private fun rentCave(tier: CaveDwellingTier, months: Int) {
        val state = _uiState.value
        val char = state.character
        val totalCost = tier.monthlyPrice * months
        if (char.spiritStones < totalCost) {
            _effects.tryEmit(GameEffect.ShowToast("Không đủ linh thạch thuê động phủ! Cần $totalCost Linh thạch."))
            return
        }

        val rented = RentedCaveUi(
            tier = tier,
            remainingMonths = months,
            isRented = true,
            plantedHerbsCount = tier.herbPlotsCount
        )

        _uiState.update { s ->
            s.copy(
                character = s.character.copy(
                    spiritStones = s.character.spiritStones - totalCost,
                    rentedCave = rented
                ),
                activeDialog = null
            )
        }
        _effects.tryEmit(GameEffect.ShowToast("Thuê thành công ${tier.title} trong $months tháng!"))
    }

    private fun meditateInCave(months: Int) {
        val state = _uiState.value
        val char = state.character
        val cave = char.rentedCave ?: return
        if (!cave.isRented || cave.remainingMonths <= 0) {
            _effects.tryEmit(GameEffect.ShowToast("Động phủ đã hết hạn thuê, hãy gia hạn trước!"))
            return
        }

        val actualMonths = kotlin.math.min(months, cave.remainingMonths)
        val result = FacilityEncountersEngine.resolveCaveMeditation(cave.tier, actualMonths, char.fortune)
        val nextRemaining = cave.remainingMonths - actualMonths

        var nextMonth = state.gameMonth + actualMonths
        var nextYear = state.gameYear
        while (nextMonth > 12) {
            nextMonth -= 12
            nextYear += 1
        }

        _uiState.update { s ->
            s.copy(
                gameYear = nextYear,
                gameMonth = nextMonth,
                character = s.character.copy(
                    cultivationProgressExp = s.character.cultivationProgressExp + result.gainedExp,
                    rentedCave = cave.copy(
                        remainingMonths = nextRemaining,
                        isRented = nextRemaining > 0
                    )
                ),
                activeDialog = GameDialog.InteractionResultDialog(result)
            )
        }
    }

    private fun harvestCaveHerb() {
        val state = _uiState.value
        val char = state.character
        val cave = char.rentedCave ?: return
        if (cave.plantedHerbsCount <= 0) {
            _effects.tryEmit(GameEffect.ShowToast("Không có thảo dược chín để thu hoạch!"))
            return
        }

        val count = cave.plantedHerbsCount
        _uiState.update { s ->
            s.copy(
                character = s.character.copy(
                    rentedCave = cave.copy(plantedHerbsCount = 0)
                )
            )
        }
        _effects.tryEmit(GameEffect.ShowToast("Đã thu hoạch $count x Ngân Linh Thảo thượng phẩm!"))
    }

    private fun craftEquipment(recipeId: String) {
        val state = _uiState.value
        val char = state.character
        val recipes = FacilityEncountersEngine.generateForgingRecipes()
        val recipe = recipes.firstOrNull { it.id == recipeId } ?: return

        if (char.spiritStones < recipe.costSpiritStones) {
            _effects.tryEmit(GameEffect.ShowToast("Không đủ linh thạch đúc pháp bảo! Cần ${recipe.costSpiritStones} Linh thạch."))
            return
        }

        val result = FacilityEncountersEngine.resolveForging(recipe, char.fortune)
        val nextStones = char.spiritStones - recipe.costSpiritStones + result.gainedSpiritStones

        _uiState.update { s ->
            s.copy(
                character = s.character.copy(
                    spiritStones = nextStones,
                    cultivationProgressExp = s.character.cultivationProgressExp + result.gainedExp
                ),
                activeDialog = GameDialog.InteractionResultDialog(result)
            )
        }
    }

    private fun craftTalisman(recipeId: String) {
        val state = _uiState.value
        val char = state.character
        val recipes = FacilityEncountersEngine.generateTalismanRecipes()
        val recipe = recipes.firstOrNull { it.id == recipeId } ?: return

        if (char.spiritStones < recipe.costSpiritStones) {
            _effects.tryEmit(GameEffect.ShowToast("Không đủ linh thạch chế phù! Cần ${recipe.costSpiritStones} Linh thạch."))
            return
        }

        val result = FacilityEncountersEngine.resolveTalisman(recipe, char.fortune)
        val nextStones = char.spiritStones - recipe.costSpiritStones

        _uiState.update { s ->
            s.copy(
                character = s.character.copy(
                    spiritStones = nextStones,
                    cultivationProgressExp = s.character.cultivationProgressExp + result.gainedExp
                ),
                activeDialog = GameDialog.InteractionResultDialog(result)
            )
        }
    }

    private fun craftArrayPlate(formationId: String) {
        val state = _uiState.value
        val char = state.character
        val formations = FacilityEncountersEngine.generateArrayFormations()
        val formation = formations.firstOrNull { it.id == formationId } ?: return

        if (char.spiritStones < formation.costSpiritStones) {
            _effects.tryEmit(GameEffect.ShowToast("Không đủ linh thạch khắc trận! Cần ${formation.costSpiritStones} Linh thạch."))
            return
        }

        val result = FacilityEncountersEngine.resolveArrayCrafting(formation, char.fortune)
        val nextStones = char.spiritStones - formation.costSpiritStones + result.gainedSpiritStones

        _uiState.update { s ->
            s.copy(
                character = s.character.copy(
                    spiritStones = nextStones,
                    cultivationProgressExp = s.character.cultivationProgressExp + result.gainedExp
                ),
                activeDialog = GameDialog.InteractionResultDialog(result)
            )
        }
    }

    private fun chooseFacilityEncounterOption(eventId: String, choiceIndex: Int) {
        _uiState.update { it.copy(activeDialog = null) }
        _effects.tryEmit(GameEffect.ShowToast("Đã xử lý cơ duyên kiến trúc!"))
    }

    private fun careForSectHerbs() {
        val state = _uiState.value
        val newContrib = state.character.sectContribution + 15
        val newHerbSkill = state.character.herbalismSkill + 1
        _effects.tryEmit(GameEffect.ShowToast("Chăm sóc linh điền hoàn tất! (+15 Cống Hiến, Thảo Dược Kỹ +1)"))
        _uiState.update { s ->
            s.copy(
                character = s.character.copy(
                    sectContribution = newContrib,
                    herbalismSkill = newHerbSkill
                )
            )
        }
    }

    private fun claimMonthlyHerbs() {
        val state = _uiState.value
        val herbItem = InventoryItemUi(
            id = "item_herb_" + System.currentTimeMillis(),
            name = "Tam Phẩm Tử Linh Chi",
            category = ItemCategory.HERB,
            grade = ItemGrade.MYSTIC,
            description = "Linh dược bổng lộc môn phái, tẩm bổ khí huyết và chân nguyên.",
            quantity = 3,
            iconAsset = "game/items/item_herb_lingzhi.webp",
            effectType = ItemEffectType.RESTORE_STAMINA,
            effectValue = 50f
        )
        val newInv = (state.inventoryItems + herbItem).toImmutableList()
        _effects.tryEmit(GameEffect.ShowToast("Lĩnh nhận thành công 3 cây Tam Phẩm Tử Linh Chi!"))
        _uiState.update { s ->
            s.copy(inventoryItems = newInv)
        }
    }

    private fun learnSectScripture(scriptureId: String, costContribution: Int) {
        val state = _uiState.value
        if (state.character.sectContribution < costContribution) {
            _effects.tryEmit(GameEffect.ShowToast("Cống hiến tông môn không đủ! Cần " + costContribution + " điểm."))
            return
        }
        val scripName = when (scriptureId) {
            "kf_basic_qi" -> "Thanh Hư Khí Quyết"
            "kf_cloud_sword" -> "Thanh Vân Kiếm Khí"
            "kf_iron_bell" -> "Hộ Thể Kim Chung Tráo"
            "kf_nine_thunder" -> "Cửu Tiêu Lôi Đình Quyết"
            else -> scriptureId.replace("_", " ")
        }
        val newKungfu = CultivatedKungfuUi(
            id = scriptureId,
            name = scripName,
            grade = if (scriptureId == "kf_nine_thunder") ItemGrade.EARTH else ItemGrade.MYSTIC,
            typeName = "Môn Phái Bí Điển",
            description = "Bí kíp trấn phái lĩnh ngộ từ Tàng Kinh Các."
        )
        val newContrib = state.character.sectContribution - costContribution
        val newKungfuList = (state.character.kungfuList + newKungfu).toImmutableList()
        _effects.tryEmit(GameEffect.ShowToast("Lĩnh ngộ thành công bí kíp [" + scripName + "]!"))
        _uiState.update { s ->
            s.copy(
                character = s.character.copy(
                    sectContribution = newContrib,
                    kungfuList = newKungfuList
                )
            )
        }
    }

    private fun cultivateInSectArray(costContribution: Int) {
        val state = _uiState.value
        if (state.character.sectContribution < costContribution) {
            _effects.tryEmit(GameEffect.ShowToast("Cống hiến tông môn không đủ! Cần " + costContribution + " điểm."))
            return
        }
        val expGain = if (costContribution >= 100) 2500L else 500L
        val demonClear = if (costContribution >= 100) 30f else 10f
        val newContrib = state.character.sectContribution - costContribution
        val newExp = state.character.cultivationProgressExp + expGain
        val newDemon = (state.character.innerDemon - demonClear).coerceAtLeast(0f)
        _effects.tryEmit(GameEffect.ShowToast("Bế quan trong Tụ Linh Trận hoàn tất! (+" + expGain + " Tu Vi, -" + demonClear.toInt() + " Tâm Ma)"))
        _uiState.update { s ->
            s.copy(
                character = s.character.copy(
                    sectContribution = newContrib,
                    cultivationProgressExp = newExp,
                    innerDemon = newDemon
                )
            )
        }
    }

    private fun initSavePersistence() {
        val gateway = gameSaveGateway ?: return
        viewModelScope.launch {
            gateway.observeSlots().collect { slots ->
                _uiState.update { it.copy(saveSlots = slots.toImmutableList()) }
            }
        }
        viewModelScope.launch {
            runCatching {
                gateway.loadSlot(GameSaveSlotEntity.AUTO_SLOT_ID)
            }.getOrNull()?.let { saved ->
                applySnapshotPayload(saved.payloadJson)
            }
            autoSaveArmed = true
        }
        viewModelScope.launch {
            _uiState
                .map { state ->
                    listOf(
                        state.gameYear,
                        state.gameMonth,
                        state.currentNodeId,
                        state.character.combatPower,
                        state.character.spiritStones,
                        state.inventoryItems.size,
                        state.journeyLogs.size,
                        state.screenMode.name,
                    )
                }
                .distinctUntilChanged()
                .debounce(1_500L)
                .collect {
                    if (autoSaveArmed) {
                        persistToSlot(
                            slotId = GameSaveSlotEntity.AUTO_SLOT_ID,
                            label = "Lưu tự động",
                            isAutoSave = true,
                        )
                    }
                }
        }
    }

    private fun buildCurrentSnapshot(): GameWorldSaveSnapshot {
        val state = _uiState.value
        val gson = GameSaveSnapshotCodec.gson
        return GameWorldSaveSnapshot(
            schemaVersion = GameSaveSlotEntity.CURRENT_SAVE_SCHEMA_VERSION,
            savedAt = System.currentTimeMillis(),
            currentSeed = currentSeed,
            selectedUniverseName = state.selectedUniverse.name,
            screenModeName = state.screenMode.name,
            currentNodeId = state.currentNodeId,
            selectedNodeId = state.selectedNodeId,
            gameYear = state.gameYear,
            gameMonth = state.gameMonth,
            epochName = state.epoch.name,
            epochTitle = state.epochTitle,
            epochDescription = state.epochDescription,
            isFirstReincarnation = state.isFirstReincarnation,
            samsaraKarmaPoints = state.samsaraKarmaPoints,
            baseInventoryCapacity = state.baseInventoryCapacity,
            nodesExploredCount = nodesExploredCount,
            battlesWonCount = battlesWonCount,
            breakthroughsAchievedCount = breakthroughsAchievedCount,
            accumulatedSpiritStones = accumulatedSpiritStones,
            visitedNodeIds = visitedNodeIds.toList(),
            revealedNodeIds = revealedNodeIds.toList(),
            selectedDaoFruitIds = state.selectedDaoFruitIds.toList(),
            journeyLogs = state.journeyLogs.toList(),
            playerProfileJson = playerProfile?.let(gson::toJson),
            worldNpcEntitiesJson = gson.toJson(worldNpcEntities),
            characterUiJson = gson.toJson(state.character),
            inventoryItemsJson = gson.toJson(state.inventoryItems.toList()),
            equippedStorageArtifactJson = state.equippedStorageArtifact?.let(gson::toJson),
        )
    }

    private suspend fun persistToSlot(slotId: String, label: String, isAutoSave: Boolean): Boolean {
        val gateway = gameSaveGateway ?: return false
        return runCatching {
            val state = _uiState.value
            val snapshot = buildCurrentSnapshot()
            val payloadJson = withContext(Dispatchers.Default) {
                GameSaveSnapshotCodec.encode(snapshot)
            }
            val meta = GameSaveSlotMeta(
                slotId = slotId,
                label = label,
                isAutoSave = isAutoSave,
                universeId = state.selectedUniverse.name,
                characterName = state.character.name,
                realmTitle = state.character.realm.realmName,
                gameYear = state.gameYear,
                gameMonth = state.gameMonth,
                reincarnationCount = if (state.isFirstReincarnation) 1 else 2,
                worldSeed = currentSeed,
                updatedAt = snapshot.savedAt,
                schemaVersion = GameSaveSlotEntity.CURRENT_SAVE_SCHEMA_VERSION,
            )
            gateway.saveSlot(meta, payloadJson)
            true
        }.getOrDefault(false)
    }

    private fun applySnapshotPayload(payloadJson: String): Boolean {
        return runCatching {
            val gson = GameSaveSnapshotCodec.gson
            val snapshot = GameSaveSnapshotCodec.decode(payloadJson)
            currentSeed = snapshot.currentSeed
            worldGeography = OrganicTerrainEngine.createDefaultEasternGeography(currentSeed)
            rawMapNodes = EastMapGenerator.generateEastWorldMap(currentSeed, worldGeography)
            rawMapNodesMap = rawMapNodes.associateBy { it.id }

            val npcListType = object : TypeToken<List<GameEntityDomain>>() {}.type
            worldNpcEntities = gson.fromJson<List<GameEntityDomain>>(snapshot.worldNpcEntitiesJson, npcListType)
                .orEmpty()
            playerProfile = snapshot.playerProfileJson?.let {
                gson.fromJson(it, GeneratedPlayerProfile::class.java)
            }

            visitedNodeIds.clear()
            visitedNodeIds.addAll(snapshot.visitedNodeIds)
            revealedNodeIds.clear()
            revealedNodeIds.addAll(snapshot.revealedNodeIds)
            nodesExploredCount = snapshot.nodesExploredCount
            battlesWonCount = snapshot.battlesWonCount
            breakthroughsAchievedCount = snapshot.breakthroughsAchievedCount
            accumulatedSpiritStones = snapshot.accumulatedSpiritStones

            val charUi = gson.fromJson(snapshot.characterUiJson, CharacterUi::class.java)
                ?: _uiState.value.character
            val inventoryType = object : TypeToken<List<InventoryItemUi>>() {}.type
            val inventory = gson.fromJson<List<InventoryItemUi>>(snapshot.inventoryItemsJson, inventoryType)
                .orEmpty()
                .toImmutableList()
            val storageArtifact = snapshot.equippedStorageArtifactJson?.let {
                gson.fromJson(it, StorageArtifactUi::class.java)
            }
            val universe = UniverseType.entries.firstOrNull { it.name == snapshot.selectedUniverseName }
                ?: UniverseType.EASTERN_ANCIENT
            val screenMode = GameScreenMode.entries.firstOrNull { it.name == snapshot.screenModeName }
                ?: GameScreenMode.WORLD_MAP
            val epoch = EpochType.entries.firstOrNull { it.name == snapshot.epochName }
                ?: EpochType.NORMAL_BALANCE
            val nodeId = snapshot.currentNodeId.takeIf { it in rawMapNodesMap }
                ?: rawMapNodes.firstOrNull()?.id.orEmpty()
            val npcsHere = worldNpcEntities
                .filter { it.currentNodeId == nodeId }
                .map { it.toUi() }
                .toImmutableList()

            _uiState.update { prev ->
                prev.copy(
                    screenMode = screenMode,
                    selectedUniverse = universe,
                    character = charUi,
                    isFirstReincarnation = snapshot.isFirstReincarnation,
                    gameYear = snapshot.gameYear,
                    gameMonth = snapshot.gameMonth,
                    epoch = epoch,
                    epochTitle = snapshot.epochTitle.ifBlank { prev.epochTitle },
                    epochDescription = snapshot.epochDescription.ifBlank { prev.epochDescription },
                    mapNodes = buildMapNodeUis(nodeId, snapshot.selectedNodeId),
                    geography = worldGeography,
                    currentNodeId = nodeId,
                    selectedNodeId = snapshot.selectedNodeId,
                    npcsAtCurrentNode = npcsHere,
                    totalWorldNpcCount = worldNpcEntities.size,
                    journeyLogs = snapshot.journeyLogs.toImmutableList(),
                    samsaraKarmaPoints = snapshot.samsaraKarmaPoints,
                    selectedDaoFruitIds = snapshot.selectedDaoFruitIds.toImmutableList(),
                    baseInventoryCapacity = snapshot.baseInventoryCapacity,
                    equippedStorageArtifact = storageArtifact,
                    inventoryItems = inventory,
                    activeSheet = null,
                    activeDialog = null,
                )
            }
            true
        }.getOrDefault(false)
    }

    private fun saveGameToSlot(slotId: String, label: String) {
        viewModelScope.launch {
            val ok = persistToSlot(
                slotId = slotId,
                label = label,
                isAutoSave = slotId == GameSaveSlotEntity.AUTO_SLOT_ID,
            )
            _effects.tryEmit(
                GameEffect.ShowToast(
                    if (ok) "Đã lưu tiến trình vào [$label]." else "Lưu tiến trình thất bại."
                )
            )
        }
    }

    private fun loadGameFromSlot(slotId: String) {
        val gateway = gameSaveGateway ?: return
        viewModelScope.launch {
            val saved = runCatching { gateway.loadSlot(slotId) }.getOrNull()
            val ok = saved != null && applySnapshotPayload(saved.payloadJson)
            _effects.tryEmit(
                GameEffect.ShowToast(
                    if (ok) "Đã tải tiến trình từ [${saved!!.meta.label}]." else "Không thể tải ô lưu."
                )
            )
        }
    }

    private fun deleteGameSaveSlot(slotId: String) {
        val gateway = gameSaveGateway ?: return
        viewModelScope.launch {
            runCatching { gateway.deleteSlot(slotId) }
            _effects.tryEmit(GameEffect.ShowToast("Đã xóa dữ liệu ô lưu."))
        }
    }
}
