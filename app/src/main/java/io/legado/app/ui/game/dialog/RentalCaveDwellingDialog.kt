package io.legado.app.ui.game.dialog

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Grass
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.legado.app.ui.game.CaveDwellingTier
import io.legado.app.ui.game.FacilityInstanceUi
import io.legado.app.ui.game.RentedCaveUi
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.widget.components.card.NormalCard
import io.legado.app.ui.widget.components.text.AppText

@Composable
fun RentalCaveDwellingDialog(
    facility: FacilityInstanceUi,
    rentedCave: RentedCaveUi?,
    playerSpiritStones: Long = 0L,
    onRentCave: (tier: CaveDwellingTier, months: Int) -> Unit,
    onMeditate: (months: Int) -> Unit,
    onHarvestHerbs: () -> Unit,
    onDismiss: () -> Unit
) {
    var selectedRentMonths by remember { mutableIntStateOf(3) }
    var selectedMeditateMonths by remember { mutableIntStateOf(1) }

    val isAlreadyRented = rentedCave != null && rentedCave.isRented && rentedCave.remainingMonths > 0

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
                        imageVector = Icons.Default.Home,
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
                            "Khu Động Phủ Biệt Lập Cho Thuê • Tụ Linh Trận • Dược Điền",
                            style = LegadoTheme.typography.bodySmall,
                            color = Color(0xFF6EE7B7),
                            fontSize = 11.sp
                        )
                    }
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Đóng", tint = Color(0xFF94A3B8))
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header tài sản
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFF06281E),
                    modifier = Modifier.fillMaxWidth().border(1.dp, Color(0xFF047857), RoundedCornerShape(8.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AppText("Linh Thạch Trong Túi:", color = Color(0xFFA7F3D0), fontSize = 11.sp)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Default.Diamond, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(14.dp))
                            AppText("$playerSpiritStones", color = Color(0xFF38BDF8), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }

                if (isAlreadyRented) {
                    // TRƯỜNG HỢP 1: ĐANG THUÊ ĐỘNG PHỦ
                    val cave = rentedCave ?: return@AlertDialog
                    NormalCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 12.dp) {
                        Column(
                            modifier = Modifier
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0xFF0B3A2C), Color(0xFF051E17))
                                    )
                                )
                                .border(1.dp, Color(0xFF10B981), RoundedCornerShape(12.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AppText("Đang Thuê: ${cave.tier.title}", fontWeight = FontWeight.Bold, color = Color(0xFF6EE7B7), fontSize = 14.sp)
                                Surface(shape = RoundedCornerShape(4.dp), color = Color(0xFF064E3B)) {
                                    AppText(
                                        "Còn ${cave.remainingMonths} tháng",
                                        color = Color(0xFFFFD700),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            AppText("• Tụ Linh Hiệu Quả: x${cave.tier.expMultiplier} Tu Vi", color = Color(0xFFCBD5E1), fontSize = 11.sp)
                            AppText("• Linh Điền: ${cave.tier.herbPlotsCount} Luống Thảo Dược", color = Color(0xFFCBD5E1), fontSize = 11.sp)

                            Divider(color = Color(0xFF047857).copy(alpha = 0.5f))

                            // Khu Vực Bế Quan Tu Luyện
                            AppText("Bế Quan Tu Luyện:", color = Color(0xFFFFD700), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(1, 3, 6).forEach { m ->
                                    val isSelected = selectedMeditateMonths == m
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (isSelected) Color(0xFF10B981) else Color(0xFF1E293B),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { selectedMeditateMonths = m }
                                            .border(1.dp, if (isSelected) Color(0xFF34D399) else Color(0xFF334155), RoundedCornerShape(6.dp))
                                    ) {
                                        Box(modifier = Modifier.padding(vertical = 6.dp), contentAlignment = Alignment.Center) {
                                            AppText("$m Tháng", color = if (isSelected) Color.Black else Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }

                            // Phần thưởng ẩn trước khi bế quan
                            Surface(shape = RoundedCornerShape(6.dp), color = Color(0xFF042018), modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AppText("Tu Vi Thu Được:", color = Color(0xFFFFD700), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    AppText("??? (Gấp bội theo linh khí)", color = Color(0xFF94A3B8), fontSize = 10.sp)
                                }
                            }

                            Button(
                                onClick = { onMeditate(selectedMeditateMonths) },
                                modifier = Modifier.fillMaxWidth().height(36.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Default.SelfImprovement, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                                    AppText("Bế Quan $selectedMeditateMonths Tháng", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 12.sp)
                                }
                            }

                            // Khu Vực Thu Hoạch Linh Dược
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AppText("Linh Dược Đã Chín: ${cave.plantedHerbsCount} Khóm", color = Color(0xFFA7F3D0), fontSize = 11.sp)
                                Button(
                                    onClick = onHarvestHerbs,
                                    enabled = cave.plantedHerbsCount > 0,
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0D9488)),
                                    shape = RoundedCornerShape(6.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Icon(Icons.Default.Grass, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                                        AppText("Thu Hoạch", fontSize = 11.sp, color = Color.White)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // TRƯỜNG HỢP 2: CHƯA THUÊ -> DANH SÁCH ĐỘNG PHỦ CHO THUÊ
                    AppText("Chọn Thời Hạn Thuê:", color = Color(0xFFFFD700), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(1, 3, 6, 12).forEach { m ->
                            val isSelected = selectedRentMonths == m
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (isSelected) Color(0xFF10B981) else Color(0xFF1E293B),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { selectedRentMonths = m }
                                    .border(1.dp, if (isSelected) Color(0xFF34D399) else Color(0xFF334155), RoundedCornerShape(6.dp))
                            ) {
                                Box(modifier = Modifier.padding(vertical = 6.dp), contentAlignment = Alignment.Center) {
                                    AppText("$m Tháng", color = if (isSelected) Color.Black else Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 330.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(CaveDwellingTier.values().toList()) { tier ->
                            val totalCost = tier.monthlyPrice * selectedRentMonths

                            NormalCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 10.dp) {
                                Column(
                                    modifier = Modifier
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(Color(0xFF0F2E22), Color(0xFF071912))
                                            )
                                        )
                                        .border(1.dp, Color(0xFF059669).copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        AppText(tier.title, fontWeight = FontWeight.Bold, color = Color(0xFFA7F3D0), fontSize = 13.sp)
                                        // GIÁ NIÊM YẾT RÕ RÀNG NGAY TỪ ĐẦU
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Icon(Icons.Default.Diamond, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(13.dp))
                                            AppText("$totalCost Đ", color = Color(0xFF38BDF8), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                            AppText("(${tier.monthlyPrice} Đ/tháng)", color = Color(0xFF94A3B8), fontSize = 10.sp)
                                        }
                                    }

                                    AppText(
                                        "Tụ Linh Trận: x${tier.expMultiplier} Tu Vi • Dược Điền: ${tier.herbPlotsCount} Luống",
                                        color = Color(0xFFCBD5E1),
                                        fontSize = 11.sp
                                    )

                                    Button(
                                        onClick = { onRentCave(tier, selectedRentMonths) },
                                        modifier = Modifier.fillMaxWidth().height(34.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        AppText("Thuê $selectedRentMonths Tháng ($totalCost Linh Thạch)", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                AppText("Rời Động Phủ", color = Color(0xFF94A3B8))
            }
        },
        containerColor = Color(0xFF041710)
    )
}
