package io.legado.app.data.entities.game

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "world_meta",
    indices = [
        Index(value = ["universeId"], unique = true),
        Index(value = ["reincarnationCount"])
    ]
)
data class WorldMetaEntity(
    @PrimaryKey
    val universeId: String,
    val currentYear: Int = 1,
    val currentMonth: Int = 1,
    val reincarnationCount: Int = 1,
    val karmaPoints: Long = 0L,
    val daoFruits: Int = 0,
    val worldSeed: Long = 1337L,
    val currentEpoch: String = "NORMAL_BALANCE",
    val epochRemainingYears: Int = 100,
    val isAscended: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)
