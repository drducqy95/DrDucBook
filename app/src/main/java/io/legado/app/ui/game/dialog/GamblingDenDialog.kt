package io.legado.app.ui.game.dialog

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Hardware
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.legado.app.ui.game.DiceBetType
import io.legado.app.ui.game.FacilityInstanceUi
import io.legado.app.ui.game.StoneOreGrade
import io.legado.app.ui.game.StoneOreUi
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.widget.components.card.NormalCard
import io.legado.app.ui.widget.components.text.AppText
import kotlinx.collections.immutable.ImmutableList

@Composable
fun GamblingDenDialog(
    facility: FacilityInstanceUi,
    ores: ImmutableList<StoneOreUi>,
    playerSpiritStones: Long = 0L,
    onPlayDice: (betType: DiceBetType, wager: Long) -> Unit,
    onCutStone: (oreId: String) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0: Đạo Lục Cửu, 1: Đổ Thạch Giám Bảo
    var selectedDiceWager by remember { mutableLongStateOf(200L) }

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
                        imageVector = Icons.Default.Casino,
                        contentDescription = null,
                        tint = Color(0xFFF59E0B),
                        modifier = Modifier.size(24.dp)
                    )
                    Column {
                        AppText(
                            facility.name,
                            style = LegadoTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFF59E0B)
                        )
                        AppText(
                            "Đạo Lục Cửu Xí Ngầu • Đổ Thạch Giám Bảo • Nhất Đao Khởi Gia",
                            style = LegadoTheme.typography.bodySmall,
                            color = Color(0xFFFCD34D),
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
                    color = Color(0xFF1E160A),
                    modifier = Modifier.fillMaxWidth().border(1.dp, Color(0xFF78350F), RoundedCornerShape(8.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AppText("Linh Thạch Trong Túi:", color = Color(0xFFFDE68A), fontSize = 11.sp)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Default.Diamond, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(14.dp))
                            AppText("$playerSpiritStones", color = Color(0xFF38BDF8), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }

                // Tab Selector
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { selectedTab = 0 },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (selectedTab == 0) Color(0xFFB45309) else Color(0xFF292524)
                        ),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        AppText(
                            "Đạo Lục Cửu",
                            color = if (selectedTab == 0) Color.White else Color(0xFF94A3B8),
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                    Button(
                        onClick = { selectedTab = 1 },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (selectedTab == 1) Color(0xFFB45309) else Color(0xFF292524)
                        ),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        AppText(
                            "Đổ Thạch Giám Bảo",
                            color = if (selectedTab == 1) Color.White else Color(0xFF94A3B8),
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }

                if (selectedTab == 0) {
                    // TAB 0: ĐẠO LỤC CỬU XÍ NGẦU
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AppText(
                            "Quy tắc: 3 viên xí ngầu 6 mặt (Tổng 3-18 điểm).\nTiểu: 4-10 (x2.0) | Đại: 11-17 (x2.0) | Tam Hoa Tụ Đỉnh: 3 viên giống nhau (x30).",
                            color = Color(0xFFCBD5E1),
                            fontSize = 11.sp,
                            lineHeight = 15.sp
                        )

                        // Mức cược selector
                        AppText("Chọn mức linh thạch đặt cược:", color = Color(0xFFFFD700), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(100L, 200L, 500L, 1000L, 2000L).forEach { amount ->
                                val isSelected = selectedDiceWager == amount
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (isSelected) Color(0xFFF59E0B) else Color(0xFF1E293B),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { selectedDiceWager = amount }
                                        .border(1.dp, if (isSelected) Color(0xFFFFD700) else Color(0xFF334155), RoundedCornerShape(6.dp))
                                ) {
                                    Box(modifier = Modifier.padding(vertical = 6.dp), contentAlignment = Alignment.Center) {
                                        AppText(
                                            "$amount",
                                            color = if (isSelected) Color.Black else Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }
                        }

                        // Cảnh báo thưởng ẩn
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0xFF1A1208),
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AppText("Kết Quả Thắng Thua:", color = Color(0xFFFFD700), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                AppText("??? (Biến số tài vận lộ sau khi lắc)", color = Color(0xFF94A3B8), fontSize = 11.sp)
                            }
                        }

                        // 3 Nút đặt cược
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onPlayDice(DiceBetType.SMALL, selectedDiceWager) },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7)),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    AppText("Cược TIỂU", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 12.sp)
                                    AppText("(4 - 10 đ)", fontSize = 10.sp, color = Color(0xFFBAE6FD))
                                }
                            }

                            Button(
                                onClick = { onPlayDice(DiceBetType.TRIPLE, selectedDiceWager) },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF9333EA)),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    AppText("BÃO TỬ", fontWeight = FontWeight.Bold, color = Color(0xFFFFD700), fontSize = 12.sp)
                                    AppText("(Ăn x30)", fontSize = 10.sp, color = Color(0xFFE9D5FF))
                                }
                            }

                            Button(
                                onClick = { onPlayDice(DiceBetType.BIG, selectedDiceWager) },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    AppText("Cược ĐẠI", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 12.sp)
                                    AppText("(11 - 17 đ)", fontSize = 10.sp, color = Color(0xFFFECACA))
                                }
                            }
                        }
                    }
                } else {
                    // TAB 1: ĐỔ THẠCH GIÁM BẢO
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(ores) { ore ->
                            val gradeColor = when (ore.grade) {
                                StoneOreGrade.COMMON_ROUGH -> Color(0xFF94A3B8)
                                StoneOreGrade.CRYSTAL_JADE -> Color(0xFF38BDF8)
                                StoneOreGrade.CELESTIAL_METEORITE -> Color(0xFFFFD700)
                            }

                            NormalCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 10.dp) {
                                Column(
                                    modifier = Modifier
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(Color(0xFF261D12), Color(0xFF140F0A))
                                            )
                                        )
                                        .border(1.dp, gradeColor.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Surface(
                                                shape = RoundedCornerShape(4.dp),
                                                color = gradeColor.copy(alpha = 0.2f),
                                                modifier = Modifier.border(1.dp, gradeColor, RoundedCornerShape(4.dp))
                                            ) {
                                                AppText(
                                                    ore.grade.title,
                                                    color = gradeColor,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                            AppText(ore.name, fontWeight = FontWeight.Bold, color = Color(0xFFFEF3C7), fontSize = 13.sp)
                                        }

                                        // GIÁ NIÊM YẾT RÕ RÀNG NGAY TỪ ĐẦU
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Icon(Icons.Default.Diamond, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(13.dp))
                                            AppText("${ore.priceSpiritStones} Đ", color = Color(0xFF38BDF8), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        }
                                    }

                                    AppText("Đặc tính: ${ore.auraHint}", color = Color(0xFFCBD5E1), fontSize = 11.sp)

                                    // PHẦN THƯỞNG ẨN TRƯỚC KHI CẮT
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = Color(0xFF0F0A06),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            AppText("Khoáng Sản Bên Trong:", color = Color(0xFFFFD700), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                            AppText(ore.rewardMysteryHint, color = Color(0xFF94A3B8), fontSize = 10.sp)
                                        }
                                    }

                                    Button(
                                        onClick = { onCutStone(ore.id) },
                                        modifier = Modifier.fillMaxWidth().height(36.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706)),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Icon(Icons.Default.Hardware, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                            AppText("Cắt Phôi Thạch (${ore.priceSpiritStones} Linh Thạch)", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 11.sp)
                                        }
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
                AppText("Rời Sòng Bạc", color = Color(0xFF94A3B8))
            }
        },
        containerColor = Color(0xFF140F08)
    )
}
