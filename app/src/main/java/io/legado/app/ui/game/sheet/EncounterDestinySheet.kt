package io.legado.app.ui.game.sheet

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.legado.app.domain.game.east.model.EastBranch
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.widget.components.text.AppText
import kotlinx.collections.immutable.ImmutableList

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EncounterDestinyBottomSheet(
    availableBranches: ImmutableList<EastBranch>,
    currentBranches: ImmutableList<EastBranch>,
    onChooseBranch: (EastBranch) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color(0xFF0F172A),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.85f)
                .padding(horizontal = 20.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFD97706)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = Color.White
                    )
                }
                Column {
                    AppText(
                        text = "Cơ Duyên Tầm Đạo",
                        style = LegadoTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFF8FAFC)
                    )
                    AppText(
                        text = "Thiên Đạo Ba Ngàn • Tùy Tâm Chọn Lối Đồng Tu",
                        style = LegadoTheme.typography.bodySmall,
                        color = Color(0xFF94A3B8)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(availableBranches) { branch ->
                    val isAlreadyCultivated = currentBranches.contains(branch)

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isAlreadyCultivated) Color(0xFF1E293B) else Color(0xFF1E293B).copy(alpha = 0.9f),
                        border = BorderStroke(
                            1.dp,
                            if (isAlreadyCultivated) Color(0xFF10B981) else Color(0xFF334155)
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val emoji = when (branch.canonical()) {
                                        EastBranch.IMMORTAL_QI -> "💠"
                                        EastBranch.PRIMAL_BODY -> "🥋"
                                        EastBranch.DIVINE_FAITH -> "⛩️"
                                        EastBranch.CONFUCIAN_RIGHTEOUS -> "📜"
                                        EastBranch.BUDDHIST_MERIT -> "📿"
                                        EastBranch.DEMONIC_BLOOD -> "⚔️"
                                        EastBranch.MONSTER_BLOODLINE -> "🐾"
                                        EastBranch.MORTAL_UNCOMMITTED -> "👤"
                                        else -> "💠"
                                    }
                                    AppText(text = emoji, style = LegadoTheme.typography.titleMedium)
                                    AppText(
                                        text = branch.displayName,
                                        style = LegadoTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFF1F5F9)
                                    )
                                }

                                if (isAlreadyCultivated) {
                                    Surface(shape = RoundedCornerShape(6.dp), color = Color(0xFF065F46)) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(imageVector = Icons.Default.Check, contentDescription = null, tint = Color(0xFF34D399), modifier = Modifier.size(12.dp))
                                            AppText("Đang Tu", style = LegadoTheme.typography.labelSmall, color = Color(0xFF34D399))
                                        }
                                    }
                                }
                            }

                            AppText(
                                text = "Nguồn sức mạnh: ${branch.powerSource}",
                                style = LegadoTheme.typography.bodySmall,
                                color = Color(0xFF38BDF8)
                            )

                            AppText(
                                text = branch.description,
                                style = LegadoTheme.typography.labelMedium,
                                color = Color(0xFF94A3B8)
                            )

                            Surface(shape = RoundedCornerShape(8.dp), color = Color(0xFF0F172A)) {
                                AppText(
                                    text = "Đặc tính: ${branch.primaryCombatBonus}",
                                    style = LegadoTheme.typography.labelSmall,
                                    color = Color(0xFFFCD34D),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }

                            if (!isAlreadyCultivated) {
                                Button(
                                    onClick = { onChooseBranch(branch) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706))
                                ) {
                                    AppText(
                                        text = if (currentBranches.any { it != EastBranch.UNCOMMITTED }) "Đồng Tu Nhánh Này" else "Bái Nhập Nhánh Này",
                                        style = LegadoTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
