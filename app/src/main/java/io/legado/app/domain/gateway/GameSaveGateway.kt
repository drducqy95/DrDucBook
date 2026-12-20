package io.legado.app.domain.gateway

import kotlinx.coroutines.flow.Flow

data class GameSaveSlotMeta(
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

data class GameSaveSlotData(
    val meta: GameSaveSlotMeta,
    val payloadJson: String,
)

interface GameSaveGateway {
    fun observeSlots(): Flow<List<GameSaveSlotMeta>>
    suspend fun listSlots(): List<GameSaveSlotMeta>
    suspend fun loadSlot(slotId: String): GameSaveSlotData?
    suspend fun saveSlot(meta: GameSaveSlotMeta, payloadJson: String)
    suspend fun deleteSlot(slotId: String)
}
