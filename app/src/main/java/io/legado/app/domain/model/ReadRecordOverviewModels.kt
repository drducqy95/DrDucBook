package io.legado.app.domain.model

import java.time.LocalDate

enum class ReadPeriod {
    DAY, WEEK, MONTH, YEAR, ALL
}

data class ReadBookRanking(
    val bookName: String,
    val bookAuthor: String,
    val readTime: Long,
    var coverPath: String? = null,
)

data class ReadRecordOverviewData(
    val period: ReadPeriod = ReadPeriod.DAY,
    val referenceDate: LocalDate = LocalDate.now(),
    val totalTime: Long = 0,
    val readingDays: Int = 0,
    val totalBooks: Int = 0,
    val finishedBooks: Int = 0,
    val readingBooks: Int = 0,
    val totalWords: Long = 0,
    val dailyTimeData: List<Pair<LocalDate, Long>> = emptyList(),
    val topBooks: List<ReadBookRanking> = emptyList(),
    val dailyTopBook: Map<LocalDate, Pair<String, String>> = emptyMap(),
    val allReadTimes: Map<LocalDate, Long> = emptyMap(),
    val allReadCounts: Map<LocalDate, Int> = emptyMap(),
)
