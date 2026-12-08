package io.legado.app.help.asset

import io.legado.app.constant.AppLog
import io.legado.app.domain.model.asset.HuggingFacePackageInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream

/**
 * Safe, atomic asset extractor with Zip-Slip path traversal protection,
 * SHA-256 verification, and disk space pre-flight guard.
 */
object SafeAssetExtractor {

    private const val TAG = "SafeAssetExtractor"
    private const val BUFFER_SIZE = 64 * 1024
    private const val META_FILE_NAME = ".package_meta.json"

    fun computeSha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        FileInputStream(file).use { fis ->
            val buffer = ByteArray(BUFFER_SIZE)
            var bytesRead: Int
            while (fis.read(buffer).also { bytesRead = it } != -1) {
                digest.update(buffer, 0, bytesRead)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }.lowercase()
    }

    fun isSha256Valid(file: File, expectedSha256: String): Boolean {
        if (expectedSha256.isBlank()) return true
        if (!file.isFile || file.length() == 0L) return false
        val computed = computeSha256(file)
        return computed.equals(expectedSha256.trim().lowercase(), ignoreCase = true)
    }

    suspend fun extractPackage(
        archiveOrFile: File,
        packageInfo: HuggingFacePackageInfo,
        targetDir: File,
        onProgress: (Float) -> Unit = {},
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            require(archiveOrFile.isFile && archiveOrFile.length() > 0L) {
                "Tệp tài nguyên không tồn tại hoặc rỗng: ${archiveOrFile.absolutePath}"
            }

            // 1. Storage space pre-flight check
            val requiredSpace = if (packageInfo.uncompressedSizeBytes > 0L) {
                (packageInfo.uncompressedSizeBytes * 1.3).toLong()
            } else {
                (archiveOrFile.length() * 2.0).toLong()
            }

            val parentDir = targetDir.parentFile ?: targetDir
            parentDir.mkdirs()
            val usableSpace = parentDir.usableSpace
            if (usableSpace < requiredSpace) {
                throw IOException(
                    "Không đủ dung lượng bộ nhớ trống (Cần: ${requiredSpace / 1024 / 1024} MB, Còn trống: ${usableSpace / 1024 / 1024} MB)"
                )
            }

            // If raw single file (not an archive like zip)
            if (!packageInfo.isArchive) {
                val targetFile = targetDir
                targetFile.parentFile?.mkdirs()
                val tmpTarget = File(parentDir, ".staging_${targetFile.name}_${System.currentTimeMillis()}")
                archiveOrFile.inputStream().buffered().use { input ->
                    tmpTarget.outputStream().buffered().use { output ->
                        input.copyTo(output)
                    }
                }
                if (targetFile.exists()) targetFile.delete()
                tmpTarget.renameTo(targetFile)
                onProgress(1.0f)
                AppLog.put("SafeAssetExtractor: Tệp đơn ${packageInfo.id} đã lưu thành công vào ${targetFile.absolutePath} (${targetFile.length()} bytes)")
                return@runCatching targetFile
            }

            // 2. Prepare staging directory for archives
            val stagingDir = File(parentDir, ".staging_${packageInfo.id}_${System.currentTimeMillis()}")
            if (stagingDir.exists()) stagingDir.deleteRecursively()
            stagingDir.mkdirs()

            try {
                if (packageInfo.isArchive) {
                    extractZipSafely(archiveOrFile, stagingDir, packageInfo.uncompressedSizeBytes, onProgress)
                } else {
                    // Raw single file
                    val destinationFile = File(stagingDir, archiveOrFile.name)
                    archiveOrFile.inputStream().buffered().use { input ->
                        destinationFile.outputStream().buffered().use { output ->
                            input.copyTo(output)
                        }
                    }
                    onProgress(1.0f)
                }

                // 3. Write package metadata
                val metaFile = File(stagingDir, META_FILE_NAME)
                val metaJson = JSONObject().apply {
                    put("id", packageInfo.id)
                    put("version", packageInfo.version)
                    put("title", packageInfo.title)
                    put("category", packageInfo.category.name)
                    put("installed_at", System.currentTimeMillis())
                    put("uncompressed_bytes", stagingDir.walkTopDown().filter { it.isFile }.sumOf { it.length() })
                }
                metaFile.writeText(metaJson.toString(2), Charsets.UTF_8)

                // 4. Atomic swap: delete targetDir and rename stagingDir -> targetDir
                if (targetDir.exists()) {
                    val oldBackup = File(parentDir, ".old_${packageInfo.id}_${System.currentTimeMillis()}")
                    if (!targetDir.renameTo(oldBackup)) {
                        targetDir.deleteRecursively()
                    } else {
                        oldBackup.deleteRecursively()
                    }
                }

                if (!stagingDir.renameTo(targetDir)) {
                    // Fallback: copy recursively
                    stagingDir.copyRecursively(targetDir, overwrite = true)
                    stagingDir.deleteRecursively()
                }

                AppLog.put("SafeAssetExtractor: Package ${packageInfo.id} extracted successfully to ${targetDir.absolutePath}")
                targetDir
            } catch (t: Throwable) {
                stagingDir.deleteRecursively()
                throw t
            }
        }
    }

    internal fun extractZipSafely(
        zipFile: File,
        destinationDir: File,
        expectedUncompressedBytes: Long = 0L,
        onProgress: (Float) -> Unit = {},
    ) {
        val canonicalDest = destinationDir.canonicalFile
        var extractedBytes = 0L

        ZipInputStream(BufferedInputStream(FileInputStream(zipFile))).use { zis ->
            var entry: ZipEntry? = zis.nextEntry
            while (entry != null) {
                val targetFile = File(destinationDir, entry.name)

                // Anti Zip-Slip check
                val canonicalTarget = targetFile.canonicalFile
                if (!canonicalTarget.path.startsWith(canonicalDest.path + File.separator) &&
                    canonicalTarget.path != canonicalDest.path
                ) {
                    throw SecurityException("Cảnh báo bảo mật Zip-Slip: ${entry.name} vượt ra ngoài thư mục an toàn!")
                }

                if (entry.isDirectory) {
                    targetFile.mkdirs()
                } else {
                    targetFile.parentFile?.mkdirs()
                    FileOutputStream(targetFile).buffered(BUFFER_SIZE).use { fos ->
                        val buffer = ByteArray(BUFFER_SIZE)
                        var len: Int
                        while (zis.read(buffer).also { len = it } != -1) {
                            fos.write(buffer, 0, len)
                            extractedBytes += len
                            if (expectedUncompressedBytes > 0L) {
                                val p = (extractedBytes.toFloat() / expectedUncompressedBytes).coerceIn(0f, 0.99f)
                                onProgress(p)
                            }
                        }
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        onProgress(1.0f)
    }

    fun readInstalledMeta(targetDir: File): JSONObject? {
        val metaFile = File(targetDir, META_FILE_NAME)
        if (!metaFile.isFile) return null
        return runCatching { JSONObject(metaFile.readText(Charsets.UTF_8)) }.getOrNull()
    }
}
