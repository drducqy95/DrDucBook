package io.legado.app.ui.game.sheet

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.legado.app.domain.game.east.model.DaoFruit
import io.legado.app.domain.game.east.model.LifeChronicle
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.widget.components.text.AppText
import kotlinx.collections.immutable.ImmutableList

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SamsaraTempleBottomSheet(
    chronicle: LifeChronicle,
    availableDaoFruits: ImmutableList<DaoFruit>,
    selectedFruitIds: ImmutableList<String>,
    totalKarmaPoints: Int,
    onToggleFruit: (String) -> Unit,
    onExecuteReincarnation: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = { /* Không cho dismiss tự ý khi chưa chuyển sinh */ },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color(0xFF0F172A),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .padding(horizontal = 20.dp, vertical = 10.dp)
        ) {
            // Header: Bát Quái Luân Hồi
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(listOf(Color(0xFF8B5CF6), Color(0xFFF59E0B)))
                            ),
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
                            text = "Luân Hồi Điện",
                            style = LegadoTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFF8FAFC)
                        )
                        AppText(
                            text = "Chân Linh Bất Diệt • Cửu Chuyển Hóa Sinh",
                            style = LegadoTheme.typography.bodySmall,
                            color = Color(0xFF94A3B8)
                        )
                    }
                }

                // Huy hiệu Điểm Luân Hồi (Karma Points)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF312E81).copy(alpha = 0.8f),
                    border = ButtonDefaults.outlinedButtonBorder.copy(
                        brush = Brush.horizontalGradient(listOf(Color(0xFF8B5CF6), Color(0xFFF59E0B)))
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Star, contentDescription = null, tint = Color(0xFFF59E0B), modifier = Modifier.size(16.dp))
                        AppText(
                            text = "$totalKarmaPoints Điểm",
                            style = LegadoTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFCD34D)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. Cáo phó kiếp này & Kiếp Thư Vắn Tắt
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF1E293B)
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
                                AppText(
                                    text = "📜 Kiếp Thư: [${chronicle.characterName}]",
                                    style = LegadoTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF38BDF8)
                                )
                                AppText(
                                    text = "Hưởng thọ: ${chronicle.ageLivedYears} tuổi",
                                    style = LegadoTheme.typography.labelMedium,
                                    color = Color(0xFFF59E0B)
                                )
                            }

                            Divider(color = Color(0xFF334155))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                AppText("Cõi chuyển sinh:", style = LegadoTheme.typography.bodySmall, color = Color(0xFF94A3B8))
                                AppText(chronicle.realmOfSamsara.displayName, style = LegadoTheme.typography.bodySmall, color = Color(0xFFF1F5F9))
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                AppText("Cảnh giới đỉnh cao:", style = LegadoTheme.typography.bodySmall, color = Color(0xFF94A3B8))
                                AppText(chronicle.highestRealmName, style = LegadoTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = Color(0xFFFFD700))
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                AppText("Chiến lực cực hạn:", style = LegadoTheme.typography.bodySmall, color = Color(0xFF94A3B8))
                                AppText("${chronicle.peakCombatPower}", style = LegadoTheme.typography.bodySmall, color = Color(0xFFF1F5F9))
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                AppText("Nguyên nhân tạ thế:", style = LegadoTheme.typography.bodySmall, color = Color(0xFF94A3B8))
                                AppText(chronicle.deathCause, style = LegadoTheme.typography.bodySmall, color = Color(0xFFEF4444))
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                AppText("Định mệnh kiếp sau:", style = LegadoTheme.typography.bodySmall, color = Color(0xFF94A3B8))
                                AppText(chronicle.nextDestinedRealm.displayName, style = LegadoTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = Color(0xFF10B981))
                            }
                        }
                    }
                }

                // 2. Kỷ Lục Thành Tựu Kiếp Này
                if (chronicle.achievements.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            AppText(
                                text = "🏆 Huân Chương Thành Tựu Mở Khóa (+${chronicle.achievements.sumOf { it.karmaReward }} Điểm)",
                                style = LegadoTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFFCD34D)
                            )

                            chronicle.achievements.forEach { ach ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xFF1E293B).copy(alpha = 0.6f),
                                    border = BorderStroke(1.dp, Color(0xFF475569))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        AppText(text = ach.iconEmoji, style = LegadoTheme.typography.titleMedium)
                                        Column(modifier = Modifier.weight(1f)) {
                                            AppText(text = ach.title, style = LegadoTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = Color(0xFFF8FAFC))
                                            AppText(text = ach.description, style = LegadoTheme.typography.bodySmall, color = Color(0xFF94A3B8))
                                        }
                                        AppText(text = "+${ach.karmaReward}", style = LegadoTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = Color(0xFFF59E0B))
                                    }
                                }
                            }
                        }
                    }
                }

                // 3. Đạo Quả Các (Cửa Hàng Thiên Phú Kiếp Sau)
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppText(
                            text = "🔮 Đạo Quả Các: Chọn Thiên Phú Kiếp Sau",
                            style = LegadoTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFA78BFA)
                        )
                        AppText(
                            text = "Dùng điểm Luân Hồi tích lũy để thỉnh Đạo Quả bẩm sinh mang sang kiếp tới:",
                            style = LegadoTheme.typography.bodySmall,
                            color = Color(0xFF94A3B8)
                        )
                    }
                }

                items(availableDaoFruits) { fruit ->
                    val isSelected = selectedFruitIds.contains(fruit.id)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) Color(0xFF2E1065) else Color(0xFF1E293B),
                        border = BorderStroke(
                            1.5.dp,
                            if (isSelected) Color(0xFFA855F7) else Color(0xFF334155)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleFruit(fruit.id) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AppText(text = fruit.iconEmoji, style = LegadoTheme.typography.titleLarge)
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    AppText(text = fruit.name, style = LegadoTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color.White)
                                    Surface(shape = RoundedCornerShape(6.dp), color = Color(0xFF4338CA)) {
                                        AppText(text = "${fruit.costPoints} Điểm", style = LegadoTheme.typography.labelSmall, color = Color(0xFFFCD34D), modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                    }
                                }
                                AppText(text = fruit.bonusSummary, style = LegadoTheme.typography.bodySmall, color = Color(0xFF34D399), fontWeight = FontWeight.SemiBold)
                                AppText(text = fruit.description, style = LegadoTheme.typography.labelSmall, color = Color(0xFF94A3B8))
                            }

                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(if (isSelected) Color(0xFFA855F7) else Color(0xFF334155)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSelected) {
                                    Icon(imageVector = Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Nút bấm lớn Chuyển Sinh Tự Động
            Button(
                onClick = onExecuteReincarnation,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C3AED))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(imageVector = Icons.Default.Refresh, contentDescription = null, tint = Color(0xFFFDE047))
                    AppText(
                        text = "Nhập Luân Hồi • Tự Động Chuyển Sinh",
                        style = LegadoTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}
