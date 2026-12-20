package io.legado.app.ui.book.readRecord

import androidx.compose.runtime.Stable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.legado.app.data.repository.BookRepository
import io.legado.app.data.repository.ReadRecordRepository
import io.legado.app.domain.usecase.readRecord.GetReadRecordOverviewUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableMap
import java.time.LocalDate

@Stable
data class ReadRecordOverviewUiState(
    val period: ReadPeriod = ReadPeriod.DAY,
    val referenceDate: LocalDate = LocalDate.now(),
    val totalTime: Long = 0,
    val readingDays: Int = 0,
    val totalBooks: Int = 0,
    val finishedBooks: Int = 0,
    val readingBooks: Int = 0,
    val totalWords: Long = 0,
    val dailyTimeData: ImmutableList<Pair<LocalDate, Long>> = persistentListOf(),
    val topBooks: ImmutableList<ReadBookRanking> = persistentListOf(),
    val dailyTopBook: ImmutableMap<LocalDate, Pair<String, String>> = persistentMapOf(),
    val allReadTimes: ImmutableMap<LocalDate, Long> = persistentMapOf(),
    val allReadCounts: ImmutableMap<LocalDate, Int> = persistentMapOf()
)

typealias ReadBookRanking = io.legado.app.domain.model.ReadBookRanking
typealias ReadPeriod = io.legado.app.domain.model.ReadPeriod

private fun io.legado.app.domain.model.ReadRecordOverviewData.toUiState() = ReadRecordOverviewUiState(
    period = period,
    referenceDate = referenceDate,
    totalTime = totalTime,
    readingDays = readingDays,
    totalBooks = totalBooks,
    finishedBooks = finishedBooks,
    readingBooks = readingBooks,
    totalWords = totalWords,
    dailyTimeData = dailyTimeData.toImmutableList(),
    topBooks = topBooks.toImmutableList(),
    dailyTopBook = dailyTopBook.toImmutableMap(),
    allReadTimes = allReadTimes.toImmutableMap(),
    allReadCounts = allReadCounts.toImmutableMap(),
)

class ReadRecordOverviewViewModel(
    private val repository: ReadRecordRepository,
    private val bookRepository: BookRepository,
    private val getReadRecordOverviewUseCase: GetReadRecordOverviewUseCase
) : ViewModel() {

    private val _period = MutableStateFlow(ReadPeriod.DAY)
    private val _referenceDate = MutableStateFlow(LocalDate.now())

    val uiState: StateFlow<ReadRecordOverviewUiState> = combine(
        _period,
        _referenceDate,
        repository.getAllRecordDetails(""),
        repository.getLatestReadRecords(""),
        bookRepository.getAllBooks()
    ) { period, refDate, details, latestRecords, allBooks ->
        getReadRecordOverviewUseCase(period, refDate, details, latestRecords, allBooks).toUiState()
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ReadRecordOverviewUiState()
    )

    fun setPeriod(period: ReadPeriod) {
        _period.value = period
    }

    fun nextDate() {
        val current = _referenceDate.value
        _referenceDate.value = when (_period.value) {
            ReadPeriod.DAY -> current.plusDays(1)
            ReadPeriod.WEEK -> current.plusWeeks(1)
            ReadPeriod.MONTH -> current.plusMonths(1)
            ReadPeriod.YEAR -> current.plusYears(1)
            ReadPeriod.ALL -> current
        }
    }

    fun prevDate() {
        val current = _referenceDate.value
        _referenceDate.value = when (_period.value) {
            ReadPeriod.DAY -> current.minusDays(1)
            ReadPeriod.WEEK -> current.minusWeeks(1)
            ReadPeriod.MONTH -> current.minusMonths(1)
            ReadPeriod.YEAR -> current.minusYears(1)
            ReadPeriod.ALL -> current
        }
    }

    suspend fun getBookCover(name: String, author: String) = bookRepository.getBookCoverByNameAndAuthor(name, author)
}
