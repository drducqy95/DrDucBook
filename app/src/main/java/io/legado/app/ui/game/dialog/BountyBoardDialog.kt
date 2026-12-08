package io.legado.app.ui.game.dialog

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.legado.app.ui.game.BountyMissionUi
import io.legado.app.ui.game.FacilityInstanceUi
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.widget.components.card.NormalCard
import io.legado.app.ui.widget.components.text.AppText
import kotlinx.collections.immutable.ImmutableList

@Composable
fun BountyBoardDialog(
    facility: FacilityInstanceUi,
    bounties: ImmutableList<BountyMissionUi>,
    activeBounties: ImmutableList<BountyMissionUi>,
    onAcceptBounty: (String) -> Unit,
    onClaimReward: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(imageVector = Icons.Default.Assignment, contentDescription = null, tint = Color(0xFFEF4444), modifier = Modifier.size(24.dp))
                    Column {
                        AppText(facility.name, style = LegadoTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color(0xFFEF4444))
                        AppText("Bảng Truy Nã & Ủy Thác Bát Hoang", style = LegadoTheme.typography.bodySmall, color = Color(0xFF94A3B8), fontSize = 11.sp)
                    }
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Đóng", tint = Color(0xFF94A3B8))
                }
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                AppText("Nhiệm Vụ Treo Thưởng Hiện Tại (Làm mới định kỳ):", style = LegadoTheme.typography.labelSmall, color = Color(0xFFFFD700), fontWeight = FontWeight.Bold)

                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 300.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(bounties) { bounty ->
                        val isAccepted = activeBounties.any { it.id == bounty.id }

                        NormalCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 10.dp) {
                            Column(
                                modifier = Modifier.background(Color(0xFF162238)).padding(10.dp).fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AppText(bounty.title, fontWeight = FontWeight.Bold, color = Color(0xFFF8FAFC), fontSize = 13.sp)
                                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        repeat(bounty.difficultyStars) {
                                            Icon(imageVector = Icons.Default.Star, contentDescription = null, tint = Color(0xFFFFD700), modifier = Modifier.size(12.dp))
                                        }
                                    }
                                }

                                AppText(bounty.targetDescription, style = LegadoTheme.typography.bodySmall, color = Color(0xFFCBD5E1), fontSize = 11.sp)

                                Surface(shape = RoundedCornerShape(6.dp), color = Color(0xFF0F172A), modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier.padding(8.dp).fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Icon(imageVector = Icons.Default.Diamond, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(12.dp))
                                            AppText("+${bounty.rewardSpiritStones} Linh Thạch", fontSize = 11.sp, color = Color(0xFF38BDF8), fontWeight = FontWeight.Bold)
                                            AppText("• +${bounty.rewardReputation} Danh Vọng", fontSize = 11.sp, color = Color(0xFFFFD700))
                                        }

                                        if (isAccepted) {
                                            Button(
                                                onClick = { onClaimReward(bounty.id) },
                                                shape = RoundedCornerShape(6.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981), contentColor = Color(0xFF0F172A)),
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                                modifier = Modifier.height(28.dp)
                                            ) {
                                                AppText("Trả Thưởng", fontWeight = FontWeight.Bold, fontSize = 10.sp)
                                            }
                                        } else {
                                            Button(
                                                onClick = { onAcceptBounty(bounty.id) },
                                                shape = RoundedCornerShape(6.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444), contentColor = Color.White),
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                                modifier = Modifier.height(28.dp)
                                            ) {
                                                AppText("Tiếp Nhận", fontWeight = FontWeight.Bold, fontSize = 10.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {},
        containerColor = Color(0xFF0F172A),
        shape = RoundedCornerShape(16.dp)
    )
}
