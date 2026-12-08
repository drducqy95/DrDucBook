package io.legado.app.ui.game.dialog

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Hearing
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Nightlife
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.legado.app.ui.game.FacilityInstanceUi
import io.legado.app.ui.game.PleasureCompanionRank
import io.legado.app.ui.game.PleasureCompanionUi
import io.legado.app.ui.game.PleasureServiceType
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.widget.components.card.NormalCard
import io.legado.app.ui.widget.components.text.AppText
import kotlinx.collections.immutable.ImmutableList

@Composable
fun PleasurePavilionDialog(
    facility: FacilityInstanceUi,
    companions: ImmutableList<PleasureCompanionUi>,
    playerSpiritStones: Long = 0L,
    onUseService: (companionId: String, serviceType: PleasureServiceType) -> Unit,
    onDismiss: () -> Unit
) {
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
                        imageVector = Icons.Default.Nightlife,
                        contentDescription = null,
                        tint = Color(0xFFF43F5E),
                        modifier = Modifier.size(24.dp)
                    )
                    Column {
                        AppText(
                            facility.name,
                            style = LegadoTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFF43F5E)
                        )
                        AppText(
                            "Ca Vũ Tri Âm • Song Tu Tẩm Bổ • Nghe Ngóng Mật Tân",
                            style = LegadoTheme.typography.bodySmall,
                            color = Color(0xFFFDA4AF),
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
                // Banner thông tin & quy tắc
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFF2A1520),
                    modifier = Modifier.fillMaxWidth().border(1.dp, Color(0xFF881337), RoundedCornerShape(8.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AppText(
                            "Giá dịch vụ niêm yết theo danh vị mỹ nhân.\nPhần thưởng thực tế phụ thuộc Khí Vận & Tư Chất.",
                            color = Color(0xFFFECDD3),
                            fontSize = 11.sp,
                            lineHeight = 15.sp
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Default.Diamond, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(14.dp))
                            AppText("$playerSpiritStones", color = Color(0xFF38BDF8), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(companions) { companion ->
                        val rankColor = when (companion.rank) {
                            PleasureCompanionRank.ORDINARY -> Color(0xFFCBD5E1)
                            PleasureCompanionRank.TALENTED -> Color(0xFF38BDF8)
                            PleasureCompanionRank.HUA_KUI_HOA_KHOI -> Color(0xFFFFD700)
                        }

                        NormalCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 12.dp) {
                            Column(
                                modifier = Modifier
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color(0xFF24141E), Color(0xFF180B13))
                                        )
                                    )
                                    .border(1.dp, rankColor.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                // Header: Tên & Phẩm Cấp
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Surface(
                                            shape = RoundedCornerShape(4.dp),
                                            color = rankColor.copy(alpha = 0.2f),
                                            modifier = Modifier.border(1.dp, rankColor, RoundedCornerShape(4.dp))
                                        ) {
                                            AppText(
                                                text = companion.rank.title,
                                                color = rankColor,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        AppText(
                                            text = companion.name,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFFFFF1F2),
                                            fontSize = 14.sp
                                        )
                                    }
                                    AppText(
                                        text = companion.specialty,
                                        color = Color(0xFFFDA4AF),
                                        fontSize = 11.sp
                                    )
                                }

                                // Mô tả mỹ nhân
                                AppText(
                                    text = companion.description,
                                    color = Color(0xFFE2E8F0),
                                    fontSize = 11.sp,
                                    lineHeight = 14.sp
                                )

                                // Mục Phần Thưởng: Luôn Ẩn Che Giấu (???)
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = Color(0xFF10070C),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        AppText("Cơ Duyên Ẩn Tàng:", color = Color(0xFFFFD700), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                        AppText(companion.rewardMysteryHint, color = Color(0xFF94A3B8), fontSize = 10.sp)
                                    }
                                }

                                // 3 Tùy chọn Dịch Vụ với Giá Niêm Yết Từ Đầu
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    // 1. Thưởng Vũ
                                    OutlinedButton(
                                        onClick = { onUseService(companion.id, PleasureServiceType.LISTEN_MUSIC) },
                                        modifier = Modifier.weight(1f),
                                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                                        shape = RoundedCornerShape(6.dp),
                                        border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.6f))
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Icon(Icons.Default.MusicNote, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(11.dp))
                                                AppText("Thính Vũ", fontSize = 10.sp, color = Color(0xFF38BDF8), fontWeight = FontWeight.Bold)
                                            }
                                            AppText("${companion.musicPrice} Đ", fontSize = 9.sp, color = Color(0xFFE2E8F0))
                                        }
                                    }

                                    // 2. Song Tu
                                    Button(
                                        onClick = { onUseService(companion.id, PleasureServiceType.DUAL_CULTIVATION) },
                                        modifier = Modifier.weight(1f),
                                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                                        shape = RoundedCornerShape(6.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFBE123C))
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Icon(Icons.Default.Favorite, contentDescription = null, tint = Color(0xFFFFE4E6), modifier = Modifier.size(11.dp))
                                                AppText("Song Tu", fontSize = 10.sp, color = Color.White, fontWeight = FontWeight.Bold)
                                            }
                                            AppText("${companion.dualCultivationPrice} Đ", fontSize = 9.sp, color = Color(0xFFFFD700))
                                        }
                                    }

                                    // 3. Mật Tân
                                    OutlinedButton(
                                        onClick = { onUseService(companion.id, PleasureServiceType.HEAR_SECRETS) },
                                        modifier = Modifier.weight(1f),
                                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                                        shape = RoundedCornerShape(6.dp),
                                        border = BorderStroke(1.dp, Color(0xFFA855F7).copy(alpha = 0.6f))
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Icon(Icons.Default.Hearing, contentDescription = null, tint = Color(0xFFA855F7), modifier = Modifier.size(11.dp))
                                                AppText("Mật Tân", fontSize = 10.sp, color = Color(0xFFA855F7), fontWeight = FontWeight.Bold)
                                            }
                                            AppText("${companion.secretPrice} Đ", fontSize = 9.sp, color = Color(0xFFE2E8F0))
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
                AppText("Rời Phường", color = Color(0xFF94A3B8))
            }
        },
        containerColor = Color(0xFF14070E)
    )
}
