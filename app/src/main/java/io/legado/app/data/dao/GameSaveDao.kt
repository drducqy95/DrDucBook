package io.legado.app.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import io.legado.app.data.entities.game.GameSaveSlotEntity
import io.legado.app.data.entities.game.GameSaveSlotSummary
import kotlinx.coroutines.flow.Flow

@Dao
interface GameSaveDao {

    @Query(
        """
        SELECT slotId, label, isAutoSave, universeId, characterName, realmTitle,
               gameYear, gameMonth, reincarnationCount, worldSeed, updatedAt, schemaVersion
        FROM game_save_slots
        ORDER BY isAutoSave DESC, updatedAt DESC
        """
    )
    fun observeSlotSummaries(): Flow<List<GameSaveSlotSummary>>

    @Query(
        """
        SELECT slotId, label, isAutoSave, universeId, characterName, realmTitle,
               gameYear, gameMonth, reincarnationCount, worldSeed, updatedAt, schemaVersion
        FROM game_save_slots
        ORDER BY isAutoSave DESC, updatedAt DESC
        """
    )
    suspend fun getSlotSummaries(): List<GameSaveSlotSummary>

    @Query("SELECT * FROM game_save_slots WHERE slotId = :slotId LIMIT 1")
    suspend fun getSlot(slotId: String): GameSaveSlotEntity?

    @Query("SELECT * FROM game_save_slots ORDER BY isAutoSave DESC, updatedAt DESC")
    suspend fun getAllSlots(): List<GameSaveSlotEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(slot: GameSaveSlotEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(slots: List<GameSaveSlotEntity>)

    @Query("DELETE FROM game_save_slots WHERE slotId = :slotId")
    suspend fun deleteSlot(slotId: String)
}
