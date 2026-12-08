package io.legado.app.ui.game.dialog

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Storefront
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
fun CharmAppraisalDialog(
    character: CharacterUi,
    onDismiss: () -> Unit,
) {
    val charmScore = character.charm
    val (charmTier, charmColor, charmDesc) = when {
        charmScore >= 700 -> Triple("Tiên Tư (Khuynh Quốc Khuynh Thành)", Color(0xFFFFD700), "Khí chất xuất trần như trích tiên hạ phàm, dung mạo tuyệt mỹ khiến nhật nguyệt ảm đạm.")
        charmScore >= 550 -> Triple("Xuất Chúng (Anh Khí Bức Người)", Color(0xFF38BDF8), "Dáng vẻ phiêu dật, phong thái hiên ngang khiến người khác vừa gặp đã sinh lòng kính phục.")
        charmScore >= 400 -> Triple("Thanh Tú (Khí Độ Ôn Hòa)", Color(0xFF10B981), "Tướng mạo đoan chính hài hòa, ánh mắt thâm thúy tạo cảm giác gần gũi tin cậy.")
        else -> Triple("Bình Phàm (Phàm Trần Tướng Mạo)", Color(0xFF94A3B8), "Dung mạo tầm thường không lộ sơn thủy, khó để lại ấn tượng sâu đậm trong mắt người đời.")
    }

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
                        .background(charmColor.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = charmColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
                AppText(
                    text = "Khí Chất Giám Định (Mị Lực)",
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
                // Thẻ điểm số mị lực
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF1E293B),
                    border = BorderStroke(1.dp, charmColor.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        AppText(
                            text = "$charmScore / 900",
                            style = LegadoTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = charmColor
                        )
                        AppText(
                            text = charmTier,
                            style = LegadoTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        AppText(
                            text = charmDesc,
                            style = LegadoTheme.typography.bodySmall,
                            color = Color(0xFF94A3B8),
                            fontSize = 11.sp
                        )
                    }
                }

                // Chi tiết hiệu ứng tương tác xã hội
                AppText(
                    text = "🌟 Hiệu Ứng Giao Thiệp Tu Chân Giới:",
                    style = LegadoTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFFFD700),
                    fontSize = 12.sp
                )

                SocialEffectRow(
                    icon = Icons.Default.Favorite,
                    iconColor = Color(0xFFE11D48),
                    title = "Hảo Cảm Ban Đầu",
                    desc = if (charmScore >= 600) "+50 Hảo Cảm với NPC khi lần đầu diện kiến" else "+20 Hảo Cảm cơ bản"
                )

                SocialEffectRow(
                    icon = Icons.Default.Storefront,
                    iconColor = Color(0xFFF59E0B),
                    title = "Ưu Đãi Phường Thị",
                    desc = if (charmScore >= 600) "Giảm 15% giá mua đan dược và bí tịch tại phường thị" else "Mua bán theo giá niêm yết"
                )

                SocialEffectRow(
                    icon = Icons.Default.Forum,
                    iconColor = Color(0xFF38BDF8),
                    title = "Đàm Đạo & Hóa Giải Ân Thù",
                    desc = if (charmScore >= 600) "+35% tỷ lệ thành công khi đàm đạo luận kiếm, hóa giải cừu hận" else "+10% tỷ lệ đàm đạo thành công"
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = charmColor,
                    contentColor = Color(0xFF0F172A)
                )
            ) {
                AppText("Đã Rõ", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF0F172A))
            }
        }
    )
}

@Composable
private fun SocialEffectRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconColor: Color,
    title: String,
    desc: String,
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = Color(0xFF162238),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(iconColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(16.dp))
            }
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                AppText(text = title, fontWeight = FontWeight.SemiBold, color = Color(0xFFF8FAFC), fontSize = 11.sp)
                AppText(text = desc, color = Color(0xFF94A3B8), fontSize = 10.sp)
            }
        }
    }
}
