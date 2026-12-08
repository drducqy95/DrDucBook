package io.legado.app.data.entities.game

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import io.legado.app.domain.game.core.model.CausalCategory
import io.legado.app.domain.game.core.model.CausalEvent

@Entity(
    tableName = "world_events",
    indices = [
        Index(value = ["universeId"]),
        Index(value = ["tier"]),
        Index(value = ["category"]),
        Index(value = ["triggerYear", "triggerMonth"]),
        Index(value = ["isResolved"])
    ]
)
data class WorldEventEntity(
    @PrimaryKey
    val eventId: String,
    val universeId: String,
    val tier: Int = 1,
    val category: String,
    val title: String,
    val description: String,
    val triggerYear: Int,
    val triggerMonth: Int,
    val relatedSeedId: String? = null,
    val isResolved: Boolean = false,
    val affectedNodeId: String? = null,
    val affectedEntityId: String? = null
) {
    fun toDomain(): CausalEvent {
        val catEnum = try {
            CausalCategory.valueOf(category)
        } catch (_: Exception) {
            CausalCategory.SOCIAL_AND_DESTINY
        }
        return CausalEvent(
            eventId = eventId,
            universeId = universeId,
            tier = tier,
            category = catEnum,
            title = title,
            description = description,
            triggerYear = triggerYear,
            triggerMonth = triggerMonth,
            relatedSeedId = relatedSeedId,
            isResolved = isResolved,
            affectedNodeId = affectedNodeId,
            affectedEntityId = affectedEntityId
        )
    }
}

fun CausalEvent.toEntity(): WorldEventEntity {
    return WorldEventEntity(
        eventId = eventId,
        universeId = universeId,
        tier = tier,
        category = category.name,
        title = title,
        description = description,
        triggerYear = triggerYear,
        triggerMonth = triggerMonth,
        relatedSeedId = relatedSeedId,
        isResolved = isResolved,
        affectedNodeId = affectedNodeId,
        affectedEntityId = affectedEntityId
    )
}
