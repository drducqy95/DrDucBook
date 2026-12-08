package io.legado.app.ui.game.sheet

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.widget.components.card.NormalCard
import io.legado.app.ui.widget.components.text.AppText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    isAutoMode: Boolean,
    gameYear: Int,
    gameMonth: Int,
    onToggleAutoMode: (Boolean) -> Unit,
    onBackToMandala: () -> Unit,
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
                .fillMaxHeight(0.75f)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = null,
                    tint = Color(0xFFFFD700),
                    modifier = Modifier.size(24.dp)
                )
                AppText(
                    text = "Thiết Lập Đạo Cảnh & Tự Động",
                    style = LegadoTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFFAF0CA)
                )
            }

            // 1. Chế Độ Tự Động (Auto Idle Mode)
            NormalCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 14.dp
            ) {
                Column(
                    modifier = Modifier
                        .background(Color(0xFF131D31))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Speed,
                                contentDescription = null,
                                tint = if (isAutoMode) Color(0xFF10B981) else Color(0xFF94A3B8),
                                modifier = Modifier.size(22.dp)
                            )
                            Column {
                                AppText(
                                    text = "Chế Độ Tự Động (Auto Idle)",
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    fontSize = 14.sp
                                )
                                AppText(
                                    text = if (isAutoMode) "30s thực = 1 năm (2.5s = 1 tháng)" else "Thời gian đứng yên (Thủ công)",
                                    style = LegadoTheme.typography.labelSmall,
                                    color = if (isAutoMode) Color(0xFF10B981) else Color(0xFF94A3B8)
                                )
                            }
                        }

                        Switch(
                            checked = isAutoMode,
                            onCheckedChange = { onToggleAutoMode(it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color(0xFF10B981),
                                checkedTrackColor = Color(0xFF10B981).copy(alpha = 0.3f),
                                uncheckedThumbColor = Color(0xFF94A3B8),
                                uncheckedTrackColor = Color(0xFF1E293B)
                            )
                        )
                    }

                    HorizontalDivider(color = Color(0xFF1E293B))

                    AppText(
                        text = if (isAutoMode) {
                            "⚡ ĐANG BẬT: Nhân vật tự chủ hành động tương tự NPC chuẩn Bát Hoang (Đi lại chu du, Tu luyện, Đột phá, Chiến đấu, Tương tác xã giao, Mua bán phường thị & nâng cấp nạp giới) tuân theo Tâm Tính Đạo Đồ. Thời gian tịnh tiến: Năm $gameYear • Tháng $gameMonth (30s = 1 năm)."
                        } else {
                            "⚪ ĐÃ TẮT: Thời gian trong game sẽ không tự trôi mà phụ thuộc hoàn toàn vào từng thao tác của bạn (di chuyển phi hành, bái phỏng tông môn, đả tọa)."
                        },
                        style = LegadoTheme.typography.bodySmall,
                        color = if (isAutoMode) Color(0xFF86EFAC) else Color(0xFF94A3B8),
                        lineHeight = 18.sp
                    )
                }
            }

            // 2. Thiết Lập Âm Thanh & Rung
            NormalCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 14.dp
            ) {
                Column(
                    modifier = Modifier
                        .background(Color(0xFF131D31))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(imageVector = Icons.Default.VolumeUp, contentDescription = null, tint = Color(0xFFFFD700), modifier = Modifier.size(20.dp))
                            AppText("Cổ Cầm & Âm Cảnh Tiên Hiệp", color = Color.White, fontSize = 13.sp)
                        }
                        Switch(
                            checked = true,
                            onCheckedChange = { /* Audio toggle */ },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFFFFD700), checkedTrackColor = Color(0xFFFFD700).copy(alpha = 0.3f))
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Vibration, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(20.dp))
                            AppText("Rung Phản Hồi Khi Di Chuyển", color = Color.White, fontSize = 13.sp)
                        }
                        Switch(
                            checked = true,
                            onCheckedChange = { /* Haptics toggle */ },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF38BDF8), checkedTrackColor = Color(0xFF38BDF8).copy(alpha = 0.3f))
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // 3. Nút Thoát Về Luân Hồi Điện
            OutlinedButton(
                onClick = onBackToMandala,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                shape = RoundedCornerShape(12.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFFD700)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFFD700))
            ) {
                Icon(imageVector = Icons.Default.TravelExplore, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                AppText("Trở Về Vạn Giới Luân Hồi Điện", fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }
    }
}
