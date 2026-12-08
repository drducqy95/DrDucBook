package io.legado.app.ui.game.dialog

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.LocalBar
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.legado.app.ui.game.FacilityInstanceUi
import io.legado.app.ui.game.WineBuffUi
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.widget.components.card.NormalCard
import io.legado.app.ui.widget.components.text.AppText
import kotlinx.collections.immutable.ImmutableList

@Composable
fun TavernModalDialog(
    facility: FacilityInstanceUi,
    availableWines: ImmutableList<WineBuffUi>,
    rumors: ImmutableList<String>,
    currentBuffs: ImmutableList<WineBuffUi>,
    playerSpiritStones: Long,
    onDrinkWine: (WineBuffUi) -> Unit,
    onHearRumor: () -> Unit,
    onDismiss: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(imageVector = Icons.Default.LocalBar, contentDescription = null, tint = Color(0xFFF59E0B), modifier = Modifier.size(24.dp))
                    Column {
                        AppText(facility.name, style = LegadoTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color(0xFFF59E0B))
                        AppText("Tửu Quán Bát Hoang • Rượu Say Quên Thế Sự", style = LegadoTheme.typography.bodySmall, color = Color(0xFF94A3B8), fontSize = 11.sp)
                    }
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Đóng", tint = Color(0xFF94A3B8))
                }
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Tab chuyển đổi
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = Color(0xFF1E293B),
                    contentColor = Color(0xFFF59E0B)
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { AppText("Thưởng Rượu Tiên", color = if (selectedTab == 0) Color(0xFFF59E0B) else Color(0xFF94A3B8), fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { AppText("Đả Thính Tin Tức", color = if (selectedTab == 1) Color(0xFFF59E0B) else Color(0xFF94A3B8), fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                    )
                }

                if (selectedTab == 0) {
                    // Danh sách rượu
                    AppText("Rượu Ngon Bát Hoang (Uống nhận Buff duy trì theo tháng):", style = LegadoTheme.typography.labelSmall, color = Color(0xFFFFD700), fontWeight = FontWeight.Bold)

                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 280.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(availableWines) { wine ->
                            val isBuffActive = currentBuffs.any { it.id == wine.id }
                            NormalCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 10.dp) {
                                Row(
                                    modifier = Modifier.background(Color(0xFF162238)).padding(10.dp).fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            AppText(wine.name, fontWeight = FontWeight.Bold, color = Color(0xFFF8FAFC), fontSize = 13.sp)
                                            if (isBuffActive) {
                                                Surface(shape = RoundedCornerShape(4.dp), color = Color(0xFF10B981).copy(alpha = 0.2f)) {
                                                    AppText("Đang Có Hiệu Lực", color = Color(0xFF34D399), fontSize = 9.sp, modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp))
                                                }
                                            }
                                        }
                                        AppText(wine.description, style = LegadoTheme.typography.bodySmall, color = Color(0xFFCBD5E1), fontSize = 11.sp)
                                        Row(modifier = Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Icon(imageVector = Icons.Default.Diamond, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(11.dp))
                                            AppText("${wine.costSpiritStones} Linh Thạch", fontSize = 10.sp, color = Color(0xFF38BDF8))
                                            AppText("• Duy trì ${wine.remainingMonths} tháng", fontSize = 10.sp, color = Color(0xFF94A3B8))
                                        }
                                    }

                                    Button(
                                        onClick = { onDrinkWine(wine) },
                                        enabled = playerSpiritStones >= wine.costSpiritStones,
                                        modifier = Modifier.height(34.dp),
                                        shape = RoundedCornerShape(8.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF59E0B), contentColor = Color(0xFF0F172A)),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        AppText(if (isBuffActive) "Uống Thêm" else "Thưởng Thức", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Danh sách tin đồn
                    AppText("Tin Đồn Giang Hồ & Cơ Duyên Bát Hoang:", style = LegadoTheme.typography.labelSmall, color = Color(0xFFFFD700), fontWeight = FontWeight.Bold)

                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 240.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(rumors) { rumor ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFF162238),
                                border = BorderStroke(1.dp, Color(0xFF334155)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(imageVector = Icons.Default.MenuBook, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(16.dp))
                                    AppText(rumor, style = LegadoTheme.typography.bodySmall, color = Color(0xFFE2E8F0), fontSize = 11.sp)
                                }
                            }
                        }
                    }

                    Button(
                        onClick = onHearRumor,
                        modifier = Modifier.fillMaxWidth().height(36.dp),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF334155), contentColor = Color(0xFFF8FAFC))
                    ) {
                        Icon(imageVector = Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        AppText("Hỏi Thăm Tiểu Nhị (-5 Khí Lực)", fontSize = 11.sp, fontWeight = FontWeight.Bold)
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
