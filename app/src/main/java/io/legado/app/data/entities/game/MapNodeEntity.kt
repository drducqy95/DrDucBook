package io.legado.app.data.entities.game

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import io.legado.app.domain.game.core.model.MapNode
import io.legado.app.domain.game.core.model.NodeState
import io.legado.app.domain.game.core.model.TerrainBiome
import io.legado.app.utils.GSON
import io.legado.app.utils.fromJsonArray

@Entity(
    tableName = "map_nodes",
    indices = [
        Index(value = ["universeId"]),
        Index(value = ["dangerLevel"]),
        Index(value = ["state"])
    ]
)
data class MapNodeEntity(
    @PrimaryKey
    val id: String,
    val universeId: String,
    val name: String,
    val x: Float,
    val y: Float,
    val elevation: Float,
    val moisture: Float,
    val biome: String,
    val dangerLevel: Int,
    val neighborIdsJson: String,
    val state: String = "NORMAL",
    val ownerFactionId: String? = null,
    val spiritualDensity: Float = 1.0f,
    val facilityType: String? = null
) {
    fun toDomain(): MapNode {
        val neighbors: List<String> = try {
            GSON.fromJsonArray<String>(neighborIdsJson).getOrNull() ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
        val biomeEnum = try {
            TerrainBiome.valueOf(biome)
        } catch (_: Exception) {
            TerrainBiome.GRASSLAND
        }
        val stateEnum = try {
            NodeState.valueOf(state)
        } catch (_: Exception) {
            NodeState.NORMAL
        }

        return MapNode(
            id = id,
            universeId = universeId,
            name = name,
            x = x,
            y = y,
            elevation = elevation,
            moisture = moisture,
            biome = biomeEnum,
            dangerLevel = dangerLevel,
            neighborIds = neighbors,
            state = stateEnum,
            ownerFactionId = ownerFactionId,
            spiritualDensity = spiritualDensity,
            facilityType = facilityType
        )
    }
}

fun MapNode.toEntity(): MapNodeEntity {
    return MapNodeEntity(
        id = id,
        universeId = universeId,
        name = name,
        x = x,
        y = y,
        elevation = elevation,
        moisture = moisture,
        biome = biome.name,
        dangerLevel = dangerLevel,
        neighborIdsJson = GSON.toJson(neighborIds),
        state = state.name,
        ownerFactionId = ownerFactionId,
        spiritualDensity = spiritualDensity,
        facilityType = facilityType
    )
}
