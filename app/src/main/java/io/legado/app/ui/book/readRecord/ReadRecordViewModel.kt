package io.legado.app.ui.book.readRecord

import androidx.compose.runtime.Stable
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cn.hutool.core.date.DateUtil
import io.legado.app.data.entities.readRecord.ReadRecord
import io.legado.app.data.entities.readRecord.ReadRecordDetail
import io.legado.app.data.entities.readRecord.ReadRecordSession
import io.legado.app.data.local.preferences.LocalPreferencesKeys
import io.legado.app.data.local.preferences.LocalPreferencesRepository
import io.legado.app.data.repository.BookRepository
import io.legado.app.data.repository.ReadRecordRepository
import io.legado.app.domain.usecase.TranslateDynamicUiTextUseCase
import io.legado.app.ui.config.translation.TranslationConfig
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableMap
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Date

@Stable
data class ReadRecordUiState(
    val isLoading: Boolean = true,
    val totalReadTime: Long = 0,
    val groupedRecords: ImmutableMap<String, List<ReadRecordDetail>> = persistentMapOf(),
    val timelineRecords: ImmutableMap<String, List<ReadRecordSession>> = persistentMapOf(),
    val latestRecords: ImmutableList<ReadRecord> = persistentListOf(),
    val selectedDate: LocalDate? = null,
    val searchKey: String? = null,
    val dailyReadCounts: ImmutableMap<LocalDate, Int> = persistentMapOf(),
    val dailyReadTimes: ImmutableMap<LocalDate, Long> = persistentMapOf(),
    val displayBookLabels: ImmutableMap<String, ReadRecordBookLabel> = persistentMapOf(),
)

data class ReadRecordBookLabel(
    val name: String,
    val author: String,
)

enum class DisplayMode {
    AGGREGATE,
    TIMELINE,
    LATEST
}

@OptIn(ExperimentalCoroutinesApi::class)
class ReadRecordViewModel(
    private val repository: ReadRecordRepository,
    private val bookRepository: BookRepository,
    private val localPreferencesRepository: LocalPreferencesRepository,
    private val translateDynamicUiTextUseCase: TranslateDynamicUiTextUseCase,
) : ViewModel() {

    private val _displayMode = MutableStateFlow(DisplayMode.AGGREGATE)
    val displayMode = _displayMode.asStateFlow()

    init {
        viewModelScope.launch {
            val saved = localPreferencesRepository.getPreference(
                LocalPreferencesKeys.READ_RECORD_DISPLAY_MODE, DisplayMode.AGGREGATE.name
            ).first()
            _displayMode.value = runCatching { DisplayMode.valueOf(saved) }
                .getOrDefault(DisplayMode.AGGREGATE)
        }
    }

    private val _searchKey = MutableStateFlow("")
    private val _selectedDate = MutableStateFlow<LocalDate?>(null)
    private val _displayBookLabels = MutableStateFlow<Map<String, ReadRecordBookLabel>>(emptyMap())
    val readRecordEnabled: StateFlow<Boolean> = repository.readRecordEnabled
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = true
        )

    @OptIn(ExperimentalCoroutinesApi::class)
    private val loadedDataFlow = _searchKey
        .flatMapLatest { query ->
            combine(
                repository.getAllRecordDetails(query),
                repository.getLatestReadRecords(query),
                repository.getAllSessions(),
                repository.getTotalReadTime()
            ) { details, latest, sessions, totalTime ->
                LoadedData(totalTime, details, latest, sessions)
            }
        }

    init {
        viewModelScope.launch {
            combine(
                loadedDataFlow,
                snapshotFlow { TranslationConfig.dynamicUiTranslationEnabled }
                    .distinctUntilChanged(),
            ) { data, enabled -> data to enabled }
                .collectLatest { (data, enabled) ->
                    _displayBookLabels.value = if (enabled) {
                        translateBookLabels(data)
                    } else {
                        emptyMap()
                    }
                }
        }
    }

    val uiState: StateFlow<ReadRecordUiState> = combine(
        loadedDataFlow,
        _selectedDate,
        _searchKey,
        _displayBookLabels,
    ) { data, selectedDate, searchKey, displayBookLabels ->
        val dateStr = selectedDate?.format(DateTimeFormatter.ISO_LOCAL_DATE)

        val dailyCounts = data.details
            .groupBy { it.date }
            .mapKeys { LocalDate.parse(it.key, DateTimeFormatter.ISO_LOCAL_DATE) }
            .mapValues { it.value.size }

        val dailyTimes = data.sessions
            .groupBy { DateUtil.format(Date(it.startTime), "yyyy-MM-dd") }
            .mapKeys { LocalDate.parse(it.key, DateTimeFormatter.ISO_LOCAL_DATE) }
            .mapValues { (_, sessions) ->
                sessions.sumOf { (it.endTime - it.startTime).coerceAtLeast(0L) }
            }

        val filteredDetails = data.details.filter { detail ->
            dateStr == null || detail.date == dateStr
        }

        val timelineMap = data.sessions
            .asSequence()
            .filter { session ->
                val sDate = DateUtil.format(Date(session.startTime), "yyyy-MM-dd")
                (dateStr == null || sDate == dateStr) &&
                        (searchKey.isEmpty() ||
                                session.bookName.contains(searchKey, ignoreCase = true) ||
                                session.bookAuthor.contains(searchKey, ignoreCase = true))
            }
            .groupBy { DateUtil.format(Date(it.startTime), "yyyy-MM-dd") }
            .mapValues { (_, sessions) ->
                mergeContinuousSessions(sessions).reversed()
            }
            .toSortedMap(compareByDescending { it })

        ReadRecordUiState(
            isLoading = false,
            totalReadTime = data.totalReadTime,
            groupedRecords = filteredDetails.groupBy { it.date }.toImmutableMap(),
            timelineRecords = timelineMap.toImmutableMap(),
            latestRecords = data.latestRecords.toImmutableList(),
            selectedDate = selectedDate,
            searchKey = searchKey,
            dailyReadCounts = dailyCounts.toImmutableMap(),
            dailyReadTimes = dailyTimes.toImmutableMap(),
            displayBookLabels = displayBookLabels.toImmutableMap(),
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ReadRecordUiState(isLoading = true)
    )

    fun setSearchKey(query: String) {
        _searchKey.value = query
    }

    fun setDisplayMode(mode: DisplayMode) {
        _displayMode.value = mode
        viewModelScope.launch {
            localPreferencesRepository.updatePreference(
                LocalPreferencesKeys.READ_RECORD_DISPLAY_MODE, mode.name
            )
        }
    }

    fun setSelectedDate(date: LocalDate?) {
        _selectedDate.value = date
    }

    fun deleteDetail(detail: ReadRecordDetail) {
        viewModelScope.launch { repository.deleteDetail(detail) }
    }

    fun deleteSession(session: ReadRecordSession) {
        viewModelScope.launch { repository.deleteSession(session) }
    }

    fun deleteReadRecord(record: ReadRecord) {
        viewModelScope.launch { repository.deleteReadRecord(record) }
    }

    fun clearReadRecords() {
        viewModelScope.launch { repository.clearReadRecords() }
    }

    fun setReadRecordEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setReadRecordEnabled(enabled) }
    }

    private fun mergeContinuousSessions(sessions: List<ReadRecordSession>): List<ReadRecordSession> {
        if (sessions.isEmpty()) return emptyList()
        val mergedList = mutableListOf<ReadRecordSession>()
        mergedList.add(sessions.first().copy())

        val gapLimit = 20 * 60 * 1000L

        for (i in 1 until sessions.size) {
            val current = sessions[i]
            val last = mergedList.last()
            if (current.bookName == last.bookName &&
                current.bookAuthor == last.bookAuthor &&
                (current.startTime - last.endTime) <= gapLimit
            ) {
                mergedList[mergedList.lastIndex] = last.copy(endTime = current.endTime)
            } else {
                mergedList.add(current.copy())
            }
        }
        return mergedList
    }

    suspend fun getChapterTitle(bookName: String, bookAuthor: String, chapterIndexLong: Long): String? {
        val title = bookRepository.getChapterTitle(
            bookName,
            bookAuthor,
            chapterIndexLong.toInt(),
        ) ?: return null
        if (!TranslationConfig.dynamicUiTranslationEnabled) return title
        val book = bookRepository.getBook(bookName, bookAuthor)
        return translateDynamicUiTextUseCase.execute(
            scopeKey = "read-record-chapter:${book?.bookUrl ?: readRecordBookKey(bookName, bookAuthor)}",
            originalText = title,
            book = book,
            contextText = title,
        ).getOrElse { title }
    }

    suspend fun getBookCover(bookName: String, bookAuthor: String): String? {
        return bookRepository.getBookCoverByNameAndAuthor(bookName, bookAuthor)
    }

    suspend fun getMergeCandidates(targetRecord: ReadRecord): List<ReadRecord> {
        return repository.getMergeCandidates(targetRecord)
    }

    fun mergeReadRecords(targetRecord: ReadRecord, sourceRecords: List<ReadRecord>) {
        if (sourceRecords.isEmpty()) return
        viewModelScope.launch {
            repository.mergeReadRecordInto(targetRecord, sourceRecords)
        }
    }

    private suspend fun translateBookLabels(
        data: LoadedData,
    ): Map<String, ReadRecordBookLabel> {
        val books = linkedSetOf<Pair<String, String>>().apply {
            data.details.forEach { add(it.bookName to it.bookAuthor) }
            data.latestRecords.forEach { add(it.bookName to it.bookAuthor) }
            data.sessions.forEach { add(it.bookName to it.bookAuthor) }
        }
        return buildMap(books.size) {
            books.forEach { (name, author) ->
                val book = bookRepository.getBook(name, author)
                val translated = translateDynamicUiTextUseCase.executeLines(
                    scopeKey = "read-record:${book?.bookUrl ?: readRecordBookKey(name, author)}",
                    originalLines = listOf(name, author),
                    book = book,
                    contextText = "$name\n$author",
                ).getOrElse { listOf(name, author) }
                put(
                    readRecordBookKey(name, author),
                    ReadRecordBookLabel(
                        name = translated.getOrElse(0) { name },
                        author = translated.getOrElse(1) { author },
                    ),
                )
            }
        }
    }

    private data class LoadedData(
        val totalReadTime: Long,
        val details: List<ReadRecordDetail>,
        val latestRecords: List<ReadRecord>,
        val sessions: List<ReadRecordSession>
    )
}

internal fun readRecordBookKey(bookName: String, bookAuthor: String): String =
    "$bookName\u0000$bookAuthor"
