package io.legado.app.data.repository.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QwenWebHandlerTest {

    private val handler = QwenWebHandler()

    @Test
    fun parseNativeCumulativeOutput() {
        val json = """{"output":{"text":"Tiêu Viêm thở dài một hơi"}}"""
        val chunk = handler.parseQwenStreamData(json)
        assertNotNull(chunk)
        assertEquals("Tiêu Viêm thở dài một hơi", chunk!!.text)
        assertFalse(chunk.isDelta)
    }

    @Test
    fun parseOpenAiDeltaOutput() {
        val json = """{"choices":[{"delta":{"content":" rồi nói."}}]}"""
        val chunk = handler.parseQwenStreamData(json)
        assertNotNull(chunk)
        assertEquals(" rồi nói.", chunk!!.text)
        assertTrue(chunk.isDelta)
    }

    @Test
    fun parsePayloadOutput() {
        val json = """{"payload":{"output":{"text":"Đấu Khí đại lục"}}}"""
        val chunk = handler.parseQwenStreamData(json)
        assertNotNull(chunk)
        assertEquals("Đấu Khí đại lục", chunk!!.text)
        assertFalse(chunk.isDelta)
    }

    @Test
    fun cumulativeDeltaCalculation() {
        // Simulating the cumulative stream calculation logic
        val streamChunks = listOf(
            "Tiêu Viêm",
            "Tiêu Viêm thở dài",
            "Tiêu Viêm thở dài một hơi",
            "Tiêu Viêm thở dài một hơi, rồi nhìn về phía chân trời."
        )

        val emittedDeltas = mutableListOf<String>()
        var lastEmittedText = ""

        for (chunk in streamChunks) {
            if (chunk.startsWith(lastEmittedText)) {
                val delta = chunk.substring(lastEmittedText.length)
                if (delta.isNotEmpty()) {
                    emittedDeltas.add(delta)
                    lastEmittedText = chunk
                }
            }
        }

        assertEquals(
            listOf(
                "Tiêu Viêm",
                " thở dài",
                " một hơi",
                ", rồi nhìn về phía chân trời."
            ),
            emittedDeltas
        )
        assertEquals(
            "Tiêu Viêm thở dài một hơi, rồi nhìn về phía chân trời.",
            emittedDeltas.joinToString("")
        )
    }

    @Test
    fun testParseQwenDeltaWithFunctionRoleDropsContent() {
        val json = """{"choices":[{"delta":{"role":"function","content":"{\"search_result\": \"...\"}"}}]}"""
        val chunk = handler.parseQwenStreamData(json)
        assertNotNull(chunk)
        assertTrue(chunk!!.isFunctionCall)
    }

    @Test
    fun testParseQwenDeltaWithReasoningContent() {
        val json = """{"choices":[{"delta":{"content":"Câu trả lời","reasoning_content":"Suy luận Qwen"}}]}"""
        val chunk = handler.parseQwenStreamData(json)
        assertNotNull(chunk)
        assertEquals("Câu trả lời", chunk!!.text)
        assertEquals("Suy luận Qwen", chunk.reasoning)
        assertTrue(chunk.isDelta)
        assertFalse(chunk.isFunctionCall)
    }

    @Test
    fun testIsWafChallengeDetection() {
        assertTrue(QwenWebHandler.isWafChallenge("<html><head><title>Verification</title></head><body>AliyunCaptcha CF_APP_WAF</body></html>"))
        assertTrue(QwenWebHandler.isWafChallenge("{\"code\":\"FAIL_SYS_USER_VALIDATE\"}"))
        assertFalse(QwenWebHandler.isWafChallenge("{\"choices\":[{\"delta\":{\"content\":\"Hello\"}}]}"))
    }

    @Test
    fun testBuildCookieHeader() {
        val cookie = "auth-session=abc; token=old_token; ssxmod_itna=xyz"
        val header = QwenWebHandler.buildCookieHeader(cookie, "new_jwt_token")
        assertTrue(header.contains("auth-session=abc"))
        assertTrue(header.contains("ssxmod_itna="))
        assertTrue(header.contains("ssxmod_itna2="))
        assertTrue(header.contains("token=new_jwt_token"))
        assertFalse(header.contains("old_token"))
    }

    @Test
    fun testDeduplicateCookies() {
        val raw = "cna=123; auth-session=abc; cna=456; ssxmod_itna=old_sig; x5sec=sec_val"
        val map = QwenWebHandler.deduplicateCookies(raw)
        assertEquals("456", map["cna"])
        assertEquals("abc", map["auth-session"])
        assertEquals("sec_val", map["x5sec"])
        assertFalse(map.containsKey("ssxmod_itna"))
    }

    @Test
    fun testNormalizeModel() {
        assertEquals("qwen3.7-plus", handler.normalizeModel("qwen-max"))
        assertEquals("qwen3.7-plus", handler.normalizeModel("QWEN_MAX"))
        assertEquals("qwen3.7-plus", handler.normalizeModel(""))
        assertEquals("qwen3.7-plus", handler.normalizeModel("qwen-plus"))
        assertEquals("qwen3.7-plus", handler.normalizeModel("qwen-turbo"))
        assertEquals("qwen3.7-plus", handler.normalizeModel("qwen-2.5-72b"))
        assertEquals("qwen3.8-omni-flash", handler.normalizeModel("qwen-omni"))
        assertEquals("custom-model-id", handler.normalizeModel("custom-model-id"))
    }

    @Test
    fun testExtractPunishUrl() {
        val json = """{"ret":["FAIL_SYS_USER_VALIDATE"],"data":{"url":"https://chat.qwen.ai:443//api/v2/chat/completions/_____tmd_____/punish?x5secdata=xyz123"}}"""
        val url = QwenWebHandler.extractPunishUrl(json)
        assertNotNull(url)
        assertEquals("https://chat.qwen.ai:443//api/v2/chat/completions/_____tmd_____/punish?x5secdata=xyz123", url)

        val rawText = "Error: blocked at https://chat.qwen.ai/punish?x5secdata=abc456"
        val textUrl = QwenWebHandler.extractPunishUrl(rawText)
        assertNotNull(textUrl)
        assertEquals("https://chat.qwen.ai/punish?x5secdata=abc456", textUrl)
    }

    @Test
    fun testUpdateCredentialWithNewToken() {
        val jsonCred = """{"token":"old_tok","cookie":"refresh_token=old_ref; other=123"}"""
        val updated = handler.updateCredentialWithNewToken(jsonCred, "new_tok", "new_ref")
        assertTrue(updated.contains("\"token\":\"new_tok\""))
        assertTrue(updated.contains("refresh_token=new_ref"))
        assertTrue(updated.contains("other=123"))
    }

    @Test
    fun testIsJwtExpiringSoon() {
        val nowSec = System.currentTimeMillis() / 1000L
        val expiredExp = nowSec - 100
        val payloadExpired = """{"exp":$expiredExp}"""
        val b64Expired = java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(payloadExpired.toByteArray())
        val tokenExpired = "header.$b64Expired.sig"
        assertTrue(handler.isJwtExpiringSoon(tokenExpired))

        val futureExp = nowSec + 3600
        val payloadValid = """{"exp":$futureExp}"""
        val b64Valid = java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(payloadValid.toByteArray())
        val tokenValid = "header.$b64Valid.sig"
        assertFalse(handler.isJwtExpiringSoon(tokenValid))
    }
}
