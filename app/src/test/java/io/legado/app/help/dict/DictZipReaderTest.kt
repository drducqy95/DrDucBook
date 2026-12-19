package io.legado.app.help.dict

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

class DictZipReaderTest {

    @Test
    fun testDictZipReading() {
        val dzFile = File("tools/Dict/star_trungviet.dict.dz").takeIf { it.exists() }
            ?: File("../tools/Dict/star_trungviet.dict.dz")

        assumeTrue("Skipping: local asset star_trungviet.dict.dz not present", dzFile.exists())

        DictZipReader(dzFile).use { reader ->
            assertTrue("chlen must be positive", reader.chlen > 0)
            assertTrue("chcnt must be positive", reader.chcnt > 0)

            // Test word '并' at offset 208852, length 217
            val t0 = System.nanoTime()
            val bytes = reader.read(208852L, 217)
            val elapsedUs = (System.nanoTime() - t0) / 1000.0

            val text = String(bytes, Charsets.UTF_8)
            println("DictZip seek & decompress took: ${elapsedUs} µs")
            println("Decompressed text:\n$text")

            assertEquals(217, bytes.size)
            assertTrue("Should contain definition for TNT", text.contains("trinitrotoluene") || text.contains("tnt"))

            // Test word '并' at offset 8563005, length 265
            val bytesBing = reader.read(8563005L, 265)
            val textBing = String(bytesBing, Charsets.UTF_8)
            println("Decompressed '并':\n$textBing")
            assertEquals(265, bytesBing.size)
            assertTrue(textBing.contains("tổng số") || textBing.contains("cộng") || textBing.contains("gộp"))
        }

        val spdictFile = File("tools/Dict/spdict_anh_viet.dict.dz").takeIf { it.exists() }
            ?: File("../tools/Dict/spdict_anh_viet.dict.dz")
        if (spdictFile.exists()) {
            DictZipReader(spdictFile).use { reader ->
                val bytes = reader.read(17582375L, 335)
                val text = String(bytes, Charsets.UTF_8)
                println("Decompressed 'hello':\n$text")
                assertTrue(text.contains("hə'lou") || text.contains("chào"))
            }
        }

        val wikiFile = File("tools/Dict/wikipedia.dict.dz").takeIf { it.exists() }
            ?: File("../tools/Dict/wikipedia.dict.dz")
        if (wikiFile.exists()) {
            DictZipReader(wikiFile).use { reader ->
                val bytes = reader.read(309721943L, 800)
                val text = String(bytes, Charsets.UTF_8)
                println("Decompressed 'Việt Nam':\n$text")
                assertTrue(text.contains("Việt Nam") || text.contains("Đông Dương"))
            }
        }
    }
}
