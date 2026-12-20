package io.legado.app.data.repository

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.InetAddress

class AiToolNetworkGuardTest {

    @Test
    fun blocksLocalAndPrivateHostsAndAddresses() {
        assertTrue("localhost".isBlockedInternetFetchHost())
        assertTrue("api.localhost".isBlockedInternetFetchHost())
        assertTrue("printer.local".isBlockedInternetFetchHost())
        assertFalse("example.com".isBlockedInternetFetchHost())

        val blockedLiterals = listOf(
            "127.0.0.1",
            "10.0.0.5",
            "100.64.0.1",
            "169.254.169.254",
            "172.16.0.1",
            "192.168.1.10",
            "198.18.0.1",
            "::1",
            "fc00::1",
        )
        blockedLiterals.forEach { literal ->
            val addr = literal.toInetAddressIfLiteral()
            assertNotNull("Expected literal IP parse for $literal", addr)
            assertTrue("Expected $literal to be blocked", addr!!.isBlockedInternetFetchAddress())
        }

        val publicAddr = "93.184.216.34".toInetAddressIfLiteral()
        assertNotNull(publicAddr)
        assertFalse(publicAddr!!.isBlockedInternetFetchAddress())
        assertNull("example.com".toInetAddressIfLiteral())
    }

    @Test
    fun validateInternetFetchUrlAllowsPublicAndRejectsPrivateOrBadSchemes() {
        val publicResolver: (String) -> Array<InetAddress> = {
            arrayOf(InetAddress.getByName("93.184.216.34"))
        }
        assertTrue(validateInternetFetchUrl("https://example.com/a/b", publicResolver).isSuccess)
        assertTrue(validateInternetFetchUrl("ftp://example.com/file", publicResolver).isFailure)
        assertTrue(validateInternetFetchUrl("https://user:pass@example.com/", publicResolver).isFailure)
        assertTrue(validateInternetFetchUrl("http://localhost:8080/", publicResolver).isFailure)
        assertTrue(
            validateInternetFetchUrl("https://internal.example/") {
                arrayOf(InetAddress.getByName("10.1.2.3"))
            }.isFailure
        )
    }

    @Test
    fun readInternetBodyPreviewCapsBytesAndCleanTextNormalizesWhitespace() {
        val body = "abcdefghij".toResponseBody("text/plain; charset=utf-8".toMediaType())
        val preview = readInternetBodyPreview(body, maxBytes = 5)
        assertEquals("abcde", preview.text)
        assertTrue(preview.truncated)

        assertEquals("line 1\nline 2", cleanInternetPageText("  line\u00A0\t1  \n\n  line   2  "))
        assertEquals("def", "abcdefghi".excerptAround(index = 4, maxChars = 3))
    }

    @Test
    fun validatesPluginDraftPathsAndReadableContentTypes() {
        assertTrue(isUnsafeAgentVbookPluginPath("../secret.zip"))
        assertTrue(isUnsafeAgentVbookPluginPath("C:\\temp\\evil.zip"))
        assertFalse(isUnsafeAgentVbookPluginPath("/sdcard/plugins/demo.zip"))
        assertTrue(validateAgentVbookPluginInstallFilePath("/sdcard/plugins/demo.zip").name == "demo.zip")

        assertTrue(isReadableInternetContentType(null))
        assertTrue(isReadableInternetContentType("text/html; charset=utf-8"))
        assertTrue(isReadableInternetContentType("application/atom+xml"))
        assertFalse(isReadableInternetContentType("application/octet-stream"))
    }
}
