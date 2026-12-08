package io.legado.app.domain.game.east.engine

import io.legado.app.domain.game.core.algorithm.CultivationMathEngine
import io.legado.app.domain.game.core.model.*
import io.legado.app.domain.game.east.model.EastLocationType
import java.util.Random

/**
 * Động Cơ Sinh Quần Thể NPC Đông Phương Cổ Đại (East NPC Generator)
 * - Rải ngẫu nhiên các tu sĩ, phàm nhân, đệ tử tông môn, đại năng tản tu trên 50 cứ điểm
 * - Phân bố đẳng cấp chiến lực theo hình kim tự tháp (UCPT Tier 0..4)
 * - Gán 4 nhóm tính cách Utility AI (Dã Tâm, Chính Đạo, Cẩu Đạo, Quảng Giao)
 * - Tự động tính toán HP, Tấn công, Phòng ngự, Thọ nguyên và Chiến lực qua CultivationMathEngine
 */
object EastNpcGenerator {

    fun generateWorldNpcList(
        mapNodes: List<MapNode>,
        count: Int = 30,
        random: Random = Random()
    ): List<GameEntityDomain> {
        if (mapNodes.isEmpty()) return emptyList()

        val towns = mapNodes.filter { it.dangerLevel == 1 }
        val sects = mapNodes.filter { it.dangerLevel == 2 }
        val wilds = mapNodes.filter { it.dangerLevel >= 3 }

        val archetypes = AiArchetype.entries
        val npcs = mutableListOf<GameEntityDomain>()

        for (i in 0 until count) {
            val isMale = random.nextBoolean()
            val name = EastNameGenerator.generateCharacterName(isMale, random)

            // Phân bổ Tier theo phân phối xác suất tự nhiên
            val rollTier = random.nextFloat()
            val tier = when {
                rollTier < 0.20f -> PowerTier.TIER_0_MORTAL
                rollTier < 0.65f -> PowerTier.TIER_1_SUPERHUMAN_NOVICE
                rollTier < 0.88f -> PowerTier.TIER_2_TRANSCENDENT_MASTER
                rollTier < 0.97f -> PowerTier.TIER_3_GRANDMASTER
                else -> PowerTier.TIER_4_DOMAIN_SOVEREIGN
            }

            val subLevel = 1 + random.nextInt(4)
            val rootBone = (8 + random.nextInt(18)).coerceIn(8, 28)
            val comprehension = (8 + random.nextInt(18)).coerceIn(8, 28)
            val fortune = (8 + random.nextInt(18)).coerceIn(8, 28)
            val daoHeart = 40 + random.nextInt(45)
            val innerDemon = random.nextInt(15)

            // Chọn vị trí tọa lạc phù hợp cảnh giới
            val targetNode = when (tier) {
                PowerTier.TIER_0_MORTAL -> towns.randomPickOrNull(random) ?: mapNodes.randomPick(random)
                PowerTier.TIER_1_SUPERHUMAN_NOVICE -> (towns + sects).randomPickOrNull(random) ?: mapNodes.randomPick(random)
                PowerTier.TIER_2_TRANSCENDENT_MASTER -> (sects + wilds).randomPickOrNull(random) ?: mapNodes.randomPick(random)
                PowerTier.TIER_3_GRANDMASTER,
                PowerTier.TIER_4_DOMAIN_SOVEREIGN -> (sects + wilds).randomPickOrNull(random) ?: mapNodes.randomPick(random)
                else -> mapNodes.randomPick(random)
            }

            // Tính toán chỉ số thuộc tính qua Math Engine
            val baseStatMultiplier = tier.statMultiplier
            val hp = (400L * baseStatMultiplier + random.nextInt(200)).toLong().coerceAtLeast(120L)
            val attack = (30L * baseStatMultiplier + random.nextInt(25)).toLong().coerceAtLeast(15L)
            val defense = (20L * baseStatMultiplier + random.nextInt(20)).toLong().coerceAtLeast(10L)
            val speed = 20L + tier.tierIndex * 15L + random.nextInt(15)
            val spiritual = if (tier.tierIndex > 0) (80L * baseStatMultiplier).toLong() else 0L

            val stats = CultivationStats(
                hp = hp,
                maxHp = hp,
                spiritualPower = spiritual,
                maxSpiritualPower = spiritual,
                stamina = 100f,
                maxStamina = 100f,
                attack = attack,
                defense = defense,
                speed = speed,
                rootBone = rootBone,
                comprehension = comprehension,
                fortune = fortune,
                daoHeart = daoHeart,
                innerDemon = innerDemon,
                injuryLevel = 0
            )

            val maxLifespan = CultivationMathEngine.calculateMaxLifespan(tier, rootBone / 3)
            val minAge = when (tier) {
                PowerTier.TIER_0_MORTAL -> 18
                PowerTier.TIER_1_SUPERHUMAN_NOVICE -> 20
                PowerTier.TIER_2_TRANSCENDENT_MASTER -> 40
                PowerTier.TIER_3_GRANDMASTER -> 120
                PowerTier.TIER_4_DOMAIN_SOVEREIGN -> 350
                else -> 1000
            }
            val age = (minAge + random.nextInt((maxLifespan - minAge).coerceAtLeast(10) / 2)).coerceAtMost(maxLifespan - 2)

            val combatPower = CultivationMathEngine.calculateCombatPower(
                tier = tier,
                subLevel = subLevel,
                rootBone = rootBone,
                baseAttack = attack,
                baseDefense = defense,
                baseHp = hp
            )

            val archetype = archetypes[random.nextInt(archetypes.size)]

            npcs.add(
                GameEntityDomain(
                    entityId = "npc_${i}_${System.currentTimeMillis() % 100000}",
                    universeId = UniverseType.EASTERN_ANCIENT.id,
                    name = name,
                    isPlayer = false,
                    powerTier = tier,
                    subLevel = subLevel,
                    lifespanMax = maxLifespan,
                    currentAge = age,
                    stamina = 100f,
                    maxStamina = 100f,
                    combatPower = combatPower,
                    currentNodeId = targetNode.id,
                    stats = stats,
                    aiArchetype = archetype,
                    isAlive = true
                )
            )
        }

        return npcs
    }

    private fun <T> List<T>.randomPick(random: Random): T {
        return this[random.nextInt(size)]
    }

    private fun <T> List<T>.randomPickOrNull(random: Random): T? {
        return if (isEmpty()) null else this[random.nextInt(size)]
    }
}
