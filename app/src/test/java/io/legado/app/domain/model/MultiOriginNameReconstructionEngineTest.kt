package io.legado.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class MultiOriginNameReconstructionEngineTest {

    @Test
    fun testJapaneseNameReconstruction() {
        // Japanese surname + given name
        val uchihaSasuke = MultiOriginNameReconstructionEngine.tryReconstruct("宇智波佐助")
        assertNotNull(uchihaSasuke)
        assertEquals("Uchiha Sasuke", uchihaSasuke?.reconstructedName)
        assertEquals("japanese", uchihaSasuke?.origin)
        assertEquals("japanese_hepburn", uchihaSasuke?.namingStyle)

        val uzumakiNaruto = MultiOriginNameReconstructionEngine.tryReconstruct("漩涡鸣人")
        assertNotNull(uzumakiNaruto)
        assertEquals("Uzumaki Naruto", uzumakiNaruto?.reconstructedName)
        assertEquals("japanese", uzumakiNaruto?.origin)

        val hatakeKakashi = MultiOriginNameReconstructionEngine.tryReconstruct("旗木卡卡西")
        assertNotNull(hatakeKakashi)
        assertEquals("Hatake Kakashi", hatakeKakashi?.reconstructedName)

        // Japanese given names standalone
        val naruto = MultiOriginNameReconstructionEngine.tryReconstruct("鸣人")
        assertNotNull(naruto)
        assertEquals("Naruto", naruto?.reconstructedName)

        val sasuke = MultiOriginNameReconstructionEngine.tryReconstruct("佐助")
        assertNotNull(sasuke)
        assertEquals("Sasuke", sasuke?.reconstructedName)

        val luffy = MultiOriginNameReconstructionEngine.tryReconstruct("路飞")
        assertNotNull(luffy)
        assertEquals("Luffy", luffy?.reconstructedName)
    }

    @Test
    fun testKoreanNameReconstruction() {
        // 2-syllable Korean name: Hanja surname + Hanja given
        val kimHyun = MultiOriginNameReconstructionEngine.tryReconstruct("金铉")
        assertNotNull(kimHyun)
        assertEquals("Kim Hyun", kimHyun?.reconstructedName)
        assertEquals("korean", kimHyun?.origin)
        assertEquals("korean_revised", kimHyun?.namingStyle)

        // 3-syllable Korean name: Hanja surname + 2 Hanja given
        val sungJinWoo = MultiOriginNameReconstructionEngine.tryReconstruct("成振宇")
        assertNotNull(sungJinWoo)
        assertEquals("Sung Jin-Woo", sungJinWoo?.reconstructedName)
        assertEquals("korean", sungJinWoo?.origin)

        val kimTaeHyung = MultiOriginNameReconstructionEngine.tryReconstruct("金泰亨")
        assertNotNull(kimTaeHyung)
        assertEquals("Kim Tae-Hyung", kimTaeHyung?.reconstructedName)
    }

    @Test
    fun testWesternNameReconstruction() {
        // Dot separated
        val kleinMoretti = MultiOriginNameReconstructionEngine.tryReconstruct("克莱恩·莫雷蒂")
        assertNotNull(kleinMoretti)
        assertEquals("Klein Moretti", kleinMoretti?.reconstructedName)
        assertEquals("western", kleinMoretti?.origin)
        assertEquals("western_latin", kleinMoretti?.namingStyle)

        // Exact western names
        val klein = MultiOriginNameReconstructionEngine.tryReconstruct("克莱恩")
        assertNotNull(klein)
        assertEquals("Klein", klein?.reconstructedName)

        val medvedev = MultiOriginNameReconstructionEngine.tryReconstruct("梅杰夫")
        assertNotNull(medvedev)
        assertEquals("Medvedev", medvedev?.reconstructedName)

        val valstra = MultiOriginNameReconstructionEngine.tryReconstruct("瓦尔斯特拉")
        assertNotNull(valstra)
        assertEquals("Valstra", valstra?.reconstructedName)
    }

    @Test
    fun testNonForeignNameReturnsNull() {
        // Traditional Chinese names or ordinary words should return null
        val ordinary = MultiOriginNameReconstructionEngine.tryReconstruct("筑基期")
        assertNull(ordinary)

        val xiaoYan = MultiOriginNameReconstructionEngine.tryReconstruct("萧炎")
        assertNull(xiaoYan)
    }
}
