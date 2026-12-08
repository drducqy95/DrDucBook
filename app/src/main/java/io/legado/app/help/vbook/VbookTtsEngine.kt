package io.legado.app.help.vbook

import android.content.Context
import android.net.Uri
import android.util.Base64
import io.legado.app.constant.AppLog
import io.legado.app.data.appDb
import io.legado.app.data.entities.HttpTTS
import io.legado.app.domain.model.VbookPluginKind
import io.legado.app.help.http.okHttpClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.net.URLEncoder
import java.util.Locale
import java.util.UUID

object VbookTtsEngine {

    const val URI_SCHEME = "vbook-tts://"

    data class VbookVoice(
        val id: String,
        val language: String,
        val displayName: String,
    )

    suspend fun importPlugin(context: Context, uri: Uri): List<HttpTTS> = withContext(Dispatchers.IO) {
        val pluginRoot = File(context.filesDir, "vbook_plugins").apply { mkdirs() }
        val staging = File(pluginRoot, "import_tts_${UUID.randomUUID()}")
        check(staging.mkdirs()) { "Cannot create temporary VBook TTS plugin directory" }
        val tempArchive = File(staging, "package_${UUID.randomUUID()}.zip")
        try {
            context.contentResolver.openInputStream(uri)?.buffered()?.use { input ->
                tempArchive.outputStream().buffered().use { output ->
                    input.copyTo(output)
                }
            } ?: throw IOException("Cannot read VBook TTS plugin package")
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
            if (capabilityProfile.declaredKind != VbookPluginKind.TTS) {
                throw IOException("VBook plugin $name is not a TTS engine (declared: ${metadata.optString("type")})")
            }

            VbookPluginInspector.writeProfile(extractedRoot, capabilityProfile)
            VbookPluginImporter.installAtomically(pluginRoot, extractedRoot, pluginId)

            val installedDirectory = File(pluginRoot, pluginId)
            val voiceScript = manifest.optJSONObject("script")?.optString("voice") ?: "voice.js"
            val configUrl = metadata.optString("source", "")
            val voices = queryVoices(context, pluginId, installedDirectory, voiceScript, configUrl)

            registerHttpTtsEntries(pluginId, name, voices)
        } finally {
            staging.deleteRecursively()
        }
    }

    suspend fun syncInstalledPlugins(context: Context): List<HttpTTS> = withContext(Dispatchers.IO) {
        val pluginRoot = File(context.filesDir, "vbook_plugins")
        if (!pluginRoot.exists() || !pluginRoot.isDirectory) return@withContext emptyList()
        val created = mutableListOf<HttpTTS>()
        val existingUrls = appDb.httpTTSDao.all.map { it.url }.toSet()
        pluginRoot.listFiles { file -> file.isDirectory }?.forEach { pluginDir ->
            runCatching {
                val manifestFile = File(pluginDir, "plugin.json")
                if (!manifestFile.isFile) return@forEach
                val manifest = JSONObject(manifestFile.readText(Charsets.UTF_8))
                val metadata = manifest.optJSONObject("metadata") ?: return@forEach
                val type = metadata.optString("type")
                if (type != "tts") return@forEach
                val pluginId = pluginDir.name
                val hasExisting = existingUrls.any { it.startsWith("$URI_SCHEME$pluginId") }
                if (!hasExisting) {
                    val name = metadata.optString("name", pluginId)
                    val voiceScript = manifest.optJSONObject("script")?.optString("voice") ?: "voice.js"
                    val configUrl = metadata.optString("source", "")
                    val voices = queryVoices(context, pluginId, pluginDir, voiceScript, configUrl)
                    created.addAll(registerHttpTtsEntries(pluginId, name, voices))
                }
            }
        }
        created
    }

    private fun queryVoices(
        context: Context,
        pluginId: String,
        pluginDir: File,
        voiceScript: String,
        configUrl: String,
    ): List<VbookVoice> {
        val executor = VbookExecutor(context, pluginId, okHttpClient)
        if (!executor.hasScript(voiceScript)) {
            return listOf(VbookVoice(id = "", language = "vi", displayName = "Mặc định"))
        }

        val rawResult = runCatching {
            executor.executeScript(
                scriptName = voiceScript,
                functionName = "execute",
                args = emptyArray(),
                configUrl = configUrl,
                configValues = emptyMap(),
            )
        }.getOrNull()

        if (rawResult.isNullOrBlank()) {
            return listOf(VbookVoice(id = "", language = "vi", displayName = "Mặc định"))
        }

        val parsedVoices = parseVoiceArray(rawResult)
        return filterAndPrioritizeVoices(parsedVoices)
    }

    private fun parseVoiceArray(rawResult: String): List<VbookVoice> {
        val array = runCatching {
            val trimmed = rawResult.trim()
            if (trimmed.startsWith("[")) {
                JSONArray(trimmed)
            } else {
                val obj = JSONObject(trimmed)
                val code = obj.optInt("code", 0)
                if (code == 0) {
                    obj.optJSONArray("data")
                } else null
            }
        }.getOrNull() ?: return emptyList()

        val list = mutableListOf<VbookVoice>()
        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            val id = item.optString("id").trim()
            val language = item.optString("language").ifBlank { item.optString("lang") }.trim()
            val rawName = item.optString("name").ifBlank { item.optString("title") }.trim()
            val gender = item.optString("gender").trim()

            val displayName = formatVoiceDisplayName(id, language, rawName, gender)
            list.add(VbookVoice(id = id, language = language, displayName = displayName))
        }
        return list
    }

    private fun formatVoiceDisplayName(
        id: String,
        language: String,
        rawName: String,
        gender: String,
    ): String {
        if (rawName.isNotBlank() && rawName != id) {
            val genderSuffix = when {
                gender.equals("female", true) && !rawName.contains("Nữ", true) -> " (Nữ)"
                gender.equals("male", true) && !rawName.contains("Nam", true) -> " (Nam)"
                else -> ""
            }
            return "$rawName$genderSuffix"
        }

        if (id.contains(";") || id.contains("-")) {
            val isFemale = id.contains("Female", ignoreCase = true) || gender.equals("female", true)
            val isMale = id.contains("Male", ignoreCase = true) || gender.equals("male", true)
            val genderTag = if (isFemale) " (Nữ)" else if (isMale) " (Nam)" else ""

            val baseId = id.substringBefore(";").substringAfterLast("-").removeSuffix("Neural")
            val localizedBase = when (baseId) {
                "HoaiMy" -> "Hoài My"
                "NamMinh" -> "Nam Minh"
                else -> baseId
            }
            if (localizedBase.isNotBlank()) {
                return "$localizedBase$genderTag"
            }
        }

        if (language.isNotBlank()) {
            val localizedLang = runCatching {
                Locale.forLanguageTag(language).getDisplayName(Locale.forLanguageTag("vi-VN"))
            }.getOrNull()
            if (!localizedLang.isNullOrBlank() && !localizedLang.equals(language, ignoreCase = true)) {
                return "$localizedLang ($id)"
            }
        }

        return id.ifBlank { "Mặc định" }
    }

    private fun filterAndPrioritizeVoices(voices: List<VbookVoice>): List<VbookVoice> {
        if (voices.isEmpty()) {
            return listOf(VbookVoice(id = "", language = "vi", displayName = "Mặc định"))
        }

        val vietnamese = voices.filter { isVietnameseVoice(it) }
        return when {
            vietnamese.isNotEmpty() -> {
                if (voices.size <= 8) {
                    vietnamese + (voices - vietnamese.toSet())
                } else {
                    val international = voices.filter {
                        it.language.startsWith("en", ignoreCase = true) ||
                            it.id.equals("en-US", ignoreCase = true) ||
                            it.id.equals("en-GB", ignoreCase = true) ||
                            it.language.startsWith("ja", ignoreCase = true) ||
                            it.language.startsWith("zh", ignoreCase = true)
                    }.take(3)
                    (vietnamese + international).distinctBy { it.id }
                }
            }
            voices.size <= 12 -> voices
            else -> voices.take(12)
        }
    }

    private fun isVietnameseVoice(voice: VbookVoice): Boolean {
        val lang = voice.language.lowercase(Locale.ROOT)
        val id = voice.id.lowercase(Locale.ROOT)
        val name = voice.displayName.lowercase(Locale.ROOT)
        return lang == "vi" || lang.startsWith("vi-") || lang.startsWith("vi_") ||
            id.contains("vi-vn") || id.contains("vivn") || id.contains("viet") || id == "vi" ||
            name.contains("tiếng việt") || name.contains("việt") || name.contains("bắc") ||
            name.contains("nam") || name.contains("trung")
    }

    private fun registerHttpTtsEntries(
        pluginId: String,
        pluginName: String,
        voices: List<VbookVoice>,
    ): List<HttpTTS> {
        val created = mutableListOf<HttpTTS>()
        voices.forEach { voice ->
            val voiceQuery = if (voice.id.isNotBlank()) {
                "?voice=" + URLEncoder.encode(voice.id, "UTF-8")
            } else ""
            val ttsUrl = "$URI_SCHEME$pluginId$voiceQuery"
            val voiceSuffix = if (voices.size > 1 && voice.displayName.isNotBlank()) {
                " · ${voice.displayName}"
            } else ""
            val ttsName = "$pluginName$voiceSuffix"
            val stableKey = "vbook_tts:$pluginId:${voice.id}"
            val stableId = (stableKey.hashCode().toLong() and 0x7FFFFFFFFFFFFFFFL).coerceAtLeast(1000L)

            val httpTts = HttpTTS(
                id = stableId,
                name = ttsName,
                url = ttsUrl,
                contentType = "audio/mpeg",
                lastUpdateTime = System.currentTimeMillis(),
            )
            appDb.httpTTSDao.insert(httpTts)
            created.add(httpTts)
        }
        return created
    }

    suspend fun synthesize(
        context: Context,
        pluginId: String,
        voice: String,
        text: String,
    ): InputStream = withContext(Dispatchers.IO) {
        if (text.isBlank()) {
            return@withContext ByteArrayInputStream(ByteArray(0))
        }

        val installedPluginId = VbookPluginAliasStore.resolve(context, pluginId)
        val pluginDirectory = File(context.filesDir, "vbook_plugins/$installedPluginId")
        if (!pluginDirectory.isDirectory) {
            throw IOException("Không tìm thấy plugin VBook TTS: $pluginId")
        }

        val manifestFile = File(pluginDirectory, VbookPluginImporter.MANIFEST_NAME)
        val manifest = JSONObject(manifestFile.readText(Charsets.UTF_8))
        val metadata = manifest.optJSONObject("metadata") ?: JSONObject()
        val ttsScript = manifest.optJSONObject("script")?.optString("tts", "tts.js") ?: "tts.js"
        val configUrl = metadata.optString("source", "")
        val config = manifest.optJSONObject("config")
        val maxLength = config?.optInt("max_length", 500) ?: 500

        val storage = context.getSharedPreferences("vbook_plugin_storage", Context.MODE_PRIVATE)
        val configValues = mutableMapOf<String, String>()
        val prefix = "$installedPluginId:"
        storage.all.forEach { (key, value) ->
            if (key.startsWith(prefix)) {
                configValues[key.removePrefix(prefix)] = value?.toString().orEmpty()
            }
        }

        val executor = VbookExecutor(context, installedPluginId, okHttpClient)

        val chunks = if (text.length > maxLength && maxLength >= 50) {
            splitTextIntoChunks(text, maxLength)
        } else {
            listOf(text)
        }

        val byteStreams = chunks.map { chunk ->
            synthesizeChunk(executor, ttsScript, chunk, voice, configUrl, configValues)
        }

        if (byteStreams.size == 1) {
            byteStreams.first()
        } else {
            combineAudioStreams(byteStreams)
        }
    }

    private fun synthesizeChunk(
        executor: VbookExecutor,
        ttsScript: String,
        text: String,
        voice: String,
        configUrl: String,
        configValues: Map<String, String>,
    ): InputStream {
        val raw = executor.executeScript(
            scriptName = ttsScript,
            functionName = "execute",
            args = arrayOf(text, voice),
            configUrl = configUrl,
            configValues = configValues,
        )
        if (raw.isBlank()) {
            throw IOException("VBook TTS script returned empty result")
        }
        return parseAudioPayload(raw)
    }

    private fun parseAudioPayload(raw: String): InputStream {
        val trimmed = raw.trim()
        val json = runCatching { JSONObject(trimmed) }.getOrNull()
        if (json != null) {
            val code = json.optInt("code", 0)
            if (code != 0) {
                val errorMsg = json.optString("data", "VBook TTS script returned error code $code")
                throw IOException(errorMsg)
            }
            val data = json.opt("data")
            return when (data) {
                is String -> decodePayloadString(data)
                is JSONObject -> {
                    val inner = data.optString("data")
                        .ifBlank { data.optString("base64") }
                        .ifBlank { data.optString("url") }
                    decodePayloadString(inner)
                }
                null -> throw IOException("VBook TTS script returned null data")
                else -> throw IOException("Unexpected VBook TTS data type: ${data.javaClass.simpleName}")
            }
        }
        return decodePayloadString(trimmed)
    }

    private fun decodePayloadString(data: String): InputStream {
        val trimmed = data.trim()
        if (trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true)) {
            val request = Request.Builder().url(trimmed).get().build()
            val response = okHttpClient.newCall(request).execute()
            if (!response.isSuccessful) {
                throw IOException("Cannot download TTS audio: HTTP ${response.code}")
            }
            return response.body.byteStream()
        }

        val cleanBase64 = if (trimmed.startsWith("data:", ignoreCase = true) && "," in trimmed) {
            trimmed.substringAfter(",")
        } else {
            trimmed
        }.trim()

        val bytes = Base64.decode(cleanBase64, Base64.DEFAULT)
        return ByteArrayInputStream(bytes)
    }

    private fun splitTextIntoChunks(text: String, maxLength: Int): List<String> {
        if (text.length <= maxLength) return listOf(text)
        val chunks = mutableListOf<String>()
        var remaining = text
        while (remaining.length > maxLength) {
            val slice = remaining.take(maxLength)
            val splitIndex = sequenceOf(
                slice.lastIndexOf('\n'),
                slice.lastIndexOf(". "),
                slice.lastIndexOf("? "),
                slice.lastIndexOf("! "),
                slice.lastIndexOf("; "),
                slice.lastIndexOf(", "),
                slice.lastIndexOf(' '),
            ).filter { it > maxLength / 3 }.firstOrNull() ?: maxLength

            val chunk = remaining.substring(0, splitIndex).trim()
            if (chunk.isNotEmpty()) chunks.add(chunk)
            remaining = remaining.substring(splitIndex).trim()
        }
        if (remaining.isNotEmpty()) chunks.add(remaining)
        return chunks
    }

    private fun combineAudioStreams(streams: List<InputStream>): InputStream {
        val output = ByteArrayOutputStream()
        streams.forEach { stream ->
            stream.use { it.copyTo(output) }
        }
        return ByteArrayInputStream(output.toByteArray())
    }
}
