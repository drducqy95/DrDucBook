package io.legado.app.domain.game.east

import io.legado.app.domain.game.core.model.CausalCategory
import io.legado.app.domain.game.core.model.CausalSeedStatus
import io.legado.app.domain.game.east.engine.EastCausalRippleEngine
import io.legado.app.domain.game.east.engine.EastCausalRippleType
import org.junit.Assert.*
import org.junit.Test

class EastCausalRippleTest {

    @Test
    fun testAll4CausalRipples_incubationAndBloom() {
        val types = EastCausalRippleType.entries
        assertEquals(4, types.size)

        // 1. Cứu người báo ân (ủ mầm 18 năm)
        val seedKindness = EastCausalRippleEngine.plantEastRippleSeed(
            type = EastCausalRippleType.KINDNESS_REPAID,
            initiatorEntityId = "player_01",
            targetEntityId = "mortal_saved",
            plantedYear = 10,
            detailContext = "Cứu phàm nhân tại Lạc Hà Thôn"
        )
        assertEquals(18, seedKindness.incubationYears)
        assertEquals(28, seedKindness.bloomTargetYear)
        assertEquals(CausalCategory.SOCIAL_AND_DESTINY, seedKindness.category)

        // Trổ quả
        val eventKindness = EastCausalRippleEngine.resolveRippleBloom(seedKindness, 28, 5)
        assertTrue(eventKindness.title.contains("Nhân Quả Hội Tụ"))
        assertTrue(eventKindness.description.contains("Lạc Hà Thôn"))

        // 2. Diệt môn báo thù (ủ mầm 25 năm)
        val seedVendetta = EastCausalRippleEngine.plantEastRippleSeed(
            type = EastCausalRippleType.DEEP_VENDETTA,
            initiatorEntityId = "player_01",
            targetEntityId = "prodigy_avenger",
            plantedYear = 5,
            detailContext = "Diệt môn Huyết Sát Tông"
        )
        assertEquals(25, seedVendetta.incubationYears)
        assertEquals(30, seedVendetta.bloomTargetYear)
        assertEquals(4, EastCausalRippleEngine.resolveRippleBloom(seedVendetta, 30, 1).tier)

        // 3. Tham lam kiệt mạch (5 năm)
        val seedGreed = EastCausalRippleEngine.plantEastRippleSeed(
            type = EastCausalRippleType.GREED_SPIRIT_DRAIN,
            initiatorEntityId = "player_01",
            plantedYear = 20,
            detailContext = "Đào cạn linh khoáng U Minh Cốc"
        )
        assertEquals(5, seedGreed.incubationYears)
        assertEquals(25, seedGreed.bloomTargetYear)

        // 4. Từ bi nuôi ma (10 năm)
        val seedMercy = EastCausalRippleEngine.plantEastRippleSeed(
            type = EastCausalRippleType.MERCY_TO_DEMON,
            initiatorEntityId = "player_01",
            plantedYear = 15,
            detailContext = "Tha chết cho Hắc Y Tà Tu"
        )
        assertEquals(10, seedMercy.incubationYears)
        assertEquals(25, seedMercy.bloomTargetYear)
    }
}
