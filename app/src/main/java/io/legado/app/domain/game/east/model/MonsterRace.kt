package io.legado.app.domain.game.east.model

import androidx.compose.runtime.Stable

@Stable
enum class MonsterCategory(val displayName: String) {
    BEAST("Mãnh Thú Sơn Lâm"),
    BIRD("Phi Cầm Không Trung"),
    AQUATIC("Lân Giáp Thủy Tộc"),
    INSECT("Côn Trùng Dị Chủng"),
    FLORA("Thảo Mộc Cổ Mộc")
}

@Stable
data class MonsterRace(
    val id: String,
    val name: String,
    val category: MonsterCategory,
    val talent: InnateTalent,
    val isPlant: Boolean = false,
    val defaultLifespan: Int = 120,
    val description: String = ""
)
