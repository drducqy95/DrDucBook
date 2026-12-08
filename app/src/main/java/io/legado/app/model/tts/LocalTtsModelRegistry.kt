package io.legado.app.model.tts

import android.content.Context
import com.drducbook.app.BuildConfig
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.security.MessageDigest

class LocalTtsModelRegistry(private val context: Context) {

    fun list(): List<LocalTtsModel> {
        ensureBundledOobTtsModels()
        val result = LinkedHashMap<String, LocalTtsModel>()

        fun tryReadAndAdd(dir: File) {
            if (!dir.isDirectory) return
            val model = runCatching { read(dir) }.getOrNull()
            if (model != null && !result.containsKey(model.id)) {
                result[model.id] = model
            }
        }

        // 1. App-private tts_models
        modelRoot().listFiles()?.filter { it.isDirectory }?.forEach { dir ->
            tryReadAndAdd(dir)
        }

        // 2. External assets tts_models and subdirectories
        val externalRoot = File(context.filesDir, "external_assets/tts_models")
        if (externalRoot.isDirectory) {
            externalRoot.listFiles()?.filter { it.isDirectory }?.forEach { dir ->
                tryReadAndAdd(dir)
                dir.listFiles()?.filter { it.isDirectory }?.forEach { subDir ->
                    tryReadAndAdd(subDir)
                }
            }
        }

        return result.values.sortedBy { it.name.lowercase() }
    }

    fun get(id: String): LocalTtsModel? {
        ensureBundledOobTtsModels()
        if (!SAFE_ID.matches(id)) return null
        val direct = File(modelRoot(), id)
        if (direct.isDirectory) {
            runCatching { read(direct) }.getOrNull()?.let { return it }
        }
        val ext = File(context.filesDir, "external_assets/tts_models/$id")
        if (ext.isDirectory) {
            runCatching { read(ext) }.getOrNull()?.let { return it }
        }
        return list().firstOrNull { it.id == id }
    }

    fun delete(id: String): Boolean {
        if (!SAFE_ID.matches(id)) return false
        var deleted = false
        val directory = File(modelRoot(), id)
        if (directory.exists()) {
            deleted = directory.deleteRecursively() || deleted
        }
        val ext = File(context.filesDir, "external_assets/tts_models/$id")
        if (ext.exists()) {
            deleted = ext.deleteRecursively() || deleted
        }
        return deleted || !directory.exists()
    }

    internal fun modelRoot(): File = File(context.filesDir, MODEL_ROOT).apply { mkdirs() }

    private fun ensureBundledOobTtsModels() {
        cleanupLegacyDummyModels()
        ensureBundledVieNeuNano()
        ensureBundledPiperModels()
    }

    private fun cleanupLegacyDummyModels() {
        runCatching {
            val root = modelRoot()
            root.listFiles()?.filter { it.isDirectory }?.forEach { dir ->
                if (dir.name !in PRESERVED_MODEL_IDS) {
                    if (dir.directorySize() < 100_000L) {
                        dir.deleteRecursively()
                    }
                }
            }
        }
    }

    private fun ensureBundledPiperModels() {
        val root = modelRoot()
        val models = listOf(
            Triple(PIPER_MODEL_NGOCNGAN_ID, "Ngọc Ngạn (Piper)", "Ngọc Ngạn"),
            Triple(PIPER_MODEL_NGOCHUYEN_ID, "Ngọc Huyền mới (Piper)", "Ngọc Huyền (mới)"),
            Triple(PIPER_MODEL_ADAM_ID, "Adam (Piper)", "Adam"),
            Triple(PIPER_MODEL_ZH_HUAYAN_ID, "Huayan (Piper Trung - Nano)", "Huayan"),
            Triple(PIPER_MODEL_EN_LESSAC_ID, "Lessac (Piper Anh - Nano)", "Lessac"),
        )
        for ((id, name, voiceName) in models) {
            val target = File(root, id)
            if (target.isDirectory && File(target, PIPER_MODEL_FILE).isFile && File(target, PIPER_TOKENS_FILE).isFile) {
                ensurePiperTokensNormalized(target)
                ensurePiperConfigExists(target)
                ensurePiperManifestExists(target, id, name, voiceName)
            }
        }
    }

    private fun ensurePiperTokensNormalized(directory: File) {
        val tokensFile = File(directory, PIPER_TOKENS_FILE)
        if (!tokensFile.isFile) return

        runCatching {
            val raw = tokensFile.readText(Charsets.UTF_8)
            val unixContent = raw.replace("\r\n", "\n").replace("\r", "\n")
            val lines = unixContent.split("\n")
            val filteredLines = lines
                .map { line ->
                    if (line == "3" || line == " 3") "  3" else line
                }
                .filter { it.isNotEmpty() }

            val newContent = filteredLines.joinToString("\n", postfix = "\n")
            if (newContent != raw) {
                tokensFile.writeText(newContent, Charsets.UTF_8)
            }
        }
    }

    private fun ensurePiperConfigExists(directory: File) {
        val configFile = File(directory, PIPER_CONFIG_FILE)
        if (configFile.isFile && configFile.length() > 50L) return
        val tokensFile = File(directory, PIPER_TOKENS_FILE)
        if (!tokensFile.isFile) return

        runCatching {
            val idMap = JSONObject()
            tokensFile.forEachLine(Charsets.UTF_8) { line ->
                if (line.isNotEmpty()) {
                    val parts = line.split(" ")
                    if (parts.size == 2 && parts[0].isNotEmpty()) {
                        val id = parts[1].toIntOrNull()
                        if (id != null) idMap.put(parts[0], JSONArray().put(id))
                    } else if (line.startsWith(" ")) {
                        val id = line.trim().toIntOrNull()
                        if (id != null) idMap.put(" ", JSONArray().put(id))
                    } else if (parts.size == 1 && line.toIntOrNull() != null) {
                        val id = line.toInt()
                        idMap.put(" ", JSONArray().put(id))
                    }
                }
            }
            val config = JSONObject().apply {
                val voice = when {
                    directory.name.contains("-zh-") || directory.name == PIPER_MODEL_ZH_HUAYAN_ID -> "cmn"
                    directory.name.contains("-en-") || directory.name == PIPER_MODEL_EN_LESSAC_ID -> "en-us"
                    else -> "vi"
                }
                val langName = when (voice) {
                    "cmn" -> "Chinese"
                    "en-us" -> "English"
                    else -> "Vietnamese"
                }
                put("audio", JSONObject().put("sample_rate", 22050))
                put("espeak", JSONObject().put("voice", voice))
                put("inference", JSONObject().apply {
                    put("noise_scale", 0.667)
                    put("length_scale", 1.0)
                    put("noise_w", 0.8)
                })
                put("num_speakers", 1)
                put("phoneme_id_map", idMap)
                put("phoneme_type", "espeak")
                put("language", JSONObject().put("name_english", langName))
            }
            configFile.writeText(config.toString(2))
        }
    }

    private fun ensurePiperManifestExists(directory: File, id: String, name: String, voiceName: String) {
        val manifestFile = File(directory, MANIFEST_FILE)
        if (manifestFile.isFile && manifestFile.length() > 50L) return

        runCatching {
            val modelFile = File(directory, PIPER_MODEL_FILE)
            val manifest = JSONObject().apply {
                val lang = when {
                    id == PIPER_MODEL_ZH_HUAYAN_ID || id.contains("-zh-") -> "zh"
                    id == PIPER_MODEL_EN_LESSAC_ID || id.contains("-en-") -> "en"
                    else -> "vi"
                }
                put("id", id)
                put("name", name)
                put("version", 1)
                put("engine", ENGINE_PIPER_VITS)
                put("language", lang)
                put("sampleRate", 22050)
                put("voices", JSONArray().put(JSONObject().put("id", 0).put("name", voiceName)))
                put("defaultVoiceId", 0)
                put("attribution", "Piper VITS / Vbook")
                put("license", "MIT")
                put("sizeBytes", if (modelFile.isFile) modelFile.length() else 63_500_000L)
            }
            manifestFile.writeText(manifest.toString(2))
        }
    }

    private fun migrateLegacyClonedVoices(target: File) {
        val customVoicesDir = File(target, "voices")
        if (!customVoicesDir.isDirectory) return

        val presetNameMap = DEFAULT_VIENEU_NANO_BASE_VOICES.associate { it.id to it.name }
        val dirs = customVoicesDir.listFiles()?.filter { it.isDirectory } ?: return

        // Find existing custom IDs >= 25
        val takenIds = dirs.mapNotNull { it.name.toIntOrNull() }.toMutableSet()

        for (subDir in dirs) {
            val vId = subDir.name.toIntOrNull() ?: continue
            if (vId in 0..24) {
                val nameFile = File(subDir, "name.txt")
                val vName = if (nameFile.isFile) nameFile.readText().trim() else ""
                val officialName = presetNameMap[vId]
                // If folder contains cloned voice data that doesn't match official preset name
                val isCustomVoice = vName.isNotEmpty() && !vName.equals(officialName, ignoreCase = true)
                if (isCustomVoice) {
                    var newId = 25
                    while (takenIds.contains(newId)) {
                        newId++
                    }
                    takenIds.add(newId)
                    val newDir = File(customVoicesDir, newId.toString())
                    if (subDir.renameTo(newDir)) {
                        android.util.Log.i("LocalTtsRegistry", "Migrated legacy cloned voice '$vName' from ID $vId to ID $newId")
                    }
                }
            }
        }
    }

    private fun ensureBundledVieNeuNano() {
        val root = modelRoot()
        val id = "7669656e65752d6e616e6f31"
        val target = File(root, id)
        val isInstalledProperly = File(target, MANIFEST_FILE).isFile &&
            VIENEU_NANO_REQUIRED_FILES.all { File(target, it).isFile } &&
            target.directorySize() >= 250_000_000L

        if (isInstalledProperly) {
            // Ensure official Sea-G2P dictionary binary is copied to target
            val dictFile = File(target, "sea_g2p.bin")
            if (!dictFile.isFile || dictFile.length() < 10_000_000L) {
                runCatching {
                    context.assets.open("$VIENEU_NANO_ASSET_PATH/sea_g2p.bin").use { input ->
                        dictFile.outputStream().buffered().use(input::copyTo)
                    }
                }
            }
            migrateLegacyClonedVoices(target)
            // Ensure voices_v3_nano.json is updated to latest 25 voices and manifest is synchronized
            runCatching {
                val voicesFile = File(target, "voices_v3_nano.json")
                val manifestFile = File(target, MANIFEST_FILE)
                val manifestJson = JSONObject(manifestFile.readText())
                val manifestVoices = manifestJson.optJSONArray("voices") ?: JSONArray()

                val customVoicesDir = File(target, "voices")
                val customVoices = mutableListOf<LocalTtsVoice>()
                if (customVoicesDir.isDirectory) {
                    customVoicesDir.listFiles()?.filter { it.isDirectory }?.forEach { subDir ->
                        val vId = subDir.name.toIntOrNull()
                        if (vId != null && vId >= 25) {
                            val nameFile = File(subDir, "name.txt")
                            val vName = if (nameFile.isFile) nameFile.readText().trim() else "Giọng đã clone #$vId"
                            customVoices.add(LocalTtsVoice(vId, vName))
                        }
                    }
                }

                val currentManifestIds = (0 until manifestVoices.length()).map { manifestVoices.getJSONObject(it).getInt("id") }.toSet()
                val needsManifestUpdate = !voicesFile.isFile ||
                    currentManifestIds.size < 25 ||
                    DEFAULT_VIENEU_NANO_BASE_VOICES.any { base ->
                        (0 until manifestVoices.length()).none { i ->
                            val v = manifestVoices.getJSONObject(i)
                            v.getInt("id") == base.id && v.getString("name") == base.name
                        }
                    } ||
                    customVoices.any { custom -> !currentManifestIds.contains(custom.id) }

                if (needsManifestUpdate) {
                    if (!voicesFile.isFile) {
                        context.assets.open("$VIENEU_NANO_ASSET_PATH/voices_v3_nano.json").use { input ->
                            voicesFile.outputStream().buffered().use(input::copyTo)
                        }
                    }
                    val allVoices = (DEFAULT_VIENEU_NANO_BASE_VOICES + customVoices).distinctBy { it.id }.sortedBy { it.id }
                    val updatedVoicesJson = JSONArray()
                    allVoices.forEach { voice ->
                        updatedVoicesJson.put(JSONObject().put("id", voice.id).put("name", voice.name))
                    }
                    manifestJson.put("voices", updatedVoicesJson)
                    manifestFile.writeText(manifestJson.toString(2))
                }
            }
            val currentSize = target.directorySize()
            runCatching {
                val manifestFile = File(target, MANIFEST_FILE)
                val json = JSONObject(manifestFile.readText())
                if (json.optLong("sizeBytes", 0L) < 250_000_000L) {
                    json.put("sizeBytes", currentSize)
                    manifestFile.writeText(json.toString(2))
                }
            }
            return
        }

        val assetAvailable = runCatching {
            context.assets.open("$VIENEU_NANO_ASSET_PATH/config.json").use { }
            true
        }.getOrDefault(false)

        if (!assetAvailable) return

        val customVoicesDir = File(target, "voices")
        val preservedCustomVoices = mutableListOf<Pair<Int, String>>()
        if (customVoicesDir.isDirectory) {
            customVoicesDir.listFiles()?.filter { it.isDirectory }?.forEach { subDir ->
                val vId = subDir.name.toIntOrNull()
                if (vId != null && vId >= 25) {
                    val nameFile = File(subDir, "name.txt")
                    val vName = if (nameFile.isFile) nameFile.readText().trim() else "Giọng đã clone #$vId"
                    preservedCustomVoices.add(vId to vName)
                }
            }
        }

        val staging = File(root, "${id}_bundled_installing")
        staging.deleteRecursively()
        check(staging.mkdirs()) { "Không thể tạo thư mục cài VieNeu Nano" }

        try {
            VIENEU_NANO_ALL_BUNDLED_FILES.forEach { fileName ->
                runCatching {
                    context.assets.open("$VIENEU_NANO_ASSET_PATH/$fileName").use { input ->
                        File(staging, fileName).outputStream().buffered().use(input::copyTo)
                    }
                }
            }

            if (preservedCustomVoices.isNotEmpty()) {
                val stagingVoices = File(staging, "voices").apply { mkdirs() }
                customVoicesDir.copyRecursively(stagingVoices, overwrite = true)
            }

            val customVoices = preservedCustomVoices.map { (vId, vName) -> LocalTtsVoice(vId, vName) }
            val allVoices = (DEFAULT_VIENEU_NANO_BASE_VOICES + customVoices).distinctBy { it.id }.sortedBy { it.id }

            val totalSize = staging.directorySize()
            val model = LocalTtsModel(
                id = id,
                name = "VieNeu TTS v3 Nano (Flow-Matching 48M)",
                engine = ENGINE_VIENEU_NANO_ONNX,
                language = "vi",
                sampleRate = 24000,
                voices = allVoices,
                defaultVoiceId = 0,
                attribution = "Phạm Nguyễn Ngọc Bảo (VieNeu-TTS-v3-Nano)",
                license = "Apache 2.0",
                directoryPath = staging.absolutePath,
                checksum = calculateChecksum(staging, ENGINE_VIENEU_NANO_ONNX),
                sizeBytes = totalSize,
            )
            write(model, staging)

            target.deleteRecursively()
            if (!staging.renameTo(target)) {
                staging.copyRecursively(target, overwrite = true)
            }
        } catch (error: Throwable) {
            target.deleteRecursively()
            throw IOException("Không thể cài đặt VieNeu Nano từ assets", error)
        } finally {
            staging.deleteRecursively()
        }
    }

    private fun ensureBundledDebugModel() {
        if (!BuildConfig.DEBUG) return
        val debugAssetAvailable = runCatching {
            context.assets.open("$BUNDLED_DEBUG_ASSET_PATH/tts_config.json").use { }
            true
        }.getOrDefault(false)
        if (!debugAssetAvailable) return
        val root = modelRoot()
        val target = File(root, BUNDLED_DEBUG_ID)
        if (File(target, MANIFEST_FILE).isFile && REQUIRED_FILES.all { File(target, it).isFile }) {
            return
        }
        val staging = File(root, "${BUNDLED_DEBUG_ID}_bundled_installing")
        staging.deleteRecursively()
        check(staging.mkdirs()) { "Không thể tạo thư mục cài model TTS debug" }
        try {
            REQUIRED_FILES.forEach { fileName ->
                context.assets.open("$BUNDLED_DEBUG_ASSET_PATH/$fileName").use { input ->
                    File(staging, fileName).outputStream().buffered().use(input::copyTo)
                }
            }
            runCatching {
                context.assets.open("$BUNDLED_DEBUG_ASSET_PATH/LICENSE").use { input ->
                    File(staging, "LICENSE").outputStream().buffered().use(input::copyTo)
                }
            }
            val config = JSONObject(File(staging, "tts_config.json").readText())
            val speakers = config.getJSONObject("speakers")
            val voices = speakers.keys().asSequence()
                .map { name -> LocalTtsVoice(speakers.getInt(name), name) }
                .sortedBy(LocalTtsVoice::id)
                .toList()
            val model = LocalTtsModel(
                id = BUNDLED_DEBUG_ID,
                name = "Valtec Vietnamese TTS (Debug)",
                engine = ENGINE_VALTEC_VITS,
                language = "vi",
                sampleRate = config.optInt("sample_rate", 24_000),
                voices = voices,
                defaultVoiceId = voices.firstOrNull()?.id ?: 0,
                attribution = "Valtec Team; bundled in debug builds for testing",
                license = "CC BY-NC 4.0",
                directoryPath = staging.absolutePath,
                checksum = calculateChecksum(staging, ENGINE_VALTEC_VITS),
                sizeBytes = staging.directorySize(),
            )
            write(model, staging)
            target.deleteRecursively()
            if (!staging.renameTo(target)) {
                staging.copyRecursively(target, overwrite = true)
            }
        } catch (error: Throwable) {
            target.deleteRecursively()
            throw IOException("Không thể cài model Valtec nhúng trong bản debug", error)
        } finally {
            staging.deleteRecursively()
        }
    }

    internal fun write(model: LocalTtsModel, directory: File) {
        val json = JSONObject()
            .put("schemaVersion", 2)
            .put("id", model.id)
            .put("name", model.name)
            .put("engine", model.engine)
            .put("language", model.language)
            .put("sampleRate", model.sampleRate)
            .put("defaultVoiceId", model.defaultVoiceId)
            .put("attribution", model.attribution)
            .put("license", model.license)
            .put("checksum", model.checksum)
            .put("sizeBytes", model.sizeBytes)
            .put("voices", JSONArray().apply {
                model.voices.forEach { voice ->
                    put(JSONObject().put("id", voice.id).put("name", voice.name))
                }
            })
        File(directory, MANIFEST_FILE).writeText(json.toString(2))
    }

    private fun ensureManifest(directory: File) {
        val manifest = File(directory, MANIFEST_FILE)
        if (manifest.isFile) return

        // 1. Piper
        if (File(directory, PIPER_MODEL_FILE).isFile && File(directory, PIPER_TOKENS_FILE).isFile) {
            val name = directory.name
            ensurePiperTokensNormalized(directory)
            ensurePiperConfigExists(directory)
            ensurePiperManifestExists(directory, name, "Piper $name", name)
            return
        }

        // 2. VieNeu Turbo
        if (File(directory, "vieneu-v3-turbo.gguf").isFile || File(directory, "model.gguf").isFile) {
            val id = directory.name
            val manifestJson = JSONObject().apply {
                put("id", id)
                put("name", "VieNeu TTS v3 Turbo (GGUF)")
                put("version", 1)
                put("engine", ENGINE_VIENEU_AUDIO_CPP)
                put("language", "vi")
                put("sampleRate", 24000)
                put("voices", JSONArray().apply {
                    DEFAULT_VIENEU_NANO_BASE_VOICES.forEach { v ->
                        put(JSONObject().put("id", v.id).put("name", v.name))
                    }
                })
                put("defaultVoiceId", 0)
                put("attribution", "Phạm Nguyễn Ngọc Bảo (VieNeu-TTS-v3-Turbo)")
                put("license", "Apache 2.0")
                put("sizeBytes", directory.directorySize())
            }
            manifest.writeText(manifestJson.toString(2))
            return
        }

        // 3. Valtec
        if (File(directory, "tts_config.json").isFile && (File(directory, "decoder.onnx").isFile || File(directory, "text_encoder.onnx").isFile)) {
            val id = directory.name
            val config = runCatching { JSONObject(File(directory, "tts_config.json").readText()) }.getOrNull()
            val speakers = config?.optJSONObject("speakers")
            val voices = JSONArray()
            if (speakers != null) {
                speakers.keys().asSequence().forEach { sName ->
                    voices.put(JSONObject().put("id", speakers.getInt(sName)).put("name", sName))
                }
            } else {
                voices.put(JSONObject().put("id", 0).put("name", "Mặc định"))
            }
            val manifestJson = JSONObject().apply {
                put("id", id)
                put("name", "Valtec Vietnamese TTS")
                put("version", 1)
                put("engine", ENGINE_VALTEC_VITS)
                put("language", "vi")
                put("sampleRate", config?.optInt("sample_rate", 22050) ?: 22050)
                put("voices", voices)
                put("defaultVoiceId", 0)
                put("attribution", "Valtec Team")
                put("license", "CC BY-NC 4.0")
                put("sizeBytes", directory.directorySize())
            }
            manifest.writeText(manifestJson.toString(2))
            return
        }

        // 4. ZeroTTS
        if (File(directory, "prefix_step.onnx").isFile || File(directory, "moss_audio_tokenizer_decode_full.onnx").isFile) {
            val id = directory.name
            val manifestJson = JSONObject().apply {
                put("id", id)
                put("name", "ZeroTTS Base ONNX")
                put("version", 1)
                put("engine", ENGINE_ZEROTTS)
                put("language", "vi")
                put("sampleRate", 24000)
                put("voices", JSONArray().put(JSONObject().put("id", 0).put("name", "ZeroTTS Mặc định")))
                put("defaultVoiceId", 0)
                put("attribution", "ZeroTTS Team")
                put("license", "MIT")
                put("sizeBytes", directory.directorySize())
            }
            manifest.writeText(manifestJson.toString(2))
            return
        }

        // 5. VieNeu Nano
        if (File(directory, "codec_decoder.onnx").isFile && File(directory, "text_encoder.onnx").isFile) {
            val id = directory.name
            val manifestJson = JSONObject().apply {
                put("id", id)
                put("name", "VieNeu TTS v3 Nano (Flow-Matching 48M)")
                put("version", 1)
                put("engine", ENGINE_VIENEU_NANO_ONNX)
                put("language", "vi")
                put("sampleRate", 24000)
                put("voices", JSONArray().apply {
                    DEFAULT_VIENEU_NANO_BASE_VOICES.forEach { v ->
                        put(JSONObject().put("id", v.id).put("name", v.name))
                    }
                })
                put("defaultVoiceId", 0)
                put("attribution", "Phạm Nguyễn Ngọc Bảo (VieNeu-TTS-v3-Nano)")
                put("license", "Apache 2.0")
                put("sizeBytes", directory.directorySize())
            }
            manifest.writeText(manifestJson.toString(2))
            return
        }
    }

    private fun read(directory: File): LocalTtsModel {
        ensureManifest(directory)
        val manifest = File(directory, MANIFEST_FILE)
        if (!manifest.isFile) throw IOException("Thiếu $MANIFEST_FILE")
        val json = JSONObject(manifest.readText())
        val id = json.optString("id", directory.name).takeIf { it.isNotBlank() } ?: directory.name
        if (!SAFE_ID.matches(id)) throw IOException("ID model TTS không hợp lệ: $id")
        val engine = json.getString("engine")
        requiredFiles(engine).forEach { fileName ->
            if (fileName == "model.gguf" && engine == ENGINE_VIENEU_AUDIO_CPP) {
                if (!File(directory, "model.gguf").isFile && !File(directory, "vieneu-v3-turbo.gguf").isFile) {
                    throw IOException("Thiếu model.gguf hoặc vieneu-v3-turbo.gguf")
                }
            } else if (!File(directory, fileName).isFile) {
                throw IOException("Thiếu $fileName")
            }
        }
        val voicesJson = json.optJSONArray("voices") ?: JSONArray()
        val voices = buildList {
            for (index in 0 until voicesJson.length()) {
                val voice = voicesJson.getJSONObject(index)
                add(LocalTtsVoice(voice.getInt("id"), voice.getString("name")))
            }
            if (engine == ENGINE_VIENEU_AUDIO_CPP || engine == ENGINE_VIENEU_NANO_ONNX) {
                val voicesDir = File(directory, "voices")
                if (voicesDir.isDirectory) {
                    voicesDir.listFiles()?.filter { it.isDirectory }?.forEach { subDir ->
                        val vId = subDir.name.toIntOrNull()
                        if (vId != null && none { it.id == vId }) {
                            val nameFile = File(subDir, "name.txt")
                            val vName = if (nameFile.isFile) nameFile.readText().trim()
                                else LocalTtsModelImporter.VIENEU_KNOWN_VOICES[vId] ?: "Giọng #$vId"
                            add(LocalTtsVoice(vId, vName))
                        }
                    }
                }
            }
        }.sortedBy(LocalTtsVoice::id)
        if (voices.isEmpty()) throw IOException("Model TTS không có giọng đọc")
        return LocalTtsModel(
            id = id,
            name = json.getString("name"),
            engine = engine,
            language = json.optString("language", "vi"),
            sampleRate = json.optInt("sampleRate", 24_000),
            voices = voices,
            defaultVoiceId = json.optInt("defaultVoiceId", voices.first().id),
            attribution = json.optString("attribution"),
            license = json.optString("license"),
            directoryPath = directory.absolutePath,
            checksum = json.optString("checksum").ifBlank { calculateChecksum(directory, engine) },
            sizeBytes = if (directory.directorySize() >= 100_000_000L) {
                directory.directorySize()
            } else {
                val fromJson = json.optLong("sizeBytes", 0L)
                if (fromJson >= 100_000_000L) fromJson else directory.directorySize()
            },
        )
    }

    internal fun calculateChecksum(directory: File, engine: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        requiredFiles(engine).sorted().forEach { fileName ->
            digest.update(fileName.toByteArray(Charsets.UTF_8))
            val file = if (File(directory, fileName).isFile) {
                File(directory, fileName)
            } else if (File(directory, fileName.replace(".onnx", ".int8.onnx")).isFile) {
                File(directory, fileName.replace(".onnx", ".int8.onnx"))
            } else if (File(directory, fileName.replace(".onnx", ".ort")).isFile) {
                File(directory, fileName.replace(".onnx", ".ort"))
            } else {
                File(directory, fileName)
            }
            file.inputStream().buffered().use { input ->
                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    digest.update(buffer, 0, read)
                }
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun File.directorySize(): Long =
        walkTopDown().filter(File::isFile).sumOf(File::length)

    companion object {
        const val ENGINE_VALTEC_VITS = "valtec-vits-onnx-v1"
        const val ENGINE_PIPER_VITS = "piper-vits-onnx-v1"
        const val ENGINE_ZEROTTS = "zerotts-onnx-v1"
        const val ENGINE_VIENEU_AUDIO_CPP = "vieneu-audio-cpp-gguf-v1"
        const val ENGINE_VIENEU_NANO_ONNX = "vieneu-nano-onnx-v1"
        const val MANIFEST_FILE = "tts-model.json"
        const val MODEL_ROOT = "tts_models"
        const val BUNDLED_DEBUG_ID = "76616c7465632d766e2d7631"
        const val PIPER_MODEL_NGOCNGAN_ID = "70697065722d6e67616e3031" // piper-ngan01
        const val PIPER_MODEL_NGOCHUYEN_ID = "70697065722d687579656e31" // piper-huyen1
        const val PIPER_MODEL_ADAM_ID = "70697065722d6164616d3031" // piper-adam01
        const val PIPER_MODEL_ZH_HUAYAN_ID = "70697065722d7a682d687561" // piper-zh-hua (Huayan Nano)
        const val PIPER_MODEL_EN_LESSAC_ID = "70697065722d656e2d6c6573" // piper-en-les (Lessac Nano)
        val PRESERVED_MODEL_IDS = setOf(
            "7669656e65752d6e616e6f31", // vieneu-nano1
            "76616c7465632d7669303031", // valtec-vi001
            PIPER_MODEL_NGOCNGAN_ID,
            PIPER_MODEL_NGOCHUYEN_ID,
            PIPER_MODEL_ADAM_ID,
            PIPER_MODEL_ZH_HUAYAN_ID,
            PIPER_MODEL_EN_LESSAC_ID,
        )
        const val PIPER_MODEL_FILE = "model.onnx"
        const val PIPER_CONFIG_FILE = "model.onnx.json"
        const val PIPER_TOKENS_FILE = "tokens.txt"
        private const val BUNDLED_DEBUG_ASSET_PATH = "tts_models/valtec_vi"
        private const val VIENEU_NANO_ASSET_PATH = "tts_models/vieneu_nano"
        val REQUIRED_FILES = setOf(
            "text_encoder.onnx",
            "duration_predictor.onnx",
            "flow.onnx",
            "decoder.onnx",
            "tts_config.json",
        )
        val PIPER_REQUIRED_FILES = setOf(
            PIPER_MODEL_FILE,
            PIPER_CONFIG_FILE,
            PIPER_TOKENS_FILE,
        )
        val VIENEU_NANO_REQUIRED_FILES = setOf(
            "vector_estimator.onnx",
            "codec_decoder.onnx",
            "text_encoder.onnx",
            "duration_predictor.onnx",
            "constants.npz",
            "config.json",
        )
        val VIENEU_NANO_CLONING_FILES = setOf(
            "speaker_encoder.onnx",
            "reference_encoder.onnx",
            "voices_v3_nano.json",
            "sea_g2p.bin",
        )
        val VIENEU_NANO_ALL_BUNDLED_FILES = VIENEU_NANO_REQUIRED_FILES + VIENEU_NANO_CLONING_FILES
        val DEFAULT_VIENEU_NANO_BASE_VOICES = listOf(
            LocalTtsVoice(0, "Minh Quân Pro"),
            LocalTtsVoice(1, "Adam bựa"),
            LocalTtsVoice(2, "Trúc Ly"),
            LocalTtsVoice(3, "Anh Khôi"),
            LocalTtsVoice(4, "Mai Anh"),
            LocalTtsVoice(5, "Thùy Dung"),
            LocalTtsVoice(6, "Thiền Tâm Đức"),
            LocalTtsVoice(7, "Ngọc Huyền"),
            LocalTtsVoice(8, "Quang Sơn"),
            LocalTtsVoice(9, "Ngọc Trân"),
            LocalTtsVoice(10, "Minh Đức"),
            LocalTtsVoice(11, "Phạm Tuyên"),
            LocalTtsVoice(12, "Thái Sơn"),
            LocalTtsVoice(13, "Xuân Vĩnh"),
            LocalTtsVoice(14, "Thanh Bình"),
            LocalTtsVoice(15, "Ngọc Linh"),
            LocalTtsVoice(16, "Đoan Trang"),
            LocalTtsVoice(17, "Thục Đoan"),
            LocalTtsVoice(18, "Minh Triết"),
            LocalTtsVoice(19, "Mỹ Duyên"),
            LocalTtsVoice(20, "Quỳnh Anh"),
            LocalTtsVoice(21, "Đức Trí"),
            LocalTtsVoice(22, "Kim Thanh"),
            LocalTtsVoice(23, "Adam"),
            LocalTtsVoice(24, "Mạnh Dũng"),
        )
        val ZEROTTS_REQUIRED_FILES = setOf(
            "config.json",
            "tokenizer.json",
            "null_voice_emb.npy",
            "silence_frame.npy",
            "text_encoder.onnx",
            "prefix_step.onnx",
            "local_frame_decode.onnx",
            "moss_audio_tokenizer_decode_full.onnx",
            "moss_audio_tokenizer_decode_step.onnx",
            "moss_audio_tokenizer_decode_shared.data",
            "zerotts_voices.json",
        )
        val VIENEU_REQUIRED_FILES = setOf(
            "model.gguf",
            "config.json",
            "tokenizer.json",
            "tokenizer_config.json",
            "special_tokens_map.json",
            "speech_tokenizer/config.json",
            "voices/0/ref_codes.txt",
            "voices/0/speaker.emb.txt",
            "sea_g2p.bin",
        )

        internal fun requiredFiles(engine: String): Set<String> = when (engine) {
            ENGINE_VALTEC_VITS -> REQUIRED_FILES
            ENGINE_PIPER_VITS -> PIPER_REQUIRED_FILES
            ENGINE_ZEROTTS -> ZEROTTS_REQUIRED_FILES
            ENGINE_VIENEU_AUDIO_CPP -> VIENEU_REQUIRED_FILES
            ENGINE_VIENEU_NANO_ONNX -> VIENEU_NANO_REQUIRED_FILES
            else -> throw IOException("Engine model TTS chưa được hỗ trợ: $engine")
        }

        private val SAFE_ID = Regex("^[a-zA-Z0-9._-]{3,64}$")
    }
}
