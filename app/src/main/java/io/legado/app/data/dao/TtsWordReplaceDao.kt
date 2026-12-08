package io.legado.app.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import io.legado.app.data.entities.TtsWordReplace
import kotlinx.coroutines.flow.Flow

@Dao
interface TtsWordReplaceDao {

    @Query("SELECT * FROM tts_word_replaces ORDER BY `order` ASC, id ASC")
    fun flowAll(): Flow<List<TtsWordReplace>>

    @Query("SELECT * FROM tts_word_replaces WHERE isEnabled = 1 ORDER BY `order` ASC, id ASC")
    fun flowEnabled(): Flow<List<TtsWordReplace>>

    @Query("SELECT * FROM tts_word_replaces WHERE isEnabled = 1 ORDER BY `order` ASC, id ASC")
    fun getAllEnabled(): List<TtsWordReplace>

    @Query("SELECT * FROM tts_word_replaces ORDER BY `order` ASC, id ASC")
    fun getAll(): List<TtsWordReplace>

    @Query("SELECT * FROM tts_word_replaces WHERE id = :id")
    fun findById(id: Long): TtsWordReplace?

    @Query("SELECT count(*) FROM tts_word_replaces")
    fun getCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insert(vararg rules: TtsWordReplace): List<Long>

    @Update
    fun update(vararg rules: TtsWordReplace)

    @Delete
    fun delete(vararg rules: TtsWordReplace)

    @Query("UPDATE tts_word_replaces SET isEnabled = :enabled WHERE id = :id")
    fun updateEnabled(id: Long, enabled: Boolean)

    @Query("DELETE FROM tts_word_replaces WHERE id IN (:ids)")
    fun deleteByIds(ids: List<Long>)
}
