package io.legado.app.domain.game.core.model

import androidx.compose.runtime.Stable
import io.legado.app.domain.game.core.model.PowerTier
import io.legado.app.domain.game.east.model.CultivatedPath
import io.legado.app.domain.game.east.model.EastBranch
import io.legado.app.domain.game.east.model.EastOrigin
import io.legado.app.domain.game.east.model.EastRealm
import io.legado.app.domain.game.east.model.IncarnationType
import io.legado.app.domain.game.east.model.SixRealms
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

@Stable
data class NpcUi(
    val id: String,
    val name: String,
    val avatarUrl: String = "file:///android_asset/game/avatars/avatar_male_2.webp",
    val tier: PowerTier,
    val powerTierTitle: String,
    val archetypeTitle: String,
    val combatPower: Long,
    val hp: Long,
    val maxHp: Long,
    val age: Int,
    val maxLifespan: Int,
    val currentNodeId: String,
    val locationDescription: String = "Đang dừng chân",
)

@Stable
data class FacilityActionUi(
    val actionId: String,
    val title: String,
    val description: String,
    val costStamina: Float = 0f,
    val costSpiritStones: Long = 0L,
    val gainCultivation: Long = 0L,
)

@Stable
enum class SettlementType(val displayName: String) {
    SECT("Tông Môn"),
    TOWN("Thành Trấn / Tiên Phố"),
    WILDERNESS("Bí Cảnh / Hoang Sơn")
}

@Stable
enum class FacilityType(val displayName: String, val defaultSprite: String) {
    TAVERN("Tiên Nhân Tửu Quán", "game/nodes/node_town_city.webp"),
    INN("Tiên Khách Điếm", "game/nodes/node_cave_dwelling.webp"),
    MARKET("Vạn Bảo Phường Thị", "game/nodes/node_town_city.webp"),
    ALCHEMY_FURNACE("Lò Luyện Đan Luyện Khí", "game/nodes/node_sacred_altar.webp"),
    BOUNTY_BOARD("Bảng Treo Thưởng Bát Hoang", "game/nodes/node_forbidden_tower.webp"),
    TOWN_STORAGE("Kiến Mộc Thương Khố", "game/nodes/node_town_city.webp"),
    SECT_HALL("Nghị Sự Đại Điện", "game/nodes/node_sacred_altar.webp"),
    SECT_SCRIPTURE("Tàng Kinh Các Tông Môn", "game/nodes/node_forbidden_tower.webp"),
    SECT_SPIRIT_ARRAY("Tụ Linh Trận Luyện Công", "game/nodes/node_sacred_altar.webp"),
    SECT_MISSION("Tông Môn Nhiệm Vụ Đường", "game/nodes/node_forbidden_tower.webp"),
    SECT_HERB_GARDEN("Dược Viên Môn Phái", "game/nodes/node_herb_garden.webp"),
    WILD_CAVE("Cổ Tu Động Phủ", "game/nodes/node_cave_dwelling.webp"),
    WILD_SPRING("Thiên Địa Linh Tuyền", "game/nodes/node_sacred_altar.webp"),
    WILD_ALTAR("Thượng Cổ Tế Đàn", "game/nodes/node_sacred_altar.webp"),
    TELEPORT_ARRAY("Trận Pháp Truyền Tống", "game/nodes/node_forbidden_tower.webp"),
    // Các công trình thế tục, dịch vụ & Tứ Đại Bách Nghệ mới (P111)
    PLEASURE_PAVILION("Tiên Lạc Phường", "game/nodes/node_town_city.webp"),
    GAMBLING_DEN("Kim Lục Hào", "game/nodes/node_town_city.webp"),
    RENTAL_CAVE_DWELLING("Lạc Ấp Động Thiên", "game/nodes/node_cave_dwelling.webp"),
    FORGE_SMITHY("Thần Binh Các", "game/nodes/node_sacred_altar.webp"),
    TALISMAN_HALL("Vạn Phù Đường", "game/nodes/node_forbidden_tower.webp"),
    ARRAY_SANCTUM("Thiên Cơ Viện", "game/nodes/node_forbidden_tower.webp")
}

@Stable
data class WineBuffUi(
    val id: String,
    val name: String,
    val description: String,
    val attackBonusPercent: Float = 0f,
    val defenseBonusPercent: Float = 0f,
    val maxHpBonus: Long = 0L,
    val fortuneBonus: Int = 0,
    val speedBonusPercent: Float = 0f,
    val remainingMonths: Int = 3,
    val costSpiritStones: Long = 20L
)

@Stable
data class BountyMissionUi(
    val id: String,
    val title: String,
    val targetDescription: String,
    val difficultyStars: Int = 1,
    val rewardSpiritStones: Long = 50L,
    val rewardReputation: Int = 10,
    val rewardItem: InventoryItemUi? = null,
    val isCompleted: Boolean = false,
    val expiresMonth: Int = 0
)

@Stable
data class AlchemyRecipeUi(
    val id: String,
    val name: String,
    val resultPillName: String,
    val resultPillGrade: ItemGrade,
    val requiredHerbName1: String,
    val requiredHerbCount1: Int,
    val requiredHerbName2: String = "",
    val requiredHerbCount2: Int = 0,
    val costStamina: Float = 20f,
    val successRate: Float = 0.85f,
    val description: String
)

@Stable
enum class SectRank(val title: String, val level: Int, val monthlyStipendStones: Long, val monthlyStipendContribution: Int) {
    DISCIPLE_HANDYMAN("Tạp Dịch Đệ Tử", 1, 30L, 10),
    DISCIPLE_OUTER("Ngoại Môn Đệ Tử", 2, 80L, 25),
    DISCIPLE_INNER("Nội Môn Đệ Tử", 3, 200L, 60),
    DISCIPLE_CORE("Chân Truyền Đệ Tử", 4, 500L, 150),
    ELDER("Trưởng Lão", 5, 1200L, 400),
    SECT_MASTER("Tông Chủ", 6, 3000L, 1000)
}

// ==========================================
// CÁC MODEL CHO THANH LÂU (Tiên Lạc Phường - P111)
// ==========================================
@Stable
enum class PleasureCompanionRank(val title: String, val baseMultiplier: Float) {
    ORDINARY("Thanh Lâu Kỹ Nữ", 1.0f),
    TALENTED("Danh Cơ Tuyệt Nghệ", 2.5f),
    HUA_KUI_HOA_KHOI("Bát Hoang Hoa Khôi", 6.0f)
}

@Stable
enum class PleasureServiceType(val displayName: String) {
    LISTEN_MUSIC("Thưởng Nhạc Phẩm Trà"),
    DUAL_CULTIVATION("Song Tu Đàm Đạo"),
    HEAR_SECRETS("Thám Thính Mật Văn")
}

@Stable
data class PleasureCompanionUi(
    val id: String,
    val name: String,
    val rank: PleasureCompanionRank,
    val avatarUrl: String,
    val specialty: String,
    val description: String,
    val musicPrice: Long,           // Giá hiển thị công khai từ đầu
    val dualCultivationPrice: Long, // Giá hiển thị công khai từ đầu
    val secretPrice: Long,          // Giá hiển thị công khai từ đầu
    val rewardMysteryHint: String = "??? (Biến số linh hồn & giải tỏa tâm ma)"
)

// ==========================================
// CÁC MODEL CHO SÒNG BẠC (Kim Lục Hào - P111)
// ==========================================
@Stable
enum class DiceBetType(val title: String, val payoutMultiplier: Float) {
    BIG("Tài (11 - 17)", 2.0f),
    SMALL("Xỉu (4 - 10)", 2.0f),
    TRIPLE("Tam Hoa Tụ Đỉnh (Bộ Ba)", 30.0f)
}

@Stable
enum class StoneOreGrade(val title: String, val minMultiplier: Float, val maxMultiplier: Float) {
    COMMON_ROUGH("Phôi Thô Thường", 0.5f, 2.5f),
    CRYSTAL_JADE("Thủy Tinh Linh Quặng", 1.0f, 6.0f),
    CELESTIAL_METEORITE("Thái Cổ Thiên Thạch", 2.0f, 20.0f)
}

@Stable
data class StoneOreUi(
    val id: String,
    val name: String,
    val grade: StoneOreGrade,
    val priceSpiritStones: Long,    // Giá mua hiển thị công khai từ đầu
    val auraHint: String,
    val rewardMysteryHint: String = "??? (Chứa linh thạch, ngọc tinh hoặc đá phế)"
)

// ==========================================
// CÁC MODEL CHO ĐỘNG PHỦ CHO THUÊ (P111)
// ==========================================
@Stable
enum class CaveDwellingTier(
    val title: String,
    val monthlyPrice: Long,
    val expMultiplier: Float,
    val herbPlotsCount: Int,
    val hasDefenseArray: Boolean
) {
    YELLOW("Hoàng Cấp Động Phủ", 20L, 1.25f, 0, false),
    MYSTIC("Huyền Cấp Động Phủ", 65L, 1.6f, 1, false),
    EARTH("Địa Cấp Động Phủ", 220L, 2.2f, 2, true),
    HEAVEN("Thiên Cấp Động Phủ", 850L, 3.5f, 4, true)
}

@Stable
data class RentedCaveUi(
    val tier: CaveDwellingTier = CaveDwellingTier.YELLOW,
    val remainingMonths: Int = 0,
    val isRented: Boolean = false,
    val plantedHerbsCount: Int = 0
)

// ==========================================
// CÁC MODEL CHO TỨ ĐẠI BÁCH NGHỆ (P111)
// ==========================================
@Stable
enum class WeaponType(val title: String) {
    FLYING_SWORD("Phi Kiếm"),
    HEAVY_SABER("Bá Đao"),
    DEFENSE_ARMOR("Bảo Giáp"),
    STORAGE_RING("Trữ Vật Giới Chỉ")
}

@Stable
data class ForgingRecipeUi(
    val id: String,
    val name: String,
    val weaponType: WeaponType,
    val grade: ItemGrade,
    val costSpiritStones: Long,       // Chi phí rèn hiển thị từ đầu
    val requiredMaterialDesc: String,
    val baseStatDesc: String,
    val rewardMysteryHint: String = "??? (Phẩm cấp thực tế & Tỷ lệ thức tỉnh Khí Linh)"
)

@Stable
enum class TalismanType(val title: String) {
    OFFENSIVE("Phù Công Kích"),
    DEFENSIVE("Phù Hộ Mệnh"),
    UTILITY_ESCAPE("Phù Độn Thuật / Hỗ Trợ")
}

@Stable
data class TalismanRecipeUi(
    val id: String,
    val name: String,
    val talismanType: TalismanType,
    val grade: ItemGrade,
    val costSpiritStones: Long,       // Chi phí chế phù hiển thị từ đầu
    val materialsDesc: String,
    val baseEffectDesc: String,
    val rewardMysteryHint: String = "??? (Biến số Tiên Thiên Thần Phù & Uy lực)"
)

@Stable
enum class ArrayFormationType(val title: String) {
    SPIRIT_GATHERING("Tụ Linh Khí"),
    ILLUSION_DEFENSE("Mê Tung Hộ Vệ"),
    SWORD_STRIKE("Sát Phạt Kiếm Trận")
}

@Stable
data class ArrayFormationUi(
    val id: String,
    val name: String,
    val arrayType: ArrayFormationType,
    val grade: ItemGrade,
    val costSpiritStones: Long,       // Chi phí khắc trận hiển thị từ đầu
    val materialsDesc: String,
    val baseEffectDesc: String,
    val rewardMysteryHint: String = "??? (Phẩm chất Trận Bàn & Độ bền duy trì)"
)

// ==========================================
// MODEL KẾT QUẢ TƯƠNG TÁC LỘ DIỆN (INTERACTION RESULT REVEAL)
// ==========================================
@Stable
data class InteractionResultUi(
    val title: String,
    val subtitle: String,
    val narrative: String,
    val gainedSpiritStones: Long = 0L,
    val lostSpiritStones: Long = 0L,
    val gainedExp: Long = 0L,
    val statBonusSummary: String = "",
    val gainedItemName: String? = null,
    val fortuitousEventSummary: String? = null,
    val isSuccess: Boolean = true
)

// ==========================================
// MODEL CƠ DUYÊN NGẪU NHIÊN KIẾN TRÚC
// ==========================================
@Stable
data class FacilityFortuitousEventUi(
    val id: String,
    val facilityType: FacilityType,
    val title: String,
    val storyNarrative: String,
    val choices: kotlinx.collections.immutable.ImmutableList<FortuitousChoiceUi>
)

@Stable
data class FortuitousChoiceUi(
    val index: Int,
    val actionText: String,
    val hintText: String = "??? (Hệ quả chưa rõ)"
)

@Stable
enum class ItemCategory(val displayName: String) {
    PILL("Đan Dược"),
    ARTIFACT("Pháp Bảo"),
    HERB("Linh Dược"),
    MANUAL("Công Pháp"),
    MATERIAL("Tài Nguyên"),
    STORAGE("Bảo Vật Không Gian")
}

@Stable
enum class ItemGrade(val displayName: String, val colorHex: Long) {
    MORTAL("Phàm Phẩm", 0xFF94A3B8),
    YELLOW("Hoàng Phẩm", 0xFF10B981),
    MYSTIC("Huyền Phẩm", 0xFF38BDF8),
    EARTH("Địa Phẩm", 0xFFA855F7),
    HEAVEN("Thiên Phẩm", 0xFFFFD700),
    APEX("Cực Phẩm / Tiên Phẩm", 0xFFFF3D00)
}

@Stable
enum class ItemEffectType {
    RESTORE_STAMINA,
    RESTORE_LIFESPAN,
    ADD_QI,
    BOOST_COMBAT_POWER,
    BOOST_BREAKTHROUGH,
    EXPAND_STORAGE,
    SPECIAL
}

@Stable
data class StorageArtifactUi(
    val id: String,
    val name: String,
    val grade: ItemGrade,
    val capacityBonus: Int,
    val priceSpiritStones: Long = 0L,
    val description: String,
    val iconAsset: String = "file:///android_asset/game/items/west_potion_mana_blue.webp",
)

@Stable
data class InventoryItemUi(
    val id: String,
    val name: String,
    val category: ItemCategory,
    val grade: ItemGrade,
    val description: String,
    val quantity: Int,
    val iconAsset: String,
    val effectType: ItemEffectType,
    val effectValue: Float = 0f,
    val canUse: Boolean = true,
    val canDiscard: Boolean = true,
    val storageArtifactPayload: StorageArtifactUi? = null,
    val slotIndex: Int = 0,
)

@Stable
data class FacilityInstanceUi(
    val facilityId: String,
    val name: String,
    val facilityType: String,
    val description: String,
    val spriteAsset: String,
    val x: Float,
    val y: Float,
    val availableActions: ImmutableList<FacilityActionUi> = persistentListOf(),
    val settlementType: SettlementType = SettlementType.TOWN,
    val typeEnum: FacilityType = FacilityType.TAVERN,
    val statusDescription: String = "Đang mở cửa",
    val cycleInfo: String = ""
)

@Stable
enum class AllocatableAttribute(
    val id: String,
    val displayName: String,
    val bonusPerPointDescription: String,
    val isDefaultUnlocked: Boolean,
    val requiredKungfuDescription: String,
) {
    SPIRIT_QI("SPIRIT_QI", "Chân Nguyên (Linh Lực)", "+20 Linh Lực / điểm", true, "Mặc định mở khóa"),
    ATTACK("ATTACK", "Công Kích", "+5 Sát Thương / điểm", true, "Mặc định mở khóa"),
    DEFENSE("DEFENSE", "Phòng Ngự", "+4 Giảm Thương / điểm", true, "Mặc định mở khóa"),
    HEALTH_HP("HEALTH_HP", "Sinh Mệnh (HP)", "+50 Khí Huyết / điểm", false, "Công Pháp Luyện Thể / Hộ Thân / Thể Phách"),
    CONSCIOUSNESS("CONSCIOUSNESS", "Niệm Lực (Thần Thức)", "+10 Niệm Lực / điểm", false, "Công Pháp Luyện Thần / Niệm Lực"),
    ROOT_BONE("ROOT_BONE", "Căn Cốt", "+1 Căn Cốt / điểm", false, "Công Pháp Tẩy Tủy / Hoán Cốt"),
    COMPREHENSION("COMPREHENSION", "Ngộ Tính", "+1 Ngộ Tính / điểm", false, "Công Pháp Khai Trí / Thiền Định"),
    MARTIAL_SWORD("MARTIAL_SWORD", "Kiếm Pháp Tư Chất", "+2 Tư Chất Kiếm / điểm", false, "Bí Tịch / Võ Kỹ Kiếm Pháp"),
    MARTIAL_BLADE("MARTIAL_BLADE", "Đao Pháp Tư Chất", "+2 Tư Chất Đao / điểm", false, "Bí Tịch / Võ Kỹ Đao Pháp"),
    MARTIAL_SPEAR("MARTIAL_SPEAR", "Thương Pháp Tư Chất", "+2 Tư Chất Thương / điểm", false, "Bí Tịch / Võ Kỹ Thương Pháp"),
    MARTIAL_FIST("MARTIAL_FIST", "Quyền Pháp Tư Chất", "+2 Tư Chất Quyền / điểm", false, "Bí Tịch / Võ Kỹ Quyền Pháp"),
    MARTIAL_PALM("MARTIAL_PALM", "Chưởng Pháp Tư Chất", "+2 Tư Chất Chưởng / điểm", false, "Bí Tịch / Võ Kỹ Chưởng Pháp"),
    MARTIAL_FINGER("MARTIAL_FINGER", "Chỉ Pháp Tư Chất", "+2 Tư Chất Chỉ / điểm", false, "Bí Tịch / Võ Kỹ Chỉ Pháp"),
    ROOT_FIRE("ROOT_FIRE", "Hỏa Linh Căn", "+2 Linh Căn Hỏa / điểm", false, "Công Pháp / Thần Thông Hỏa Hệ"),
    ROOT_WATER("ROOT_WATER", "Thủy Linh Căn", "+2 Linh Căn Thủy / điểm", false, "Công Pháp / Thần Thông Thủy Hệ"),
    ROOT_THUNDER("ROOT_THUNDER", "Lôi Linh Căn", "+2 Linh Căn Lôi / điểm", false, "Công Pháp / Thần Thông Lôi Hệ"),
    ROOT_WIND("ROOT_WIND", "Phong Linh Căn", "+2 Linh Căn Phong / điểm", false, "Công Pháp / Thần Thông Phong Hệ"),
    ROOT_EARTH("ROOT_EARTH", "Thổ Linh Căn", "+2 Linh Căn Thổ / điểm", false, "Công Pháp / Thần Thông Thổ Hệ"),
    ROOT_WOOD("ROOT_WOOD", "Mộc Linh Căn", "+2 Linh Căn Mộc / điểm", false, "Công Pháp / Thần Thông Mộc Hệ");
}

@Stable
data class CultivatedKungfuUi(
    val id: String,
    val name: String,
    val grade: ItemGrade,
    val typeName: String,
    val description: String,
    val supportedAttributes: ImmutableList<AllocatableAttribute> = persistentListOf(),
    val isEquipped: Boolean = true,
)

fun createDefaultKungfuList(): ImmutableList<CultivatedKungfuUi> = persistentListOf()

@Stable
data class CharacterUi(
    val name: String = "Cố Trường Thanh",
    val daoTitle: String = "Phàm Thai Tự Do",
    val avatarUrl: String = "file:///android_asset/game/avatars/avatar_male_1.webp",
    val avatarDnaString: String = "",
    val personality: AiArchetype = AiArchetype.CAUTIOUS,
    val realmOfSamsara: SixRealms = SixRealms.HUMAN,
    val incarnationType: IncarnationType = IncarnationType.HUMAN,
    val monsterRaceName: String? = null,
    val innateTalentName: String? = null,
    val realm: EastRealm = EastRealm.MORTAL,
    val branch: EastBranch = EastBranch.MORTAL_UNCOMMITTED,
    val cultivatedPaths: ImmutableList<CultivatedPath> = persistentListOf(),
    val origin: EastOrigin = EastOrigin.SECT_DISCIPLE,
    val combatPower: Long = 80L,
    val powerTierLabel: String = "Tier 0: Phàm Trần",
    val currentLifespanYears: Int = 85,
    val maxLifespanYears: Int = 120, // -1 nếu vô cực (cây cỏ)
    val currentStamina: Float = 100f,
    val maxStamina: Float = 100f,
    val currentSpiritQi: Float = 80f,
    val maxSpiritQi: Float = 100f,
    val spiritStones: Long = 150L,
    val baseRootBone: Int = 18,
    val encounterRootBoneBonus: Int = 0,
    val rootBone: Int = 18,
    val baseComprehension: Int = 20,
    val encounterComprehensionBonus: Int = 0,
    val comprehension: Int = 20,
    val fortune: Int = 15,
    val encounterFortuneBonus: Int = 0,
    val daoHeart: Int = 60,
    val innerDemon: Float = 5f,
    val startingItem: String = "Gia truyền ngọc bội",
    val meritPoints: Long = 0L,
    val karmaDebt: Long = 0L,
    val faithPoints: Long = 0L,
    val righteousQi: Long = 0L,
    val slaughterQi: Long = 0L,
    val vitalBloodQi: Long = 0L,
    val templeLevel: Int = 0,
    val shrineDevoteesCount: Long = 0L,
    // Bổ sung cho P106: Hệ thống Điểm Tiềm Năng & Gating Công Pháp
    val freeAttributePoints: Int = 0,
    val allocatedHpPoints: Int = 0,
    val allocatedMpPoints: Int = 0,
    val allocatedMindPoints: Int = 0,
    val allocatedAttackPoints: Int = 0,
    val allocatedDefensePoints: Int = 0,
    val allocatedRootBonePoints: Int = 0,
    val allocatedComprehensionPoints: Int = 0,
    // Bổ sung cho P106: Chỉ số Bát Hoang mở rộng
    val charm: Int = 620,
    val hp: Long = 1000L,
    val maxHp: Long = 1000L,
    val attack: Long = 150L,
    val defense: Long = 100L,
    val consciousness: Int = 100,
    val maxConsciousness: Int = 100,
    val critRate: Float = 5.0f,
    val critResist: Float = 5.0f,
    val swordAptitude: Int = 25,
    val bladeAptitude: Int = 15,
    val spearAptitude: Int = 10,
    val fistAptitude: Int = 12,
    val palmAptitude: Int = 10,
    val fingerAptitude: Int = 10,
    val fireRoot: Int = 20,
    val waterRoot: Int = 30,
    val thunderRoot: Int = 45,
    val windRoot: Int = 35,
    val earthRoot: Int = 15,
    val woodRoot: Int = 25,
    val alchemySkill: Int = 15,
    val forgingSkill: Int = 10,
    val fengshuiSkill: Int = 8,
    val talismanSkill: Int = 12,
    val herbalismSkill: Int = 20,
    val miningSkill: Int = 15,
    val kungfuList: ImmutableList<CultivatedKungfuUi> = createDefaultKungfuList(),
    val encounterLogs: ImmutableList<String> = persistentListOf(),
    val activeBuffs: ImmutableList<WineBuffUi> = persistentListOf(),
    val sectName: String = "Thanh Vân Tiên Tông",
    val sectRank: SectRank = SectRank.DISCIPLE_OUTER,
    val sectContribution: Int = 120,
    val lastClaimedStipendMonth: Int = -1,
    val activeBounties: ImmutableList<BountyMissionUi> = persistentListOf(),
    val cultivationProgressExp: Long = 0L,
    val rentedCave: RentedCaveUi? = null,
)

