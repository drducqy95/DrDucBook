package io.legado.app.ui.game.asset

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext

/**
 * GameAssetManager
 * ----------------
 * Bộ điều phối trung tâm quản lý tài nguyên đồ họa (WebP) của Module Game.
 * Đảm bảo 100% tài nguyên luôn có đường dẫn asset hợp lệ ("file:///android_asset/game/...")
 * và có fallback an toàn, không bao giờ ném ngoại lệ hay gây sập giao diện.
 */
object GameAssetManager {

    private const val ASSET_BASE = "file:///android_asset/game"

    // --- 1. Background Textures ---
    const val BG_EASTERN_PARCHMENT = "$ASSET_BASE/bg/bg_eastern_parchment.webp"
    const val BG_WESTERN_ORTELIUS = "$ASSET_BASE/bg/bg_western_ortelius.webp"
    const val BG_SCIFI_CYBERGRID = "$ASSET_BASE/bg/bg_scifi_cybergrid.webp"

    fun getUniverseBackground(universeId: String): String {
        return when (universeId.lowercase()) {
            "western", "world_fantasy_western" -> BG_WESTERN_ORTELIUS
            "scifi", "world_scifi_cyberpunk" -> BG_SCIFI_CYBERGRID
            else -> BG_EASTERN_PARCHMENT
        }
    }

    // --- 2. Map Node & POI Sprites ---
    const val NODE_SECT_ANCIENT = "$ASSET_BASE/nodes/node_sect_ancient.webp"
    const val NODE_SECT_RUIN = "$ASSET_BASE/nodes/node_sect_ruin.webp"
    const val NODE_TOWN_CITY = "$ASSET_BASE/nodes/node_town_city.webp"
    const val NODE_CAVE_DWELLING = "$ASSET_BASE/nodes/node_cave_dwelling.webp"
    const val NODE_SPIRIT_MINE = "$ASSET_BASE/nodes/node_spirit_mine.webp"
    const val NODE_MINERAL_MINE = "$ASSET_BASE/nodes/node_mineral_mine.webp"
    const val NODE_HERB_GARDEN = "$ASSET_BASE/nodes/node_herb_garden.webp"
    const val NODE_FORBIDDEN_TOWER = "$ASSET_BASE/nodes/node_forbidden_tower.webp"
    const val NODE_BEAST_LAIR = "$ASSET_BASE/nodes/node_beast_lair.webp"
    const val NODE_SACRED_ALTAR = "$ASSET_BASE/nodes/node_sacred_altar.webp"
    const val NODE_MOUNTAIN_PEAK = "$ASSET_BASE/nodes/node_mountain_peak.webp"
    const val NODE_BAMBOO_FOREST = "$ASSET_BASE/nodes/node_bamboo_forest.webp"
    const val NODE_DRAGON_GATE = "$ASSET_BASE/nodes/node_dragon_gate.webp"
    const val NODE_FOG_CLOUD = "$ASSET_BASE/nodes/node_fog_cloud.webp"
    const val NODE_SWAMP = "$ASSET_BASE/nodes/node_swamp.webp"
    const val NODE_DESERT = "$ASSET_BASE/nodes/node_desert.webp"

    /**
     * Lấy Sprite tương ứng cho từng Node dựa vào tên công trình, địa hình (Biome) và cấp nguy hiểm
     */
    fun getNodeSprite(
        facilityName: String?,
        biomeId: String,
        dangerLevel: Int,
        nodeName: String
    ): String {
        // 1. Kiểm tra theo tên cứ điểm đặc biệt
        val lowerName = nodeName.lowercase()
        val lowerFacility = facilityName?.lowercase().orEmpty()

        if (lowerName.contains("tông") || lowerName.contains("môn") || lowerFacility.contains("kiếm khí") || lowerFacility.contains("tàng kinh")) {
            return if (dangerLevel >= 4) NODE_SECT_RUIN else NODE_SECT_ANCIENT
        }
        if (lowerName.contains("thành") || lowerName.contains("trấn") || lowerFacility.contains("phường") || lowerFacility.contains("thương")) {
            return NODE_TOWN_CITY
        }
        if (lowerName.contains("động") || lowerFacility.contains("đan") || lowerFacility.contains("luyện")) {
            return NODE_CAVE_DWELLING
        }
        if (lowerName.contains("quặng") || lowerName.contains("khoáng") || lowerFacility.contains("thần binh")) {
            return if (dangerLevel >= 3) NODE_SPIRIT_MINE else NODE_MINERAL_MINE
        }
        if (lowerName.contains("dược") || lowerName.contains("thảo") || lowerFacility.contains("y quán") || lowerFacility.contains("dược đường")) {
            return NODE_HERB_GARDEN
        }
        if (lowerName.contains("tháp") || lowerName.contains("vực") || lowerName.contains("cấm") || dangerLevel == 4) {
            return NODE_FORBIDDEN_TOWER
        }
        if (lowerName.contains("sào huyệt") || lowerName.contains("yêu") || lowerName.contains("lâm")) {
            return NODE_BEAST_LAIR
        }
        if (lowerName.contains("đài") || lowerName.contains("tế đàn") || lowerFacility.contains("tụ linh") || lowerFacility.contains("vấn đạo")) {
            return NODE_SACRED_ALTAR
        }

        // 2. Fallback theo Biome
        return when (biomeId.uppercase()) {
            "SNOW_MOUNTAIN", "JADE_VALLEY" -> NODE_MOUNTAIN_PEAK
            "ANCIENT_FOREST", "RAINFOREST" -> NODE_BAMBOO_FOREST
            "TOXIC_SWAMP" -> NODE_SWAMP
            "DESERT" -> NODE_DESERT
            "VOID_ABYSS" -> NODE_DRAGON_GATE
            else -> if (dangerLevel >= 3) NODE_BEAST_LAIR else NODE_TOWN_CITY
        }
    }

    // --- 3. Character Avatars ---
    fun getAvatarUrl(gender: Int, index: Int = 1): String {
        val safeIndex = (index.coerceAtLeast(1) - 1) % 8 + 1
        return if (gender == 1) {
            "$ASSET_BASE/avatars/avatar_male_$safeIndex.webp"
        } else {
            "$ASSET_BASE/avatars/avatar_female_$safeIndex.webp"
        }
    }

    fun getWesternAvatarUrl(index: Int = 1): String {
        val safeIndex = (index.coerceAtLeast(1) - 1) % 6 + 1
        return "$ASSET_BASE/avatars/avatar_western_$safeIndex.webp"
    }

    fun getSciFiAvatarUrl(index: Int = 1): String {
        val safeIndex = (index.coerceAtLeast(1) - 1) % 6 + 1
        return "$ASSET_BASE/avatars/avatar_scifi_$safeIndex.webp"
    }

    // --- 4. Items & Props ---
    const val ITEM_PILL_QI = "$ASSET_BASE/items/pill_qi.webp"
    const val ITEM_PILL_FOUNDATION = "$ASSET_BASE/items/pill_foundation.webp"
    const val ITEM_PILL_CORE = "$ASSET_BASE/items/pill_core.webp"
    const val ITEM_PILL_NASCENT = "$ASSET_BASE/items/pill_nascent.webp"
    const val ITEM_PILL_HEALING = "$ASSET_BASE/items/pill_healing.webp"

    fun getItemIcon(category: String, rarity: Int = 1): String {
        return when (category.lowercase()) {
            "đan_dược", "pill" -> when (rarity) {
                1 -> ITEM_PILL_QI
                2 -> ITEM_PILL_FOUNDATION
                3 -> ITEM_PILL_CORE
                else -> ITEM_PILL_NASCENT
            }
            "dược_liệu", "herb" -> {
                val idx = (rarity.coerceAtLeast(1) - 1) % 4 + 1
                "$ASSET_BASE/items/herb_$idx.webp"
            }
            "pháp_bảo_khí_linh", "vũ_khí", "weapon" -> {
                val idx = (rarity.coerceAtLeast(1) - 1) % 4 + 1
                "$ASSET_BASE/items/sword_$idx.webp"
            }
            "tây_phương", "western" -> "$ASSET_BASE/items/west_potion_health_red.webp"
            "khoa_huyễn", "scifi" -> "$ASSET_BASE/items/scifi_cell_plasma_core.webp"
            else -> ITEM_PILL_HEALING
        }
    }

    // --- 5. Combat Skills ---
    const val SKILL_FLY_SWORD = "$ASSET_BASE/skills/skill_fly_sword.webp"
    const val SKILL_THUNDER_FIST = "$ASSET_BASE/skills/skill_thunder_fist.webp"
    const val SKILL_GOLDEN_SHIELD = "$ASSET_BASE/skills/skill_golden_shield.webp"
    const val SKILL_VOID_OBLIVION = "$ASSET_BASE/skills/skill_void_oblivion.webp"

    fun getCombatSkillIcon(slotIndex: Int): String {
        return when (slotIndex) {
            0 -> SKILL_FLY_SWORD
            1 -> SKILL_THUNDER_FIST
            2 -> SKILL_GOLDEN_SHIELD
            3 -> SKILL_VOID_OBLIVION
            else -> SKILL_FLY_SWORD
        }
    }

    // --- 6. UI Icons & Markers ---
    const val ICON_PLAYER_PIN = "$ASSET_BASE/icons/icon_player_pin.webp"
    const val UI_SEAL_STAMP = "$ASSET_BASE/icons/ui_seal_1.webp"

    // --- 7. Terrain & Landscape Sprites ---
    const val TERRAIN_MOUNTAIN_GREEN = "$ASSET_BASE/terrain/terrain_mountain_green.webp"
    const val TERRAIN_MOUNTAIN_SNOW = "$ASSET_BASE/terrain/terrain_mountain_snow.webp"
    const val TERRAIN_MOUNTAIN_FLOATING = "$ASSET_BASE/terrain/terrain_mountain_floating.webp"
    const val TERRAIN_ISLAND_FAIRY = "$ASSET_BASE/terrain/terrain_island_fairy.webp"
    const val TERRAIN_LAKE_JADE = "$ASSET_BASE/terrain/terrain_lake_jade.webp"
    const val TERRAIN_STONE_BRIDGE = "$ASSET_BASE/terrain/terrain_stone_bridge.webp"

    /**
     * Tải an toàn một Bitmap từ Android Assets
     */
    fun loadAssetBitmap(context: Context, assetPath: String): ImageBitmap? {
        return try {
            val cleanPath = assetPath.removePrefix("file:///android_asset/")
            context.assets.open(cleanPath).use { stream ->
                BitmapFactory.decodeStream(stream)?.asImageBitmap()
            }
        } catch (e: Throwable) {
            null
        }
    }
}

/**
 * Cấu trúc dữ liệu bộ nhớ đệm hình ảnh cho Canvas bản đồ, đảm bảo Zero-Allocation trong DrawScope
 */
class GameMapSprites(
    val bgParchment: ImageBitmap?,
    val playerPin: ImageBitmap?,
    val fogCloud: ImageBitmap?,
    val mountainGreen: ImageBitmap?,
    val mountainSnow: ImageBitmap?,
    val mountainFloating: ImageBitmap?,
    val islandFairy: ImageBitmap?,
    val lakeJade: ImageBitmap?,
    val stoneBridge: ImageBitmap?,
    private val sprites: Map<String, ImageBitmap>
) {
    fun getSprite(key: String): ImageBitmap? = sprites[key]
}

@Composable
fun rememberGameMapSprites(): GameMapSprites {
    val context = LocalContext.current
    return remember(context) {
        val bg = GameAssetManager.loadAssetBitmap(context, "game/bg/bg_eastern_parchment.webp")
        val pin = GameAssetManager.loadAssetBitmap(context, "game/icons/icon_player_pin.webp")
            ?: GameAssetManager.loadAssetBitmap(context, "game/nodes/node_player_marker.webp")
        val fog = GameAssetManager.loadAssetBitmap(context, "game/nodes/node_fog_cloud.webp")

        val mGreen = GameAssetManager.loadAssetBitmap(context, "game/terrain/terrain_mountain_green.webp")
            ?: GameAssetManager.loadAssetBitmap(context, "game/nodes/node_mountain_peak.webp")
        val mSnow = GameAssetManager.loadAssetBitmap(context, "game/terrain/terrain_mountain_snow.webp")
            ?: mGreen
        val mFloat = GameAssetManager.loadAssetBitmap(context, "game/terrain/terrain_mountain_floating.webp")
            ?: mGreen
        val isFairy = GameAssetManager.loadAssetBitmap(context, "game/terrain/terrain_island_fairy.webp")
        val lkJade = GameAssetManager.loadAssetBitmap(context, "game/terrain/terrain_lake_jade.webp")
        val brStone = GameAssetManager.loadAssetBitmap(context, "game/terrain/terrain_stone_bridge.webp")

        val nodeNames = listOf(
            "node_sect_ancient", "node_sect_ruin", "node_town_city", "node_cave_dwelling",
            "node_spirit_mine", "node_mineral_mine", "node_herb_garden", "node_forbidden_tower",
            "node_beast_lair", "node_sacred_altar", "node_mountain_peak", "node_bamboo_forest",
            "node_dragon_gate", "node_fog_cloud", "node_swamp", "node_desert",
            "node_gothic_castle", "node_space_station"
        )
        val map = mutableMapOf<String, ImageBitmap>()
        for (name in nodeNames) {
            val bmp = GameAssetManager.loadAssetBitmap(context, "game/nodes/$name.webp")
            if (bmp != null) {
                map[name] = bmp
            }
        }
        GameMapSprites(
            bgParchment = bg,
            playerPin = pin,
            fogCloud = fog,
            mountainGreen = mGreen,
            mountainSnow = mSnow,
            mountainFloating = mFloat,
            islandFairy = isFairy,
            lakeJade = lkJade,
            stoneBridge = brStone,
            sprites = map
        )
    }
}

