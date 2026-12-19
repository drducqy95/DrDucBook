package io.legado.app.ui.main.bookshelf

import androidx.compose.runtime.Stable
import io.legado.app.data.entities.Book
import io.legado.app.utils.TextEncodingRepair
import io.legado.app.utils.splitNotBlank
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList

typealias BookShelfItem = io.legado.app.domain.model.BookShelfItem

/**
 * 将 DTO 转换为专为 Compose 设计的 UI 状态
 */
fun BookShelfItem.toUiItem(): BookUiItem {
    val displayBook = copy(
        name = TextEncodingRepair.repair(name).orEmpty(),
        author = TextEncodingRepair.repair(author).orEmpty(),
        originName = TextEncodingRepair.repair(originName).orEmpty(),
        durChapterTitle = TextEncodingRepair.repair(durChapterTitle),
        latestChapterTitle = TextEncodingRepair.repair(latestChapterTitle),
        intro = TextEncodingRepair.repair(intro),
        kind = TextEncodingRepair.repair(kind),
        customTag = TextEncodingRepair.repair(customTag),
        wordCount = TextEncodingRepair.repair(wordCount),
    )
    val tagList = mutableListOf<String>()
    displayBook.customTag?.splitNotBlank(",", "\n")?.filter { it.isNotBlank() }?.let {
        tagList.addAll(it)
    }
    displayBook.kind?.splitNotBlank(",", "\n")?.filter { it.isNotBlank() }?.let {
        tagList.addAll(it.filterNot(tagList::contains))
    }
    if (!displayBook.wordCount.isNullOrBlank() && !tagList.contains(displayBook.wordCount)) {
        tagList.add(displayBook.wordCount)
    }

    return BookUiItem(
        // Keep the UI projection safe for every consumer (including
        // accessibility, drag handles, and click callbacks). The book URL
        // and all persistence keys remain unchanged by this copy.
        book = displayBook,
        displayBook = displayBook,
        displayTags = tagList.toImmutableList()
    )
}

/**
 * 理想实现：专为 UI 设计的状态类
 */
@Stable
data class BookUiItem(
    val book: BookShelfItem,
    val displayBook: BookShelfItem = book,
    val displayTags: ImmutableList<String>
) {
    fun matches(key: String): Boolean {
        return displayBook.name.contains(key, true) ||
                displayBook.author.contains(key, true) ||
                displayBook.originName.contains(key, true) ||
                book.name.contains(key, true) ||
                book.author.contains(key, true) ||
                displayTags.any { it.contains(key, true) }
    }
}

fun BookShelfItem.toLightBook() = Book(
    bookUrl = bookUrl,
    origin = origin,
    originName = originName,
    name = name,
    author = author,
    coverUrl = coverUrl,
    customCoverUrl = customCoverUrl,
    latestChapterTitle = latestChapterTitle,
    latestChapterTime = latestChapterTime,
    lastCheckCount = lastCheckCount,
    totalChapterNum = totalChapterNum,
    durChapterTitle = durChapterTitle,
    durChapterIndex = durChapterIndex,
    durChapterPos = durChapterPos,
    durChapterTime = durChapterTime,
    type = type,
    group = group,
    order = order,
    canUpdate = canUpdate,
    wordCount = wordCount,
    kind = kind,
    customTag = customTag
)
