package io.legado.app.ui.game.dialog

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.LocalFlorist
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.legado.app.ui.game.CharacterUi
import io.legado.app.ui.game.FacilityInstanceUi
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.widget.components.card.NormalCard
import io.legado.app.ui.widget.components.text.AppText

@Composable
fun SectHerbGardenDialog(
    facility: FacilityInstanceUi,
    character: CharacterUi,
    onCareForHerbs: () -> Unit,
    onClaimMonthlyHerbs: () -> Unit,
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
                        imageVector = Icons.Default.Eco,
                        contentDescription = null,
                        tint = Color(0xFF10B981),
                        modifier = Modifier.size(24.dp)
                    )
                    Column {
                        AppText(
                            facility.name,
                            style = LegadoTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF10B981)
                        )
                        AppText(
                            "Dược Viên Tông Môn • Trồng Trọt & Thu Hoạch Linh Dược",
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
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Thẻ thông tin cống hiến & thân phận
                NormalCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 10.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            AppText(
                                "Thân Phận: ${character.sectRank.title}",
                                style = LegadoTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF38BDF8)
                            )
                            AppText(
                                "Tông Môn: ${character.sectName}",
                                style = LegadoTheme.typography.bodySmall,
                                color = Color.Gray
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            AppText(
                                "Cống Hiến: ${character.sectContribution}",
                                style = LegadoTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFF59E0B)
                            )
                            AppText(
                                "Thảo Dược Kỹ: ${character.herbalismSkill}",
                                style = LegadoTheme.typography.bodySmall,
                                color = Color(0xFF10B981)
                            )
                        }
                    }
                }

                // Hành động 1: Chăm sóc linh điền tưới linh tuyền
                NormalCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 10.dp
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.WaterDrop, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            AppText("Tưới Linh Tuyền & Bón Linh Thổ", fontWeight = FontWeight.Bold, color = Color.White)
                        }
                        AppText(
                            "Dẫn linh tuyền bồi bổ rễ linh thảo ngàn năm, nhận 15 Điểm Cống Hiến và tăng EXP Linh Thực Phu.",
                            style = LegadoTheme.typography.bodySmall,
                            color = Color.LightGray,
                            modifier = Modifier.padding(vertical = 6.dp)
                        )
                        Button(
                            onClick = onCareForHerbs,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF047857))
                        ) {
                            AppText("Chăm Sóc Linh Điền (+15 Cống Hiến)", color = Color.White)
                        }
                    }
                }

                // Hành động 2: Lĩnh nhận bổng lộc thảo dược tháng
                NormalCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 10.dp
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.LocalFlorist, contentDescription = null, tint = Color(0xFF10B981), modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            AppText("Lĩnh Bổng Lộc Thảo Dược Hàng Tháng", fontWeight = FontWeight.Bold, color = Color.White)
                        }
                        AppText(
                            "Mỗi tháng được nhận miễn phí linh thảo luyện đan tương ứng phẩm hàm môn phái.",
                            style = LegadoTheme.typography.bodySmall,
                            color = Color.LightGray,
                            modifier = Modifier.padding(vertical = 6.dp)
                        )
                        Button(
                            onClick = onClaimMonthlyHerbs,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669))
                        ) {
                            AppText("Nhận Linh Thảo Bổng Lộc", color = Color.White)
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                AppText("Rời Khỏi Dược Viên", color = Color.Gray)
            }
        }
    )
}
