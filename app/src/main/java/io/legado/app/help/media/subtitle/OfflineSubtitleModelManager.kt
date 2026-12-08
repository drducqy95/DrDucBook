package io.legado.app.help.media.subtitle

import android.content.Context
import io.legado.app.constant.AppLog
import io.legado.app.domain.manga.MangaOcrScript
import io.legado.app.help.asset.ExternalAssetResolver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.util.zip.ZipInputStream

/**
 * Manages offline subtitle models and assets:
 * - SenseVoice GGUF multilingual speech-to-text model
 * - Silero VAD voice activity detection model
 * - PaddleOCR v5 offline OCR models
 *
 * Automatically unpacks from assets into app storage on first access with progress tracking.
 */
class OfflineSubtitleModelManager(private val context: Context) {

    companion object {
        private const val TAG = "OfflineSubtitleModelManager"
        private const val MODELS_DIR = "offline_subtitle_models"

        const val SENSEVOICE_GGUF_ASSET = "offline/asr/sensevoice-small-q8.gguf"
        const val SILERO_VAD_ASSET = "offline/vad/silero_vad_16k.safetensors"
        const val PPOCR_DEFAULT_MNN_ZIP_ASSET = "offline/ocr/ppocr-default.zip"
        const val PPOCR_KOREAN_MNN_ZIP_ASSET = "offline/ocr/ppocr-korean.zip"
        const val PPOCR_MNN_ZIP_ASSET = PPOCR_DEFAULT_MNN_ZIP_ASSET
    }

    private val rootDir: File by lazy {
        File(context.filesDir, MODELS_DIR).apply { mkdirs() }
    }

    val asrDir: File get() = File(rootDir, "asr").apply { mkdirs() }
    val vadDir: File get() = File(rootDir, "vad").apply { mkdirs() }
    val ocrDir: File get() = File(rootDir, "ocr").apply { mkdirs() }

    fun getSenseVoiceFile(): File {
        return ExternalAssetResolver.resolveSenseVoiceModel(context) ?: File(asrDir, "sensevoice-small-q8.gguf")
    }

    fun getSileroVadFile(): File {
        return ExternalAssetResolver.resolveSileroVadModel(context) ?: File(vadDir, "silero_vad_16k.safetensors")
    }

    fun getOcrDir(script: MangaOcrScript = MangaOcrScript.LATIN): File {
        ExternalAssetResolver.resolveOcrDir(context, script)?.let { return it }
        return if (script == MangaOcrScript.KOREAN) {
            File(ocrDir, "korean").apply { mkdirs() }
        } else {
            File(ocrDir, "default").apply { mkdirs() }
        }
    }

    fun getDetMnnFile(script: MangaOcrScript = MangaOcrScript.LATIN): File {
        val resolved = ExternalAssetResolver.resolveOcrDir(context, script)
        if (resolved != null) {
            val file = File(resolved, "det.mnn")
            if (file.exists()) return file
        }
        val dir = getOcrDir(script)
        val file = File(dir, "det.mnn")
        if (file.exists()) return file
        val legacy = File(ocrDir, "det.mnn")
        if (legacy.exists() && script != MangaOcrScript.KOREAN) return legacy
        return file
    }

    fun getRecMnnFile(script: MangaOcrScript = MangaOcrScript.LATIN): File {
        val resolved = ExternalAssetResolver.resolveOcrDir(context, script)
        if (resolved != null) {
            val file = File(resolved, "rec.mnn")
            if (file.exists()) return file
        }
        val dir = getOcrDir(script)
        val file = File(dir, "rec.mnn")
        if (file.exists()) return file
        val legacy = File(ocrDir, "rec.mnn")
        if (legacy.exists() && script != MangaOcrScript.KOREAN) return legacy
        return file
    }

    fun getKeysFile(script: MangaOcrScript = MangaOcrScript.LATIN): File {
        val resolved = ExternalAssetResolver.resolveOcrDir(context, script)
        if (resolved != null) {
            val file = File(resolved, "keys.txt")
            if (file.exists()) return file
        }
        val dir = getOcrDir(script)
        val file = File(dir, "keys.txt")
        if (file.exists()) return file
        val legacy = File(ocrDir, "keys.txt")
        if (legacy.exists() && script != MangaOcrScript.KOREAN) return legacy
        return file
    }

    fun isMnnOcrAvailable(script: MangaOcrScript = MangaOcrScript.LATIN): Boolean {
        val det = getDetMnnFile(script)
        val rec = getRecMnnFile(script)
        val keys = getKeysFile(script)
        return det.exists() && det.length() > 1_000_000L &&
                rec.exists() && rec.length() > 1_000_000L &&
                keys.exists() && keys.length() > 10_000L
    }

    fun isSenseVoiceAvailable(): Boolean {
        val file = getSenseVoiceFile()
        return file.exists() && file.length() > 100_000_000L
    }

    fun isVadAvailable(): Boolean {
        val file = getSileroVadFile()
        return file.exists() && file.length() > 500_000L
    }

    fun isOcrAvailable(script: MangaOcrScript = MangaOcrScript.LATIN): Boolean {
        return isMnnOcrAvailable(script)
    }

    suspend fun ensureSenseVoiceModel(onProgress: (String, Float) -> Unit = { _, _ -> }): File? =
        withContext(Dispatchers.IO) {
            val target = getSenseVoiceFile()
            if (isSenseVoiceAvailable()) return@withContext target

            onProgress("Đang nạp model SenseVoice GGUF từ assets...", 0.1f)
            val success = copyAssetToFile(SENSEVOICE_GGUF_ASSET, target) { p ->
                onProgress("Đang giải nén SenseVoice GGUF: ${(p * 100).toInt()}%", 0.1f + p * 0.85f)
            }

            if (success && target.exists() && target.length() > 0L) {
                onProgress("Đã nạp xong model SenseVoice GGUF!", 1.0f)
                target
            } else {
                null
            }
        }

    suspend fun ensureSileroVadModel(onProgress: (String, Float) -> Unit = { _, _ -> }): File? =
        withContext(Dispatchers.IO) {
            val target = getSileroVadFile()
            if (isVadAvailable()) return@withContext target

            onProgress("Đang nạp model Silero VAD từ assets...", 0.2f)
            val success = copyAssetToFile(SILERO_VAD_ASSET, target) { p ->
                onProgress("Đang nạp Silero VAD: ${(p * 100).toInt()}%", 0.2f + p * 0.75f)
            }

            if (success && target.exists() && target.length() > 0L) {
                target
            } else {
                null
            }
        }

    suspend fun ensureOcrModel(
        script: MangaOcrScript = MangaOcrScript.LATIN,
        onProgress: (String, Float) -> Unit = { _, _ -> },
    ): File? = withContext(Dispatchers.IO) {
        if (isMnnOcrAvailable(script)) return@withContext getOcrDir(script)

        val assetPath = if (script == MangaOcrScript.KOREAN) {
            PPOCR_KOREAN_MNN_ZIP_ASSET
        } else {
            PPOCR_DEFAULT_MNN_ZIP_ASSET
        }
        val targetDir = getOcrDir(script)
        val langName = if (script == MangaOcrScript.KOREAN) "Hàn" else "Trung/Nhật/Anh"

        onProgress("Đang giải nén model PaddleOCR PP-OCRv6 MNN ($langName) từ assets...", 0.2f)
        val success = extractZipAssetToDir(assetPath, targetDir)

        if (success && isMnnOcrAvailable(script)) {
            onProgress("Đã chuẩn bị xong model OCR ngoại tuyến ($langName)!", 1.0f)
            targetDir
        } else {
            null
        }
    }

    private fun copyAssetToFile(
        assetPath: String,
        targetFile: File,
        onProgress: (Float) -> Unit,
    ): Boolean {
        return try {
            val assetManager = context.assets
            val assetNames = runCatching { assetManager.list(File(assetPath).parent ?: "") }.getOrNull()
            val fileName = File(assetPath).name
            if (assetNames == null || !assetNames.contains(fileName)) {
                AppLog.put("$TAG: Asset $assetPath không tồn tại trong APK.")
                return false
            }

            targetFile.parentFile?.mkdirs()
            val tmpFile = File(targetFile.parentFile, "${targetFile.name}.tmp")

            assetManager.open(assetPath).use { input ->
                val totalBytes = input.available().toLong().coerceAtLeast(1L)
                FileOutputStream(tmpFile).use { output ->
                    val buffer = ByteArray(256 * 1024)
                    var read: Int
                    var copied = 0L
                    while (input.read(buffer).also { read = it } != -1) {
                        output.write(buffer, 0, read)
                        copied += read
                        if (totalBytes > 0) {
                            onProgress((copied.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
                        }
                    }
                    output.flush()
                }
            }

            if (targetFile.exists()) targetFile.delete()
            tmpFile.renameTo(targetFile)
            AppLog.put("$TAG: Đã sao chép asset $assetPath -> ${targetFile.absolutePath} (${targetFile.length()} bytes)")
            true
        } catch (e: Exception) {
            AppLog.put("$TAG: Lỗi sao chép asset $assetPath: ${e.message}", e)
            false
        }
    }

    private fun extractZipAssetToDir(assetPath: String, targetDir: File): Boolean {
        return try {
            val assetManager = context.assets
            assetManager.open(assetPath).use { input ->
                ZipInputStream(input).use { zis ->
                    var entry = zis.nextEntry
                    val buffer = ByteArray(64 * 1024)
                    while (entry != null) {
                        val outFile = File(targetDir, entry.name)
                        if (entry.isDirectory) {
                            outFile.mkdirs()
                        } else {
                            outFile.parentFile?.mkdirs()
                            FileOutputStream(outFile).use { fos ->
                                var len: Int
                                while (zis.read(buffer).also { len = it } != -1) {
                                    fos.write(buffer, 0, len)
                                }
                                fos.flush()
                            }
                        }
                        zis.closeEntry()
                        entry = zis.nextEntry
                    }
                }
            }
            AppLog.put("$TAG: Giải nén thành công $assetPath -> ${targetDir.absolutePath}")
            true
        } catch (e: Exception) {
            AppLog.put("$TAG: Lỗi giải nén zip asset $assetPath: ${e.message}", e)
            false
        }
    }
}
