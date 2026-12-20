package io.legado.app.model.nlp

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.util.UUID
import java.util.zip.ZipInputStream

object NlpModelImporter {

    suspend fun importDirectory(
        context: Context,
        sourceDirectory: File,
        modelId: String,
    ): File = withContext(Dispatchers.IO) {
        val registry = NlpModelRegistry(context)
        val requiredFiles = NlpModelRegistry.requiredFilesFor(modelId)
        val missingFiles = requiredFiles.filterNot { fileName ->
            File(sourceDirectory, fileName).isFile ||
                (fileName == "model.onnx" && File(sourceDirectory, "model_int4.onnx").isFile) ||
                (fileName == "model.onnx" && File(sourceDirectory, "model_int8.onnx").isFile)
        }
        if (missingFiles.isNotEmpty()) {
            throw IOException("Gói mô hình NLP '$modelId' thiếu các tệp bắt buộc: ${missingFiles.joinToString()}")
        }

        val targetDirectory = registry.modelDirectory(modelId)
        if (sourceDirectory.canonicalFile == targetDirectory.canonicalFile) return@withContext targetDirectory
        if (targetDirectory.exists() && !targetDirectory.deleteRecursively()) {
            throw IOException("Không thể thay thế mô hình NLP đã cài")
        }
        if (!sourceDirectory.renameTo(targetDirectory)) {
            sourceDirectory.copyRecursively(targetDirectory, overwrite = true)
            sourceDirectory.deleteRecursively()
        }

        val missingInstalledFiles = registry.missingFiles(modelId)
        if (missingInstalledFiles.isNotEmpty()) {
            targetDirectory.deleteRecursively()
            throw IOException("Gói mô hình NLP '$modelId' thiếu các tệp bắt buộc: ${missingInstalledFiles.joinToString()}")
        }
        targetDirectory
    }

    suspend fun import(
        context: Context,
        uri: Uri,
        onProgress: (Float) -> Unit = {},
    ): File = withContext(Dispatchers.IO) {
        val registry = NlpModelRegistry(context)
        val root = registry.modelRoot()
        val staging = File(root, "import_${UUID.randomUUID()}")
        if (!staging.mkdirs()) {
            throw IOException("Không thể tạo thư mục tạm để giải nén mô hình NLP")
        }

        try {
            extractZipSafely(context, uri, staging, onProgress)

            // Xác định Model ID từ manifest.json hoặc cấu trúc tệp
            val modelId = detectModelId(staging, uri)

            val targetDir = registry.modelDirectory(modelId)
            if (targetDir.exists()) {
                targetDir.deleteRecursively()
            }

            if (!staging.renameTo(targetDir)) {
                // Fallback nếu renameTo thất bại (khác mount point)
                staging.copyRecursively(targetDir, overwrite = true)
                staging.deleteRecursively()
            }

            val missing = registry.missingFiles(modelId)
            if (missing.isNotEmpty()) {
                throw IOException("Gói mô hình NLP '$modelId' thiếu các tệp bắt buộc: ${missing.joinToString()}")
            }

            targetDir
        } catch (e: Throwable) {
            staging.deleteRecursively()
            throw e
        }
    }

    private const val MAX_EXTRACTED_BYTES = 4L * 1024L * 1024L * 1024L // 4 GiB zip-bomb guard

    private fun extractZipSafely(
        context: Context,
        uri: Uri,
        destination: File,
        onProgress: (Float) -> Unit,
    ) {
        context.contentResolver.openInputStream(uri)?.use { inputStream ->
            ZipInputStream(inputStream.buffered()).use { zis ->
                var totalExtracted = 0L
                val buf = ByteArray(DEFAULT_BUFFER_SIZE * 4)
                var entry = zis.nextEntry
                while (entry != null) {
                    val entryName = entry.name.replace('\\', '/')
                    // Bảo vệ chống tấn công Zip Slip
                    if (entryName.contains("..") || entryName.startsWith("/")) {
                        entry = zis.nextEntry
                        continue
                    }

                    // Bỏ qua thư mục gốc thừa nếu zip đóng gói dạng folder/
                    val relativePath = entryName.substringAfterLast("/")
                    if (relativePath.isBlank()) {
                        entry = zis.nextEntry
                        continue
                    }

                    val outFile = File(destination, relativePath)
                    if (entry.isDirectory) {
                        outFile.mkdirs()
                    } else {
                        outFile.parentFile?.mkdirs()
                        outFile.outputStream().buffered().use { output ->
                            while (true) {
                                val read = zis.read(buf)
                                if (read <= 0) break
                                totalExtracted += read
                                if (totalExtracted > MAX_EXTRACTED_BYTES) {
                                    throw IOException("Gói mô hình vượt quá giới hạn giải nén an toàn (4 GiB)")
                                }
                                output.write(buf, 0, read)
                            }
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
        } ?: throw IOException("Không thể đọc tệp gói mô hình từ URI: $uri")
    }

    internal fun detectModelId(staging: File, uri: Uri): String {
        val manifestFile = File(staging, "manifest.json")
        if (manifestFile.isFile) {
            val json = runCatching { JSONObject(manifestFile.readText()) }.getOrNull()
            val id = json?.optString("id")?.takeIf { it.isNotBlank() }
                ?: json?.optString("modelId")?.takeIf { it.isNotBlank() }
            if (id != null) return id
        }

        // Check actual extracted package contents BEFORE URI substring heuristics
        // so MNN archives are never misclassified as ONNX packages.
        if (File(staging, "llm.mnn").isFile) {
            return when {
                File(staging, "tokenizer.mtok").isFile -> NlpModelRegistry.SPARK_17B_STORY_MNN_ID
                File(staging, "tokenizer.json").isFile -> NlpModelRegistry.QWEN25_05B_STORY_MNN_ID
                uri.toString().contains("spark", ignoreCase = true) -> NlpModelRegistry.SPARK_17B_STORY_MNN_ID
                else -> NlpModelRegistry.QWEN25_05B_STORY_MNN_ID
            }
        }

        val uriString = uri.toString().lowercase()
        return when {
            uriString.contains("spark-1.7b") || uriString.contains("spark1.7b") -> NlpModelRegistry.SPARK_17B_STORY_MNN_ID
            uriString.contains("minirbt") || uriString.contains("ner") -> NlpModelRegistry.MINIRBT_H288_ID
            uriString.contains("qwen25-05b-story-mnn") || uriString.contains("story-mnn") -> NlpModelRegistry.QWEN25_05B_STORY_MNN_ID
            uriString.contains("qwen25") || uriString.contains("qwen2.5") -> NlpModelRegistry.QWEN25_05B_ID
            uriString.contains("rwkv6") || uriString.contains("rwkv-6") -> NlpModelRegistry.RWKV6_04B_ID
            uriString.contains("aquila") -> NlpModelRegistry.AQUILA_135M_ID
            File(staging, "vocab.txt").isFile -> NlpModelRegistry.MINIRBT_H288_ID
            File(staging, "tokenizer.json").isFile -> NlpModelRegistry.QWEN25_05B_ID
            else -> NlpModelRegistry.MINIRBT_H288_ID
        }
    }
}
