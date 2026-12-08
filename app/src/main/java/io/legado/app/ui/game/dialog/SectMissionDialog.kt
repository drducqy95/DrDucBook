package io.legado.app.ui.game.dialog

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.legado.app.ui.game.BountyMissionUi
import io.legado.app.ui.game.CharacterUi
import io.legado.app.ui.game.FacilityInstanceUi
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.widget.components.card.NormalCard
import io.legado.app.ui.widget.components.text.AppText

@Composable
fun SectMissionDialog(
    facility: FacilityInstanceUi,
    character: CharacterUi,
    missions: List<BountyMissionUi> = listOf(
        BountyMissionUi("m_patrol", "Tuần Tra Cấm Địa Sơn Môn", "Tuần tra 3 dặm quanh cấm địa, phát hiện và xua đuổi gián điệp ma đạo.", 1, 60L, 25, null, false),
        BountyMissionUi("m_hunt_beast", "Trảm Sát Huyết Lang Yêu Thú", "Trảm sát 3 con Huyết Lang hung hãn quấy nhiễu thôn làng chân núi.", 1, 150L, 50, null, false),
        BountyMissionUi("m_gather_herb", "Hái Thảo Dược Bách Niên", "Lên đỉnh Đoạn Hồn Nhai thu thập 5 cây Tuyết Liên ngàn năm giao nộp Dược Đường.", 2, 200L, 80, null, false),
        BountyMissionUi("m_subdue_demon", "Bình Định Dị Thường Loạn Táng Cương", "Tiêu diệt Oán Linh bộc phát tại nghĩa địa cổ, bảo vệ linh mạch tông môn.", 3, 500L, 180, null, false)
    ),
    onAcceptMission: (missionId: String) -> Unit,
    onCompleteMission: (missionId: String) -> Unit,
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Assignment,
                        contentDescription = null,
                        tint = Color(0xFFEF4444),
                        modifier = Modifier.size(24.dp)
                    )
                    Column {
                        AppText(
                            facility.name,
                            style = LegadoTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFEF4444)
                        )
                        AppText(
                            "Nhiệm Vụ Đường • Ủy Thác Tông Môn & Điểm Cống Hiến",
                            style = LegadoTheme.typography.bodySmall,
                            color = Color.Gray
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Đóng", tint = Color.Gray)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    AppText(
                        "Điểm Cống Hiến: ${character.sectContribution}",
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFF59E0B)
                    )
                    AppText(
                        "Đệ Tử: ${character.sectRank.title}",
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF38BDF8)
                    )
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(missions) { mission ->
                        val isAccepted = character.activeBounties.any { it.id == mission.id }

                        NormalCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 8.dp
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AppText(mission.title, fontWeight = FontWeight.Bold, color = Color.White)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        AppText("+${mission.rewardReputation} Cống Hiến", color = Color(0xFFF59E0B), fontWeight = FontWeight.Bold)
                                        AppText("+${mission.rewardSpiritStones} Linh Thạch", color = Color(0xFF10B981))
                                    }
                                }
                                AppText(
                                    mission.targetDescription,
                                    style = LegadoTheme.typography.bodySmall,
                                    color = Color.LightGray,
                                    modifier = Modifier.padding(vertical = 4.dp)
                                )

                                Button(
                                    onClick = {
                                        if (isAccepted) {
                                            onCompleteMission(mission.id)
                                        } else {
                                            onAcceptMission(mission.id)
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isAccepted) Color(0xFF059669) else Color(0xFFDC2626)
                                    )
                                ) {
                                    AppText(
                                        if (isAccepted) "Hoàn Thành & Nhận Thưởng" else "Nhận Nhiệm Vụ",
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                AppText("Rời Nhiệm Vụ Đường", color = Color.Gray)
            }
        }
    )
}
