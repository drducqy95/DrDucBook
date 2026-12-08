package io.legado.app.ui.game

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.legado.app.ui.game.asset.rememberGameMapSprites
import com.drducbook.app.R
import io.legado.app.domain.game.core.model.UniverseType
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.widget.components.card.NormalCard
import io.legado.app.ui.widget.components.text.AppText
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

@Composable
fun MultiverseMandalaScreen(
    state: GameUiState,
    onIntent: (GameIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "MandalaRotation")
    val cosmicPulse by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "Pulse"
    )
    val backgroundSpin by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(90000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "Spin"
    )

    val animatedCompassAngle by animateFloatAsState(
        targetValue = state.compassAngleDegrees,
        animationSpec = tween(700, easing = FastOutSlowInEasing),
        label = "CompassAngle"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF070B14))
    ) {
        // 1. Tinh vân và Đồ họa Canvas Vạn Giới
        MandalaCanvas(
            selectedUniverse = state.selectedUniverse,
            compassAngle = animatedCompassAngle,
            cosmicPulse = cosmicPulse,
            backgroundSpin = backgroundSpin,
            onSelectUniverse = { onIntent(GameIntent.SelectUniversePopup(it)) },
            onConfirmUniverse = { onIntent(GameIntent.DoubleClickUniverse(it)) },
            modifier = Modifier.fillMaxSize()
        )

        // 2. Banner Tiêu đề Cổ Kính ở Đỉnh Màn Hình
        TopHeaderBanner(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 16.dp, start = 16.dp, end = 16.dp)
        )

        // 3. Pop-up Thông Tin Vũ Trụ khi click vào node
        (state.activeDialog as? GameDialog.UniverseInfoPopup)?.let { popup ->
            UniverseInfoDialog(
                universe = popup.universe,
                isFirstReincarnation = state.isFirstReincarnation,
                onEnter = {
                    onIntent(GameIntent.DismissDialog)
                    onIntent(GameIntent.DoubleClickUniverse(popup.universe))
                },
                onDismiss = { onIntent(GameIntent.DismissDialog) }
            )
        }
    }
}

@Composable
private fun TopHeaderBanner(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF131B2E).copy(alpha = 0.85f),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFFD700).copy(alpha = 0.4f)),
            shadowElevation = 6.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.TravelExplore,
                    contentDescription = null,
                    tint = Color(0xFFFFD700),
                    modifier = Modifier.size(20.dp)
                )
                AppText(
                    text = stringResource(R.string.game_multiverse_title),
                    style = LegadoTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFFAF0CA)
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        AppText(
            text = stringResource(R.string.game_double_tap_enter),
            style = LegadoTheme.typography.bodySmall,
            color = Color(0xFF90A4AE),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun MandalaCanvas(
    selectedUniverse: UniverseType,
    compassAngle: Float,
    cosmicPulse: Float,
    backgroundSpin: Float,
    onSelectUniverse: (UniverseType) -> Unit,
    onConfirmUniverse: (UniverseType) -> Unit,
    modifier: Modifier = Modifier
) {
    // 6 Vũ trụ tương ứng 6 góc xung quanh tâm vòng tròn
    val universePlacements = remember {
        listOf(
            UniverseType.PRIMORDIAL_HONG_HOANG to -90f, // Đỉnh Bắc
            UniverseType.EASTERN_ANCIENT to -30f,        // Đông Bắc
            UniverseType.SCIFI_SPACE to 30f,             // Đông Nam
            UniverseType.CTHULHU_HORROR to 90f,          // Đáy Nam
            UniverseType.WESTERN_ANCIENT to 150f,        // Tây Nam
            UniverseType.WARHAMMER_DARK to 210f,         // Tây Bắc
        )
    }

    val mapSprites = rememberGameMapSprites()

    Canvas(
        modifier = modifier.pointerInput(Unit) {
            detectTapGestures(
                onTap = { offset ->
                    val centerX = size.width / 2f
                    val centerY = size.height / 2f - 40f
                    val radius = size.width.coerceAtMost(size.height) * 0.36f

                    // Tìm vũ trụ gần điểm chạm nhất
                    universePlacements.forEach { (type, angleDeg) ->
                        val rad = angleDeg * (PI / 180.0)
                        val uX = (centerX + radius * cos(rad)).toFloat()
                        val uY = (centerY + radius * sin(rad)).toFloat()
                        val dist = sqrt((offset.x - uX) * (offset.x - uX) + (offset.y - uY) * (offset.y - uY))
                        if (dist <= 48.dp.toPx()) {
                            onSelectUniverse(type)
                            return@detectTapGestures
                        }
                    }
                },
                onDoubleTap = { offset ->
                    val centerX = size.width / 2f
                    val centerY = size.height / 2f - 40f
                    val radius = size.width.coerceAtMost(size.height) * 0.36f

                    universePlacements.forEach { (type, angleDeg) ->
                        val rad = angleDeg * (PI / 180.0)
                        val uX = (centerX + radius * cos(rad)).toFloat()
                        val uY = (centerY + radius * sin(rad)).toFloat()
                        val dist = sqrt((offset.x - uX) * (offset.x - uX) + (offset.y - uY) * (offset.y - uY))
                        if (dist <= 48.dp.toPx()) {
                            onConfirmUniverse(type)
                            return@detectTapGestures
                        }
                    }
                }
            )
        }
    ) {
        val centerX = size.width / 2f
        val centerY = size.height / 2f - 40f
        val center = Offset(centerX, centerY)
        val outerRadius = size.width.coerceAtMost(size.height) * 0.36f

        // Nền giấy xuyến chỉ huyền ảo
        if (mapSprites.bgParchment != null) {
            drawImage(
                image = mapSprites.bgParchment,
                dstOffset = IntOffset.Zero,
                dstSize = IntSize(size.width.toInt(), size.height.toInt()),
                alpha = 0.30f
            )
        }

        // 1. Vòng hào quang sao và thiên hà xoay
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF1E293B).copy(alpha = 0.6f), Color.Transparent),
                center = center,
                radius = outerRadius * 1.5f
            ),
            center = center,
            radius = outerRadius * 1.5f
        )

        // 2. Vành Bát Quái / Trận Pháp Mandala Cổ
        rotate(backgroundSpin * 0.2f, center) {
            drawCircle(
                color = Color(0xFF334155).copy(alpha = 0.35f),
                radius = outerRadius,
                center = center,
                style = Stroke(
                    width = 2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(15f, 15f), 0f)
                )
            )
            drawCircle(
                color = Color(0xFFFFD700).copy(alpha = 0.25f),
                radius = outerRadius * 0.65f,
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )
        }

        // 3. Các dải mây mù tinh vân nối liền 6 cõi
        for (i in universePlacements.indices) {
            val p1 = universePlacements[i]
            val p2 = universePlacements[(i + 1) % universePlacements.size]
            val r1 = p1.second * (PI / 180.0)
            val r2 = p2.second * (PI / 180.0)

            val x1 = (centerX + outerRadius * cos(r1)).toFloat()
            val y1 = (centerY + outerRadius * sin(r1)).toFloat()
            val x2 = (centerX + outerRadius * cos(r2)).toFloat()
            val y2 = (centerY + outerRadius * sin(r2)).toFloat()

            val midX = (x1 + x2) / 2f + (centerX - (x1 + x2) / 2f) * 0.2f
            val midY = (y1 + y2) / 2f + (centerY - (y1 + y2) / 2f) * 0.2f

            val mistPath = Path().apply {
                moveTo(x1, y1)
                quadraticTo(midX, midY, x2, y2)
            }
            drawPath(
                path = mistPath,
                color = Color(0xFF64748B).copy(alpha = 0.3f),
                style = Stroke(
                    width = 3.dp.toPx(),
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(20f, 10f), 0f)
                )
            )
        }

        // 4. Vẽ 6 Vùng Vũ Trụ
        universePlacements.forEach { (type, angleDeg) ->
            val rad = angleDeg * (PI / 180.0)
            val uX = (centerX + outerRadius * cos(rad)).toFloat()
            val uY = (centerY + outerRadius * sin(rad)).toFloat()
            val uCenter = Offset(uX, uY)

            val isSelected = (type == selectedUniverse)
            val baseRadius = if (isSelected) 34.dp.toPx() else 28.dp.toPx()
            val themeColor = Color(type.themeColorHex)

            // Tia nối từ tâm đến vũ trụ
            drawLine(
                color = if (isSelected) themeColor.copy(alpha = 0.6f) else Color(0xFF334155).copy(alpha = 0.25f),
                start = center,
                end = uCenter,
                strokeWidth = if (isSelected) 2.5.dp.toPx() else 1.dp.toPx()
            )

            // Vòng hào quang phát sáng nếu được chọn
            if (isSelected) {
                drawCircle(
                    color = themeColor.copy(alpha = 0.25f * cosmicPulse),
                    radius = baseRadius * 1.4f,
                    center = uCenter
                )
                drawCircle(
                    color = themeColor,
                    radius = baseRadius,
                    center = uCenter,
                    style = Stroke(width = 2.5.dp.toPx())
                )
            }

            // Nền đại lục cõi giới
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        themeColor.copy(alpha = 0.85f),
                        Color(0xFF0F172A)
                    ),
                    center = uCenter,
                    radius = baseRadius
                ),
                radius = baseRadius,
                center = uCenter
            )

            // Icon hình ảnh thu nhỏ cảnh quan đặc trưng cho Starter Universes
            if (type.isStarterUniverse) {
                val spriteKey = when (type) {
                    UniverseType.EASTERN_ANCIENT -> "node_sect_ancient"
                    UniverseType.WESTERN_ANCIENT -> "node_gothic_castle"
                    UniverseType.SCIFI_SPACE -> "node_space_station"
                    else -> null
                }
                val bmp = spriteKey?.let { mapSprites.getSprite(it) }
                if (bmp != null) {
                    val sSize = (baseRadius * 1.15f).toInt()
                    drawImage(
                        image = bmp,
                        dstOffset = IntOffset((uCenter.x - sSize / 2f).toInt(), (uCenter.y - sSize / 2f).toInt()),
                        dstSize = IntSize(sSize, sSize)
                    )
                }
            } else {
                // NẾU LÀ VŨ TRỤ CẤP CAO (CHƯA MỞ) -> CHE PHỦ BẰNG SƯƠNG TRẮNG BÍ ẨN
                if (mapSprites.fogCloud != null) {
                    val fogSize = (baseRadius * 2.1f).toInt()
                    drawImage(
                        image = mapSprites.fogCloud,
                        dstOffset = IntOffset((uCenter.x - fogSize / 2f).toInt(), (uCenter.y - fogSize / 2f).toInt()),
                        dstSize = IntSize(fogSize, fogSize),
                        alpha = 0.85f
                    )
                } else {
                    // Sương mù trắng dày đặc
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.88f),
                                Color(0xFFE2E8F0).copy(alpha = 0.75f),
                                Color(0xFF94A3B8).copy(alpha = 0.4f)
                            ),
                            center = uCenter,
                            radius = baseRadius
                        ),
                        radius = baseRadius,
                        center = uCenter
                    )
                }
                // Vòng cổ ấn phong ấn mờ ảo
                drawCircle(
                    color = Color.White.copy(alpha = 0.9f),
                    radius = baseRadius * 0.7f,
                    center = uCenter,
                    style = Stroke(
                        width = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                    )
                )
            }
        }

        // 5. Trục Luân Hồi Thái Cực ở Tâm (Yin-Yang Samsara Compass)
        drawYinYangCompass(
            center = center,
            radius = 38.dp.toPx(),
            compassAngle = compassAngle,
            cosmicPulse = cosmicPulse
        )
    }
}

/**
 * Vẽ Trục Luân Hồi Thái Cực ở Tâm với Kim La Bàn Xoay Vần
 */
private fun DrawScope.drawYinYangCompass(
    center: Offset,
    radius: Float,
    compassAngle: Float,
    cosmicPulse: Float
) {
    // Vòng hào quang vàng kim thái cực
    drawCircle(
        color = Color(0xFFFFD700).copy(alpha = 0.2f * cosmicPulse),
        radius = radius * 1.35f,
        center = center
    )

    // Khối viền kim loại Thái Cực
    drawCircle(
        color = Color(0xFFFFD700),
        radius = radius,
        center = center,
        style = Stroke(width = 2.5.dp.toPx())
    )

    // Nửa đen nửa trắng Thái Cực Đồ
    rotate(compassAngle, center) {
        // Nửa trắng (Dương)
        drawArc(
            color = Color(0xFFF8FAFC),
            startAngle = -90f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(center.x - radius, center.y - radius),
            size = Size(radius * 2, radius * 2)
        )
        // Nửa đen (Âm)
        drawArc(
            color = Color(0xFF0F172A),
            startAngle = 90f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(center.x - radius, center.y - radius),
            size = Size(radius * 2, radius * 2)
        )

        // Vòng cung đối ngẫu
        drawCircle(
            color = Color(0xFFF8FAFC),
            radius = radius / 2f,
            center = Offset(center.x, center.y - radius / 2f)
        )
        drawCircle(
            color = Color(0xFF0F172A),
            radius = radius / 2f,
            center = Offset(center.x, center.y + radius / 2f)
        )

        // Mắt cá Thái Cực (Âm trung hữu Dương, Dương trung hữu Âm)
        drawCircle(
            color = Color(0xFF0F172A),
            radius = radius / 6f,
            center = Offset(center.x, center.y - radius / 2f)
        )
        drawCircle(
            color = Color(0xFFF8FAFC),
            radius = radius / 6f,
            center = Offset(center.x, center.y + radius / 2f)
        )

        // Kim La Bàn Chỉ Hướng (Samsara Needle) vươn ra ngoài
        val needleLength = radius * 1.6f
        val needlePath = Path().apply {
            moveTo(center.x, center.y - needleLength)
            lineTo(center.x - 7.dp.toPx(), center.y - radius * 0.7f)
            lineTo(center.x + 7.dp.toPx(), center.y - radius * 0.7f)
            close()
        }
        drawPath(
            path = needlePath,
            color = Color(0xFFFF3D00)
        )
    }
}

@Composable
private fun UniverseInfoDialog(
    universe: UniverseType,
    isFirstReincarnation: Boolean,
    onEnter: () -> Unit,
    onDismiss: () -> Unit,
) {
    val themeColor = Color(universe.themeColorHex)
    val isLocked = !universe.isStarterUniverse

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(if (isLocked) Color.White else themeColor)
                )
                AppText(
                    text = universe.displayName,
                    style = LegadoTheme.typography.titleLarge,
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
                    text = universe.realmStyle,
                    style = LegadoTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = themeColor
                )
                AppText(
                    text = if (isLocked) {
                        "Vũ trụ cấp cao bị sương mù trắng che phủ hoàn toàn. Luân hồi qua nhiều kiếp để tích lũy đạo quả khai mở phong ấn!"
                    } else {
                        universe.description
                    },
                    style = LegadoTheme.typography.bodyMedium,
                    color = Color(0xFFCBD5E1)
                )
                Spacer(modifier = Modifier.height(4.dp))
                if (isFirstReincarnation) {
                    AppText(
                        text = "✧ Chuyển sinh sơ khai: Bạn được tự do chọn vũ trụ khởi đầu.",
                        style = LegadoTheme.typography.bodySmall,
                        color = Color(0xFF10B981)
                    )
                } else {
                    AppText(
                        text = "✧ Luân hồi chuyển thế: Điểm đến sẽ do Nghiệp Quả Lục Đạo dẫn lối.",
                        style = LegadoTheme.typography.bodySmall,
                        color = Color(0xFFF59E0B)
                    )
                }
                AppText(
                    text = "💡 Mẹo: Nhấp đúp chuột hoặc chạm 2 lần vào biểu tượng vũ trụ trên bản đồ để trực tiếp nhập thế.",
                    style = LegadoTheme.typography.bodySmall,
                    color = Color(0xFF94A3B8)
                )
            }
        },
        confirmButton = {
            if (!isLocked) {
                Button(
                    onClick = onEnter,
                    colors = ButtonDefaults.buttonColors(containerColor = themeColor, contentColor = Color(0xFF0F172A))
                ) {
                    Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    AppText(
                        text = if (isFirstReincarnation) "Chuyển Sinh Ngay" else "Luân Hồi Nhập Thế",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                AppText("Đóng", color = Color(0xFF94A3B8))
            }
        },
        containerColor = Color(0xFF0F172A),
        shape = RoundedCornerShape(16.dp)
    )
}
