package io.legado.app.help.asset

import android.content.Context
import io.legado.app.domain.manga.MangaOcrScript
import java.io.File

/**
 * Unified resolver for external dynamic assets (Hugging Face Hub Micro-Kernel architecture).
 *
 * Priority order:
 * 1. `context.filesDir/external_assets/{module}/` (Dynamic assets from Hugging Face)
 * 2. Legacy local directories (e.g. `filesDir/offline_subtitle_models/`, `filesDir/local_tts_models/`)
 * 3. Fallback to bundled assets if present.
 */
object ExternalAssetResolver {

    const val EXTERNAL_ASSETS_DIR = "external_assets"

    fun getExternalAssetsRootDir(context: Context): File {
        return File(context.filesDir, EXTERNAL_ASSETS_DIR).apply { mkdirs() }
    }

    // --- Local AI (Hy-MT2 GGUF) ---

    fun resolveLocalAiHyMt2Model(context: Context): File? {
        val root = getExternalAssetsRootDir(context)
        // 1. External assets: check v2 (recommended), v2-stq42, then original
        val v2 = File(root, "local_ai/Hy-MT2-1.8B-1.25bit-v2.gguf")
        if (v2.isFile && v2.length() > 200_000_000L) return v2

        val v2stq = File(root, "local_ai/Hy-MT2-1.8B-1.25bit-v2-stq42.gguf")
        if (v2stq.isFile && v2stq.length() > 200_000_000L) return v2stq

        val orig = File(root, "local_ai/Hy-MT2-1.8B-1.25bit-original.gguf")
        if (orig.isFile && orig.length() > 200_000_000L) return orig

        // 2. asset_delivery/local_ai
        val assetDelivery = context.getExternalFilesDir(null)?.let {
            File(it, "asset_delivery/local_ai/Hy-MT2-1.8B-1.25bit-v2.gguf")
        }
        if (assetDelivery?.isFile == true && assetDelivery.length() > 200_000_000L) return assetDelivery

        val assetDeliveryInternal = File(context.filesDir, "asset_delivery/local_ai/Hy-MT2-1.8B-1.25bit-v2.gguf")
        if (assetDeliveryInternal.isFile && assetDeliveryInternal.length() > 200_000_000L) return assetDeliveryInternal

        // 3. Any gguf in local_ai external assets
        val localAiDir = File(getExternalAssetsRootDir(context), "local_ai")
        if (localAiDir.isDirectory) {
            val candidate = localAiDir.listFiles()?.firstOrNull { it.isFile && it.extension.equals("gguf", ignoreCase = true) }
            if (candidate != null && candidate.length() > 200_000_000L) return candidate
        }

        return null
    }

    // --- ASR & VAD (Speech-to-Text) ---

    fun resolveSenseVoiceModel(context: Context): File? {
        // 1. External assets
        val ext = File(getExternalAssetsRootDir(context), "asr/sensevoice-small-q8.gguf")
        if (ext.isFile && ext.length() > 50_000_000L) return ext

        // 2. Legacy offline_subtitle_models
        val legacy = File(context.filesDir, "offline_subtitle_models/asr/sensevoice-small-q8.gguf")
        if (legacy.isFile && legacy.length() > 50_000_000L) return legacy

        return null
    }

    fun resolveSileroVadModel(context: Context): File? {
        // 1. External assets
        val ext = File(getExternalAssetsRootDir(context), "asr/silero_vad_16k.safetensors")
        if (ext.isFile && ext.length() > 500_000L) return ext

        // 2. Legacy offline_subtitle_models
        val legacy = File(context.filesDir, "offline_subtitle_models/vad/silero_vad_16k.safetensors")
        if (legacy.isFile && legacy.length() > 500_000L) return legacy

        return null
    }

    // --- TTS (VieNeu Nano) ---

    fun resolveVieNeuNanoDir(context: Context): File? {
        // 1. External assets
        val ext = File(getExternalAssetsRootDir(context), "tts_models/vieneu_nano")
        if (isVieNeuDirValid(ext)) return ext

        // 2. Legacy local_tts_models
        val legacy = File(context.filesDir, "local_tts_models/vieneu_nano")
        if (isVieNeuDirValid(legacy)) return legacy

        return null
    }

    fun isVieNeuNanoInstalled(context: Context): Boolean {
        return resolveVieNeuNanoDir(context) != null
    }

    // --- TTS (VieNeu Turbo & Voice Cloner) ---

    fun resolveVieNeuTurboDir(context: Context): File? {
        val ext = File(getExternalAssetsRootDir(context), "tts_models/vieneu_turbo")
        if (isVieNeuTurboDirValid(ext)) return ext

        val legacy = File(context.filesDir, "local_tts_models/vieneu_turbo")
        if (isVieNeuTurboDirValid(legacy)) return legacy

        val legacyV3 = File(context.filesDir, "models/tts/7669656e65752d747572626f")
        if (isVieNeuTurboDirValid(legacyV3)) return legacyV3

        return null
    }

    fun isVieNeuTurboInstalled(context: Context): Boolean {
        return resolveVieNeuTurboDir(context) != null
    }

    private fun isVieNeuTurboDirValid(dir: File): Boolean {
        if (!dir.isDirectory) return false
        val gguf = File(dir, "vieneu-v3-turbo.gguf")
        val altGguf = File(dir, "model.gguf")
        return (gguf.isFile && gguf.length() > 50_000_000L) || (altGguf.isFile && altGguf.length() > 50_000_000L)
    }

    fun resolveVieNeuClonerDir(context: Context): File? {
        val ext = File(getExternalAssetsRootDir(context), "tts_models/vieneu_cloner")
        if (isVieNeuClonerDirValid(ext)) return ext

        val legacy = File(context.filesDir, "local_tts_models/vieneu_cloner")
        if (isVieNeuClonerDirValid(legacy)) return legacy

        return null
    }

    fun isVieNeuClonerInstalled(context: Context): Boolean {
        return resolveVieNeuClonerDir(context) != null
    }

    private fun isVieNeuClonerDirValid(dir: File): Boolean {
        if (!dir.isDirectory) return false
        val speaker = File(dir, "speaker_encoder.mnn")
        return speaker.isFile && speaker.length() > 1_000_000L
    }

    // --- NMT (EnViT5 English-Vietnamese Offline) ---

    fun resolveEnViT5Dir(context: Context): File? {
        val ext = File(getExternalAssetsRootDir(context), "translation/envit5")
        if (isEnViT5DirValid(ext)) return ext

        val legacy = File(context.filesDir, "translation/envit5")
        if (isEnViT5DirValid(legacy)) return legacy

        val nmtModelDir = File(context.filesDir, "nmt_models/envit5_en_vi")
        if (isEnViT5DirValid(nmtModelDir)) return nmtModelDir

        return null
    }

    fun isEnViT5Installed(context: Context): Boolean {
        return resolveEnViT5Dir(context) != null
    }

    private fun isEnViT5DirValid(dir: File): Boolean {
        if (!dir.isDirectory) return false
        val encoder = if (File(dir, "encoder_model.onnx").isFile) {
            File(dir, "encoder_model.onnx")
        } else {
            File(dir, "encoder_model_quantized.onnx")
        }
        val decoder = if (File(dir, "decoder_model_merged.onnx").isFile) {
            File(dir, "decoder_model_merged.onnx")
        } else {
            File(dir, "decoder_model_merged_quantized.onnx")
        }
        return encoder.isFile && encoder.length() > 10_000_000L &&
                decoder.isFile && decoder.length() > 10_000_000L
    }

    // --- NMT (Hachimi & Hachimi-QT MarianMT) ---

    fun resolveHachimiDir(context: Context): File? {
        val ext = File(getExternalAssetsRootDir(context), "translation/hachimi")
        if (isHachimiDirValid(ext)) return ext

        val legacy = File(context.filesDir, "nmt_models/hachimi_onnx")
        if (isHachimiDirValid(legacy)) return legacy

        return null
    }

    fun isHachimiInstalled(context: Context): Boolean {
        return resolveHachimiDir(context) != null
    }

    fun resolveHachimiQtDir(context: Context): File? {
        val ext = File(getExternalAssetsRootDir(context), "translation/hachimi_qt")
        if (isHachimiDirValid(ext)) return ext

        val legacy = File(context.filesDir, "nmt_models/hachimi_mt60_qt_zh_vi")
        if (isHachimiDirValid(legacy)) return legacy

        return null
    }

    fun isHachimiQtInstalled(context: Context): Boolean {
        return resolveHachimiQtDir(context) != null
    }

    private fun isHachimiDirValid(dir: File): Boolean {
        if (!dir.isDirectory) return false
        val enc = File(dir, "encoder_model.onnx")
        val dec = File(dir, "decoder_model_merged.onnx")
        return enc.isFile && enc.length() > 5_000_000L &&
                dec.isFile && dec.length() > 5_000_000L
    }

    // --- NLP (DrDucBook MiniRBT-h288 NER & Relation Extraction) ---

    fun resolveMiniRbtNerDir(context: Context): File? {
        val ext = File(getExternalAssetsRootDir(context), "translation/minirbt_ner")
        if (isMiniRbtNerDirValid(ext)) return ext

        val filesDir = File(context.filesDir, "models/nlp/nlp-minirbt-h288-onnx")
        if (isMiniRbtNerDirValid(filesDir)) return filesDir

        val legacyExt = File(getExternalAssetsRootDir(context), "translation/uie")
        if (isMiniRbtNerDirValid(legacyExt)) return legacyExt

        return null
    }

    fun isMiniRbtNerInstalled(context: Context): Boolean {
        return resolveMiniRbtNerDir(context) != null
    }

    private fun isMiniRbtNerDirValid(dir: File): Boolean {
        if (!dir.isDirectory) return false
        val hasModel = File(dir, "drduc_minirbt_ner_int8.onnx").isFile ||
            File(dir, "model_int8.onnx").isFile ||
            File(dir, "model.onnx").isFile
        val vocab = File(dir, "vocab.txt")
        return hasModel && vocab.isFile
    }

    private fun isVieNeuDirValid(dir: File): Boolean {
        if (!dir.isDirectory) return false
        val textEncoder = File(dir, "text_encoder.onnx")
        val codecDecoder = File(dir, "codec_decoder.onnx")
        val vectorEstimator = File(dir, "vector_estimator.onnx")
        return textEncoder.isFile && textEncoder.length() > 1_000_000L &&
                codecDecoder.isFile && codecDecoder.length() > 1_000_000L &&
                vectorEstimator.isFile && vectorEstimator.length() > 1_000_000L
    }

    // --- QuickTranslator 2025 Dictionary ---

    fun resolveQt2025DictDir(context: Context): File? {
        val ext = File(getExternalAssetsRootDir(context), "qt_dicts/qt2025")
        if (ext.isDirectory && File(ext, "qt2025-terms.qtdict").isFile) return ext
        return null
    }

    fun resolveQt2025TermsFile(context: Context): File? {
        val ext = File(getExternalAssetsRootDir(context), "qt_dicts/qt2025/qt2025-terms.qtdict")
        if (ext.isFile && ext.length() > 1_000_000L) return ext
        return null
    }

    fun resolveQt2025PhoneticFile(context: Context): File? {
        val ext = File(getExternalAssetsRootDir(context), "qt_dicts/qt2025/ChinesePhienAmWords.txt")
        if (ext.isFile && ext.length() > 1_000L) return ext
        return null
    }

    fun resolveQt2025RuleFile(context: Context): File? {
        val ext = File(getExternalAssetsRootDir(context), "qt_dicts/qt2025/LuatNhan.txt")
        if (ext.isFile && ext.length() > 1_000L) return ext
        return null
    }

    fun resolveQt2025SurnameFile(context: Context): File? {
        val ext = File(getExternalAssetsRootDir(context), "qt_dicts/qt2025/HoNguoi.txt")
        if (ext.isFile && ext.length() > 1_000L) return ext
        return null
    }

    fun resolveQt2025SuffixFile(context: Context): File? {
        val ext = File(getExternalAssetsRootDir(context), "qt_dicts/qt2025/HauTu.txt")
        if (ext.isFile && ext.length() > 1_000L) return ext
        return null
    }

    // --- OCR (PaddleOCR v5) ---

    fun resolveOcrDir(context: Context, script: MangaOcrScript = MangaOcrScript.LATIN): File? {
        val subPath = if (script == MangaOcrScript.KOREAN) "ocr/korean" else "ocr/default"

        // 1. External assets
        val ext = File(getExternalAssetsRootDir(context), subPath)
        if (isOcrDirValid(ext)) return ext

        // 2. Legacy offline_subtitle_models
        val legacySub = if (script == MangaOcrScript.KOREAN) "korean" else "default"
        val legacy = File(context.filesDir, "offline_subtitle_models/ocr/$legacySub")
        if (isOcrDirValid(legacy)) return legacy

        val legacyRoot = File(context.filesDir, "offline_subtitle_models/ocr")
        if (script != MangaOcrScript.KOREAN && isOcrDirValid(legacyRoot)) return legacyRoot

        return null
    }

    fun isOcrAvailable(context: Context, script: MangaOcrScript = MangaOcrScript.LATIN): Boolean {
        return resolveOcrDir(context, script) != null
    }

    fun resolveOcrLangDir(context: Context, langKey: String): File? {
        val root = getExternalAssetsRootDir(context)
        val ext = File(root, "ocr/$langKey")
        if (isOcrDirValid(ext)) return ext

        if (langKey == "default" || langKey == "latin") {
            val extDef = File(root, "ocr")
            if (isOcrDirValid(extDef)) return extDef
        }

        val legacy = File(context.filesDir, "offline_subtitle_models/ocr/$langKey")
        if (isOcrDirValid(legacy)) return legacy

        return null
    }

    fun isOcrLangAvailable(context: Context, langKey: String): Boolean {
        return resolveOcrLangDir(context, langKey) != null
    }

    private fun isOcrDirValid(dir: File): Boolean {
        if (!dir.isDirectory) return false
        val det = File(dir, "det.mnn")
        val rec = File(dir, "rec.mnn")
        val keys = File(dir, "keys.txt")
        return det.isFile && det.length() > 500_000L &&
                rec.isFile && rec.length() > 500_000L &&
                keys.isFile && keys.length() > 5_000L
    }
}
