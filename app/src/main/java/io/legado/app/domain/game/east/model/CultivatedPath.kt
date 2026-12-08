package io.legado.app.domain.game.east.model

import androidx.compose.runtime.Stable

/**
 * Đại diện cho một con đường tu chân mà nhân vật đang đồng tu
 */
@Stable
data class CultivatedPath(
    val branch: EastBranch,
    val realm: EastRealm,
    val currentExp: Long = 0L,
    val isPrimary: Boolean = false,
)
