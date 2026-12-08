package io.legado.app.ui.game.dialog

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.legado.app.domain.game.core.model.PowerTier
import io.legado.app.ui.game.CharacterUi
import io.legado.app.ui.game.asset.DaoistAuraBackgroundCanvas
import io.legado.app.ui.game.asset.DaoistAuraEngine
import io.legado.app.ui.game.asset.DaoistAuraForegroundCanvas
import io.legado.app.ui.game.asset.DaoistKinematicStandingArt
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.widget.components.text.AppText

/**
 * CharacterPortraitDialog
 * -----------------------
 * Pop-up Hiển Thị Lập Hội Chân Dung Tu Sĩ Toàn Cảnh chuẩn Quỷ Cốc Bát Hoang:
 * - Khung Họa Quyển gấm lụa 4 góc vân mây cổ phong.
 * - Tích hợp đầy đủ 4 tầng động lực học Quỷ Cốc:
 *   1. 12 Tia Thần Quang Chiếu Diệu xoay 45s.
 *   2. Vòng Luân Xa Bát Quái 8 quẻ quay thuận 30s & Vòng Phù Văn Đạo Cổ quay nghịch 20s.
 *   3. Hào quang đan điền nhịp thở hô hấp & Sóng xung kích chân khí lan tỏa.
 *   4. Đạo khu hô hấp & ngự phong (Spine Kinematics / DynamicBone).
 *   5. Hạt tinh quang mị lực bay bổng & Ma diễm huyết lôi giật chớp.
 * - Thẻ Thần Vị Danh Xưng & Thi Tứ Cảnh Giới chuẩn ConfRoleGrade.
 * - Nút chuyển đổi Chính Đạo ☯️ Ma Khí và Nút ngọc bội đóng.
 */
@Composable
fun CharacterPortraitDialog(
    character: CharacterUi,
    isHeresyMode: Boolean,
    onToggleHeresyMode: () -> Unit,
    onDismiss: () -> Unit,
) {
    val powerTier = character.realm.powerTier
    val palette = remember(powerTier, isHeresyMode) {
        DaoistAuraEngine.getAuraPalette(powerTier, isHeresyMode)
    }

    val charmTier = when {
        character.charm >= 700 -> "Tiên Tư Xuất Thế"
        character.charm >= 550 -> "Khuynh Quốc Khuynh Thành"
        character.charm >= 400 -> "Thanh Tú Bất Phàm"
        else -> "Bình Phàm Đạm Nhã"
    }

    val genderText = if (character.avatarUrl.contains("female")) "Nữ Tu" else "Nam Tu"

    // Thi Tứ Đạo Vận trích xuất từ ConfRoleGradeItem tương ứng cảnh giới
    val realmVerse = remember(powerTier, isHeresyMode) {
        if (isHeresyMode) {
            "Ngã dục nghịch thiên thành ma đạo, Huyết hải vô biên táng chúng sinh."
        } else {
            when (powerTier) {
                PowerTier.TIER_0_MORTAL, PowerTier.TIER_1_SUPERHUMAN_NOVICE ->
                    "Tụ khí ngưng thần thông thiên địa, Trúc cơ hoán cốt định trường sinh."
                PowerTier.TIER_2_TRANSCENDENT_MASTER ->
                    "Huyền đan sơ kết linh đài sáng, Đạo vận trường tồn chiếu cửu châu."
                PowerTier.TIER_3_GRANDMASTER ->
                    "Nhất lạp kim đan thôn nhập phúc, Thủy tri ngã mệnh bất do thiên."
                PowerTier.TIER_4_DOMAIN_SOVEREIGN ->
                    "Phá toái hư không ngưng thánh thai, Xuất khiếu thần du vạn dặm xa."
                PowerTier.TIER_5_APEX_MORTAL,
                PowerTier.TIER_6_ASCENDED_IMMORTAL,
                PowerTier.TIER_7_GOLDEN_IMMORTAL,
                PowerTier.TIER_8_COSMIC_HEGEMON,
                PowerTier.TIER_8A_SAGE,
                PowerTier.TIER_8B_DAO_ANCESTOR ->
                    "Đoạt thiên địa chi tạo hóa, Chứng vạn kiếp chi chân linh."
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xCC000000))
                .padding(horizontal = 14.dp, vertical = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFF090E1A),
                border = BorderStroke(
                    1.5.dp,
                    Brush.verticalGradient(
                        listOf(
                            palette.primary,
                            Color(0xFF1E293B),
                            palette.secondary.copy(alpha = 0.5f)
                        )
                    )
                ),
                shadowElevation = 16.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // 1. Thanh Công Cụ Đỉnh Họa Quyển (Top Action Bar)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Nút Ngọc Bội Thu Hồi (Đóng)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFF161F30),
                            border = BorderStroke(1.dp, Color(0xFF334155)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onDismiss() }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Thu Hồi",
                                    tint = Color(0xFF94A3B8),
                                    modifier = Modifier.size(16.dp)
                                )
                                AppText(
                                    text = "Thu Hồi",
                                    style = LegadoTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFE2E8F0)
                                )
                            }
                        }

                        // Tiêu đề Họa Quyển Trung Tâm
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = palette.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            AppText(
                                text = "BÁT HOANG HỌA QUYỂN",
                                style = LegadoTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 2.sp,
                                color = palette.primary
                            )
                        }

                        // Nút Chuyển Đổi Phong Cách Hào Quang (Tiên Đạo ☯️ Ma Khí)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isHeresyMode) Color(0xFF450A0A) else Color(0xFF0F2642),
                            border = BorderStroke(
                                1.dp,
                                if (isHeresyMode) Color(0xFFEF4444) else palette.primary
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onToggleHeresyMode() }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = if (isHeresyMode) Icons.Default.Whatshot else Icons.Default.Shield,
                                    contentDescription = null,
                                    tint = if (isHeresyMode) Color(0xFFEF4444) else palette.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                AppText(
                                    text = if (isHeresyMode) "Ma Khí" else "Tiên Đạo",
                                    style = LegadoTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isHeresyMode) Color(0xFFFCA5A5) else Color(0xFFBAE6FD)
                                )
                            }
                        }
                    }

                    // 2. Khung Chân Dung Lập Hội Động Lực Học Quỷ Cốc (Portrait Showcase Area)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFF060913),
                        border = BorderStroke(1.dp, Color(0xFF1E293B)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(350.dp)
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            // Tầng 1: Nền Hào Quang, God Rays & Vòng Bát Quái
                            DaoistAuraBackgroundCanvas(
                                palette = palette,
                                modifier = Modifier.fillMaxSize()
                            )

                            // Tầng 2: Ảnh Đứng Tu Sĩ Hô Hấp & Ngự Phong (Spine Kinematics)
                            DaoistKinematicStandingArt(
                                avatarUrl = character.avatarUrl,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(vertical = 12.dp)
                            )

                            // Tầng 3: Tiền Cảnh Hạt Mị Lực & Ma Diễm Huyết Lôi
                            DaoistAuraForegroundCanvas(
                                charm = character.charm,
                                isHeresyMode = isHeresyMode,
                                palette = palette,
                                modifier = Modifier.fillMaxSize()
                            )

                            // Tag góc Cảnh Giới phát quang
                            Surface(
                                shape = RoundedCornerShape(bottomStart = 10.dp),
                                color = palette.glow.copy(alpha = 0.4f),
                                border = BorderStroke(0.5.dp, palette.primary),
                                modifier = Modifier.align(Alignment.TopEnd)
                            ) {
                                AppText(
                                    text = character.realm.realmName,
                                    style = LegadoTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.accent,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    // 3. Thẻ Thần Vị Danh Xưng & Thi Tứ Đạo Vận
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        AppText(
                            text = character.name,
                            style = LegadoTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFFFAF0CA),
                            letterSpacing = 1.sp
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            AppText(
                                text = "🏷️ Đạo Hiệu: ${character.daoTitle.ifBlank { "Vô Danh Tán Tu" }}",
                                style = LegadoTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.primary
                            )
                            AppText(
                                text = "•",
                                color = Color(0xFF64748B)
                            )
                            AppText(
                                text = genderText,
                                style = LegadoTheme.typography.bodySmall,
                                color = Color(0xFF94A3B8)
                            )
                        }

                        // Thi Tứ Cảnh Giới
                        AppText(
                            text = "“$realmVerse”",
                            style = LegadoTheme.typography.bodySmall,
                            fontStyle = FontStyle.Italic,
                            color = Color(0xFFCBD5E1),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
                        )
                    }

                    // 4. Bảng Vi Thông Số Nhân Vật 6 Ô Thu Gọn
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF101726),
                        border = BorderStroke(1.dp, Color(0xFF1E293B)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MiniStatBadge(
                                    label = "Cảnh Giới",
                                    value = character.realm.realmName,
                                    valueColor = palette.primary,
                                    modifier = Modifier.weight(1f)
                                )
                                MiniStatBadge(
                                    label = "Khí Chất",
                                    value = charmTier,
                                    valueColor = if (character.charm >= 550) Color(0xFFFFD700) else Color(0xFF38BDF8),
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MiniStatBadge(
                                    label = "Tiên Thiên Khí Vận",
                                    value = "Điểm ${character.fortune}",
                                    valueColor = Color(0xFFF59E0B),
                                    modifier = Modifier.weight(1f)
                                )
                                MiniStatBadge(
                                    label = "Thọ Nguyên",
                                    value = "${character.currentLifespanYears} / ${if (character.maxLifespanYears < 0) "Vô Cực" else "${character.maxLifespanYears} Năm"}",
                                    valueColor = Color(0xFF10B981),
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MiniStatBadge(
                                    label = "Tâm Tính",
                                    value = character.personality.displayName,
                                    valueColor = Color(0xFFA855F7),
                                    modifier = Modifier.weight(1f)
                                )
                                MiniStatBadge(
                                    label = "Trạng Thái",
                                    value = if (isHeresyMode) "Tâm Ma Cực Thịnh" else "Thần Thanh Khí Sảng",
                                    valueColor = if (isHeresyMode) Color(0xFFEF4444) else Color(0xFF38BDF8),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // 5. Dòng Chú Thích Cổ Phong Đáy
                    AppText(
                        text = "Chạm vùng tối bên ngoài hoặc bấm [Thu Hồi] để đóng Họa Quyển",
                        style = LegadoTheme.typography.labelSmall,
                        color = Color(0xFF64748B),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniStatBadge(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = Color(0xFF090E1A),
        border = BorderStroke(0.5.dp, Color(0xFF1E293B)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            AppText(
                text = label,
                style = LegadoTheme.typography.labelSmall,
                color = Color(0xFF94A3B8),
                fontSize = 10.sp
            )
            AppText(
                text = value,
                style = LegadoTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
                color = valueColor,
                fontSize = 11.sp,
                maxLines = 1
            )
        }
    }
}
