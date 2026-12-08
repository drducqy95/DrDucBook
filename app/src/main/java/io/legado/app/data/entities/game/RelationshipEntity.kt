package io.legado.app.data.entities.game

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import io.legado.app.domain.game.core.model.RelationType
import io.legado.app.domain.game.core.model.RelationshipDomain

@Entity(
    tableName = "game_relationships",
    indices = [
        Index(value = ["universeId"]),
        Index(value = ["fromEntityId"]),
        Index(value = ["toEntityId"]),
        Index(value = ["relationType"]),
        Index(value = ["grudgeLevel"])
    ]
)
data class RelationshipEntity(
    @PrimaryKey
    val relationId: String,
    val universeId: String,
    val fromEntityId: String,
    val toEntityId: String,
    val relationType: String,
    val favorability: Int = 0,
    val grudgeLevel: Int = 0
) {
    fun toDomain(): RelationshipDomain {
        val relType = try {
            RelationType.valueOf(relationType)
        } catch (_: Exception) {
            RelationType.FRIEND
        }
        return RelationshipDomain(
            relationId = relationId,
            universeId = universeId,
            fromEntityId = fromEntityId,
            toEntityId = toEntityId,
            relationType = relType,
            favorability = favorability,
            grudgeLevel = grudgeLevel
        )
    }
}

fun RelationshipDomain.toEntity(): RelationshipEntity {
    return RelationshipEntity(
        relationId = relationId,
        universeId = universeId,
        fromEntityId = fromEntityId,
        toEntityId = toEntityId,
        relationType = relationType.name,
        favorability = favorability,
        grudgeLevel = grudgeLevel
    )
}
