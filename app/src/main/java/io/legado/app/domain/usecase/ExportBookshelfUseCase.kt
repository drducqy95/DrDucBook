package io.legado.app.domain.usecase

import android.content.Context
import android.net.Uri
import com.google.gson.stream.JsonWriter
import io.legado.app.data.repository.BookRepository
import io.legado.app.domain.model.BookShelfItem
import io.legado.app.utils.FileUtils
import io.legado.app.utils.GSON
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStreamWriter

data class BookshelfExportItem(
    val book: BookShelfItem,
    val displayName: String,
    val displayAuthor: String,
    val displayIntro: String?,
)

class ExportBookshelfUseCase(
    private val context: Context,
    private val bookRepository: BookRepository
) {
    suspend fun exportToUri(uri: Uri, items: List<BookshelfExportItem>): Result<Unit> =
        withContext(Dispatchers.IO) {
            kotlin.runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    val writer = JsonWriter(OutputStreamWriter(out, "UTF-8"))
                    writer.setIndent("  ")
                    writer.beginArray()
                    items.forEach { item ->
                        val bookMap = buildBookExportMap(item)
                        GSON.toJson(bookMap, Map::class.java, writer)
                    }
                    writer.endArray()
                    writer.close()
                } ?: throw Exception("Failed to open output stream")
            }
        }

    suspend fun exportToFile(items: List<BookshelfExportItem>): Result<File> = withContext(Dispatchers.IO) {
        kotlin.runCatching {
            val path = "${context.filesDir}/books.json"
            FileUtils.delete(path)
            val file = FileUtils.createFileWithReplace(path)
            FileOutputStream(file).use { out ->
                val writer = JsonWriter(OutputStreamWriter(out, "UTF-8"))
                writer.setIndent("  ")
                writer.beginArray()
                items.forEach { item ->
                    val bookMap = buildBookExportMap(item)
                    GSON.toJson(bookMap, Map::class.java, writer)
                }
                writer.endArray()
                writer.close()
            }
            file
        }
    }

    suspend fun exportToJson(items: List<BookshelfExportItem>): Result<String> =
        withContext(Dispatchers.IO) {
            kotlin.runCatching {
                val list = items.map { buildBookExportMap(it) }
                GSON.toJson(list)
            }
        }

    private suspend fun buildBookExportMap(item: BookshelfExportItem): Map<String, Any?> {
        val fullBook = bookRepository.getBook(item.book.bookUrl)
        val map = linkedMapOf<String, Any?>()
        // Identifiers & Source
        map["bookUrl"] = item.book.bookUrl
        map["origin"] = item.book.origin
        map["originName"] = item.book.originName
        map["tocUrl"] = fullBook?.tocUrl ?: ""
        // Display / Translated titles
        map["name"] = item.displayName
        map["author"] = item.displayAuthor
        // Original raw source titles
        map["originalName"] = item.book.name
        map["originalAuthor"] = item.book.author
        // Covers
        map["coverUrl"] = item.book.coverUrl
        map["customCoverUrl"] = fullBook?.customCoverUrl
        // Intros
        map["intro"] = fullBook?.getDisplayIntro() ?: item.displayIntro
        map["originalIntro"] = fullBook?.intro ?: item.book.intro
        map["customIntro"] = fullBook?.customIntro
        // Type and Group
        map["type"] = item.book.type
        map["group"] = item.book.group
        // Reading Progress
        map["durChapterIndex"] = fullBook?.durChapterIndex ?: item.book.durChapterIndex
        map["durChapterPos"] = fullBook?.durChapterPos ?: item.book.durChapterPos
        map["durChapterTitle"] = fullBook?.durChapterTitle ?: item.book.durChapterTitle
        map["totalChapterNum"] = fullBook?.totalChapterNum ?: item.book.totalChapterNum
        // Tags & Variables
        map["customTag"] = fullBook?.customTag ?: item.book.customTag
        map["variable"] = fullBook?.variable
        return map
    }
}
