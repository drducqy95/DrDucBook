package io.legado.app.data.dao

import androidx.room.*
import io.legado.app.data.entities.game.*
import kotlinx.coroutines.flow.Flow

@Dao
interface GameDao {

    // --- World Meta ---
    @Query("SELECT * FROM world_meta WHERE universeId = :universeId LIMIT 1")
    suspend fun getWorldMeta(universeId: String): WorldMetaEntity?

    @Query("SELECT * FROM world_meta WHERE universeId = :universeId LIMIT 1")
    fun flowWorldMeta(universeId: String): Flow<WorldMetaEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWorldMeta(meta: WorldMetaEntity)

    // --- Map Nodes ---
    @Query("SELECT * FROM map_nodes WHERE universeId = :universeId ORDER BY id ASC")
    suspend fun getNodesByUniverse(universeId: String): List<MapNodeEntity>

    @Query("SELECT * FROM map_nodes WHERE universeId = :universeId ORDER BY id ASC")
    fun flowNodesByUniverse(universeId: String): Flow<List<MapNodeEntity>>

    @Query("SELECT * FROM map_nodes WHERE id = :nodeId LIMIT 1")
    suspend fun getNodeById(nodeId: String): MapNodeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNodes(nodes: List<MapNodeEntity>)

    @Update
    suspend fun updateNode(node: MapNodeEntity)

    @Query("DELETE FROM map_nodes WHERE universeId = :universeId")
    suspend fun clearNodesByUniverse(universeId: String)

    // --- Game Entities (Player & NPCs) ---
    @Query("SELECT * FROM game_entities WHERE universeId = :universeId AND isPlayer = 1 LIMIT 1")
    suspend fun getPlayer(universeId: String): GameCharacterEntity?

    @Query("SELECT * FROM game_entities WHERE universeId = :universeId AND isPlayer = 1 LIMIT 1")
    fun flowPlayer(universeId: String): Flow<GameCharacterEntity?>

    @Query("SELECT * FROM game_entities WHERE universeId = :universeId AND isPlayer = 0 ORDER BY combatPower DESC")
    suspend fun getNpcsByUniverse(universeId: String): List<GameCharacterEntity>

    @Query("SELECT * FROM game_entities WHERE entityId = :entityId LIMIT 1")
    suspend fun getEntityById(entityId: String): GameCharacterEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntities(entities: List<GameCharacterEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEntity(entity: GameCharacterEntity)

    @Update
    suspend fun updateEntity(entity: GameCharacterEntity)

    @Query("DELETE FROM game_entities WHERE universeId = :universeId")
    suspend fun clearEntitiesByUniverse(universeId: String)

    // --- Relationships ---
    @Query("SELECT * FROM game_relationships WHERE universeId = :universeId")
    suspend fun getRelationshipsByUniverse(universeId: String): List<RelationshipEntity>

    @Query("SELECT * FROM game_relationships WHERE universeId = :universeId AND (fromEntityId = :entityId OR toEntityId = :entityId)")
    suspend fun getRelationshipsForEntity(universeId: String, entityId: String): List<RelationshipEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRelationships(relationships: List<RelationshipEntity>)

    @Update
    suspend fun updateRelationship(relationship: RelationshipEntity)

    // --- World Events ---
    @Query("SELECT * FROM world_events WHERE universeId = :universeId AND isResolved = 0 ORDER BY triggerYear ASC, triggerMonth ASC")
    suspend fun getPendingEvents(universeId: String): List<WorldEventEntity>

    @Query("SELECT * FROM world_events WHERE universeId = :universeId AND triggerYear = :year ORDER BY triggerMonth ASC")
    suspend fun getEventsByYear(universeId: String, year: Int): List<WorldEventEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvents(events: List<WorldEventEntity>)

    @Update
    suspend fun updateEvent(event: WorldEventEntity)
}
