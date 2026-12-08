package io.legado.app.model.audiobook

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object AudiobookExporter {

    suspend fun exportToFolder(
        context: Context,
        bookName: String,
        destinationTreeUri: Uri,
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val bookDir = AudiobookStorage.getBookDir(bookName)
            require(bookDir.isDirectory) { "Không tìm thấy thư mục sách nói: $bookName" }

            val tree = DocumentFile.fromTreeUri(context, destinationTreeUri)
                ?: error("Không thể mở thư mục đích SAF")
            val targetFolder = tree.createDirectory(bookName) ?: tree

            val files = bookDir.listFiles().orEmpty().filter { it.isFile }
            var copiedCount = 0

            for (file in files) {
                val mime = when (file.extension.lowercase()) {
                    "mp3" -> "audio/mpeg"
                    "m4a", "aac" -> "audio/mp4"
                    "wav" -> "audio/x-wav"
                    "json" -> "application/json"
                    "m3u" -> "audio/x-mpegurl"
                    else -> "application/octet-stream"
                }
                val doc = targetFolder.createFile(mime, file.name) ?: continue
                context.contentResolver.openOutputStream(doc.uri)?.use { output ->
                    file.inputStream().use { input ->
                        input.copyTo(output)
                    }
                }
                copiedCount++
            }
            copiedCount
        }
    }

    suspend fun exportToZip(
        bookName: String,
        destinationZipFile: File,
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val bookDir = AudiobookStorage.getBookDir(bookName)
            require(bookDir.isDirectory) { "Không tìm thấy thư mục sách nói: $bookName" }

            destinationZipFile.parentFile?.mkdirs()
            ZipOutputStream(FileOutputStream(destinationZipFile).buffered()).use { zos ->
                val files = bookDir.listFiles().orEmpty().filter { it.isFile }
                for (file in files) {
                    val entry = ZipEntry(file.name)
                    zos.putNextEntry(entry)
                    FileInputStream(file).use { fis ->
                        fis.copyTo(zos)
                    }
                    zos.closeEntry()
                }
            }
            destinationZipFile
        }
    }

    suspend fun exportSingleFile(
        context: Context,
        bookName: String,
        fileName: String,
        destinationFileUri: Uri,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val bookDir = AudiobookStorage.getBookDir(bookName)
            val srcFile = File(bookDir, fileName)
            require(srcFile.isFile) { "Không tìm thấy file sách nói: $fileName" }
            context.contentResolver.openOutputStream(destinationFileUri)?.use { output ->
                srcFile.inputStream().use { input ->
                    input.copyTo(output)
                }
            } ?: error("Không thể mở luồng ghi vào tệp đích SAF")
            Unit
        }
    }
}
