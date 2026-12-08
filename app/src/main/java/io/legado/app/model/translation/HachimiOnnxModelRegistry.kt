package io.legado.app.model.translation

import android.content.Context
import io.legado.app.help.asset.ExternalAssetResolver
import org.json.JSONObject
import java.io.File
import java.io.IOException

data class NmtModelDescriptor(
    val id: String,
    val name: String,
    val headDimension: Long = 64L,
    val decoderLayers: Int = 2,
    val attentionHeads: Long = 8L,
    val defaultNoRepeatNgramSize: Int = 2,
    val attribution: String = "HachimiMT-60 by ngocdang83 · CC-BY-4.0",
    val supportsSourcePrompt: Boolean = false,
    val decoderStartTokenId: Int = 1,
    val forcedBosTokenId: Int? = null,
    val eosTokenId: Int = 2,
    val vocabSize: Int = 24000,
    val minRamRequiredMb: Int = 1000,
)

class HachimiOnnxModelRegistry(private val context: Context) {

    private fun isDirectoryValid(dir: File): Boolean {
        if (!dir.isDirectory) return false
        val hasEncoder = File(dir, ENCODER_FILE).isFile || File(dir, "encoder_model_quantized.onnx").isFile
        val hasDecoder = File(dir, DECODER_FILE).isFile || File(dir, "decoder_model_merged_quantized.onnx").isFile
        val hasTokenizer = File(dir, TOKENIZER_FILE).isFile
        val hasTargetTokenizer = File(dir, TARGET_TOKENIZER_FILE).isFile
        val hasDetokenizer = File(dir, DETOKENIZER_FILE).isFile
        return hasEncoder && hasDecoder && hasTokenizer && hasTargetTokenizer && hasDetokenizer
    }

    fun isInstalled(modelId: String = DEFAULT_MODEL_ID): Boolean {
        if (modelId == ENVIT5_MODEL_ID && ExternalAssetResolver.isEnViT5Installed(context)) {
            return true
        }
        if (modelId == HACHIMI_QT_MODEL_ID && ExternalAssetResolver.isHachimiQtInstalled(context)) {
            return true
        }
        if ((modelId == DEFAULT_MODEL_ID || modelId == "hachimi_mt60_zh_vi") && ExternalAssetResolver.isHachimiInstalled(context)) {
            return true
        }
        return isDirectoryValid(modelDirectory(modelId))
    }

    fun missingFiles(modelId: String = DEFAULT_MODEL_ID): List<String> {
        if (isInstalled(modelId)) return emptyList()
        val dir = modelDirectory(modelId)
        val missing = mutableListOf<String>()
        if (!File(dir, ENCODER_FILE).isFile && !File(dir, "encoder_model_quantized.onnx").isFile) {
            missing.add(ENCODER_FILE)
        }
        if (!File(dir, DECODER_FILE).isFile && !File(dir, "decoder_model_merged_quantized.onnx").isFile) {
            missing.add(DECODER_FILE)
        }
        if (!File(dir, TOKENIZER_FILE).isFile) missing.add(TOKENIZER_FILE)
        if (!File(dir, TARGET_TOKENIZER_FILE).isFile) missing.add(TARGET_TOKENIZER_FILE)
        if (!File(dir, DETOKENIZER_FILE).isFile) missing.add(DETOKENIZER_FILE)
        return missing
    }

    fun installedDirectory(modelId: String = DEFAULT_MODEL_ID): File {
        val dir = modelDirectory(modelId)
        if (!isInstalled(modelId)) {
            val missing = missingFiles(modelId)
            throw IOException(
                "NMT model '$modelId' is not installed. Missing files: $missing. " +
                    "Open Translation settings, download the ZIP, then import it."
            )
        }
        return dir
    }

    fun modelDescriptor(modelId: String = DEFAULT_MODEL_ID): NmtModelDescriptor {
        val dir = modelDirectory(modelId)
        val manifestFile = File(dir, MANIFEST_FILE)
        if (manifestFile.isFile) {
            val json = runCatching { JSONObject(manifestFile.readText()) }.getOrNull()
            if (json != null) {
                val isNllb = modelId == NLLB_MODEL_ID || json.optString("id") == NLLB_MODEL_ID || json.optString("modelId") == NLLB_MODEL_ID
                val isQt = modelId == HACHIMI_QT_MODEL_ID || json.optString("id") == HACHIMI_QT_MODEL_ID || json.optString("modelId") == HACHIMI_QT_MODEL_ID
                val isEnViT5 = modelId == ENVIT5_MODEL_ID || json.optString("id") == ENVIT5_MODEL_ID || json.optString("modelId") == ENVIT5_MODEL_ID
                return NmtModelDescriptor(
                    id = json.optString("id", json.optString("modelId", modelId)),
                    name = json.optString("name", json.optString("displayName", if (isQt) "HachimiMT-60-QT zh-vi" else if (isNllb) "NLLB-200 Distilled 600M" else if (isEnViT5) "EnViT5 English-Vietnamese ONNX INT8" else "HachimiMT-60 zh-vi")),
                    headDimension = json.optLong("headDimension", if (isQt) 72L else 64L),
                    decoderLayers = json.optInt("decoderLayers", if (isNllb || isEnViT5) 12 else 2),
                    attentionHeads = json.optLong("attentionHeads", if (isNllb) 16L else if (isEnViT5) 12L else 8L),
                    defaultNoRepeatNgramSize = json.optInt("defaultNoRepeatNgramSize", json.optInt("recommendedNoRepeatNgramSize", if (isQt) 0 else 2)),
                    attribution = json.optString("attribution", if (isQt) "HachimiMT-60-QT by ngocdang83 · CC-BY-4.0" else if (isNllb) "facebook/nllb-200-distilled-600M · Meta AI" else if (isEnViT5) "Chi-Thang/envit5-translation-onnx-int8 · Apache 2.0" else "HachimiMT-60 by ngocdang83 · CC-BY-4.0"),
                    supportsSourcePrompt = json.optBoolean("supportsSourcePrompt", false),
                    decoderStartTokenId = json.optInt("decoderStartTokenId", if (isNllb) 2 else if (isEnViT5) 0 else 1),
                    forcedBosTokenId = if (json.has("forcedBosTokenId") && !json.isNull("forcedBosTokenId")) json.getInt("forcedBosTokenId") else (if (isNllb) 256193 else null),
                    eosTokenId = json.optInt("eosTokenId", if (isEnViT5) 1 else 2),
                    vocabSize = json.optInt("vocabSize", if (isNllb) 256204 else if (isEnViT5) 50048 else 24000),
                    minRamRequiredMb = json.optInt("minRamRequiredMb", if (isNllb) 3000 else if (isEnViT5) 1000 else 1000),
                )
            }
        }
        return when (modelId) {
            HACHIMI_QT_MODEL_ID -> NmtModelDescriptor(
                id = HACHIMI_QT_MODEL_ID,
                name = "HachimiMT-60-QT zh-vi",
                headDimension = 72L,
                defaultNoRepeatNgramSize = 0,
                attribution = "HachimiMT-60-QT by ngocdang83 · CC-BY-4.0"
            )
            NLLB_MODEL_ID -> NmtModelDescriptor(
                id = NLLB_MODEL_ID,
                name = "NLLB-200 Distilled 600M",
                headDimension = 64L,
                decoderLayers = 12,
                attentionHeads = 16L,
                defaultNoRepeatNgramSize = 2,
                attribution = "facebook/nllb-200-distilled-600M · Meta AI",
                decoderStartTokenId = 2,
                forcedBosTokenId = 256193,
                eosTokenId = 2,
                vocabSize = 256206,
                minRamRequiredMb = 3000
            )
            ENVIT5_MODEL_ID -> NmtModelDescriptor(
                id = ENVIT5_MODEL_ID,
                name = "EnViT5 English-Vietnamese ONNX INT8",
                headDimension = 64L,
                decoderLayers = 12,
                attentionHeads = 12L,
                defaultNoRepeatNgramSize = 2,
                attribution = "Chi-Thang/envit5-translation-onnx-int8 · Apache 2.0",
                decoderStartTokenId = 0,
                forcedBosTokenId = null,
                eosTokenId = 1,
                vocabSize = 50048,
                minRamRequiredMb = 1000
            )
            else -> NmtModelDescriptor(
                id = DEFAULT_MODEL_ID,
                name = "HachimiMT-60 zh-vi",
                headDimension = 64L,
                defaultNoRepeatNgramSize = 2,
                attribution = "HachimiMT-60 by ngocdang83 · CC-BY-4.0"
            )
        }
    }

    fun listInstalledModels(): List<NmtModelDescriptor> {
        val result = LinkedHashMap<String, NmtModelDescriptor>()

        // 1. Check known models via ExternalAssetResolver
        if (ExternalAssetResolver.isEnViT5Installed(context)) {
            result[ENVIT5_MODEL_ID] = modelDescriptor(ENVIT5_MODEL_ID)
        }
        if (ExternalAssetResolver.isHachimiQtInstalled(context)) {
            result[HACHIMI_QT_MODEL_ID] = modelDescriptor(HACHIMI_QT_MODEL_ID)
        }
        if (ExternalAssetResolver.isHachimiInstalled(context)) {
            result[DEFAULT_MODEL_ID] = modelDescriptor(DEFAULT_MODEL_ID)
        }

        // 2. Scan external_assets/translation subdirectories
        val externalTranslationDir = File(context.filesDir, "external_assets/translation")
        if (externalTranslationDir.isDirectory) {
            externalTranslationDir.listFiles()?.filter { it.isDirectory }?.forEach { dir ->
                if (isDirectoryValid(dir) && !result.containsKey(dir.name)) {
                    result[dir.name] = modelDescriptor(dir.name)
                }
            }
        }

        // 3. Scan legacy nmt_models directory
        val root = File(context.filesDir, MODEL_ROOT)
        if (root.isDirectory) {
            root.listFiles { f -> f.isDirectory }?.forEach { dir ->
                if (isDirectoryValid(dir) && !result.containsKey(dir.name)) {
                    result[dir.name] = modelDescriptor(dir.name)
                }
            }
        }

        return result.values.toList()
    }

    internal fun modelRoot(): File = File(context.filesDir, MODEL_ROOT).apply {
        if (!exists() && !mkdirs()) {
            throw IOException("Could not create NMT model directory")
        }
        if (!isDirectory) {
            throw IOException("NMT model path is not a directory")
        }
    }

    internal fun modelDirectory(modelId: String = DEFAULT_MODEL_ID): File {
        if (modelId == ENVIT5_MODEL_ID) {
            ExternalAssetResolver.resolveEnViT5Dir(context)?.let { return it }
        }
        if (modelId == HACHIMI_QT_MODEL_ID) {
            ExternalAssetResolver.resolveHachimiQtDir(context)?.let { return it }
        }
        if (modelId == DEFAULT_MODEL_ID || modelId == "hachimi_mt60_zh_vi") {
            ExternalAssetResolver.resolveHachimiDir(context)?.let { return it }
        }
        val externalCandidate = File(context.filesDir, "external_assets/translation/$modelId")
        if (externalCandidate.isDirectory) {
            return externalCandidate
        }
        return File(modelRoot(), modelId)
    }

    companion object {
        const val MODEL_ROOT = "nmt_models"
        const val MODEL_ID = "hachimi_onnx"
        const val DEFAULT_MODEL_ID = "hachimi_onnx"
        const val HACHIMI_QT_MODEL_ID = "hachimi_mt60_qt_zh_vi"
        const val NLLB_MODEL_ID = "nllb_200_distilled_600m"
        const val ENVIT5_MODEL_ID = "envit5_en_vi"
        const val ENCODER_FILE = "encoder_model.onnx"
        const val DECODER_FILE = "decoder_model_merged.onnx"
        const val TOKENIZER_FILE = "tokenizer.onnx"
        const val TARGET_TOKENIZER_FILE = "target_tokenizer.onnx"
        const val DETOKENIZER_FILE = "detokenizer.onnx"
        const val MANIFEST_FILE = "model_manifest.json"
        val REQUIRED_FILES = listOf(
            ENCODER_FILE,
            DECODER_FILE,
            TOKENIZER_FILE,
            TARGET_TOKENIZER_FILE,
            DETOKENIZER_FILE,
        )
        val OPTIONAL_FILES = setOf(
            MANIFEST_FILE,
            "NOTICE.txt",
            "README.md",
            "README.txt",
            "LICENSE",
            "LICENSE.txt",
        )

        fun isOptionalCompanionFile(fileName: String): Boolean =
            fileName in OPTIONAL_FILES ||
                fileName.endsWith(".onnx_data", ignoreCase = true) ||
                fileName.endsWith(".data", ignoreCase = true) ||
                fileName.endsWith(".bin", ignoreCase = true)
    }
}
