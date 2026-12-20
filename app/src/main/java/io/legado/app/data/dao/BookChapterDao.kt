package io.legado.app.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import io.legado.app.data.entities.BookChapter
import io.legado.app.data.model.BookChapterCacheInfo
import kotlinx.coroutines.flow.Flow

data class BookChapterSummary(
    val url: String,
    val title: String,
    val isVolume: Boolean,
    val bookUrl: String,
    val index: Int,
    val isVip: Boolean,
    val isPay: Boolean,
    val wordCount: String?,
    val tag: String?,
)

@Dao
interface BookChapterDao {

    @Query("SELECT * FROM chapters where bookUrl = :bookUrl and title like '%'||:key||'%' order by `index`")
    fun search(bookUrl: String, key: String): List<BookChapter>

    @Query("SELECT * FROM chapters where bookUrl = :bookUrl and `index` >= :start and `index` <= :end and title like '%'||:key||'%' order by `index`")
    fun search(bookUrl: String, key: String, start: Int, end: Int): List<BookChapter>

    @Query("select * from chapters where bookUrl = :bookUrl order by `index`")
    fun getChapterList(bookUrl: String): List<BookChapter>

    @Query("select * from chapters order by bookUrl, `index`")
    suspend fun getAll(): List<BookChapter>

    @Query("select url, title, isVolume, `index` from chapters where bookUrl = :bookUrl order by `index`")
    fun getChapterCacheInfoList(bookUrl: String): List<BookChapterCacheInfo>

    @Query("select url, title, isVolume, bookUrl, `index`, isVip, isPay, wordCount, tag from chapters where bookUrl = :bookUrl order by `index`")
    fun getChapterSummaries(bookUrl: String): List<BookChapterSummary>

    @Query("select `index` from chapters where bookUrl = :bookUrl and isVolume = 1 order by `index`")
    fun getVolumeIndices(bookUrl: String): List<Int>

    @Query("select * from chapters where bookUrl = :bookUrl order by `index`")
    fun getChapterListFlow(bookUrl: String): Flow<List<BookChapter>>

    @Query("select * from chapters where bookUrl = :bookUrl and `index` >= :start and `index` <= :end order by `index`")
    fun getChapterList(bookUrl: String, start: Int, end: Int): List<BookChapter>

    @Query("select * from chapters where bookUrl = :bookUrl and `index` = :index")
    fun getChapter(bookUrl: String, index: Int): BookChapter?

    @Query("select * from chapters where bookUrl = :bookUrl and `title` = :title")
    fun getChapter(bookUrl: String, title: String): BookChapter?

    @Query("select count(url) from chapters where bookUrl = :bookUrl")
    fun getChapterCount(bookUrl: String): Int

    @Query("SELECT COUNT(*) FROM chapters WHERE url IN (:urls) AND bookUrl LIKE 'audiobook://%'")
    fun countImportedAudiobookTracks(urls: List<String>): Int

    @Query("select count(url) from chapters where bookUrl = :bookUrl and isVolume = 1")
    fun getVolumeCount(bookUrl: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insert(vararg bookChapter: BookChapter)

    @Update
    fun update(vararg bookChapter: BookChapter)

    @Query("delete from chapters where bookUrl = :bookUrl")
    fun delByBook(bookUrl: String)

    @Query("update chapters set wordCount = :wordCount where bookUrl = :bookUrl and url = :url")
    fun upWordCount(bookUrl: String, url: String, wordCount: String)

    @Query("update chapters set start = start + :diff, end = end + :diff where bookUrl = :bookUrl and `index` > :index")
    fun updateOffsets(bookUrl: String, index: Int, diff: Long)

    /**
     * 根据书籍的唯一标识 bookUrl 和章节索引 index 查找章节标题。
     */
    @Query("""
        SELECT title FROM chapters 
        WHERE bookUrl = :bookUrl 
        AND `index` = :chapterIndex
    """)
    suspend fun getChapterTitleByUrlAndIndex(bookUrl: String, chapterIndex: Int): String?
}
