package io.legado.app.help.book

import io.legado.app.data.entities.ReplaceRule
import io.legado.app.exception.RegexTimeoutException
import io.legado.app.help.dict.DictZipReader
import io.legado.app.nativecore.DrDucNativeBridge
import io.legado.app.utils.replace
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.Deflater

class DictZipAndReplaceRuleParityTest {

    @Test
    fun dictZipReaderReadsAcrossMultipleChunks() {
        val tmp = File.createTempFile("drduc_test_", ".dict.dz")
        try {
            val payload = ByteArray(6000) { i -> ('A'.code + (i % 26)).toByte() }
            writeSyntheticDictZip(tmp, payload, chlen = 1024)

            DictZipReader(tmp).use { reader ->
                assertEquals(1024, reader.chlen)
                assertEquals(6, reader.chcnt)
                val slice = reader.read(900L, 1500)
                assertArrayEquals(payload.copyOfRange(900, 2400), slice)
                val repeat = reader.read(1024L, 64)
                assertArrayEquals(payload.copyOfRange(1024, 1088), repeat)
            }
        } finally {
            tmp.delete()
        }
    }

    @Test
    fun replaceRulesBinaryEncodingMatchesRustFormat() {
        val rules = listOf(
            ReplaceRule(pattern = "alpha", replacement = "beta", isRegex = false),
            ReplaceRule(pattern = "(\\d+)章", replacement = "Chương $1", isRegex = true),
        )
        val encoded = encodeReplaceRulesBinary(rules)
        assertTrue(encoded != null && encoded.size > 16)
        if (DrDucNativeBridge.isAvailable) {
            val out = DrDucNativeBridge.applyReplaceRulesBatch("alpha 12章", encoded!!)
            assertEquals("beta Chương 12", out)
        }
    }

    @Test(expected = RegexTimeoutException::class)
    fun catastrophicRegexThrowsTimeoutCooperativelyWithoutProcessRestart() {
        // Nested quantifier pattern verified to defeat JDK 21 Pattern optimizations and trigger cooperative abort at ~100ms
        val evil = Regex("((a+)*)+b")
        val input = "a".repeat(40) + "!b"
        input.replace(evil, "x", timeout = 100L)
    }

    @Test
    fun dictZipReaderSkipsOptionalFnameFcommentAndFhcrcHeaders() {
        val tmp = File.createTempFile("drduc_fname_test_", ".dict.dz")
        try {
            val payload = ("Xin chào thế giới từ điển nén! ").repeat(120).toByteArray(Charsets.UTF_8)
            writeSyntheticDictZip(
                target = tmp,
                payload = payload,
                chlen = 1024,
                fname = "star_trungviet.dict",
                fcomment = "RFC1952 comment",
                includeFhcrc = true,
            )

            DictZipReader(tmp).use { reader ->
                assertEquals(1024, reader.chlen)
                val slice = reader.read(900L, 600)
                assertArrayEquals(payload.copyOfRange(900, 1500), slice)
            }
        } finally {
            tmp.delete()
        }
    }

    @Test
    fun replaceRuleSegmentationAndBinaryResultDecodeCorrectly() {
        val rules = listOf(
            ReplaceRule(pattern = "alpha", replacement = "beta", isRegex = false),
            ReplaceRule(pattern = "(\\d+)章", replacement = "Chương $1", isRegex = true),
            ReplaceRule(pattern = "(foo)", replacement = "@js:result.toUpperCase()", isRegex = true),
            ReplaceRule(pattern = "gamma", replacement = "delta", isRegex = false),
        )
        val segments = partitionReplaceRuleSegments(rules)
        assertEquals(3, segments.size)
        assertTrue(segments[0] is ReplaceRuleSegment.RustSpan)
        assertEquals(2, (segments[0] as ReplaceRuleSegment.RustSpan).rules.size)
        assertTrue(segments[1] is ReplaceRuleSegment.KotlinRule)
        assertTrue(segments[2] is ReplaceRuleSegment.RustSpan)

        // Verify `[u32 count][u32 idx...][utf8]` decoding used by compiled Rust handle
        val textBytes = "beta Chương 12".toByteArray(Charsets.UTF_8)
        val encoded = ByteArrayOutputStream()
        fun writeLe32(v: Int) {
            encoded.write(v and 0xFF)
            encoded.write((v ushr 8) and 0xFF)
            encoded.write((v ushr 16) and 0xFF)
            encoded.write((v ushr 24) and 0xFF)
        }
        writeLe32(2)
        writeLe32(0)
        writeLe32(1)
        encoded.write(textBytes)
        val decoded = DrDucNativeBridge.decodeReplaceApplyResultBinary(encoded.toByteArray())
        assertEquals("beta Chương 12", decoded?.text)
        assertArrayEquals(intArrayOf(0, 1), decoded?.matchedIndices)
    }

    private fun writeSyntheticDictZip(
        target: File,
        payload: ByteArray,
        chlen: Int,
        fname: String? = null,
        fcomment: String? = null,
        includeFhcrc: Boolean = false,
    ) {
        val chunks = mutableListOf<ByteArray>()
        var offset = 0
        while (offset < payload.size) {
            val end = minOf(offset + chlen, payload.size)
            val deflater = Deflater(Deflater.DEFAULT_COMPRESSION, true)
            deflater.setInput(payload, offset, end - offset)
            deflater.finish()
            val out = ByteArrayOutputStream()
            val buf = ByteArray(1024)
            while (!deflater.finished()) {
                val n = deflater.deflate(buf)
                out.write(buf, 0, n)
            }
            deflater.end()
            chunks.add(out.toByteArray())
            offset = end
        }
        var flags = 0x04 // FEXTRA
        if (fname != null) flags = flags or 0x08
        if (fcomment != null) flags = flags or 0x10
        if (includeFhcrc) flags = flags or 0x02
        val slen = 6 + chunks.size * 2
        val xlen = 4 + slen
        val bos = ByteArrayOutputStream()
        bos.write(byteArrayOf(0x1f, 0x8b.toByte(), 0x08, flags.toByte(), 0, 0, 0, 0, 0, 0x03))
        bos.writeLe16(xlen)
        bos.write(byteArrayOf('R'.code.toByte(), 'A'.code.toByte()))
        bos.writeLe16(slen)
        bos.writeLe16(1)
        bos.writeLe16(chlen)
        bos.writeLe16(chunks.size)
        chunks.forEach { bos.writeLe16(it.size) }
        if (fname != null) {
            bos.write(fname.toByteArray(Charsets.ISO_8859_1))
            bos.write(0)
        }
        if (fcomment != null) {
            bos.write(fcomment.toByteArray(Charsets.ISO_8859_1))
            bos.write(0)
        }
        if (includeFhcrc) {
            bos.writeLe16(0x1234)
        }
        chunks.forEach { bos.write(it) }
        target.writeBytes(bos.toByteArray())
    }

    private fun ByteArrayOutputStream.writeLe16(v: Int) {
        write(v and 0xFF)
        write((v ushr 8) and 0xFF)
    }
}
