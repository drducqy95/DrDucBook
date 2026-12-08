package io.legado.app.ui.game.dialog

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.OfflineBolt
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
fun SectSpiritArrayDialog(
    facility: FacilityInstanceUi,
    character: CharacterUi,
    onCultivateInArray: (costContribution: Int) -> Unit,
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
                        imageVector = Icons.Default.ElectricBolt,
                        contentDescription = null,
                        tint = Color(0xFF06B6D4),
                        modifier = Modifier.size(24.dp)
                    )
                    Column {
                        AppText(
                            facility.name,
                            style = LegadoTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF06B6D4)
                        )
                        AppText(
                            "Tụ Linh Đại Trận • Tăng Tốc Tu Vi & Đốn Ngộ",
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
                // Trạng thái linh khí & trận bàn
                NormalCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 10.dp
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            AppText("Nồng Độ Linh Khí: Cực Phẩm", fontWeight = FontWeight.Bold, color = Color(0xFF06B6D4))
                            AppText("Tốc Độ: x300%", fontWeight = FontWeight.Bold, color = Color(0xFF10B981))
                        }
                        AppText(
                            "Tụ Linh Trận do các đời Thái Thượng Trưởng Lão bày bố, câu thông 9 con linh mạch lòng đất.",
                            style = LegadoTheme.typography.bodySmall,
                            color = Color.LightGray,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }

                // Gói 1: Bế quan Tiểu Thành (30 Cống Hiến)
                NormalCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 8.dp
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            AppText("Đả Tọa Sơ Cấp (1 Tuần)", fontWeight = FontWeight.Bold, color = Color.White)
                            AppText("30 Cống Hiến", color = Color(0xFFF59E0B), fontWeight = FontWeight.Bold)
                        }
                        AppText(
                            "Thu nạp linh khí tinh thuần, tăng 500 EXP Tu Vi và thanh tẩy 10 điểm Tâm Ma.",
                            style = LegadoTheme.typography.bodySmall,
                            color = Color.Gray,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                        Button(
                            onClick = { onCultivateInArray(30) },
                            enabled = character.sectContribution >= 30,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0891B2))
                        ) {
                            AppText("Vào Trận Bế Quan (30 Điểm)", color = Color.White)
                        }
                    }
                }

                // Gói 2: Bế quan Đại Thành (100 Cống Hiến)
                NormalCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 8.dp
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            AppText("Bế Quan Trận Nhãn (1 Tháng)", fontWeight = FontWeight.Bold, color = Color.White)
                            AppText("100 Cống Hiến", color = Color(0xFFF59E0B), fontWeight = FontWeight.Bold)
                        }
                        AppText(
                            "Ngồi ngay tâm trận nhãn, tăng 2,500 EXP Tu Vi, tăng 25% tỷ lệ Đốn Ngộ thần thông bí thuật.",
                            style = LegadoTheme.typography.bodySmall,
                            color = Color.Gray,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                        Button(
                            onClick = { onCultivateInArray(100) },
                            enabled = character.sectContribution >= 100,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0E7490))
                        ) {
                            AppText("Bế Quan Trận Nhãn (100 Điểm)", color = Color.White)
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                AppText("Rời Tụ Linh Trận", color = Color.Gray)
            }
        }
    )
}
