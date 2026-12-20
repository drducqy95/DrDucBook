package io.legado.app.data.repository

import io.legado.app.data.dao.GameSaveDao
import io.legado.app.data.entities.game.GameSaveSlotEntity
import io.legado.app.data.entities.game.GameSaveSlotSummary
import io.legado.app.domain.gateway.GameSaveGateway
import io.legado.app.domain.gateway.GameSaveSlotData
import io.legado.app.domain.gateway.GameSaveSlotMeta
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class GameSaveRepository(
    private val gameSaveDao: GameSaveDao,
) : GameSaveGateway {

    override fun observeSlots(): Flow<List<GameSaveSlotMeta>> {
        return gameSaveDao.observeSlotSummaries().map { list ->
            list.map { it.toMeta() }
        }
    }

    override suspend fun listSlots(): List<GameSaveSlotMeta> = withContext(Dispatchers.IO) {
        gameSaveDao.getSlotSummaries().map { it.toMeta() }
    }

    override suspend fun loadSlot(slotId: String): GameSaveSlotData? = withContext(Dispatchers.IO) {
        gameSaveDao.getSlot(slotId)?.let { entity ->
            GameSaveSlotData(
                meta = GameSaveSlotMeta(
                    slotId = entity.slotId,
                    label = entity.label,
                    isAutoSave = entity.isAutoSave,
                    universeId = entity.universeId,
                    characterName = entity.characterName,
                    realmTitle = entity.realmTitle,
                    gameYear = entity.gameYear,
                    gameMonth = entity.gameMonth,
                    reincarnationCount = entity.reincarnationCount,
                    worldSeed = entity.worldSeed,
                    updatedAt = entity.updatedAt,
                    schemaVersion = entity.schemaVersion,
                ),
                payloadJson = entity.payloadJson,
            )
        }
    }

    override suspend fun saveSlot(meta: GameSaveSlotMeta, payloadJson: String) =
        withContext(Dispatchers.IO) {
            gameSaveDao.upsert(
                GameSaveSlotEntity(
                    slotId = meta.slotId,
                    label = meta.label,
                    isAutoSave = meta.isAutoSave,
                    universeId = meta.universeId,
                    characterName = meta.characterName,
                    realmTitle = meta.realmTitle,
                    gameYear = meta.gameYear,
                    gameMonth = meta.gameMonth,
                    reincarnationCount = meta.reincarnationCount,
                    worldSeed = meta.worldSeed,
                    updatedAt = meta.updatedAt,
                    schemaVersion = meta.schemaVersion,
                    payloadJson = payloadJson,
                )
            )
        }

    override suspend fun deleteSlot(slotId: String) = withContext(Dispatchers.IO) {
        gameSaveDao.deleteSlot(slotId)
    }

    private fun GameSaveSlotSummary.toMeta(): GameSaveSlotMeta = GameSaveSlotMeta(
        slotId = slotId,
        label = label,
        isAutoSave = isAutoSave,
        universeId = universeId,
        characterName = characterName,
        realmTitle = realmTitle,
        gameYear = gameYear,
        gameMonth = gameMonth,
        reincarnationCount = reincarnationCount,
        worldSeed = worldSeed,
        updatedAt = updatedAt,
        schemaVersion = schemaVersion,
    )
}
