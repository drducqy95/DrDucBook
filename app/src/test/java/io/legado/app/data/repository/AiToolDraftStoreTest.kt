package io.legado.app.data.repository

import com.google.gson.JsonParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.zip.ZipFile

class AiToolDraftStoreTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun createStore(): AiToolDraftStore {
        val filesDir = tempFolder.newFolder("files")
        val cacheDir = tempFolder.newFolder("cache")
        return AiToolDraftStore(
            filesDirProvider = { filesDir },
            cacheDirProvider = { cacheDir },
        )
    }

    @Test
    fun writeAndReadLegadoSourceDraftRoundTripsAndBlocksTraversal() {
        val store = createStore()
        val draftDir = store.writeLegadoSourceDraft("legado_test_1", """{"bookSourceName":"Demo"}""")
        assertTrue(draftDir.isDirectory)
        assertEquals("""{"bookSourceName":"Demo"}""", store.readLegadoSourceDraft("legado_test_1"))

        assertTrue(runCatching { store.readLegadoSourceDraft("../escape") }.isFailure)
        assertTrue(runCatching { store.readLegadoSourceDraft("legado_missing") }.isFailure)
    }

    @Test
    fun parsesPluginDraftFilesAndScriptMapSafely() {
        val store = createStore()
        val args = JsonParser.parseString(
            """
            {
              "files": [
                {"path": "src/search.js", "content": "function execute() {}"},
                {"name": "chap.js", "content": "function execute() {}"}
              ]
            }
            """.trimIndent()
        ).asJsonObject
        val files = store.parsePluginDraftFiles(args)
        assertEquals(listOf("search.js", "chap.js"), files.map { it.first })
        val scriptMap = store.parsePluginScriptMap(args, files.mapTo(mutableSetOf()) { it.first })
        assertEquals("search.js", scriptMap["search"])
        assertEquals("chap.js", scriptMap["chap"])

        val unsafe = JsonParser.parseString("""{"files":[{"path":"../evil.js","content":"x"}]}""").asJsonObject
        assertTrue(runCatching { store.parsePluginDraftFiles(unsafe) }.isFailure)
    }

    @Test
    fun zipPluginDraftPackagesFilesAndValidatesManifest() {
        val store = createStore()
        val draftRoot = File(store.pluginDraftRoot(), "draft_pkg_1")
        File(draftRoot, "src").mkdirs()
        File(draftRoot, "plugin.json").writeText("""{"metadata":{"name":"Demo"}}""")
        File(draftRoot, "src/search.js").writeText("function execute(){}")

        val zipFile = store.zipPluginDraft("draft_pkg_1")
        ZipFile(zipFile).use { zip ->
            val entries = zip.entries().asSequence().map { it.name }.toSet()
            assertEquals(setOf("plugin.json", "src/search.js"), entries)
        }

        val noManifest = File(store.pluginDraftRoot(), "draft_empty_2").apply { mkdirs() }
        assertTrue(noManifest.isDirectory)
        assertTrue(runCatching { store.zipPluginDraft("draft_empty_2") }.isFailure)
    }
}
