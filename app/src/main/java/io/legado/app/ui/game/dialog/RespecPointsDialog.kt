package io.legado.app.ui.game.dialog

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.legado.app.ui.game.CharacterUi
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.widget.components.text.AppText

@Composable
fun RespecPointsDialog(
    character: CharacterUi,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val totalAllocated = character.allocatedHpPoints + character.allocatedMpPoints +
            character.allocatedMindPoints + character.allocatedAttackPoints +
            character.allocatedDefensePoints + character.allocatedRootBonePoints +
            character.allocatedComprehensionPoints

    val canAfford = character.spiritStones >= 100L && totalAllocated > 0

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF0F172A),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF38BDF8).copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.RestartAlt,
                        contentDescription = null,
                        tint = Color(0xFF38BDF8),
                        modifier = Modifier.size(20.dp)
                    )
                }
                AppText(
                    text = "Tẩy Tủy Hoán Cốt (Tẩy Điểm)",
                    style = LegadoTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFFAF0CA)
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AppText(
                    text = "Đạo hữu muốn dùng linh đan tẩy sạch tạp chất trong kinh mạch, thu hồi toàn bộ điểm tiềm năng đã phân phối?",
                    style = LegadoTheme.typography.bodyMedium,
                    color = Color(0xFFE2E8F0)
                )

                // Bảng tóm tắt thu hồi
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF1E293B),
                    border = BorderStroke(1.dp, Color(0xFF334155)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            AppText("Điểm thu hồi về tự do:", color = Color(0xFF94A3B8), fontSize = 12.sp)
                            AppText("+$totalAllocated Điểm", fontWeight = FontWeight.Bold, color = Color(0xFFFFD700), fontSize = 12.sp)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            AppText("Chi phí tẩy tủy:", color = Color(0xFF94A3B8), fontSize = 12.sp)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(imageVector = Icons.Default.Diamond, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(14.dp))
                                AppText(
                                    text = "100 Linh Thạch (Có: ${character.spiritStones})",
                                    fontWeight = FontWeight.Bold,
                                    color = if (character.spiritStones >= 100L) Color(0xFF38BDF8) else Color(0xFFEF4444),
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }

                // Cam kết bảo toàn căn cốt & kỳ ngộ
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF064E3B).copy(alpha = 0.3f),
                    border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Security, contentDescription = null, tint = Color(0xFF10B981), modifier = Modifier.size(18.dp))
                        Column {
                            AppText(
                                text = "Bảo Toàn 100% Căn Cơ & Cơ Duyên",
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF10B981),
                                fontSize = 12.sp
                            )
                            AppText(
                                text = "Thuộc tính gốc từ Thân Phận Luân Hồi và tất cả điểm tích lũy từ Kỳ Ngộ Đạo Vận được giữ nguyên vẹn!",
                                color = Color(0xFFA7F3D0),
                                fontSize = 10.sp
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = canAfford,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF38BDF8),
                    contentColor = Color(0xFF0F172A),
                    disabledContainerColor = Color(0xFF334155),
                    disabledContentColor = Color(0xFF64748B)
                )
            ) {
                AppText("Xác Nhận Tẩy Tủy", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = if (canAfford) Color(0xFF0F172A) else Color(0xFF64748B))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                AppText("Hủy Bỏ", fontSize = 13.sp, color = Color(0xFF94A3B8))
            }
        }
    )
}
