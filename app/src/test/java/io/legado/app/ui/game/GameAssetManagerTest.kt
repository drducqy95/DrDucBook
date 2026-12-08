package io.legado.app.ui.game

import io.legado.app.ui.game.asset.GameAssetManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GameAssetManagerTest {

    @Test
    fun testUniverseBackgrounds() {
        val eastBg = GameAssetManager.getUniverseBackground("eastern")
        val westBg = GameAssetManager.getUniverseBackground("western")
        val scifiBg = GameAssetManager.getUniverseBackground("scifi")

        assertTrue(eastBg.startsWith("file:///android_asset/game/bg/"))
        assertTrue(westBg.startsWith("file:///android_asset/game/bg/"))
        assertTrue(scifiBg.startsWith("file:///android_asset/game/bg/"))
    }

    @Test
    fun testNodeSpriteMapping() {
        val sectSprite = GameAssetManager.getNodeSprite(
            facilityName = "Kiếm Khí Trì",
            biomeId = "GRASSLAND",
            dangerLevel = 1,
            nodeName = "Thanh Phong Kiếm Tông"
        )
        val citySprite = GameAssetManager.getNodeSprite(
            facilityName = "Vạn Bảo Phường",
            biomeId = "GRASSLAND",
            dangerLevel = 1,
            nodeName = "Thái Diễn Tiên Thành"
        )
        val mountainSprite = GameAssetManager.getNodeSprite(
            facilityName = null,
            biomeId = "SNOW_MOUNTAIN",
            dangerLevel = 3,
            nodeName = "Hàn Băng Phong"
        )

        assertTrue(sectSprite.contains("node_sect_ancient"))
        assertTrue(citySprite.contains("node_town_city"))
        assertTrue(mountainSprite.contains("node_mountain_peak"))
    }

    @Test
    fun testAvatarUrls() {
        val maleAvatar = GameAssetManager.getAvatarUrl(gender = 1, index = 3)
        val femaleAvatar = GameAssetManager.getAvatarUrl(gender = 2, index = 5)
        val westAvatar = GameAssetManager.getWesternAvatarUrl(index = 2)
        val scifiAvatar = GameAssetManager.getSciFiAvatarUrl(index = 4)

        assertTrue(maleAvatar.contains("avatar_male_3.webp"))
        assertTrue(femaleAvatar.contains("avatar_female_5.webp"))
        assertTrue(westAvatar.contains("avatar_western_2.webp"))
        assertTrue(scifiAvatar.contains("avatar_scifi_4.webp"))
    }

    @Test
    fun testSkillAndItemIcons() {
        val skill0 = GameAssetManager.getCombatSkillIcon(0)
        val skill1 = GameAssetManager.getCombatSkillIcon(1)
        val pillItem = GameAssetManager.getItemIcon("pill", rarity = 2)
        val swordItem = GameAssetManager.getItemIcon("weapon", rarity = 3)

        assertTrue(skill0.contains("skill_fly_sword.webp"))
        assertTrue(skill1.contains("skill_thunder_fist.webp"))
        assertTrue(pillItem.contains("pill_foundation.webp"))
        assertTrue(swordItem.contains("sword_3.webp"))
    }
}
