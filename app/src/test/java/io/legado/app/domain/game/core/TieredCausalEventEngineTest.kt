package io.legado.app.domain.game.core

import io.legado.app.domain.game.core.algorithm.TieredCausalEventEngine
import io.legado.app.domain.game.core.model.CausalCategory
import io.legado.app.domain.game.core.model.CausalSeedStatus
import io.legado.app.domain.game.core.model.UniverseType
import org.junit.Assert.*
import org.junit.Test

class TieredCausalEventEngineTest {

    @Test
    fun testPlantSeedAndIncubationLifecycle() {
        val seed = TieredCausalEventEngine.plantSeed(
            universeId = UniverseType.EASTERN_ANCIENT.id,
            initiatorEntityId = "player_01",
            targetEntityId = "npc_02",
            plantedYear = 10,
            incubationYears = 15, // trổ quả năm 25
            category = CausalCategory.SOCIAL_AND_DESTINY,
            title = "Cứu Mạng Thiếu Nữ Ma Đạo",
            description = "Năm xưa tại hoang sơn cứu mạng một thiếu nữ mang lệnh bài ma môn bí ẩn.",
            karmaWeight = 60L
        )

        assertEquals(10, seed.plantedYear)
        assertEquals(15, seed.incubationYears)
        assertEquals(25, seed.bloomTargetYear)
        assertEquals(CausalSeedStatus.PLANTED, seed.status)

        // Năm 15: Vẫn đang ủ mầm
        val (seedsAt15, eventsAt15) = TieredCausalEventEngine.processCausalSeeds(
            seeds = listOf(seed),
            currentYear = 15,
            currentMonth = 6
        )
        assertEquals(CausalSeedStatus.INCUBATING, seedsAt15.first().status)
        assertTrue(eventsAt15.isEmpty())

        // Năm 25: Trổ quả!
        val (seedsAt25, eventsAt25) = TieredCausalEventEngine.processCausalSeeds(
            seeds = seedsAt15,
            currentYear = 25,
            currentMonth = 1
        )
        assertEquals(CausalSeedStatus.BLOOMED, seedsAt25.first().status)
        assertEquals(1, eventsAt25.size)

        val bloomEvent = eventsAt25.first()
        assertTrue("Sự kiện trổ quả phải có tiêu đề Nhân Quả", bloomEvent.title.contains("Nhân Quả Trổ Quả"))
        assertEquals(4, bloomEvent.tier) // karmaWeight 60 > 50 -> Tier 4
    }

    @Test
    fun testGenerateRandomWorldEvents_5TiersAnd5Categories() {
        for (category in CausalCategory.entries) {
            for (tier in 1..5) {
                val event = TieredCausalEventEngine.generateRandomWorldEvent(
                    universeType = UniverseType.SCIFI_SPACE,
                    tier = tier,
                    category = category,
                    year = 20,
                    month = 5
                )
                assertEquals(tier, event.tier)
                assertEquals(category, event.category)
                assertEquals("SCIFI_SPACE", event.universeId)
                assertNotNull(event.title)
            }
        }
    }
}
