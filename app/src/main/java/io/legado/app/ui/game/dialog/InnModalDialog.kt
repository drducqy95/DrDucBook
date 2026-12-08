package io.legado.app.ui.game.dialog

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bed
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.legado.app.ui.game.FacilityInstanceUi
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.widget.components.text.AppText

@Composable
fun InnModalDialog(
    facility: FacilityInstanceUi,
    roomCost: Long,
    playerSpiritStones: Long,
    currentYear: Int,
    currentMonth: Int,
    onRestAtInn: (Long) -> Unit,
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
                    Icon(imageVector = Icons.Default.Bed, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(24.dp))
                    Column {
                        AppText(facility.name, style = LegadoTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color(0xFF38BDF8))
                        AppText("Khách Điếm Bát Hoang • Đả Tọa Hồi Phục Thể Phách", style = LegadoTheme.typography.bodySmall, color = Color(0xFF94A3B8), fontSize = 11.sp)
                    }
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Đóng", tint = Color(0xFF94A3B8))
                }
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF162238),
                    border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppText("Lợi Ích Khi Nghỉ Trọ:", fontWeight = FontWeight.Bold, color = Color(0xFFFFD700), fontSize = 12.sp)

                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(imageVector = Icons.Default.FlashOn, contentDescription = null, tint = Color(0xFF10B981), modifier = Modifier.size(14.dp))
                            AppText("Hồi phục 100% Khí Lực & Toàn bộ Khí Huyết (HP)", color = Color(0xFFE2E8F0), fontSize = 12.sp)
                        }

                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(imageVector = Icons.Default.HourglassTop, contentDescription = null, tint = Color(0xFFF59E0B), modifier = Modifier.size(14.dp))
                            AppText("Dòng chảy thời gian: Trôi qua 1 tháng (Năm $currentYear, Tháng $currentMonth -> Tháng ${if (currentMonth == 12) 1 else currentMonth + 1})", color = Color(0xFFE2E8F0), fontSize = 11.sp)
                        }

                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(imageVector = Icons.Default.Diamond, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(14.dp))
                            AppText("Chi phí thuê phòng: $roomCost Linh Thạch (Hiện có: $playerSpiritStones)", color = Color(0xFF38BDF8), fontSize = 11.sp)
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFF1E293B)
                ) {
                    AppText(
                        text = "💡 Lưu ý: Khi nghỉ trọ 1 tháng, các buff rượu tiên sẽ giảm 1 tháng hiệu lực, đồng thời có xác suất 25% kích hoạt Kỳ Ngộ Đêm Trọ gặp đạo hữu đàm đạo hoặc kỳ ngộ bí cảnh!",
                        style = LegadoTheme.typography.bodySmall,
                        color = Color(0xFF94A3B8),
                        fontSize = 11.sp,
                        modifier = Modifier.padding(10.dp)
                    )
                }

                Button(
                    onClick = { onRestAtInn(roomCost) },
                    enabled = playerSpiritStones >= roomCost,
                    modifier = Modifier.fillMaxWidth().height(42.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF38BDF8), contentColor = Color(0xFF0F172A))
                ) {
                    AppText("Thuê Phòng Đả Tọa (Trôi 1 Tháng)", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        },
        confirmButton = {},
        dismissButton = {},
        containerColor = Color(0xFF0F172A),
        shape = RoundedCornerShape(16.dp)
    )
}
