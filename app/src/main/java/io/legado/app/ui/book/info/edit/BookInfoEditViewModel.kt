package io.legado.app.ui.book.info.edit

import android.app.Application
import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import android.net.Uri
import androidx.compose.runtime.Stable
import androidx.lifecycle.viewModelScope
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import io.legado.app.base.BaseViewModel
import io.legado.app.constant.AppLog
import io.legado.app.constant.BookType
import io.legado.app.data.appDb
import io.legado.app.data.entities.Book
import io.legado.app.help.book.BookHelp
import io.legado.app.help.book.addType
import io.legado.app.help.book.isAudio
import io.legado.app.help.book.isImage
import io.legado.app.help.book.isLocal
import io.legado.app.help.book.isVideo
import io.legado.app.help.book.removeType
import io.legado.app.model.ReadBook
import io.legado.app.domain.usecase.TranslateChapterUseCase
import io.legado.app.utils.FileUtils
import io.legado.app.utils.MD5Utils
import io.legado.app.utils.externalFiles
import io.legado.app.utils.inputStream
import io.legado.app.utils.splitNotBlank
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream

enum class BookInfoEditType {
    TEXT,
    AUDIO,
    IMAGE,
    VIDEO,
}

@Stable
data class BookInfoMetadataTranslationUi(
    val name: String = "",
    val author: String = "",
    val intro: String = "",
)

@Stable
data class BookInfoEditUiState(
    val name: String = "",
    val author: String = "",
    val coverUrl: String? = null,
    val intro: String? = null,
    val remark: String? = null,
    val sourceKindList: ImmutableList<String> = persistentListOf(),
    val kindList: ImmutableList<String> = persistentListOf(),
    val originalKindList: ImmutableList<String> = persistentListOf(),
    val selectedType: BookInfoEditType = BookInfoEditType.TEXT,
    val fixedType: Boolean = false,
    val book: Book? = null,
    val metadataTranslation: BookInfoMetadataTranslationUi? = null,
    val isLoadingMetadataTranslation: Boolean = false,
)

class BookInfoEditViewModel(
    application: Application,
    private val translateChapterUseCase: TranslateChapterUseCase,
) : BaseViewModel(application) {
    var book: Book? = null
    private val _uiState = MutableStateFlow(BookInfoEditUiState())
    val uiState: StateFlow<BookInfoEditUiState> = _uiState.asStateFlow()

    fun loadBook(bookUrl: String) {
        execute {
            book = appDb.bookDao.getBook(bookUrl)
            book?.let {
                val selectedType = when {
                    it.isVideo -> BookInfoEditType.VIDEO
                    it.isImage -> BookInfoEditType.IMAGE
                    it.isAudio -> BookInfoEditType.AUDIO
                    else -> BookInfoEditType.TEXT
                }
                val sourceKinds = it.kind?.splitNotBlank(",", "\n").orEmpty().distinct()
                val customTags = it.customTag?.splitNotBlank(",", "\n").orEmpty().distinct()
                _uiState.value = BookInfoEditUiState(
                    name = it.name,
                    author = it.author,
                    coverUrl = it.getDisplayCover(),
                    intro = it.getDisplayIntro(),
                    remark = it.remark,
                    sourceKindList = sourceKinds.toImmutableList(),
                    kindList = customTags.toImmutableList(),
                    originalKindList = customTags.toImmutableList(),
                    selectedType = selectedType,
                    fixedType = it.config.fixedType,
                    book = it
                )
                loadMetadataTranslation(it)
            }
        }
    }

    fun refreshMetadataTranslation() {
        book?.let { loadMetadataTranslation(it, forceRetranslate = true) }
    }

    private fun loadMetadataTranslation(
        sourceBook: Book,
        forceRetranslate: Boolean = false,
    ) {
        val snapshot = sourceBook.copy()
        val expectedBookUrl = snapshot.bookUrl
        _uiState.value = _uiState.value.copy(isLoadingMetadataTranslation = true)
        viewModelScope.launch(Dispatchers.IO) {
            val scopeKey = "book:${snapshot.bookUrl}"
            val contextText = listOfNotNull(snapshot.name, snapshot.author, snapshot.intro)
                .joinToString("\n")
            suspend fun translated(value: String?): String = value?.takeIf(String::isNotBlank)
                ?.let { source ->
                    translateChapterUseCase.executeDynamicUiText(
                        scopeKey = scopeKey,
                        originalText = source,
                        book = snapshot,
                        contextText = contextText,
                        forceRetranslate = forceRetranslate,
                    ).getOrElse { source }
                }
                .orEmpty()
            val translation = BookInfoMetadataTranslationUi(
                name = translated(snapshot.name),
                author = translated(snapshot.author),
                intro = translated(snapshot.getDisplayIntro()),
            )
            if (book?.bookUrl == expectedBookUrl) {
                _uiState.value = _uiState.value.copy(
                    metadataTranslation = translation,
                    isLoadingMetadataTranslation = false,
                )
            }
        }
    }

    fun resetKinds() {
        _uiState.value = _uiState.value.copy(kindList = _uiState.value.originalKindList.toImmutableList())
    }

    fun onNameChange(name: String) {
        _uiState.value = _uiState.value.copy(name = name)
    }

    fun onAuthorChange(author: String) {
        _uiState.value = _uiState.value.copy(author = author)
    }

    fun onCoverUrlChange(coverUrl: String) {
        _uiState.value = _uiState.value.copy(coverUrl = coverUrl)
    }

    fun onIntroChange(intro: String) {
        _uiState.value = _uiState.value.copy(intro = intro)
    }

    fun onRemarkChange(remark: String) {
        _uiState.value = _uiState.value.copy(remark = remark)
    }

    fun onKindListChange(kindList: List<String>) {
        _uiState.value = _uiState.value.copy(kindList = kindList.distinct().toImmutableList())
    }

    fun onBookTypeChange(bookType: BookInfoEditType) {
        _uiState.value = _uiState.value.copy(selectedType = bookType)
    }

    fun onFixedTypeChange(fixed: Boolean) {
        _uiState.value = _uiState.value.copy(fixedType = fixed)
    }

    fun resetCover() {
        _uiState.value = _uiState.value.copy(coverUrl = book?.coverUrl ?: "")
    }

    fun save(onSuccess: () -> Unit) {
        execute {
            val currentState = _uiState.value
            book?.let { book ->
                val oldBook = book.copy()
                book.name = currentState.name
                book.author = currentState.author
                book.remark = currentState.remark
                val local = if (book.isLocal) BookType.local else 0
                val bookType = when (currentState.selectedType) {
                    BookInfoEditType.VIDEO -> BookType.video or local
                    BookInfoEditType.IMAGE -> BookType.image or local
                    BookInfoEditType.AUDIO -> BookType.audio or local
                    else -> BookType.text or local
                }
                book.removeType(
                    BookType.local,
                    BookType.video,
                    BookType.image,
                    BookType.audio,
                    BookType.text,
                )
                book.addType(bookType)
                book.config.fixedType = currentState.fixedType
                book.customCoverUrl = if (currentState.coverUrl == book.coverUrl) null else currentState.coverUrl
                book.customIntro = if (currentState.intro == book.intro) null else currentState.intro
                book.customTag = currentState.kindList.joinToString(",").ifBlank { null }
                BookHelp.updateCacheFolder(oldBook, book)

                if (ReadBook.book?.bookUrl == book.bookUrl) {
                    ReadBook.book = book
                }
                appDb.bookDao.update(book)
            }
        }.onSuccess {
            onSuccess.invoke()
        }.onError {
            if (it is SQLiteConstraintException) {
                AppLog.put("书籍信息保存失败，存在相同书名作者书籍\n$it", it, true)
            } else {
                AppLog.put("书籍信息保存失败\n$it", it, true)
            }
        }
    }

    fun coverChangeTo(context: Context, uri: Uri) {
        execute {
            runCatching {
                val suffix = context.contentResolver.getType(uri)?.substringAfterLast("/") ?: "jpg"
                val coversDir = FileUtils.createFolderIfNotExist(context.externalFiles, "covers")
                val tempFile = File(coversDir, "${System.currentTimeMillis()}.tmp")
                uri.inputStream(context).getOrThrow().use { inputStream ->
                    FileOutputStream(tempFile).use { outputStream ->
                        inputStream.copyTo(outputStream)
                    }
                }
                val md5 = tempFile.inputStream().use { MD5Utils.md5Encode(it) }
                val coverFile = File(coversDir, "$md5.$suffix")
                if (coverFile.exists()) {
                    tempFile.delete()
                } else if (!tempFile.renameTo(coverFile)) {
                    tempFile.copyTo(coverFile, overwrite = true)
                    tempFile.delete()
                }
                _uiState.value = _uiState.value.copy(coverUrl = coverFile.absolutePath)
            }.onFailure {
                AppLog.put("书籍封面保存失败\n$it", it, true)
            }
        }
    }
}
