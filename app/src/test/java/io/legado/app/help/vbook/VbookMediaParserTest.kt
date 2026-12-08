package io.legado.app.help.vbook

import io.legado.app.domain.model.MediaContentKind
import io.legado.app.domain.model.MediaProtocol
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import splitties.init.injectAsAppCtx
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class, sdk = [35])
class VbookMediaParserTest {

    @Before
    fun setup() {
        val app = org.robolectric.RuntimeEnvironment.getApplication()
        app.injectAsAppCtx()
    }

    @Test
    fun `parses video server and track with headers subtitles and audio tracks`() {
        val servers = VbookMediaParser.parseServers(
            json = """
                [
                  {"name": "Vietsub", "type": "section"},
                  {"title": "1080p", "data": "https://cdn.test/master.m3u8"}
                ]
            """.trimIndent(),
            fallbackUrl = "https://video.test/episode/1",
        )

        assertEquals(1, servers.size)
        val parsed = VbookMediaParser.parseTrack(
            json = """
                {
                  "data": "https://cdn.test/master.m3u8?expires=2000000000",
                  "type": "native",
                  "headers": {
                    "User-Agent": "VBook Test",
                    "Referer": "https://video.test/"
                  },
                  "subtitles": [
                    {
                      "label": "Tiếng Việt",
                      "lang": "vi",
                      "url": "https://cdn.test/subtitle.vtt",
                      "default": true
                    }
                  ],
                  "audioTracks": [
                    {
                      "label": "Thuyết minh",
                      "language": "vi",
                      "url": "https://cdn.test/audio.m4a"
                    }
                  ]
                }
            """.trimIndent(),
            candidate = servers.single(),
            defaultKind = MediaContentKind.VIDEO,
            idPrefix = "episode-1",
        )

        val variant = parsed.variants.single()
        assertEquals(MediaProtocol.HLS, variant.protocol)
        assertEquals(MediaContentKind.VIDEO, variant.contentKind)
        assertEquals("application/x-mpegURL", variant.mimeType)
        assertEquals("https://video.test/", variant.referer)
        assertEquals(2_000_000_000_000L, variant.expiresAt)
        assertTrue(variant.downloadSupported)
        assertFalse(variant.externalPlayerRequired)
        assertEquals("text/vtt", parsed.subtitles.single().mimeType)
        assertTrue(parsed.subtitles.single().isDefault)
        assertEquals("audio/mp4", parsed.audioTracks.single().mimeType)
    }

    @Test
    fun `marks iframe as external and not downloadable`() {
        val candidate = VbookMediaParser.ServerCandidate(
            title = "Embed",
            data = "https://player.test/embed/123",
            headers = emptyMap(),
        )

        val parsed = VbookMediaParser.parseTrack(
            json = """
                {
                  "data": "https://player.test/embed/123",
                  "type": "iframe"
                }
            """.trimIndent(),
            candidate = candidate,
            defaultKind = MediaContentKind.VIDEO,
            idPrefix = "episode-2",
        )

        assertEquals(MediaProtocol.IFRAME, parsed.variants.single().protocol)
        assertTrue(parsed.variants.single().externalPlayerRequired)
        assertFalse(parsed.variants.single().downloadSupported)
    }

    @Test
    fun `discovers direct audiobook URL from track result`() {
        val candidate = VbookMediaParser.ServerCandidate(
            title = "64 kbps",
            data = "chapter-1",
            headers = mapOf("Referer" to "https://audio.test/"),
        )

        val parsed = VbookMediaParser.parseTrack(
            json = """
                {
                  "sources": [
                    {
                      "quality": "64 kbps",
                      "url": "https://cdn.test/book/chapter-1.m4a"
                    },
                    {
                      "quality": "128 kbps",
                      "url": "https://cdn.test/book/chapter-1.mp3"
                    }
                  ]
                }
            """.trimIndent(),
            candidate = candidate,
            defaultKind = MediaContentKind.UNKNOWN,
            idPrefix = "audio-1",
        )

        assertEquals(2, parsed.variants.size)
        assertTrue(parsed.variants.all { it.contentKind == MediaContentKind.AUDIO })
        assertTrue(parsed.variants.all { it.protocol == MediaProtocol.DIRECT })
        assertTrue(parsed.variants.all { it.downloadSupported })
        assertEquals(setOf("audio/mp4", "audio/mpeg"), parsed.variants.map { it.mimeType }.toSet())
    }

    @Test
    fun `uses direct chapter URL when chap response has no usable server`() {
        val servers = VbookMediaParser.parseServers(
            json = """[{"name":"Server","type":"section"}]""",
            fallbackUrl = "https://cdn.test/video.mp4",
        )
        val parsed = VbookMediaParser.parseTrack(
            json = "null",
            candidate = servers.single(),
            defaultKind = MediaContentKind.VIDEO,
            idPrefix = "fallback",
        )

        assertEquals("https://cdn.test/video.mp4", parsed.variants.single().uri)
        assertEquals(MediaProtocol.DIRECT, parsed.variants.single().protocol)
    }

    @Test
    fun `parses raw m3u8 playlist manifest into cached HLS variant`() {
        val rawManifest = """
            #EXTM3U
            #EXT-X-VERSION:4
            #EXT-X-TARGETDURATION:10
            #EXT-X-MEDIA-SEQUENCE:0
            #EXTINF:10.0,
            https://cdn.test/segment0.ts
            #EXT-X-ENDLIST
        """.trimIndent()

        val candidate = VbookMediaParser.ServerCandidate(
            title = "AV Server",
            data = "avs:track:dummy",
            headers = mapOf("Referer" to "https://animevietsub.sale/"),
        )

        val parsed = VbookMediaParser.parseTrack(
            json = """
                {
                  "data": ${com.google.gson.Gson().toJson(rawManifest)},
                  "type": "native",
                  "mimeType": "application/x-mpegURL",
                  "headers": {
                    "Referer": "https://stream.googleapiscdn.com/player/test"
                  }
                }
            """.trimIndent(),
            candidate = candidate,
            defaultKind = MediaContentKind.VIDEO,
            idPrefix = "avs-test-1",
        )

        assertEquals(1, parsed.variants.size)
        val variant = parsed.variants.single()
        assertEquals(MediaProtocol.HLS, variant.protocol)
        assertEquals(MediaContentKind.VIDEO, variant.contentKind)
        assertTrue(variant.uri.startsWith("file:/"))
        assertTrue(variant.uri.endsWith(".m3u8"))
        val cachedFile = File(java.net.URI(variant.uri))
        assertTrue(cachedFile.isFile)
        assertTrue(cachedFile.readText().contains("#EXTM3U"))
    }

    @Test
    fun `parses Bilibili style dash video with audios array into audioTracks`() {
        val candidate = VbookMediaParser.ServerCandidate(
            title = "Bilibili DASH",
            data = "https://www.bilibili.tv/play/123",
            headers = mapOf("Referer" to "https://www.bilibili.tv/"),
        )

        val parsed = VbookMediaParser.parseTrack(
            json = """
                {
                  "data": "https://cdn.bilibili.tv/video_1080p.mp4",
                  "type": "native",
                  "mimeType": "video/mp4",
                  "headers": {
                    "Referer": "https://www.bilibili.tv/",
                    "User-Agent": "Mozilla/5.0"
                  },
                  "audios": [
                    {
                      "data": "https://cdn.bilibili.tv/audio_128k.mp4",
                      "type": "audio/mp4",
                      "label": "Audio 128 kbps"
                    },
                    {
                      "data": "https://cdn.bilibili.tv/audio_320k.mp4",
                      "type": "audio/mp4",
                      "label": "Audio 320 kbps"
                    }
                  ]
                }
            """.trimIndent(),
            candidate = candidate,
            defaultKind = MediaContentKind.VIDEO,
            idPrefix = "bili-test-1",
        )

        assertEquals(1, parsed.variants.size)
        val variant = parsed.variants.single()
        assertEquals("https://cdn.bilibili.tv/video_1080p.mp4", variant.uri)
        assertEquals(MediaContentKind.VIDEO, variant.contentKind)

        assertEquals(2, parsed.audioTracks.size)
        assertEquals("https://cdn.bilibili.tv/audio_128k.mp4", parsed.audioTracks[0].uri)
        assertEquals("Audio 128 kbps", parsed.audioTracks[0].label)
        assertEquals("https://cdn.bilibili.tv/audio_320k.mp4", parsed.audioTracks[1].uri)
        assertEquals("Audio 320 kbps", parsed.audioTracks[1].label)
    }

    @Test
    fun `parses Hongguo style ClearKey DRM into drmScheme and drmKeys`() {
        val candidate = VbookMediaParser.ServerCandidate(
            title = "Hongguo ClearKey",
            data = "https://hongguoduanju.com/player/123/456",
            headers = mapOf("Referer" to "https://hongguoduanju.com/"),
        )

        val parsed = VbookMediaParser.parseTrack(
            json = """
                {
                  "data": "https://v26-reading-video.fqnovelvod.com/video.mp4",
                  "type": "native",
                  "mimeType": "video/mp4",
                  "headers": {
                    "User-Agent": "Mozilla/5.0"
                  },
                  "drm": {
                    "scheme": "clearkey",
                    "keys": "0123456789abcdef0123456789abcdef:fedcba9876543210fedcba9876543210"
                  }
                }
            """.trimIndent(),
            candidate = candidate,
            defaultKind = MediaContentKind.VIDEO,
            idPrefix = "hg-test-1",
        )

        assertEquals(1, parsed.variants.size)
        val variant = parsed.variants.single()
        assertEquals("https://v26-reading-video.fqnovelvod.com/video.mp4", variant.uri)
        assertEquals("clearkey", variant.drmScheme)
        assertEquals("0123456789abcdef0123456789abcdef:fedcba9876543210fedcba9876543210", variant.drmKeys)
        assertEquals("", variant.referer)
    }

    @Test
    fun `parses Hongguo double url encoded data uri with embedded base64 mp4 segment`() {
        val dummyMp4Bytes = byteArrayOf(
            0x00, 0x00, 0x00, 0x20, 0x66, 0x74, 0x79, 0x70, 0x69, 0x73, 0x6f, 0x6d,
            0xFB.toByte(), 0xFF.toByte(), 0xBF.toByte(), 0x00
        )
        val dummyMp4Base64 = java.util.Base64.getEncoder().encodeToString(dummyMp4Bytes)
        // Ensure dummy base64 contains '+' to test '+' preservation across URLDecoder
        assertTrue(dummyMp4Base64.contains('+'))
        val rawPlaylist = """
            #EXTM3U
            #EXT-X-VERSION:7
            #EXT-X-TARGETDURATION:95
            #EXT-X-MEDIA-SEQUENCE:0
            #EXTINF:94.808,
            data:video/mp4;base64,$dummyMp4Base64
            #EXT-X-ENDLIST
        """.trimIndent()

        // Double URL encode like Hongguo's cenc.js
        val firstEncode = java.net.URLEncoder.encode(rawPlaylist, "UTF-8")
        val doubleEncoded = java.net.URLEncoder.encode(firstEncode, "UTF-8")
        val dataUri = "data:application/x-mpegURL,$doubleEncoded"

        val candidate = VbookMediaParser.ServerCandidate(
            title = "Hongguo CENC Episode 2",
            data = "https://hongguoduanju.com/player/7696744349203188760/2",
            headers = mapOf("Referer" to "https://hongguoduanju.com/"),
        )

        val parsed = VbookMediaParser.parseTrack(
            json = com.google.gson.Gson().toJson(dataUri),
            candidate = candidate,
            defaultKind = MediaContentKind.VIDEO,
            idPrefix = "hg-ep2",
        )

        assertEquals(1, parsed.variants.size)
        val variant = parsed.variants.single()
        assertEquals(MediaProtocol.DIRECT, variant.protocol)
        assertEquals(MediaContentKind.VIDEO, variant.contentKind)
        assertEquals("video/mp4", variant.mimeType)
        assertTrue(variant.uri.startsWith("file:/"))
        assertTrue(variant.uri.endsWith(".mp4"))
        val cachedFile = File(java.net.URI(variant.uri))
        assertTrue(cachedFile.isFile)
        val cachedBytes = cachedFile.readBytes()
        assertTrue(cachedBytes.contentEquals(dummyMp4Bytes))
    }
}
