package io.legado.app.ui.game.dialog

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.legado.app.ui.game.FacilityInstanceUi
import io.legado.app.ui.game.SectRank
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.widget.components.card.NormalCard
import io.legado.app.ui.widget.components.text.AppText

@Composable
fun SectHallModalDialog(
    facility: FacilityInstanceUi,
    sectName: String,
    sectRank: SectRank,
    sectContribution: Int,
    canClaimStipend: Boolean,
    onClaimStipend: () -> Unit,
    onPromoteRank: () -> Unit,
    onMeditateInArray: () -> Unit,
    onDismiss: () -> Unit
) {
    val nextRank = when (sectRank) {
        SectRank.DISCIPLE_HANDYMAN -> SectRank.DISCIPLE_OUTER
        SectRank.DISCIPLE_OUTER -> SectRank.DISCIPLE_INNER
        SectRank.DISCIPLE_INNER -> SectRank.DISCIPLE_CORE
        SectRank.DISCIPLE_CORE -> SectRank.ELDER
        SectRank.ELDER -> SectRank.SECT_MASTER
        SectRank.SECT_MASTER -> null
    }

    val requiredContributionForNext = when (nextRank) {
        SectRank.DISCIPLE_HANDYMAN -> 0
        SectRank.DISCIPLE_OUTER -> 100
        SectRank.DISCIPLE_INNER -> 300
        SectRank.DISCIPLE_CORE -> 800
        SectRank.ELDER -> 2000
        SectRank.SECT_MASTER -> 5000
        null -> 0
    }

    val canPromote = nextRank != null && sectContribution >= requiredContributionForNext

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(imageVector = Icons.Default.AccountBalance, contentDescription = null, tint = Color(0xFFFFD700), modifier = Modifier.size(24.dp))
                    Column {
                        AppText(facility.name, style = LegadoTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color(0xFFFFD700))
                        AppText("$sectName • Sơn Môn Chấn Phái", style = LegadoTheme.typography.bodySmall, color = Color(0xFF94A3B8), fontSize = 11.sp)
                    }
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Đóng", tint = Color(0xFF94A3B8))
                }
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Thẻ thông tin chức vị
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF162238),
                    border = BorderStroke(1.dp, Color(0xFFFFD700).copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp).fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(imageVector = Icons.Default.MilitaryTech, contentDescription = null, tint = Color(0xFFFFD700), modifier = Modifier.size(18.dp))
                                AppText(sectRank.title, fontWeight = FontWeight.Bold, color = Color.White, fontSize = 14.sp)
                            }
                            AppText("Cống hiến môn phái: $sectContribution điểm", fontSize = 11.sp, color = Color(0xFF38BDF8))
                        }
                        Surface(shape = RoundedCornerShape(6.dp), color = Color(0xFFFFD700).copy(alpha = 0.15f)) {
                            AppText("Bậc ${sectRank.level}/6", color = Color(0xFFFFD700), fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                        }
                    }
                }

                // Mục 1: Lĩnh bổng lộc hàng tháng
                NormalCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 8.dp) {
                    Row(
                        modifier = Modifier.background(Color(0xFF1E293B)).padding(10.dp).fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(imageVector = Icons.Default.CardGiftcard, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(14.dp))
                                AppText("Bổng Lộc Hàng Tháng", fontWeight = FontWeight.Bold, color = Color(0xFFF8FAFC), fontSize = 12.sp)
                            }
                            AppText("Bao gồm: +${sectRank.monthlyStipendStones} Linh Thạch, +${sectRank.monthlyStipendContribution} Cống Hiến", fontSize = 10.sp, color = Color(0xFFCBD5E1))
                        }
                        Button(
                            onClick = onClaimStipend,
                            enabled = canClaimStipend,
                            shape = RoundedCornerShape(6.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF38BDF8), contentColor = Color(0xFF0F172A)),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier.height(32.dp)
                        ) {
                            AppText(if (canClaimStipend) "Lĩnh Bổng Lộc" else "Đã Nhận", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                    }
                }

                // Mục 2: Khảo thí thăng cấp
                if (nextRank != null) {
                    NormalCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 8.dp) {
                        Row(
                            modifier = Modifier.background(Color(0xFF1E293B)).padding(10.dp).fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                AppText("Khảo Thí Thăng: ${nextRank.title}", fontWeight = FontWeight.Bold, color = Color(0xFFFFD700), fontSize = 12.sp)
                                AppText("Yêu cầu: $sectContribution/$requiredContributionForNext Điểm Cống Hiến", fontSize = 10.sp, color = if (canPromote) Color(0xFF10B981) else Color(0xFF94A3B8))
                            }
                            Button(
                                onClick = onPromoteRank,
                                enabled = canPromote,
                                shape = RoundedCornerShape(6.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFD700), contentColor = Color(0xFF0F172A)),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier.height(32.dp)
                            ) {
                                AppText("Thăng Chức", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            }
                        }
                    }
                }

                // Mục 3: Tụ Linh Trận
                Button(
                    onClick = onMeditateInArray,
                    modifier = Modifier.fillMaxWidth().height(38.dp),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981), contentColor = Color(0xFF0F172A))
                ) {
                    Icon(imageVector = Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    AppText("Bế Quan Tụ Linh Trận (-15 Cống Hiến, +500 Tu Vi)", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }
            }
        },
        confirmButton = {},
        dismissButton = {},
        containerColor = Color(0xFF0F172A),
        shape = RoundedCornerShape(16.dp)
    )
}
