package io.legado.app.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.URLEncoder

class CookieJsonParserTest {

    @Test
    fun unwrapToken_decodesUrlEncodedJsonToken() {
        val rawJwt = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiIxMjM0NTY3ODkwIn0.dozjgN_pgeSTV"
        val jsonValue = """{"value":"$rawJwt","expired":1735689600}"""
        val encodedCookieValue = URLEncoder.encode(jsonValue, "UTF-8")

        val result = CookieJsonParser.unwrapToken(encodedCookieValue)
        assertEquals(rawJwt, result)
    }

    @Test
    fun unwrapToken_plainJwtReturnedDirectly() {
        val rawJwt = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiIxMjM0NTY3ODkwIn0.signature123"
        val result = CookieJsonParser.unwrapToken(rawJwt)
        assertEquals(rawJwt, result)
    }

    @Test
    fun resolveCredentialForProtocol_deepseek_resolvesUrlEncodedUserToken() {
        val rawJwt = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiJkZWVwc2Vla191c2VyIn0.sig456"
        val jsonCookie = """
            [
                {"name": "userToken", "value": "%7B%22value%22%3A%22$rawJwt%22%7D"},
                {"name": "other", "value": "123"}
            ]
        """.trimIndent()

        val credential = CookieJsonParser.resolveCredentialForProtocol("deepseek_web", jsonCookie)
        assertEquals(rawJwt, credential)
    }

    @Test
    fun resolveCredentialForProtocol_chatgpt_prefersJwtAccessToken() {
        val jwt = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiJjaGF0Z3B0X3VzZXIifQ.sig789"
        val cookieInput = """
            {
                "accessToken": "$jwt",
                "cookie": "__Secure-next-auth.session-token=sess123"
            }
        """.trimIndent()

        val credential = CookieJsonParser.resolveCredentialForProtocol("chatgpt_web", cookieInput)
        assertEquals(jwt, credential)
    }

    @Test
    fun resolveCredentialForProtocol_gemini_returnsCookieHeader() {
        val cookieInput = """
            [
                {"name": "__Secure-1PSID", "value": "psid_value_123"},
                {"name": "__Secure-1PSIDTS", "value": "ts_value_456"}
            ]
        """.trimIndent()

        val credential = CookieJsonParser.resolveCredentialForProtocol("gemini_web", cookieInput)
        assertNotNull(credential)
        assertTrue(credential!!.contains("__Secure-1PSID=psid_value_123"))
        assertTrue(credential.contains("__Secure-1PSIDTS=ts_value_456"))
    }
}
