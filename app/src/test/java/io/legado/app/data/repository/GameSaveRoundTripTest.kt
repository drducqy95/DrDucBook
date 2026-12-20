package io.legado.app.data.repository

import android.app.Application
import androidx.room.Room
import io.legado.app.data.AppDatabase
import io.legado.app.data.entities.game.GameSaveSlotEntity
import io.legado.app.domain.game.save.GameSaveSnapshotCodec
import io.legado.app.domain.game.save.GameWorldSaveSnapshot
import io.legado.app.domain.gateway.GameSaveSlotMeta
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [35])
class GameSaveRoundTripTest {

    private lateinit var db: AppDatabase
    private lateinit var repo: GameSaveRepository

    @Before
    fun setup() {
        val app = RuntimeEnvironment.getApplication()
        db = Room.inMemoryDatabaseBuilder(app, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = GameSaveRepository(db.gameSaveDao)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun saveListLoadAndDeleteRoundTripPreservesSnapshotPayload() = runBlocking {
        val snapshot = GameWorldSaveSnapshot(
            currentSeed = 424242L,
            selectedUniverseName = "EASTERN_ANCIENT",
            screenModeName = "WORLD_MAP",
            currentNodeId = "node_7",
            gameYear = 12,
            gameMonth = 6,
            nodesExploredCount = 9,
            battlesWonCount = 4,
            breakthroughsAchievedCount = 2,
            accumulatedSpiritStones = 999L,
            visitedNodeIds = listOf("node_1", "node_7"),
            revealedNodeIds = listOf("node_2", "node_8"),
            journeyLogs = listOf("Khởi hành tu đạo", "Đột phá Trúc Cơ"),
        )
        val meta = GameSaveSlotMeta(
            slotId = GameSaveSlotEntity.AUTO_SLOT_ID,
            label = "Lưu tự động",
            isAutoSave = true,
            universeId = "EASTERN_ANCIENT",
            characterName = "Lý Tiêu Dao",
            realmTitle = "Trúc Cơ Kỳ",
            gameYear = 12,
            gameMonth = 6,
            reincarnationCount = 1,
            worldSeed = 424242L,
            updatedAt = 123456L,
            schemaVersion = 1,
        )
        repo.saveSlot(meta, GameSaveSnapshotCodec.encode(snapshot))

        val summaries = repo.listSlots()
        assertEquals(1, summaries.size)
        assertEquals("Lý Tiêu Dao", summaries.single().characterName)

        val loaded = repo.loadSlot(GameSaveSlotEntity.AUTO_SLOT_ID)
        assertNotNull(loaded)
        val decoded = GameSaveSnapshotCodec.decode(loaded!!.payloadJson)
        assertEquals(424242L, decoded.currentSeed)
        assertEquals("node_7", decoded.currentNodeId)
        assertEquals(listOf("node_1", "node_7"), decoded.visitedNodeIds)
        assertEquals(999L, decoded.accumulatedSpiritStones)

        repo.deleteSlot(GameSaveSlotEntity.AUTO_SLOT_ID)
        assertNull(repo.loadSlot(GameSaveSlotEntity.AUTO_SLOT_ID))
        assertTrue(repo.listSlots().isEmpty())
    }
}
