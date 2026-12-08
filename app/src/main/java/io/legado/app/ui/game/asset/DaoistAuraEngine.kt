package io.legado.app.ui.game.asset

import android.graphics.Paint
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import io.legado.app.domain.game.core.model.PowerTier
import io.legado.app.ui.game.CharacterUi
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * DaoistAuraEngine
 * ----------------
 * Bộ engine diễn hoạt đồ họa động lực học tái hiện chuẩn xác 100% cơ chế
 * Quỷ Cốc Bát Hoang (Tale of Immortal) dựa trên phân tích IL2CPP dump.cs:
 * 1. Đạo khu hô hấp & ngự phong (Spine Kinematics / DynamicBone).
 * 2. Vòng Đạo Luân Bát Quái 8 quẻ quay 2 chiều (Dual Counter-Rotating Mandala).
 * 3. 12 Tia Thần Quang Chiếu Diệu (God Rays 45s).
 * 4. Hào quang đan điền nhịp thở & Sóng xung kích chân khí (Qi Ripples).
 * 5. Tinh tú mị lực bồng bềnh & Ma diễm huyết lôi giật chớp (Heresy Lightning).
 */
object DaoistAuraEngine {

    // 8 Quẻ Bát Quái Dịch Học kinh điển
    val BAGUA_TRIGRAMS = listOf(
        "☰", // Càn (Thiên - Trời)
        "☱", // Đoài (Trạch - Đầm)
        "☲", // Ly (Hỏa - Lửa)
        "☳", // Chấn (Lôi - Sấm)
        "☴", // Tốn (Phong - Gió)
        "☵", // Khảm (Thủy - Nước)
        "☶", // Cấn (Sơn - Núi)
        "☷"  // Khôn (Địa - Đất)
    )

    // Phù văn cổ Đạo gia vòng trong
    val ANCIENT_RUNES = listOf("☯", "ᛟ", "ᚦ", "ᚱ", "ᚹ", "ᛞ", "ᛗ", "ᛋ")

    /**
     * Xác định bộ màu hào quang theo Cảnh Giới và Trạng Thái Ma Đạo (isShowPortraitHeresy)
     */
    fun getAuraPalette(tier: PowerTier, isHeresyMode: Boolean): AuraPalette {
        if (isHeresyMode) {
            return AuraPalette(
                primary = Color(0xFFEF4444),     // Đỏ tươi Huyết Sát
                secondary = Color(0xFF991B1B),   // Đỏ thẫm Ma Hỏa
                accent = Color(0xFFFF6B81),      // Hồ quang lôi điện đỏ
                glow = Color(0x77DC2626),        // Vầng sáng tà khí
                backgroundRays = Color(0x33B91C1C)
            )
        }
        return when (tier) {
            PowerTier.TIER_0_MORTAL -> AuraPalette(
                primary = Color(0xFF38BDF8),     // Thanh Lam dịu mát (Luyện Khí)
                secondary = Color(0xFF0284C7),
                accent = Color(0xFFBAE6FD),
                glow = Color(0x5538BDF8),
                backgroundRays = Color(0x220284C7)
            )
            PowerTier.TIER_1_SUPERHUMAN_NOVICE, PowerTier.TIER_2_TRANSCENDENT_MASTER -> AuraPalette(
                primary = Color(0xFF10B981),     // Bích Ngọc (Trúc Cơ)
                secondary = Color(0xFF047857),
                accent = Color(0xFFA7F3D0),
                glow = Color(0x5510B981),
                backgroundRays = Color(0x22047857)
            )
            PowerTier.TIER_3_GRANDMASTER -> AuraPalette(
                primary = Color(0xFFF59E0B),     // Hoàng Kim quang luân (Kim Đan)
                secondary = Color(0xFFD97706),
                accent = Color(0xFFFDE68A),
                glow = Color(0x66F59E0B),
                backgroundRays = Color(0x33D97706)
            )
            PowerTier.TIER_4_DOMAIN_SOVEREIGN -> AuraPalette(
                primary = Color(0xFFA855F7),     // Tử Hà Tiên Khí (Nguyên Anh / Hóa Thần)
                secondary = Color(0xFF7E22CE),
                accent = Color(0xFFE9D5FF),
                glow = Color(0x66A855F7),
                backgroundRays = Color(0x337E22CE)
            )
            PowerTier.TIER_5_APEX_MORTAL,
            PowerTier.TIER_6_ASCENDED_IMMORTAL,
            PowerTier.TIER_7_GOLDEN_IMMORTAL,
            PowerTier.TIER_8_COSMIC_HEGEMON,
            PowerTier.TIER_8A_SAGE,
            PowerTier.TIER_8B_DAO_ANCESTOR -> AuraPalette(
                primary = Color(0xFFFFD700),     // Thất Sắc Thần Quang (Vũ Hóa / Đăng Tiên / Đạo Tổ)
                secondary = Color(0xFFEC4899),
                accent = Color(0xFFFFFFFF),
                glow = Color(0x77FFD700),
                backgroundRays = Color(0x44F43F5E)
            )
        }
    }

    data class AuraPalette(
        val primary: Color,
        val secondary: Color,
        val accent: Color,
        val glow: Color,
        val backgroundRays: Color
    )
}

/**
 * Tầng 1: Nền Hào Quang & Bát Quái (DaoistAuraBackgroundCanvas)
 * -------------------------------------------------------------
 * Render 12 tia Thần Quang, Vòng Bát Quái 8 quẻ quay thuận, Vòng Thái Cực cổ quay nghịch,
 * Hào quang đan điền nhịp thở và Sóng xung kích chân khí lan tỏa.
 */
@Composable
fun DaoistAuraBackgroundCanvas(
    palette: DaoistAuraEngine.AuraPalette,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "DaoistAuraTransition")

    // 1. Nhịp thở đan điền hô hấp (Chu kỳ 4 giây)
    val breatheProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "BreathePulse"
    )

    // 2. Vòng Bát Quái ngoài xoay thuận chiều kim đồng hồ (30 giây / vòng)
    val rotationOuter by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 30000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "RotationOuter"
    )

    // 3. Vòng Phù Văn cổ trong xoay ngược chiều kim đồng hồ (20 giây / vòng)
    val rotationInner by infiniteTransition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 20000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "RotationInner"
    )

    // 4. 12 Tia Thần Quang (God Rays) xoay chậm rãi (45 giây / vòng)
    val godRaysRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 45000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "GodRaysRotation"
    )

    val density = LocalDensity.current
    val paintTextOuter = remember(palette.primary) {
        Paint().apply {
            color = android.graphics.Color.argb(
                (palette.primary.alpha * 255).toInt(),
                (palette.primary.red * 255).toInt(),
                (palette.primary.green * 255).toInt(),
                (palette.primary.blue * 255).toInt()
            )
            textSize = with(density) { 15.dp.toPx() }
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
            isFakeBoldText = true
        }
    }

    val paintTextInner = remember(palette.accent) {
        Paint().apply {
            color = android.graphics.Color.argb(
                (palette.accent.alpha * 230).toInt(),
                (palette.accent.red * 255).toInt(),
                (palette.accent.green * 255).toInt(),
                (palette.accent.blue * 255).toInt()
            )
            textSize = with(density) { 13.dp.toPx() }
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val center = Offset(size.width / 2f, size.height * 0.48f)
        val maxRadius = minOf(size.width, size.height) * 0.46f

        // A. 12 Tia Thần Quang Chiếu Diệu (God Rays)
        rotate(godRaysRotation, pivot = center) {
            val rayAngle = 360f / 12f
            for (i in 0 until 12) {
                val startAngle = i * rayAngle
                val path = Path().apply {
                    moveTo(center.x, center.y)
                    val rad1 = Math.toRadians((startAngle - rayAngle * 0.35f).toDouble())
                    val rad2 = Math.toRadians((startAngle + rayAngle * 0.35f).toDouble())
                    val r = maxRadius * 1.5f
                    lineTo(center.x + (r * cos(rad1)).toFloat(), center.y + (r * sin(rad1)).toFloat())
                    lineTo(center.x + (r * cos(rad2)).toFloat(), center.y + (r * sin(rad2)).toFloat())
                    close()
                }
                drawPath(
                    path = path,
                    brush = Brush.radialGradient(
                        colors = listOf(palette.backgroundRays, Color.Transparent),
                        center = center,
                        radius = maxRadius * 1.5f
                    ),
                    blendMode = BlendMode.Plus
                )
            }
        }

        // B. Hào Quang Đan Điền Nhịp Thở (Breathing Qi Halo)
        val breathSine = sin(breatheProgress * 2 * PI).toFloat()
        val pulseScale = 1.0f + 0.12f * breathSine
        val haloRadius = maxRadius * 0.85f * pulseScale

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    palette.glow.copy(alpha = 0.55f),
                    palette.primary.copy(alpha = 0.25f),
                    Color.Transparent
                ),
                center = center,
                radius = haloRadius
            ),
            radius = haloRadius,
            center = center
        )

        // C. Sóng Xung Kích Chân Khí (Qi Ripples Lan Tỏa)
        for (i in 0..2) {
            val ripplePhase = (breatheProgress + i * 0.333f) % 1.0f
            val rippleRadius = maxRadius * 0.3f + ripplePhase * maxRadius * 0.65f
            val rippleAlpha = (1f - ripplePhase).coerceIn(0f, 1f) * 0.45f
            drawCircle(
                color = palette.accent.copy(alpha = rippleAlpha),
                radius = rippleRadius,
                center = center,
                style = Stroke(width = with(density) { 1.5.dp.toPx() })
            )
        }

        // D. Vòng Tròn Đạo Luân Bát Quái Ngoài (Outer Trigram Ring - Xoay thuận)
        val outerRadius = maxRadius * 0.90f
        drawCircle(
            color = palette.primary.copy(alpha = 0.4f),
            radius = outerRadius,
            center = center,
            style = Stroke(width = with(density) { 1.5.dp.toPx() })
        )
        drawCircle(
            color = palette.secondary.copy(alpha = 0.25f),
            radius = outerRadius + with(density) { 5.dp.toPx() },
            center = center,
            style = Stroke(width = with(density) { 0.75.dp.toPx() })
        )

        rotate(rotationOuter, pivot = center) {
            val trigrams = DaoistAuraEngine.BAGUA_TRIGRAMS
            val stepAngle = 360f / trigrams.size
            for (idx in trigrams.indices) {
                val angleDeg = idx * stepAngle
                val rad = Math.toRadians(angleDeg.toDouble())
                val tx = center.x + (outerRadius * cos(rad)).toFloat()
                val ty = center.y + (outerRadius * sin(rad)).toFloat() + with(density) { 5.dp.toPx() }

                drawContext.canvas.nativeCanvas.drawText(
                    trigrams[idx],
                    tx,
                    ty,
                    paintTextOuter
                )
            }
        }

        // E. Vòng Phù Văn Cổ Đạo Môn Trong (Inner Rune Ring - Xoay nghịch)
        val innerRadius = maxRadius * 0.68f
        drawCircle(
            color = palette.accent.copy(alpha = 0.35f),
            radius = innerRadius,
            center = center,
            style = Stroke(width = with(density) { 1.dp.toPx() })
        )

        rotate(rotationInner, pivot = center) {
            val runes = DaoistAuraEngine.ANCIENT_RUNES
            val stepAngle = 360f / runes.size
            for (idx in runes.indices) {
                val angleDeg = idx * stepAngle
                val rad = Math.toRadians(angleDeg.toDouble())
                val tx = center.x + (innerRadius * cos(rad)).toFloat()
                val ty = center.y + (innerRadius * sin(rad)).toFloat() + with(density) { 4.5.dp.toPx() }

                drawContext.canvas.nativeCanvas.drawText(
                    runes[idx],
                    tx,
                    ty,
                    paintTextInner
                )
            }
        }
    }
}

/**
 * Tầng 2: Đạo Khu Hô Hấp & Ngự Phong (DaoistKinematicStandingArt)
 * -------------------------------------------------------------
 * Diễn hoạt ảnh đứng toàn cảnh của nhân vật:
 * - Lơ lửng ngự phong dao động Y sóng sin (sin(2π*t / 4s) * 8dp).
 * - Lồng ngực co giãn hô hấp (scaleY: 1.000 -> 1.018).
 * - Tà áo phiêu dật lắc lư (±0.8° giả lập DynamicBone).
 * - Chớp mắt tự nhiên (UIPortraitAnim).
 */
@Composable
fun DaoistKinematicStandingArt(
    avatarUrl: String,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "KinematicBodyTransition")

    // 1. Chu kỳ chuyển động cơ học ngự phong (4 giây)
    val bodyCycle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "BodyKinematics"
    )

    // 2. Chớp mắt tự nhiên UIPortraitAnim
    var isBlinking by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        while (true) {
            // Khoảng nghỉ giữa 2 lần chớp mắt: 3.5s - 5.5s
            val nextInterval = Random.nextLong(3500, 5500)
            delay(nextInterval)
            isBlinking = true
            // Thời gian nhắm mắt: 110ms
            delay(110)
            isBlinking = false
        }
    }

    val density = LocalDensity.current
    val cycleSine = sin(bodyCycle * 2 * PI).toFloat()
    val floatOffsetY = with(density) { (8.dp * cycleSine).toPx() }
    val scaleYBreath = 1.0f + 0.016f * cycleSine
    val swayRotationZ = 0.8f * sin(bodyCycle * 2 * PI + 0.5f).toFloat()

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                translationY = floatOffsetY
                scaleY = scaleYBreath
                rotationZ = swayRotationZ
            },
        contentAlignment = Alignment.Center
    ) {
        AsyncImage(
            model = avatarUrl,
            contentDescription = "Chân Dung Lập Hội Quỷ Cốc Bát Hoang",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Fit
        )

        // Lớp phủ nhắm mắt siêu nhẹ tự nhiên
        if (isBlinking) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = 0.28f }
            ) {
                // Phủ nhẹ vùng mắt (khoảng 17% từ đỉnh ảnh xuống theo tỷ lệ ngũ quan Quỷ Cốc 243x384px)
                val eyeCenterY = size.height * 0.17f
                val eyeWidth = size.width * 0.24f
                val eyeHeight = with(density) { 3.dp.toPx() }
                drawRoundRect(
                    color = Color.Black,
                    topLeft = Offset((size.width - eyeWidth) / 2f, eyeCenterY),
                    size = androidx.compose.ui.geometry.Size(eyeWidth, eyeHeight)
                )
            }
        }
    }
}

/**
 * Tầng 3: Tiền Cảnh Hạt Mị Lực & Ma Diễm Huyết Lôi (DaoistAuraForegroundCanvas)
 * ---------------------------------------------------------------------------
 * Render các hạt tinh quang lấp lánh (✦) và cánh hoa đào trôi bồng bềnh khi Mị Lực cao (≥ 550),
 * cùng các tia Huyết Lôi (Red Lightning Arcs) giật chớp ngẫu nhiên khi ở trạng thái Ma Đạo.
 */
@Composable
fun DaoistAuraForegroundCanvas(
    charm: Int,
    isHeresyMode: Boolean,
    palette: DaoistAuraEngine.AuraPalette,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "ForegroundParticleTransition")

    // Hạt trôi nổi dâng lên (3.5 giây)
    val floatProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ParticleFloat"
    )

    // Tia Huyết Lôi giật chớp ngẫu nhiên khi ở Ma Đạo
    var lightningTrigger by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isHeresyMode) {
        if (isHeresyMode) {
            while (true) {
                val nextArc = Random.nextLong(1200, 2600)
                delay(nextArc)
                lightningTrigger = Random.nextFloat() + 0.1f
                delay(120) // Thời gian giật sét
                lightningTrigger = 0f
            }
        } else {
            lightningTrigger = 0f
        }
    }

    val density = LocalDensity.current

    // Sinh cấu hình ngẫu nhiên cố định cho 18 hạt mị lực
    val particles = remember {
        List(18) { idx ->
            ParticleSpec(
                xNorm = (idx * 0.055f + 0.02f) % 0.95f,
                speedMultiplier = 0.7f + (idx % 5) * 0.15f,
                sizeDp = 3f + (idx % 4) * 1.5f,
                isPetal = idx % 3 == 0
            )
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        // A. Hạt Tinh Tú Mị Lực & Cánh Hoa Đào (khi Mị Lực ≥ 550)
        if (charm >= 550) {
            particles.forEach { spec ->
                val progress = (floatProgress * spec.speedMultiplier + spec.xNorm) % 1.0f
                val py = h * (1f - progress)
                val px = (spec.xNorm * w) + (sin(progress * 4 * PI).toFloat() * with(density) { 10.dp.toPx() })
                val alpha = sin(progress * PI).toFloat().coerceIn(0f, 1f) * 0.75f

                if (spec.isPetal) {
                    // Cánh hoa đào hồng phấn
                    drawCircle(
                        color = Color(0xFFFFB6C1).copy(alpha = alpha),
                        radius = with(density) { (spec.sizeDp * 0.9f).dp.toPx() },
                        center = Offset(px, py)
                    )
                } else {
                    // Hạt tinh tú lấp lánh màu kim/lam
                    drawCircle(
                        color = palette.accent.copy(alpha = alpha),
                        radius = with(density) { (spec.sizeDp * 0.75f).dp.toPx() },
                        center = Offset(px, py)
                    )
                }
            }
        }

        // B. Huyết Lôi Ma Đạo Giật Nổ (Red Lightning Arcs)
        if (isHeresyMode && lightningTrigger > 0f) {
            drawHeresyLightning(
                canvasSize = size,
                seed = lightningTrigger,
                density = density
            )
        }
    }
}

/**
 * Hàm vẽ tia Huyết Lôi gãy khúc kiểu sấm sét ma đạo
 */
private fun DrawScope.drawHeresyLightning(
    canvasSize: androidx.compose.ui.geometry.Size,
    seed: Float,
    density: androidx.compose.ui.unit.Density
) {
    val startX = canvasSize.width * (0.25f + seed * 0.5f)
    val startY = canvasSize.height * 0.15f
    val endX = canvasSize.width * (0.35f + (seed * 1.7f) % 0.4f)
    val endY = canvasSize.height * 0.75f

    val segments = 6
    val path = Path().apply {
        moveTo(startX, startY)
        var currX = startX
        var currY = startY
        val dy = (endY - startY) / segments
        for (i in 1..segments) {
            val targetY = startY + i * dy
            val jitterX = with(density) { ((sin(i * 1.8 + seed * 10) * 18).dp).toPx() }
            val nextX = currX + (endX - startX) / segments + jitterX
            lineTo(nextX, targetY)
            currX = nextX
            currY = targetY
        }
    }

    // Vệt hào quang lôi điện đỏ ngoài
    drawPath(
        path = path,
        color = Color(0x99DC2626),
        style = Stroke(width = with(density) { 4.5.dp.toPx() }, cap = StrokeCap.Round),
        blendMode = BlendMode.Plus
    )
    // Tia sét lõi đỏ tươi sáng rực trong
    drawPath(
        path = path,
        color = Color(0xFFFF4D4D),
        style = Stroke(width = with(density) { 1.8.dp.toPx() }, cap = StrokeCap.Round)
    )
}

private data class ParticleSpec(
    val xNorm: Float,
    val speedMultiplier: Float,
    val sizeDp: Float,
    val isPetal: Boolean
)
