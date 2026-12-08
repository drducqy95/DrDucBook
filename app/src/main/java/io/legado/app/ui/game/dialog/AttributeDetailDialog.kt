package io.legado.app.ui.game.dialog

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.MenuBook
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
fun AttributeDetailDialog(
    character: CharacterUi,
    onDismiss: () -> Unit,
) {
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
                        imageVector = Icons.Default.MenuBook,
                        contentDescription = null,
                        tint = Color(0xFF38BDF8),
                        modifier = Modifier.size(20.dp)
                    )
                }
                AppText(
                    text = "Đạo Cảnh Tra Cứu (Nguồn Gốc Sức Mạnh)",
                    style = LegadoTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFFAF0CA)
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 400.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AppText(
                    text = "Phân rã toàn bộ chỉ số thực chiến dựa trên Thân Phận Luân Hồi, Kỳ Ngộ Đạo Vận và Điểm Tiềm Năng:",
                    style = LegadoTheme.typography.bodySmall,
                    color = Color(0xFF94A3B8)
                )

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    item {
                        StatBreakdownCard(
                            label = "Ngộ Tính Tiên Căn",
                            total = "${character.comprehension}",
                            base = "Gốc thân phận: ${character.baseComprehension}",
                            encounter = "🌟 Kỳ ngộ / Dị quả: +${character.encounterComprehensionBonus}",
                            allocated = "➕ Tiềm năng: +${character.allocatedComprehensionPoints}",
                            color = Color(0xFFFFD700)
                        )
                    }

                    item {
                        StatBreakdownCard(
                            label = "Căn Cốt Thể Tạng",
                            total = "${character.rootBone}",
                            base = "Gốc thân phận: ${character.baseRootBone}",
                            encounter = "🌟 Kỳ ngộ: +${character.encounterRootBoneBonus}",
                            allocated = "➕ Tiềm năng: +${character.allocatedRootBonePoints}",
                            color = Color(0xFFA855F7)
                        )
                    }

                    item {
                        StatBreakdownCard(
                            label = "Khí Vận Phúc Duyên",
                            total = "${character.fortune}",
                            base = "Gốc thân phận: 15",
                            encounter = "🌟 Kỳ ngộ: +${character.encounterFortuneBonus}",
                            allocated = "➕ Tiềm năng: 0",
                            color = Color(0xFF10B981)
                        )
                    }

                    item {
                        StatBreakdownCard(
                            label = "Chiến Lực Thực Thần",
                            total = "${character.combatPower}",
                            base = "Cảnh giới: ${character.realm.realmName} (${character.powerTierLabel})",
                            encounter = "Đạo Quả Túc Mệnh: 15% kiếp trước",
                            allocated = "Kinh mạch cường hóa: +${(character.allocatedAttackPoints * 8L) + (character.allocatedDefensePoints * 6L) + (character.allocatedHpPoints * 2L)}",
                            color = Color(0xFF38BDF8)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF38BDF8),
                    contentColor = Color(0xFF0F172A)
                )
            ) {
                AppText("Đã Rõ", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF0F172A))
            }
        }
    )
}

@Composable
private fun StatBreakdownCard(
    label: String,
    total: String,
    base: String,
    encounter: String,
    allocated: String,
    color: Color,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color(0xFF162238),
        border = BorderStroke(1.dp, color.copy(alpha = 0.3f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppText(text = label, fontWeight = FontWeight.Bold, color = Color.White, fontSize = 12.sp)
                AppText(text = total, fontWeight = FontWeight.Bold, color = color, fontSize = 13.sp)
            }
            AppText(text = base, color = Color(0xFF94A3B8), fontSize = 10.sp)
            AppText(text = encounter, color = Color(0xFF38BDF8), fontSize = 10.sp)
            AppText(text = allocated, color = Color(0xFFFFD700), fontSize = 10.sp)
        }
    }
}
