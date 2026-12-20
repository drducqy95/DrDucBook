package io.legado.app.data.repository

import com.google.gson.JsonObject
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Stateful filesystem store for AI-generated VBook plugin drafts and Legado source drafts.
 *
 * Isolating directory validation, canonical path traversal guards, script-role mapping,
 * and zip packaging from [AiToolRepository] enables direct JVM unit testing via temp directories.
 */
internal class AiToolDraftStore(
    private val filesDirProvider: () -> File,
    private val cacheDirProvider: () -> File,
) {
    fun pluginDraftRoot(): File =
        File(filesDirProvider(), "vbook_plugin_drafts").apply { mkdirs() }

    fun legadoSourceDraftRoot(): File =
        File(filesDirProvider(), "legado_source_drafts").apply { mkdirs() }

    fun writeLegadoSourceDraft(draftId: String, json: String): File {
        require(SAFE_LEGADO_SOURCE_DRAFT_ID.matches(draftId)) {
            "Invalid Legado source draft id"
        }
        val root = File(legadoSourceDraftRoot(), draftId)
        check(root.mkdirs()) { "Cannot create Legado source draft directory" }
        File(root, LEGADO_SOURCE_DRAFT_FILE).writeText(json)
        return root
    }

    fun readLegadoSourceDraft(draftId: String): String {
        require(SAFE_LEGADO_SOURCE_DRAFT_ID.matches(draftId)) {
            "Invalid Legado source draft id"
        }
        val draftsRoot = legadoSourceDraftRoot().canonicalFile
        val draftFile = File(File(draftsRoot, draftId), LEGADO_SOURCE_DRAFT_FILE).canonicalFile
        require(draftFile.path.startsWith(draftsRoot.path + File.separator) && draftFile.isFile) {
            "Legado source draft not found"
        }
        return draftFile.readText()
    }

    fun parsePluginDraftFiles(args: JsonObject): List<Pair<String, String>> {
        val files = args.get("files")?.takeIf { it.isJsonArray }?.asJsonArray ?: return emptyList()
        return files.mapNotNull { element ->
            val item = element.takeIf { it.isJsonObject }?.asJsonObject ?: return@mapNotNull null
            val rawPath = item.optString("path")?.trim()
            rawPath?.let {
                require(!isUnsafeAgentVbookPluginPath(it)) {
                    "Unsafe plugin script path: $it"
                }
            }
            val name = item.optString("name")?.trim()?.takeIf(String::isNotBlank)
                ?: rawPath?.substringAfterLast('/')?.takeIf(String::isNotBlank)
                ?: return@mapNotNull null
            val content = item.optString("content") ?: return@mapNotNull null
            name to content
        }
    }

    fun parsePluginScriptMap(args: JsonObject, fileNames: Set<String>): Map<String, String> {
        val explicit = listOfNotNull(
            args.get("script")?.takeIf { it.isJsonObject }?.asJsonObject,
            args.get("scripts")?.takeIf { it.isJsonObject }?.asJsonObject,
        ).firstOrNull()
        val mapped = linkedMapOf<String, String>()
        explicit?.entrySet()?.forEach { (role, value) ->
            val normalizedRole = role.trim().lowercase()
            val scriptName = value.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }
                ?.asString
                ?.trim()
                ?.substringAfterLast('/')
                .orEmpty()
            require(SAFE_PLUGIN_SCRIPT_ROLE.matches(normalizedRole)) {
                "Unsafe plugin script role: $role"
            }
            require(SAFE_PLUGIN_SCRIPT_NAME.matches(scriptName)) {
                "Unsafe plugin script name: $scriptName"
            }
            require(scriptName in fileNames) {
                "script.$normalizedRole points to a missing file: $scriptName"
            }
            mapped[normalizedRole] = scriptName
        }
        if (mapped.isNotEmpty()) return mapped

        fileNames.forEach { fileName ->
            val role = fileName.substringBeforeLast('.').lowercase()
            if (role in VBOOK_SCRIPT_ROLES) mapped[role] = fileName
        }
        if ("search.js" in fileNames && "search" !in mapped) {
            mapped["search"] = "search.js"
        }
        return mapped
    }

    fun zipPluginDraft(draftId: String): File {
        require(SAFE_PLUGIN_DRAFT_ID.matches(draftId)) { "Invalid plugin draft id" }
        val draftsRoot = pluginDraftRoot().canonicalFile
        val root = File(draftsRoot, draftId).canonicalFile
        require(root.isDirectory && root.path.startsWith(draftsRoot.path + File.separator)) {
            "Plugin draft not found"
        }
        require(File(root, "plugin.json").isFile) { "Plugin draft has no plugin.json" }
        val zipFile = File(cacheDirProvider(), "$draftId.zip")
        ZipOutputStream(zipFile.outputStream().buffered()).use { zip ->
            root.walkTopDown()
                .filter { it.isFile }
                .forEach { file ->
                    val relative = file.relativeTo(root).invariantSeparatorsPath
                    zip.putNextEntry(ZipEntry(relative))
                    file.inputStream().buffered().use { input ->
                        input.copyTo(zip)
                    }
                    zip.closeEntry()
                }
        }
        return zipFile
    }

    private fun JsonObject.optString(name: String): String? {
        val element = get(name) ?: return null
        return if (element.isJsonNull) null else runCatching { element.asString }.getOrNull()
    }

    companion object {
        const val LEGADO_SOURCE_DRAFT_FILE = "bookSource.json"
        private val SAFE_PLUGIN_SCRIPT_NAME = Regex("""[A-Za-z0-9._-]+\.js""")
        private val SAFE_PLUGIN_SCRIPT_ROLE = Regex("""[a-z0-9_-]+""")
        private val SAFE_PLUGIN_DRAFT_ID = Regex("""draft_[A-Za-z0-9_-]+""")
        private val SAFE_LEGADO_SOURCE_DRAFT_ID = Regex("""legado_[A-Za-z0-9_-]+""")
        private val VBOOK_SCRIPT_ROLES = setOf(
            "home",
            "gen",
            "genre",
            "search",
            "detail",
            "toc",
            "page",
            "chap",
            "track",
            "voice",
            "tts",
        )
    }
}
