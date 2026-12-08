package io.legado.app.model.tts

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VieNeuPhonemizerTest {

    @Test
    fun testEmotionTags() {
        val input = "Xin chào các bạn [cười] mình là trợ lý đọc sách [thở dài]."
        val result = VieNeuPhonemizer.phonemize(input)
        assertTrue("Emotion 1 phải được bảo lưu", result.contains("①"))
        assertTrue("Emotion 2 phải được bảo lưu", result.contains("②"))
    }

    @Test
    fun testToneDecomposition() {
        // Test 6 tones: ngang, huyền (2), sắc (ɜ), hỏi (4), ngã (5), nặng (6)
        val input = "ba bà bá bả bã bạ"
        val result = VieNeuPhonemizer.phonemize(input)
        assertTrue("Huyền phải chứa 2", result.contains("2"))
        assertTrue("Sắc phải chứa ɜ", result.contains("ɜ"))
        assertTrue("Hỏi phải chứa 4", result.contains("4"))
        assertTrue("Ngã phải chứa 5", result.contains("5"))
        assertTrue("Nặng phải chứa 6", result.contains("6"))
    }

    @Test
    fun testVietnameseSyllables() {
        val input = "Liên tục năm năm"
        val result = VieNeuPhonemizer.phonemize(input)
        assertTrue("Liên phải phiên âm thành lˈiɛn", result.contains("lˈiɛn"))
        assertTrue("tục phải phiên âm thành t̪ˈu6c", result.contains("t̪ˈu6c"))
    }

    @Test
    fun testInitialConsonants() {
        val input = "đường người nhìn trời chân rất xa dã xà"
        val result = VieNeuPhonemizer.phonemize(input)
        assertTrue("đ phải chuyển thành ɗ", result.contains("ɗ"))
        assertTrue("ng phải chuyển thành ŋ", result.contains("ŋ"))
        assertTrue("nh phải chuyển thành ɲ", result.contains("ɲ"))
        assertTrue("tr và ch phải chuyển thành tʃ", result.contains("tʃ"))
        assertTrue("x trong rất xa phải chuyển thành s", result.contains("sˈaː"))
        assertTrue("x trong dã xà phải chuyển thành s (sˈaː2)", result.contains("sˈaː2"))
    }

    @Test
    fun testVietnamesePhoneticsSeaG2pAlignment() {
        // 1. anh/ach must match Sea-G2P native 'e-'
        val anhAch = VieNeuPhonemizer.phonemize("chiến tranh cuốn sách")
        assertTrue("tranh phải phiên âm thành tʃˈe-ɲ", anhAch.contains("tʃˈe-ɲ"))
        assertTrue("sách phải phiên âm thành sˈe-ɜc", anhAch.contains("sˈe-ɜc"))

        // 2. Open glide syllables
        val openGlides = VieNeuPhonemizer.phonemize("rất khỏe hoa huế thuê thủy duy trì")
        assertTrue("khỏe phải chứa xwˈɛ4", openGlides.contains("xwˈɛ4"))
        assertTrue("hoa phải chứa hwˈaː", openGlides.contains("hwˈaː"))
        assertTrue("huế phải chứa hwˈeɜ", openGlides.contains("hwˈeɜ"))
        assertTrue("thuê phải chứa twˈe", openGlides.contains("twˈe"))
        assertTrue("thủy phải chứa twˈi4", openGlides.contains("twˈi4"))
        assertTrue("duy phải chứa zwˈi", openGlides.contains("zwˈi"))

        // 3. 'gì' must be zˈi2, NOT ɣ (ghì)
        val giTest = VieNeuPhonemizer.phonemize("Chuyện gì thế?")
        assertTrue("gì phải phiên âm thành zˈi2", giTest.contains("zˈi2"))
        assertFalse("gì không được phát âm thành ɣ", giTest.contains("ɣˈi2"))

        // 4. 'thuở' must be twˈəː4
        val thuoTest = VieNeuPhonemizer.phonemize("thuở bé")
        assertTrue("thuở phải phiên âm thành twˈəː4", thuoTest.contains("twˈəː4"))
    }

    @Test
    fun testSymbolsAndNumbers() {
        val input = "Chương 1: Tăng trưởng 10% và tỷ lệ 1/14"
        val result = VieNeuPhonemizer.phonemize(input)
        assertTrue("10% phải mở rộng thành mười phần trăm", result.contains("mˈyə2j") && result.contains("fˈə2n") && result.contains("tʃˈam"))
        assertTrue("Chương 1: phải có dấu phẩy", result.contains("tʃˈyəŋ mˈo6t̪,"))
        assertTrue("1/14 phải mở rộng thành một trên mười bốn", result.contains("mˈo6t̪ tʃˈen mˈyə2j bˈoɜn"))
    }

    @Test
    fun testForeignWordsSyllabified() {
        val input = "Uchiha Jin Hokage Dragon"
        val result = VieNeuPhonemizer.phonemize(input)
        assertTrue("Uchiha phải có trọng âm 'ˈ'", result.contains("ˈu") && result.contains("ˈa"))
        assertTrue("Jin phải phiên âm zˈin", result.contains("zˈin"))
        assertTrue("Hokage và Dragon phải dùng script ɡ (U+0261) của VieNeu", result.contains("ɡ"))
    }

    @Test
    fun testAcronymSpellout() {
        val input = "Đạt cấp VIP nhận thêm 500 EXP"
        val result = VieNeuPhonemizer.phonemize(input)
        assertTrue("EXP phải được đánh vần thành I Ích Pi", result.contains("ˈi") && (result.contains("ˈiɜc") || result.contains("ˈitʃ")) && result.contains("pˈi"))

        // Words in READ_AS_WORD_ACRONYMS must NOT be spell-out
        val words = VieNeuPhonemizer.phonemize("Cắm FLAG tiêu diệt BOSS nhận BUFF")
        assertFalse("FLAG không được spellout thành Ép E lờ", words.contains("ˈep"))
        assertFalse("BOSS không được spellout thành Bi Ô", words.contains("bˈi"))
    }

    @Test
    fun testFinalConsonantsSeaG2pParity() {
        val input = "thu hoạch được nước việc các khác học"
        val result = VieNeuPhonemizer.phonemize(input)
        assertTrue("được phải kết thúc bằng c và stress ˈ (ɗˈyə6c)", result.contains("ɗˈyə6c"))
        assertTrue("nước phải kết thúc bằng c (nˈyəɜc)", result.contains("nˈyəɜc"))
        assertTrue("việc phải kết thúc bằng c (vˈiɛ6c)", result.contains("vˈiɛ6c"))
        assertTrue("các phải kết thúc bằng c và stress ˈ (kˈaːɜc)", result.contains("kˈaːɜc"))
        assertTrue("học phải kết thúc bằng k sau o (hˈɔ6k)", result.contains("hˈɔ6k"))
    }

    @Test
    fun testDecimalAndLargeNumbers() {
        // Decimal numbers with space around dot
        val decimalInput = "Thân cao 6. 33 thước Anh (193 centimet) thể trọng 210 pound"
        val decimalResult = VieNeuPhonemizer.phonemize(decimalInput)
        assertTrue("6. 33 phải đọc thành sáu phẩy ba mươi ba", decimalResult.contains("sˈaɜw fˈəɪ4 bˈaː mˈyəj bˈaː"))
        assertTrue("193 phải đọc thành một trăm chín mươi ba", decimalResult.contains("mˈo6t̪ tʃˈam tʃˈiɜn mˈyəj bˈaː"))
        assertTrue("210 phải đọc thành hai trăm mười", decimalResult.contains("hˈaːj tʃˈam mˈyə2j"))
    }

    @Test
    fun testCompoundHyphensAndMiddleDots() {
        val input = "95 ki-lô-gam và Garvin · Kim cùng Gigi · Hadid"
        val result = VieNeuPhonemizer.phonemize(input)
        assertTrue("ki-lô-gam phải được tách thành ki lô gam", result.contains("kˈi lˈo ɣˈaːm"))
        assertFalse("Không được chứa ký tự Middle Dot · lạ", result.contains("·"))
    }

    @Test
    fun testVietnameseSpecialEdgeCases() {
        val input = "giết giếng giữ gìn cái xoong trên boong tàu chim oanh kế hoạch"
        val result = VieNeuPhonemizer.phonemize(input)
        assertTrue("giết phải có nguyên âm iɛ (diết)", result.contains("zˈiɛɜt̪"))
        assertTrue("giếng phải có nguyên âm iɛ (diếng)", result.contains("zˈiɛɜŋ"))
        assertTrue("gìn phải bắt đầu bằng z (dìn)", result.contains("zˈi2n"))
        assertTrue("xoong phải phiên âm sˈɔŋ với x->s", result.contains("sˈɔŋ"))
        assertTrue("boong phải phiên âm đủ bˈɔŋ", result.contains("bˈɔŋ"))
        assertTrue("oanh phải phiên âm wˈe-ɲ", result.contains("wˈe-ɲ"))
        assertTrue("hoạch phải phiên âm hwˈe-6c", result.contains("hwˈe-6c"))
    }

    @Test
    fun testTargetSentenceP135SeaG2pParity() {
        val input = "Nhìn thấy tất cả mọi người vào chỗ, thôn trưởng hài lòng mắt nhìn tất cả mọi người."
        val expected = "ɲˈi2n tˈəɪɜ t̪ˈəɜt̪ kˈaː4 mˈɔ6j ŋˈyə2j vˈaː2w tʃˈo5, tˈon tʃˈyə4ŋ hˈaː2j lˈɔ2ŋ mˈaɜt̪ ɲˈi2n t̪ˈəɜt̪ kˈaː4 mˈɔ6j ŋˈyə2j."
        val actual = VieNeuPhonemizer.phonemize(input)
        assertEquals("Đoạn 16 Chương 5 phải đạt 100% parity với Sea-G2P", expected, actual)
    }
}
