package io.legado.app.ui.game.dialog

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.legado.app.ui.game.AllocatableAttribute
import io.legado.app.ui.game.CharacterUi
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.widget.components.card.NormalCard
import io.legado.app.ui.widget.components.text.AppText

@Composable
fun AllocatePointsDialog(
    character: CharacterUi,
    onConfirm: (hp: Int, mp: Int, mind: Int, atk: Int, def: Int, root: Int, comp: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var deltaHp by remember { mutableIntStateOf(0) }
    var deltaMp by remember { mutableIntStateOf(0) }
    var deltaMind by remember { mutableIntStateOf(0) }
    var deltaAtk by remember { mutableIntStateOf(0) }
    var deltaDef by remember { mutableIntStateOf(0) }
    var deltaRoot by remember { mutableIntStateOf(0) }
    var deltaComp by remember { mutableIntStateOf(0) }

    val totalAllocated = deltaHp + deltaMp + deltaMind + deltaAtk + deltaDef + deltaRoot + deltaComp
    val remainingPoints = character.freeAttributePoints - totalAllocated

    val cpGain = (deltaAtk * 8L) + (deltaDef * 6L) + (deltaHp * 2L) + (deltaMp * 2L) + (deltaRoot * 10L) + (deltaComp * 10L)
    val projectedCp = character.combatPower + cpGain

    // Helper kiểm tra xem thuộc tính có được mở khóa bởi công pháp không
    fun checkUnlock(attr: AllocatableAttribute): Pair<Boolean, String?> {
        if (attr.isDefaultUnlocked) return true to null
        val matchKungfu = character.kungfuList.firstOrNull { it.isEquipped && it.supportedAttributes.contains(attr) }
        return if (matchKungfu != null) true to matchKungfu.name else false to null
    }

    val (hpUnlocked, hpKungfu) = checkUnlock(AllocatableAttribute.HEALTH_HP)
    val (mindUnlocked, mindKungfu) = checkUnlock(AllocatableAttribute.CONSCIOUSNESS)
    val (rootUnlocked, rootKungfu) = checkUnlock(AllocatableAttribute.ROOT_BONE)
    val (compUnlocked, compKungfu) = checkUnlock(AllocatableAttribute.COMPREHENSION)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF0F172A),
        title = {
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
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = Color(0xFFFFD700),
                        modifier = Modifier.size(22.dp)
                    )
                    AppText(
                        text = "Phân Phối Tiềm Năng",
                        style = LegadoTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFAF0CA)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFFFFD700).copy(alpha = 0.15f),
                    border = BorderStroke(1.dp, Color(0xFFFFD700).copy(alpha = 0.5f))
                ) {
                    AppText(
                        text = "Còn $remainingPoints Điểm",
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFFD700),
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Banner nhắc nhở quy tắc Bát Hoang
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFF1E293B),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(imageVector = Icons.Default.FlashOn, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(16.dp))
                        AppText(
                            text = "Chiến Lực Dự Kiến: $projectedCp (+${cpGain})",
                            style = LegadoTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF38BDF8)
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // 1. Chân Nguyên (Mặc định)
                    item {
                        AttributeAllocateRow(
                            icon = Icons.Default.FlashOn,
                            iconColor = Color(0xFF38BDF8),
                            name = "Chân Nguyên (Linh Lực)",
                            currentVal = "${character.currentSpiritQi.toInt()}/${character.maxSpiritQi.toInt()}",
                            deltaVal = deltaMp,
                            rateDesc = "+20 MP/điểm",
                            isUnlocked = true,
                            unlockSource = null,
                            canAdd = remainingPoints > 0,
                            onAdd = { deltaMp++ },
                            onSub = { if (deltaMp > 0) deltaMp-- }
                        )
                    }

                    // 2. Công Kích (Mặc định)
                    item {
                        AttributeAllocateRow(
                            icon = Icons.Default.FitnessCenter,
                            iconColor = Color(0xFFEF4444),
                            name = "Công Kích Cơ Bản",
                            currentVal = "${character.attack}",
                            deltaVal = deltaAtk,
                            rateDesc = "+5 Công/điểm",
                            isUnlocked = true,
                            unlockSource = null,
                            canAdd = remainingPoints > 0,
                            onAdd = { deltaAtk++ },
                            onSub = { if (deltaAtk > 0) deltaAtk-- }
                        )
                    }

                    // 3. Phòng Ngự (Mặc định)
                    item {
                        AttributeAllocateRow(
                            icon = Icons.Default.Shield,
                            iconColor = Color(0xFF10B981),
                            name = "Phòng Ngự Hộ Thể",
                            currentVal = "${character.defense}",
                            deltaVal = deltaDef,
                            rateDesc = "+4 Thủ/điểm",
                            isUnlocked = true,
                            unlockSource = null,
                            canAdd = remainingPoints > 0,
                            onAdd = { deltaDef++ },
                            onSub = { if (deltaDef > 0) deltaDef-- }
                        )
                    }

                    // 4. Sinh Mệnh (Cần Luyện Thể)
                    item {
                        AttributeAllocateRow(
                            icon = Icons.Default.Favorite,
                            iconColor = Color(0xFFE11D48),
                            name = "Sinh Mệnh (Khí Huyết)",
                            currentVal = "${character.hp}/${character.maxHp}",
                            deltaVal = deltaHp,
                            rateDesc = "+50 HP/điểm",
                            isUnlocked = hpUnlocked,
                            unlockSource = hpKungfu ?: "Cần Công Pháp Luyện Thể",
                            canAdd = remainingPoints > 0 && hpUnlocked,
                            onAdd = { if (hpUnlocked) deltaHp++ },
                            onSub = { if (deltaHp > 0) deltaHp-- }
                        )
                    }

                    // 5. Niệm Lực (Cần Luyện Thần)
                    item {
                        AttributeAllocateRow(
                            icon = Icons.Default.Psychology,
                            iconColor = Color(0xFFA855F7),
                            name = "Niệm Lực (Thần Thức)",
                            currentVal = "${character.consciousness}/${character.maxConsciousness}",
                            deltaVal = deltaMind,
                            rateDesc = "+10 Niệm/điểm",
                            isUnlocked = mindUnlocked,
                            unlockSource = mindKungfu ?: "Cần Công Pháp Luyện Thần",
                            canAdd = remainingPoints > 0 && mindUnlocked,
                            onAdd = { if (mindUnlocked) deltaMind++ },
                            onSub = { if (deltaMind > 0) deltaMind-- }
                        )
                    }

                    // 6. Căn Cốt (Cần Hoán Cốt)
                    item {
                        AttributeAllocateRow(
                            icon = Icons.Default.Shield,
                            iconColor = Color(0xFFF59E0B),
                            name = "Căn Cốt Thể Tạng",
                            currentVal = "${character.rootBone}",
                            deltaVal = deltaRoot,
                            rateDesc = "+1 Căn Cốt/điểm",
                            isUnlocked = rootUnlocked,
                            unlockSource = rootKungfu ?: "Cần Công Pháp Hoán Cốt",
                            canAdd = remainingPoints > 0 && rootUnlocked,
                            onAdd = { if (rootUnlocked) deltaRoot++ },
                            onSub = { if (deltaRoot > 0) deltaRoot-- }
                        )
                    }

                    // 7. Ngộ Tính (Cần Khai Trí & Cơ Duyên)
                    item {
                        AttributeAllocateRow(
                            icon = Icons.Default.AutoAwesome,
                            iconColor = Color(0xFFFFD700),
                            name = "Ngộ Tính Tiên Căn",
                            currentVal = "${character.comprehension}",
                            deltaVal = deltaComp,
                            rateDesc = "+1 Ngộ Tính/điểm",
                            isUnlocked = compUnlocked,
                            unlockSource = compKungfu ?: "Cần Công Pháp Khai Trí (Tăng qua Kỳ Ngộ)",
                            canAdd = remainingPoints > 0 && compUnlocked,
                            onAdd = { if (compUnlocked) deltaComp++ },
                            onSub = { if (deltaComp > 0) deltaComp-- }
                        )
                    }
                }

                // Ghi chú cơ duyên
                AppText(
                    text = "💡 Mẹo: Ngộ Tính và Căn Cốt còn có thể tăng vĩnh viễn thông qua Kỳ Ngộ Đốn Ngộ Đạo Vận hoặc dùng Bồ Đề Quả!",
                    style = LegadoTheme.typography.bodySmall,
                    fontSize = 11.sp,
                    color = Color(0xFF94A3B8)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(deltaHp, deltaMp, deltaMind, deltaAtk, deltaDef, deltaRoot, deltaComp)
                },
                enabled = totalAllocated > 0,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFFFD700),
                    contentColor = Color(0xFF0F172A),
                    disabledContainerColor = Color(0xFF334155),
                    disabledContentColor = Color(0xFF64748B)
                )
            ) {
                AppText("Xác Nhận Lưu (${totalAllocated})", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = if (totalAllocated > 0) Color(0xFF0F172A) else Color(0xFF94A3B8))
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    deltaHp = 0
                    deltaMp = 0
                    deltaMind = 0
                    deltaAtk = 0
                    deltaDef = 0
                    deltaRoot = 0
                    deltaComp = 0
                },
                enabled = totalAllocated > 0
            ) {
                Icon(imageVector = Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                AppText("Đặt Lại", fontSize = 12.sp, color = Color(0xFF94A3B8))
            }
        }
    )
}

@Composable
private fun AttributeAllocateRow(
    icon: ImageVector,
    iconColor: Color,
    name: String,
    currentVal: String,
    deltaVal: Int,
    rateDesc: String,
    isUnlocked: Boolean,
    unlockSource: String?,
    canAdd: Boolean,
    onAdd: () -> Unit,
    onSub: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (isUnlocked) Color(0xFF162238) else Color(0xFF131D31).copy(alpha = 0.6f),
        border = BorderStroke(1.dp, if (isUnlocked) Color(0xFF2E3F5E) else Color(0xFF1E293B)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(iconColor.copy(alpha = if (isUnlocked) 0.15f else 0.05f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isUnlocked) icon else Icons.Default.Lock,
                        contentDescription = null,
                        tint = if (isUnlocked) iconColor else Color(0xFF64748B),
                        modifier = Modifier.size(16.dp)
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AppText(
                            text = name,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isUnlocked) Color(0xFFF8FAFC) else Color(0xFF64748B),
                            fontSize = 12.sp
                        )

                        if (!isUnlocked) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = Color(0xFF334155).copy(alpha = 0.5f)
                            ) {
                                AppText(
                                    text = unlockSource ?: "Đang Khóa",
                                    color = Color(0xFF94A3B8),
                                    fontSize = 9.sp,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
                        } else if (unlockSource != null) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = Color(0xFF10B981).copy(alpha = 0.2f),
                                border = BorderStroke(0.5.dp, Color(0xFF10B981).copy(alpha = 0.5f))
                            ) {
                                AppText(
                                    text = "✓ $unlockSource",
                                    color = Color(0xFF10B981),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AppText(
                            text = "$currentVal $rateDesc",
                            style = LegadoTheme.typography.bodySmall,
                            fontSize = 10.sp,
                            color = Color(0xFF94A3B8)
                        )
                    }
                }
            }

            // Bộ tăng giảm [-] [delta] [+]
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = onSub,
                    enabled = deltaVal > 0,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Remove,
                        contentDescription = "Giảm",
                        tint = if (deltaVal > 0) Color(0xFFFFD700) else Color(0xFF475569),
                        modifier = Modifier.size(16.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (deltaVal > 0) Color(0xFFFFD700).copy(alpha = 0.2f) else Color(0xFF1E293B),
                    modifier = Modifier.widthIn(min = 28.dp)
                ) {
                    AppText(
                        text = if (deltaVal > 0) "+$deltaVal" else "0",
                        fontWeight = FontWeight.Bold,
                        color = if (deltaVal > 0) Color(0xFFFFD700) else Color(0xFF64748B),
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                }

                IconButton(
                    onClick = onAdd,
                    enabled = canAdd,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Tăng",
                        tint = if (canAdd) Color(0xFFFFD700) else Color(0xFF475569),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
