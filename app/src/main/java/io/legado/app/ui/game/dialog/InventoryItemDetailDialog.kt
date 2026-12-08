package io.legado.app.ui.game.dialog

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import io.legado.app.ui.game.InventoryItemUi
import io.legado.app.ui.game.ItemEffectType
import io.legado.app.ui.game.StorageArtifactUi
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.widget.components.card.NormalCard
import io.legado.app.ui.widget.components.text.AppText

@Composable
fun InventoryItemDetailDialog(
    item: InventoryItemUi,
    onUse: () -> Unit,
    onDiscard: () -> Unit,
    onDismiss: () -> Unit,
) {
    val gradeColor = Color(item.grade.colorHex)
    val iconModel = if (item.iconAsset.startsWith("file:///android_asset/")) item.iconAsset else "file:///android_asset/${item.iconAsset}"

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF0F172A),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Large framed item icon
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF1E293B))
                        .border(2.dp, gradeColor, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = iconModel,
                        contentDescription = item.name,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(6.dp)),
                        contentScale = ContentScale.Fit
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AppText(
                        text = item.name,
                        style = LegadoTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = gradeColor.copy(alpha = 0.2f),
                            border = BorderStroke(0.5.dp, gradeColor.copy(alpha = 0.6f))
                        ) {
                            AppText(
                                text = item.grade.displayName,
                                style = LegadoTheme.typography.labelSmall,
                                color = gradeColor,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                fontSize = 10.sp
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = Color(0xFF334155)
                        ) {
                            AppText(
                                text = item.category.displayName,
                                style = LegadoTheme.typography.labelSmall,
                                color = Color(0xFFE2E8F0),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                fontSize = 10.sp
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = Color(0xFF1E293B)
                        ) {
                            AppText(
                                text = "SL: ${item.quantity}",
                                style = LegadoTheme.typography.labelSmall,
                                color = Color(0xFFFFD700),
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                fontSize = 10.sp
                            )
                        }
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Description card
                NormalCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 8.dp
                ) {
                    Column(
                        modifier = Modifier
                            .background(Color(0xFF162238))
                            .padding(10.dp)
                    ) {
                        AppText(
                            text = item.description,
                            style = LegadoTheme.typography.bodySmall,
                            color = Color(0xFFCBD5E1),
                            lineHeight = 16.sp
                        )
                    }
                }

                // Effect details
                val effectText = when (item.effectType) {
                    ItemEffectType.RESTORE_STAMINA -> "Hồi phục ${item.effectValue.toInt()} điểm Khí Lực tức thì."
                    ItemEffectType.RESTORE_LIFESPAN -> "Gia tăng ${item.effectValue.toInt()} năm Thọ Nguyên đan điền."
                    ItemEffectType.ADD_QI -> "Gia tăng ${item.effectValue.toInt()} điểm Linh Khí và ${(item.effectValue * 1.5f).toInt()} Chiến Lực."
                    ItemEffectType.BOOST_COMBAT_POWER -> "Vĩnh viễn gia tăng ${item.effectValue.toInt()} điểm Chiến Lực."
                    ItemEffectType.BOOST_BREAKTHROUGH -> "Củng cố Đạo Tâm thêm ${item.effectValue.toInt()} điểm."
                    ItemEffectType.EXPAND_STORAGE -> "Mở rộng sức chứa Trữ Vật Giới thêm ô chứa."
                    ItemEffectType.SPECIAL -> "Kích hoạt linh năng đặc thù của bảo vật."
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFF131D31),
                    border = BorderStroke(0.5.dp, Color(0xFF334155)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = Color(0xFFFFD700),
                            modifier = Modifier.size(16.dp)
                        )
                        AppText(
                            text = effectText,
                            style = LegadoTheme.typography.bodySmall,
                            color = Color(0xFFFAF0CA),
                            fontSize = 11.sp
                        )
                    }
                }
            }
        },
        confirmButton = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Button [Ném]
                OutlinedButton(
                    onClick = onDiscard,
                    enabled = item.canDiscard,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, Color(0xFFEF4444)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFEF4444)),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(imageVector = Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    AppText("Ném", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Button [Đóng]
                    TextButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        AppText("Đóng", color = Color(0xFF94A3B8), fontSize = 12.sp)
                    }

                    // Button [Sử Dụng]
                    Button(
                        onClick = onUse,
                        enabled = item.canUse,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF10B981),
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Icon(imageVector = Icons.Default.LocalCafe, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        AppText("Sử Dụng", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }
    )
}

@Composable
fun StorageArtifactManageDialog(
    artifact: StorageArtifactUi,
    currentItemsCount: Int,
    baseCapacity: Int = 5,
    onRemove: () -> Unit,
    onDismiss: () -> Unit,
) {
    val gradeColor = Color(artifact.grade.colorHex)
    val totalCapacity = baseCapacity + artifact.capacityBonus
    val isOverCapacity = currentItemsCount > baseCapacity

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF0F172A),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Inventory2,
                    contentDescription = null,
                    tint = gradeColor,
                    modifier = Modifier.size(24.dp)
                )
                AppText(
                    text = artifact.name,
                    style = LegadoTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AppText(
                    text = artifact.description,
                    style = LegadoTheme.typography.bodySmall,
                    color = Color(0xFFCBD5E1)
                )

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFF162238),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            AppText("Phẩm Giai:", fontSize = 12.sp, color = Color(0xFF94A3B8))
                            AppText(artifact.grade.displayName, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = gradeColor)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            AppText("Sức Chứa Cộng Thêm:", fontSize = 12.sp, color = Color(0xFF94A3B8))
                            AppText("+${artifact.capacityBonus} Ô", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF10B981))
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            AppText("Tổng Sức Chứa:", fontSize = 12.sp, color = Color(0xFF94A3B8))
                            AppText("$totalCapacity Ô", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFFD700))
                        }
                    }
                }

                if (isOverCapacity) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFF7F1D1D).copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, Color(0xFFEF4444)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        AppText(
                            text = "⚠️ Túi đang chứa $currentItemsCount món (vượt quá 5 ô cơ bản). Hãy dùng hoặc ném bớt đồ trước khi tháo gỡ!",
                            style = LegadoTheme.typography.bodySmall,
                            color = Color(0xFFFCA5A5),
                            modifier = Modifier.padding(8.dp),
                            fontSize = 11.sp
                        )
                    }
                }
            }
        },
        confirmButton = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onRemove,
                    enabled = !isOverCapacity,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, if (!isOverCapacity) Color(0xFFEF4444) else Color(0xFF475569)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = if (!isOverCapacity) Color(0xFFEF4444) else Color(0xFF64748B)
                    )
                ) {
                    AppText("Tháo Gỡ Bảo Vật", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                TextButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    AppText("Đóng", color = Color(0xFF94A3B8), fontSize = 12.sp)
                }
            }
        }
    )
}
