package io.legado.app.help.media

import io.legado.app.domain.model.MediaContentKind
import io.legado.app.domain.model.MediaProtocol
import io.legado.app.domain.model.ResolvedMediaVariant
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class CencMp4DecryptorTest {

    @Test
    fun testIsCandidate() {
        val candidate = ResolvedMediaVariant(
            id = "v1",
            title = "Test",
            uri = "https://example.com/video.mp4",
            contentKind = MediaContentKind.VIDEO,
            protocol = MediaProtocol.DIRECT,
            mimeType = "video/mp4",
            headers = emptyMap(),
            referer = "",
            expiresAt = null,
            downloadSupported = true,
            externalPlayerRequired = false,
            drmScheme = "clearkey",
            drmKeys = "66cc2a02f8818b771aad61e10002ebeb:59cbb6c451bdb3bdbdb48e600fd9e3b9",
        )
        assertTrue(CencMp4Decryptor.isCandidate(candidate))

        val hlsVariant = candidate.copy(
            uri = "https://example.com/playlist.m3u8",
            mimeType = "application/x-mpegURL",
        )
        assertFalse(CencMp4Decryptor.isCandidate(hlsVariant))

        val noDrm = candidate.copy(drmScheme = null)
        assertFalse(CencMp4Decryptor.isCandidate(noDrm))
    }

    @Test
    fun testExtractKey() {
        val keys = "66cc2a02f8818b771aad61e10002ebeb:59cbb6c451bdb3bdbdb48e600fd9e3b9"
        val keyBytes = CencMp4Decryptor.extractKey(keys, "66cc2a02f8818b771aad61e10002ebeb")
        assertNotNull(keyBytes)
        assertEquals(16, keyBytes!!.size)
        assertEquals(0x59.toByte(), keyBytes[0])
        assertEquals(0xb9.toByte(), keyBytes[15])
    }

    @Test
    fun testDecryptEpisode2Mp4IfExists() {
        val inputFile = File("episode2_cenc.mp4")
        if (!inputFile.exists()) return

        val outputFile = File.createTempFile("test_decrypted_", ".mp4")
        try {
            val drmKeys = "66cc2a02f8818b771aad61e10002ebeb:59cbb6c451bdb3bdbdb48e600fd9e3b9"
            val success = CencMp4Decryptor.decryptFile(inputFile, outputFile, drmKeys)
            assertTrue("Decryption should succeed", success)
            assertEquals("Output size must match input size", inputFile.length(), outputFile.length())

            val bytes = Files.readAllBytes(outputFile.toPath())
            val text = String(bytes.copyOfRange(0, minOf(bytes.size, 300_000)), Charsets.ISO_8859_1)
            assertTrue("Should contain hvc1", text.contains("hvc1"))
            assertTrue("Should contain mp4a", text.contains("mp4a"))
            assertFalse("Should no longer contain encv", text.contains("encv"))
            assertFalse("Should no longer contain enca", text.contains("enca"))
        } finally {
            outputFile.delete()
        }
    }
}
