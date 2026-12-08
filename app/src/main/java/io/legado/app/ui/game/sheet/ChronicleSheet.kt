package io.legado.app.ui.game.sheet

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Update
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.widget.components.card.NormalCard
import io.legado.app.ui.widget.components.text.AppText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChronicleSheet(
    journeyLogs: List<String>,
    gameYear: Int,
    gameMonth: Int,
    onPassMonth: () -> Unit,
    onDismiss: () -> Unit,
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabTitles = remember { listOf("Nhật Ký Tu Tiên", "Bát Hoang Nguyệt Báo") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color(0xFF0F172A),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            // Header Bar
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
                        imageVector = Icons.Default.MenuBook,
                        contentDescription = null,
                        tint = Color(0xFFFFD700),
                        modifier = Modifier.size(24.dp)
                    )
                    AppText(
                        text = "Biên Niên Sử Bát Hoang",
                        style = LegadoTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFAF0CA)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF1E293B)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(imageVector = Icons.Default.DateRange, contentDescription = null, tint = Color(0xFFFFD700), modifier = Modifier.size(14.dp))
                        AppText(
                            text = "Năm $gameYear • Tháng $gameMonth",
                            style = LegadoTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFFD700)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Secondary Tab Row
            SecondaryTabRow(
                selectedTabIndex = selectedTab,
                containerColor = Color(0xFF1E293B),
                contentColor = Color(0xFFFFD700),
                modifier = Modifier.clip(RoundedCornerShape(12.dp))
            ) {
                tabTitles.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = {
                            AppText(
                                text = title,
                                fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal,
                                color = if (selectedTab == index) Color(0xFFFFD700) else Color(0xFF94A3B8),
                                fontSize = 13.sp
                            )
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            when (selectedTab) {
                0 -> JourneyLogsTab(journeyLogs = journeyLogs, onPassMonth = onPassMonth)
                1 -> WorldNewsTab(gameYear = gameYear, gameMonth = gameMonth, onPassMonth = onPassMonth)
            }
        }
    }
}

@Composable
private fun JourneyLogsTab(
    journeyLogs: List<String>,
    onPassMonth: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (journeyLogs.isEmpty()) {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        AppText("Chưa có ghi chép hành trình nào.", color = Color(0xFF94A3B8))
                    }
                }
            } else {
                items(journeyLogs) { log ->
                    NormalCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 10.dp
                    ) {
                        Box(
                            modifier = Modifier
                                .background(Color(0xFF131D31))
                                .padding(12.dp)
                        ) {
                            val logColor = when {
                                log.contains("【Thắng Lợi】") || log.contains("thành công") || log.contains("【Khai Mở Linh Trí】") -> Color(0xFF4ADE80)
                                log.contains("【Đại Hạn】") || log.contains("thất bại") || log.contains("【Bại Trận】") || log.contains("【HÓA ĐẠO QUY TIÊN】") -> Color(0xFFEF4444)
                                log.contains("Chân Linh") || log.contains("【Cơ Duyên Giác Ngộ】") || log.contains("Thời Gian") -> Color(0xFFFFD700)
                                else -> Color(0xFFCBD5E1)
                            }
                            AppText(
                                text = log,
                                style = LegadoTheme.typography.bodySmall,
                                color = logColor,
                                lineHeight = 18.sp
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Button(
            onClick = onPassMonth,
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF38BDF8), contentColor = Color(0xFF0F172A))
        ) {
            Icon(imageVector = Icons.Default.Update, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            AppText("Qua Tháng (Tịnh Tiến 1 Tháng)", fontWeight = FontWeight.Bold, fontSize = 14.sp)
        }
    }
}

@Composable
private fun WorldNewsTab(
    gameYear: Int,
    gameMonth: Int,
    onPassMonth: () -> Unit,
) {
    val worldEvents = remember(gameYear, gameMonth) {
        listOf(
            "Năm $gameYear, Tháng $gameMonth: Đông Vực linh mạch phong vân hội tụ, các đại tông môn bắt đầu chiêu nạp đệ tử mới.",
            "Năm $gameYear, Tháng ${(gameMonth - 1).coerceAtLeast(1)}: Chưởng môn Thanh Vân Kiếm Tông đột phá Nguyên Anh sơ kỳ, kiếm khí ngút trời ngàn dặm.",
            "Năm $gameYear, Tháng ${(gameMonth - 2).coerceAtLeast(1)}: Đông Hải xuất hiện tiên phủ di tích thượng cổ, vô số tu sĩ kết bè vượt biển tranh đoạt.",
            "Năm ${(gameYear - 1).coerceAtLeast(1)}, Tháng 12: Đại hoang thú triều dâng cao, Ma Diễm Cốc phong ấn có dấu hiệu nứt vỡ.",
            "Năm ${(gameYear - 1).coerceAtLeast(1)}, Tháng 9: Thương hội Thiên Đạo Lâu tổ chức đại hội đấu giá trăm năm một lần tại Trung Châu.",
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(worldEvents) { event ->
                NormalCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 10.dp
                ) {
                    Row(
                        modifier = Modifier
                            .background(Color(0xFF131D31))
                            .padding(12.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Public, contentDescription = null, tint = Color(0xFFFFD700), modifier = Modifier.size(18.dp))
                        AppText(
                            text = event,
                            style = LegadoTheme.typography.bodySmall,
                            color = Color(0xFFCBD5E1),
                            lineHeight = 18.sp
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Button(
            onClick = onPassMonth,
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF38BDF8), contentColor = Color(0xFF0F172A))
        ) {
            Icon(imageVector = Icons.Default.Update, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            AppText("Qua Tháng (Tịnh Tiến 1 Tháng)", fontWeight = FontWeight.Bold, fontSize = 14.sp)
        }
    }
}
