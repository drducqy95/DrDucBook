package io.legado.app.ui.game

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Public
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

@Composable
fun UniverseOverviewOverlay(
    currentNodeName: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val regions = listOf(
        Triple("Đông Vực", "Vùng đất trù phú với ngàn vạn linh sơn, nơi khởi đầu tu tiên của bạn.", true),
        Triple("Đông Hải", "Hải ngoại mênh mông ngàn đảo tiên, yêu thú hải tộc hoành hành.", false),
        Triple("Trung Châu", "Thánh địa trung tâm vạn cổ quy tụ, tông môn đế tộc cổ xưa tọa trấn.", false),
        Triple("Tây Mạc", "Hoang mạc vô tận, Phật môn linh sơn cổ tự truyền thừa ngàn đời.", false),
        Triple("Nam Cương", "Thập vạn đại sơn, chướng khí mịt mù, vu cổ thuật pháp thần bí dị thường.", false),
        Triple("Bắc Nguyên", "Băng tuyết vĩnh cửu, cực hàn chi địa, ma đạo cự phách ẩn thế tu luyện.", false),
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF070B14).copy(alpha = 0.95f))
            .padding(16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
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
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Quay lại",
                            tint = Color(0xFFFFD700)
                        )
                    }
                    Column {
                        AppText(
                            text = "Toàn Cảnh Bát Hoang (Cấp 2)",
                            style = LegadoTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFAF0CA)
                        )
                        AppText(
                            text = "Bản đồ khái quát toàn vũ trụ • Chỉ xem không di chuyển",
                            style = LegadoTheme.typography.bodySmall,
                            color = Color(0xFF94A3B8),
                            fontSize = 11.sp
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF1E293B)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(imageVector = Icons.Default.LocationOn, contentDescription = null, tint = Color(0xFF10B981), modifier = Modifier.size(14.dp))
                        AppText(
                            text = "Đông Vực",
                            style = LegadoTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF10B981)
                        )
                    }
                }
            }

            // Ghi chú quy tắc di chuyển liên vực
            NormalCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 12.dp
            ) {
                Row(
                    modifier = Modifier
                        .background(Color(0xFF1E1428))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(imageVector = Icons.Default.Info, contentDescription = null, tint = Color(0xFFFFD700), modifier = Modifier.size(20.dp))
                    AppText(
                        text = "Quy tắc: Không thể phi hành trực tiếp xuyên phân vực trên bản đồ Cấp 2. Hãy di chuyển nhân vật ở Cấp 3 đến [Điểm Chuyển Giao / Cổng Biên Giới] để vượt giới sang phân vực khác!",
                        style = LegadoTheme.typography.bodySmall,
                        color = Color(0xFFCBD5E1),
                        fontSize = 11.sp,
                        lineHeight = 16.sp
                    )
                }
            }

            // 6 Đại Phân Vực của Bát Hoang
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                regions.forEach { (name, desc, isCurrent) ->
                    NormalCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 12.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .background(if (isCurrent) Color(0xFF162238) else Color(0xFF111827))
                                .border(
                                    if (isCurrent) BorderStroke(1.dp, Color(0xFF10B981)) else BorderStroke(0.5.dp, Color(0xFF1E293B)),
                                    RoundedCornerShape(12.dp)
                                )
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    AppText(
                                        text = name,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isCurrent) Color(0xFF4ADE80) else Color(0xFFF8FAFC),
                                        fontSize = 14.sp
                                    )
                                    if (isCurrent) {
                                        Surface(shape = RoundedCornerShape(4.dp), color = Color(0xFF10B981).copy(alpha = 0.2f)) {
                                            AppText("Đang ở đây ($currentNodeName)", color = Color(0xFF10B981), fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp))
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                AppText(
                                    text = desc,
                                    style = LegadoTheme.typography.bodySmall,
                                    color = Color(0xFF94A3B8),
                                    fontSize = 11.sp
                                )
                            }

                            if (!isCurrent) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = null,
                                    tint = Color(0xFF64748B),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Nút Quay Lại
            Button(
                onClick = onClose,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFD700), contentColor = Color(0xFF0F172A))
            ) {
                AppText("Đóng Toàn Cảnh (Về Đông Vực Cấp 3)", fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }
    }
}
