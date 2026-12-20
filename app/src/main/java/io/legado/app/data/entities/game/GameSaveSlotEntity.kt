package io.legado.app.data.entities.game

import androidx.annotation.Keep
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Keep
@Entity(
    tableName = "game_save_slots",
    indices = [
        Index(value = ["updatedAt"]),
    ],
)
data class GameSaveSlotEntity(
    @PrimaryKey
    val slotId: String,
    val label: String,
    val isAutoSave: Boolean = false,
    val universeId: String,
    val characterName: String,
    val realmTitle: String,
    val gameYear: Int,
    val gameMonth: Int,
    val reincarnationCount: Int,
    val worldSeed: Long,
    val updatedAt: Long,
    val schemaVersion: Int = CURRENT_SAVE_SCHEMA_VERSION,
    val payloadJson: String,
) {
    companion object {
        const val AUTO_SLOT_ID = "auto"
        const val CURRENT_SAVE_SCHEMA_VERSION = 1
    }
}

/** Lightweight projection omitting [GameSaveSlotEntity.payloadJson] for slot pickers. */
data class GameSaveSlotSummary(
    val slotId: String,
    val label: String,
    val isAutoSave: Boolean,
    val universeId: String,
    val characterName: String,
    val realmTitle: String,
    val gameYear: Int,
    val gameMonth: Int,
    val reincarnationCount: Int,
    val worldSeed: Long,
    val updatedAt: Long,
    val schemaVersion: Int,
)
