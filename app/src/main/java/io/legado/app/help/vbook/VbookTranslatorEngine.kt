package io.legado.app.help.vbook

import android.content.Context
import android.net.Uri
import io.legado.app.domain.model.VbookPluginKind
import io.legado.app.help.http.okHttpClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.util.UUID

/**
 * Manages installation and sandboxed execution of `VbookPluginKind.TRANSLATOR` extensions.
 * Mirrors [VbookTtsEngine] so translator plugins run through [VbookExecutor] with identical
 * timeout, DNS/SSRF, and Zip Slip protections.
 */
object VbookTranslatorEngine {

    private const val MAX_CHUNK_CHARS = 2_000

    data class InstalledVbookTranslator(
        val pluginId: String,
        val name: String,
        val author: String,
        val version: Int,
        val source: String,
        val description: String,
        val scriptName: String,
    )

    suspend fun importPlugin(context: Context, uri: Uri): InstalledVbookTranslator =
        withContext(Dispatchers.IO) {
            val pluginRoot = File(context.filesDir, "vbook_plugins").apply { mkdirs() }
            val staging = File(pluginRoot, "import_translator_${UUID.randomUUID()}")
            check(staging.mkdirs()) { "Cannot create temporary VBook translator directory" }
            val tempArchive = File(staging, "package_${UUID.randomUUID()}.zip")
            try {
                context.contentResolver.openInputStream(uri)?.buffered()?.use { input ->
                    tempArchive.outputStream().buffered().use { output ->
                        input.copyTo(output)
                    }
                } ?: throw IOException("Cannot read VBook translator package")
                VbookPluginImporter.unzipSafely(tempArchive, staging)
                tempArchive.delete()

                val extractedRoot = staging.walkTopDown()
                    .maxDepth(4)
                    .firstOrNull { it.isFile && it.name == VbookPluginImporter.MANIFEST_NAME }
                    ?.parentFile
                    ?: throw IOException("VBook package does not contain plugin.json")
                val manifest = VbookPluginImporter.validatePlugin(extractedRoot)
                val metadata = manifest.getJSONObject("metadata")
                val source = metadata.optString("source")
                val author = metadata.optString("author")
                val name = metadata.optString("name")
                val pluginId = VbookPluginImporter.stablePluginId(source, author, name)

                val capabilityProfile = VbookPluginInspector.inspectInstalled(
                    pluginDirectory = extractedRoot,
                    pluginId = pluginId,
                )
                if (capabilityProfile.declaredKind != VbookPluginKind.TRANSLATOR) {
                    throw IOException(
                        "VBook plugin $name is not a translator extension (declared: ${metadata.optString("type")})"
                    )
                }

                val scriptName = resolveTranslateScript(manifest)
                val scriptFile = VbookExecutor.ScriptLoader(extractedRoot).scriptFile(scriptName)
                if (!scriptFile.isFile) {
                    throw IOException("VBook translator plugin $name is missing script $scriptName")
                }

                VbookPluginInspector.writeProfile(extractedRoot, capabilityProfile)
                VbookPluginImporter.installAtomically(pluginRoot, extractedRoot, pluginId)
                InstalledVbookTranslator(
                    pluginId = pluginId,
                    name = name,
                    author = author,
                    version = metadata.optInt("version", 0),
                    source = source,
                    description = metadata.optString("description"),
                    scriptName = scriptName,
                )
            } finally {
                staging.deleteRecursively()
            }
        }

    fun listInstalled(context: Context): List<InstalledVbookTranslator> {
        val pluginRoot = File(context.filesDir, "vbook_plugins")
        if (!pluginRoot.isDirectory) return emptyList()
        return pluginRoot.listFiles { file -> file.isDirectory }
            .orEmpty()
            .mapNotNull { pluginDir ->
                runCatching {
                    val manifestFile = File(pluginDir, VbookPluginImporter.MANIFEST_NAME)
                    if (!manifestFile.isFile) return@runCatching null
                    val manifest = JSONObject(manifestFile.readText(Charsets.UTF_8))
                    val metadata = manifest.optJSONObject("metadata") ?: return@runCatching null
                    if (VbookPluginKind.fromDeclaredType(metadata.optString("type")) != VbookPluginKind.TRANSLATOR) {
                        return@runCatching null
                    }
                    InstalledVbookTranslator(
                        pluginId = pluginDir.name,
                        name = metadata.optString("name", pluginDir.name),
                        author = metadata.optString("author"),
                        version = metadata.optInt("version", 0),
                        source = metadata.optString("source"),
                        description = metadata.optString("description"),
                        scriptName = resolveTranslateScript(manifest),
                    )
                }.getOrNull()
            }
            .sortedBy { it.name.lowercase() }
    }

    fun removePlugin(context: Context, pluginId: String): Boolean {
        if (pluginId.isBlank() || pluginId.contains('/') || pluginId.contains('\\') || pluginId.contains("..")) {
            return false
        }
        val dir = File(context.filesDir, "vbook_plugins/$pluginId")
        return dir.isDirectory && dir.deleteRecursively()
    }

    suspend fun translateText(
        context: Context,
        pluginId: String,
        text: String,
        sourceLanguage: String = "auto",
        targetLanguage: String = "vi",
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            if (text.isBlank()) return@runCatching text
            val installed = listInstalled(context).firstOrNull { it.pluginId == pluginId }
                ?: listInstalled(context).firstOrNull()
                ?: throw IOException("Chưa cài đặt VBook Translator extension nào.")
            val executor = VbookExecutor(context, installed.pluginId, okHttpClient)
            val scriptName = executor.resolveScript("translate", installed.scriptName)
            val chunks = splitByLineBoundary(text, MAX_CHUNK_CHARS)
            chunks.joinToString("\n") { chunk ->
                val raw = executor.executeScript(
                    scriptName = scriptName,
                    functionName = "execute",
                    args = arrayOf(chunk, sourceLanguage, targetLanguage),
                    configUrl = installed.source,
                )
                parseTranslatorResponse(raw)
            }
        }
    }

    internal fun parseTranslatorResponse(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) throw IOException("VBook translator returned empty output")
        if (trimmed.startsWith("{")) {
            val json = JSONObject(trimmed)
            val code = json.optInt("code", 0)
            if (code != 0) {
                throw IOException(json.optString("data", "VBook translator error code $code"))
            }
            val data = json.opt("data")
            return when (data) {
                is String -> data
                is JSONObject -> data.optString("text")
                    .ifBlank { data.optString("translation") }
                    .ifBlank { data.optString("result") }
                    .ifBlank { throw IOException("VBook translator JSON object missing text field") }
                null, JSONObject.NULL -> throw IOException("VBook translator returned null data")
                else -> data.toString()
            }
        }
        return trimmed
    }

    internal fun splitByLineBoundary(text: String, maxChars: Int): List<String> {
        if (text.length <= maxChars) return listOf(text)
        val result = ArrayList<String>()
        val current = StringBuilder()
        text.split('\n').forEachIndexed { idx, line ->
            val candidateLen = if (current.isEmpty()) line.length else current.length + 1 + line.length
            if (candidateLen > maxChars && current.isNotEmpty()) {
                result.add(current.toString())
                current.setLength(0)
            }
            if (current.isNotEmpty()) current.append('\n')
            current.append(line)
        }
        if (current.isNotEmpty()) result.add(current.toString())
        return result
    }

    private fun resolveTranslateScript(manifest: JSONObject): String {
        return manifest.optJSONObject("script")
            ?.optString("translate")
            ?.trim()
            ?.takeIf { it.isNotBlank() }
            ?: "translate.js"
    }
}
