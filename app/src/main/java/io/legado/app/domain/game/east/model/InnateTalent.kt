package io.legado.app.domain.game.east.model

import androidx.compose.runtime.Stable

/**
 * Thiên Phú Thần Thông Bẩm Sinh gắn liền với chủng tộc Yêu Tu
 */
@Stable
data class InnateTalent(
    val id: String,
    val name: String,
    val description: String,
    val isPassive: Boolean = true,
    val combatDamageBonusPercent: Float = 0f,
    val defenseBonusPercent: Float = 0f,
    val speedBonusPercent: Float = 0f,
    val lifespanYearsBonus: Int = 0,
    val extraReviveLife: Boolean = false,
    val specialEffectSummary: String = ""
)
