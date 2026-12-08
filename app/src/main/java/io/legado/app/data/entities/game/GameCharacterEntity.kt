package io.legado.app.data.entities.game

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import io.legado.app.domain.game.core.model.AiArchetype
import io.legado.app.domain.game.core.model.CultivationStats
import io.legado.app.domain.game.core.model.GameEntityDomain
import io.legado.app.domain.game.core.model.PowerTier
import io.legado.app.utils.GSON
import io.legado.app.utils.fromJsonObject

@Entity(
    tableName = "game_entities",
    indices = [
        Index(value = ["universeId"]),
        Index(value = ["isPlayer"]),
        Index(value = ["powerTier"]),
        Index(value = ["currentNodeId"]),
        Index(value = ["isAlive"])
    ]
)
data class GameCharacterEntity(
    @PrimaryKey
    val entityId: String,
    val universeId: String,
    val name: String,
    val isPlayer: Boolean,
    val powerTier: Int = 0,
    val subLevel: Int = 1,
    val lifespanMax: Int = 80,
    val currentAge: Int = 16,
    val stamina: Float = 100f,
    val maxStamina: Float = 100f,
    val combatPower: Long = 10L,
    val currentNodeId: String,
    val targetNodeId: String? = null,
    val aiArchetype: String = "CAUTIOUS",
    val statsJson: String = "{}",
    val isAlive: Boolean = true
) {
    fun toDomain(): GameEntityDomain {
        val tierEnum = PowerTier.fromIndex(powerTier)
        val archetypeEnum = try {
            AiArchetype.valueOf(aiArchetype)
        } catch (_: Exception) {
            AiArchetype.CAUTIOUS
        }
        val statsObj: CultivationStats = try {
            GSON.fromJsonObject<CultivationStats>(statsJson).getOrNull() ?: CultivationStats(
                hp = 100L,
                maxHp = 100L,
                spiritualPower = 0L,
                maxSpiritualPower = 50L,
                stamina = stamina,
                attack = 10L,
                defense = 5L,
                speed = 10L
            )
        } catch (_: Exception) {
            CultivationStats(
                hp = 100L,
                maxHp = 100L,
                spiritualPower = 0L,
                maxSpiritualPower = 50L,
                stamina = stamina,
                attack = 10L,
                defense = 5L,
                speed = 10L
            )
        }

        return GameEntityDomain(
            entityId = entityId,
            universeId = universeId,
            name = name,
            isPlayer = isPlayer,
            powerTier = tierEnum,
            subLevel = subLevel,
            lifespanMax = lifespanMax,
            currentAge = currentAge,
            stamina = stamina,
            maxStamina = maxStamina,
            combatPower = combatPower,
            currentNodeId = currentNodeId,
            targetNodeId = targetNodeId,
            stats = statsObj,
            aiArchetype = archetypeEnum,
            isAlive = isAlive
        )
    }
}

fun GameEntityDomain.toEntity(): GameCharacterEntity {
    return GameCharacterEntity(
        entityId = entityId,
        universeId = universeId,
        name = name,
        isPlayer = isPlayer,
        powerTier = powerTier.tierIndex,
        subLevel = subLevel,
        lifespanMax = lifespanMax,
        currentAge = currentAge,
        stamina = stamina,
        maxStamina = maxStamina,
        combatPower = combatPower,
        currentNodeId = currentNodeId,
        targetNodeId = targetNodeId,
        aiArchetype = aiArchetype.name,
        statsJson = GSON.toJson(stats),
        isAlive = isAlive
    )
}
