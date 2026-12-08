package io.legado.app.ui.game.avatar

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Chế độ hiển thị của Avatar Canvas
 */
enum class AvatarRenderMode {
    HEAD_ONLY,      // Dành cho Pin bản đồ Cấp 3 và Token di chuyển Cấp 4 (Bo tròn, chỉ vẽ đầu & cổ)
    BUST,           // Dành cho Dialog tương tác và hội thoại (Từ ngực trở lên)
    FULL_PORTRAIT   // Dành cho Hồ sơ nhân vật chi tiết (Toàn thân, đầy đủ hào quang & pháp bảo)
}

/**
 * Canvas Render Avatar Phân Lớp 14 Z-Index Chuẩn Quỷ Cốc Bát Hoang
 * Tối ưu hóa 60 FPS, không dùng ảnh bitmap tĩnh lặp lại
 */
@Composable
fun LayeredAvatarCanvas(
    dna: AvatarDna,
    modifier: Modifier = Modifier,
    renderMode: AvatarRenderMode = AvatarRenderMode.HEAD_ONLY,
    size: Dp = if (renderMode == AvatarRenderMode.HEAD_ONLY) 56.dp else 120.dp
) {
    val infiniteTransition = rememberInfiniteTransition(label = "AvatarBreathing")

    // Nhịp thở và chuyển động tóc bay / phi kiếm
    val floatAnim by infiniteTransition.animateFloat(
        initialValue = -3f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "Floating"
    )

    // Xoay hào quang kiếm trận
    val rotationAnim by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "AuraRotation"
    )

    // Nhấp nháy mắt (Blink animation)
    val blinkAnim by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(150, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "Blink"
    )

    val containerModifier = if (renderMode == AvatarRenderMode.HEAD_ONLY) {
        modifier.size(size).clip(CircleShape)
    } else {
        modifier.size(size)
    }

    Box(modifier = containerModifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val cx = w / 2f
            val cy = if (renderMode == AvatarRenderMode.HEAD_ONLY) h * 0.52f else h * 0.42f
            val headRadius = w * 0.32f

            // Màu da cơ sở
            val skinColor = when (dna.skinToneId) {
                "SK1" -> Color(0xFFFFF7ED) // Bạch ngọc
                "SK2" -> Color(0xFFFDE68A) // Hoàng đạo
                "SK3" -> Color(0xFFD97706) // Bánh mật
                "SK4" -> Color(0xFFCBD5E1) // U minh tái nhợt
                else -> Color(0xFFFED7AA)
            }
            val skinShadowColor = when (dna.skinToneId) {
                "SK1" -> Color(0xFFFFEDD5)
                "SK2" -> Color(0xFFF59E0B)
                "SK3" -> Color(0xFFB45309)
                "SK4" -> Color(0xFF94A3B8)
                else -> Color(0xFFFDBA74)
            }

            // Layer 00: Hào quang phía sau (Aura Halo)
            if (renderMode != AvatarRenderMode.HEAD_ONLY && dna.auraBackHaloId != "H0") {
                drawAuraHalo(cx, cy, headRadius * 1.8f, Color(dna.auraColorHex), rotationAnim)
            }

            // Layer 01: Tóc sau (Back Hair)
            drawBackHair(cx, cy, headRadius, dna.backHairId, floatAnim)

            // Layer 02 & 03: Thân & Cổ áo sau
            if (renderMode != AvatarRenderMode.HEAD_ONLY) {
                drawBodyAndCostumeBack(cx, cy, headRadius, skinColor, Color(dna.primaryColorHex))
            } else {
                // Vẽ cổ cho HEAD_ONLY
                drawRect(
                    color = skinShadowColor,
                    topLeft = Offset(cx - headRadius * 0.35f, cy + headRadius * 0.6f),
                    size = Size(headRadius * 0.7f, headRadius * 0.6f)
                )
            }

            // Layer 04: Khuôn mặt (Face Shape)
            drawFaceShape(cx, cy, headRadius, dna.faceShapeId, skinColor, skinShadowColor)

            // Layer 05: Mắt & Đồng tử (Eyes & Blink)
            drawEyes(cx, cy, headRadius, dna.eyeShapeId, blinkAnim)

            // Layer 06: Lông mày (Eyebrows)
            drawEyebrows(cx, cy, headRadius, dna.eyebrowId)

            // Layer 07: Sống mũi (Nose)
            drawNose(cx, cy, headRadius, dna.noseId, skinShadowColor)

            // Layer 08: Môi & Râu (Mouth & Beard)
            drawMouthAndBeard(cx, cy, headRadius, dna.mouthBeardId)

            // Layer 09: Dấu ấn trán (Facial Mark)
            if (dna.facialMarkId != "FM0") {
                drawFacialMark(cx, cy, headRadius, dna.facialMarkId)
            }

            // Layer 10: Y phục mặt trước (Costume Front)
            if (renderMode != AvatarRenderMode.HEAD_ONLY) {
                drawCostumeFront(cx, cy, headRadius, Color(dna.primaryColorHex), dna.costumeId)
            }

            // Layer 11: Tóc mái & Tóc mai trước (Front Hair)
            drawFrontHair(cx, cy, headRadius, dna.frontHairId, floatAnim)

            // Layer 12: Đạo quan / Mũ miện (Headwear)
            if (dna.headwearId != "HW0") {
                drawHeadwear(cx, cy, headRadius, dna.headwearId, floatAnim)
            }

            // Layer 13: Phi kiếm / Pháp bảo huyền phù (Floating Artifact)
            if (renderMode != AvatarRenderMode.HEAD_ONLY && dna.floatingArtifactId != "A0") {
                drawFloatingArtifact(cx, cy, headRadius, dna.floatingArtifactId, floatAnim)
            }

            // Viền bo hào quang cho HEAD_ONLY
            if (renderMode == AvatarRenderMode.HEAD_ONLY) {
                drawCircle(
                    color = Color(dna.auraColorHex),
                    radius = w / 2f - 1.5f,
                    style = Stroke(width = 3f)
                )
            }
        }
    }
}

// ==========================================
// THƯ VIỆN CÁC HÀM VẼ VECTOR TỪNG LAYER
// ==========================================

private fun DrawScope.drawAuraHalo(cx: Float, cy: Float, radius: Float, auraColor: Color, rot: Float) {
    rotate(rot, pivot = Offset(cx, cy)) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(auraColor.copy(alpha = 0.45f), Color.Transparent),
                center = Offset(cx, cy),
                radius = radius
            ),
            radius = radius,
            center = Offset(cx, cy)
        )
        // 8 tia kiếm trận bát quái
        for (i in 0 until 8) {
            val angle = i * (PI / 4.0)
            val sx = cx + (radius * 0.7f * cos(angle)).toFloat()
            val sy = cy + (radius * 0.7f * sin(angle)).toFloat()
            val ex = cx + (radius * 0.95f * cos(angle)).toFloat()
            val ey = cy + (radius * 0.95f * sin(angle)).toFloat()
            drawLine(
                color = auraColor.copy(alpha = 0.75f),
                start = Offset(sx, sy),
                end = Offset(ex, ey),
                strokeWidth = 3f,
                cap = StrokeCap.Round
            )
        }
    }
}

private fun DrawScope.drawBackHair(cx: Float, cy: Float, r: Float, hairId: String, floatAnim: Float) {
    val hairColor = Color(0xFF1E293B) // Đen huyền hắc phát
    val hairPath = Path().apply {
        moveTo(cx - r * 1.05f, cy)
        cubicTo(
            cx - r * 1.2f, cy + r * 1.2f + floatAnim,
            cx - r * 0.8f, cy + r * 2.2f + floatAnim,
            cx - r * 0.4f, cy + r * 2.5f
        )
        lineTo(cx + r * 0.4f, cy + r * 2.5f)
        cubicTo(
            cx + r * 0.8f, cy + r * 2.2f + floatAnim,
            cx + r * 1.2f, cy + r * 1.2f + floatAnim,
            cx + r * 1.05f, cy
        )
        close()
    }
    drawPath(hairPath, hairColor)
}

private fun DrawScope.drawBodyAndCostumeBack(cx: Float, cy: Float, r: Float, skinColor: Color, costumeColor: Color) {
    // Cổ áo
    drawRect(
        color = skinColor,
        topLeft = Offset(cx - r * 0.35f, cy + r * 0.6f),
        size = Size(r * 0.7f, r * 0.8f)
    )
    // Vai áo sau
    val shoulderPath = Path().apply {
        moveTo(cx - r * 1.6f, cy + r * 2.5f)
        lineTo(cx - r * 0.5f, cy + r * 1.1f)
        lineTo(cx + r * 0.5f, cy + r * 1.1f)
        lineTo(cx + r * 1.6f, cy + r * 2.5f)
        close()
    }
    drawPath(shoulderPath, costumeColor.copy(alpha = 0.85f))
}

private fun DrawScope.drawFaceShape(cx: Float, cy: Float, r: Float, shapeId: String, skinColor: Color, shadowColor: Color) {
    val facePath = Path().apply {
        moveTo(cx - r * 0.85f, cy - r * 0.3f)
        cubicTo(
            cx - r * 0.95f, cy + r * 0.4f,
            cx - r * 0.6f, cy + r * 1.1f,
            cx, cy + r * 1.15f // Cằm
        )
        cubicTo(
            cx + r * 0.6f, cy + r * 1.1f,
            cx + r * 0.95f, cy + r * 0.4f,
            cx + r * 0.85f, cy - r * 0.3f
        )
        cubicTo(
            cx + r * 0.7f, cy - r * 1.05f,
            cx - r * 0.7f, cy - r * 1.05f,
            cx - r * 0.85f, cy - r * 0.3f
        )
        close()
    }
    drawPath(facePath, skinColor)
    // Bóng cằm
    drawCircle(
        color = shadowColor.copy(alpha = 0.25f),
        radius = r * 0.3f,
        center = Offset(cx, cy + r * 1.05f)
    )
}

private fun DrawScope.drawEyes(cx: Float, cy: Float, r: Float, eyeId: String, blinkFactor: Float) {
    val eyeColor = Color(0xFF0F172A)
    val pupilColor = if (eyeId == "E8") Color(0xFFEF4444) else Color(0xFF38BDF8) // Mắt đỏ ma hoặc lam
    val eyeY = cy + r * 0.05f
    val eyeSpacing = r * 0.42f
    val eyeW = r * 0.26f
    val eyeH = r * 0.16f * blinkFactor.coerceAtLeast(0.08f)

    // Mắt trái
    drawOval(
        color = Color.White,
        topLeft = Offset(cx - eyeSpacing - eyeW / 2f, eyeY - eyeH / 2f),
        size = Size(eyeW, eyeH)
    )
    drawCircle(
        color = pupilColor,
        radius = eyeH * 0.45f,
        center = Offset(cx - eyeSpacing, eyeY)
    )
    drawCircle(
        color = eyeColor,
        radius = eyeH * 0.25f,
        center = Offset(cx - eyeSpacing, eyeY)
    )

    // Mắt phải
    drawOval(
        color = Color.White,
        topLeft = Offset(cx + eyeSpacing - eyeW / 2f, eyeY - eyeH / 2f),
        size = Size(eyeW, eyeH)
    )
    drawCircle(
        color = pupilColor,
        radius = eyeH * 0.45f,
        center = Offset(cx + eyeSpacing, eyeY)
    )
    drawCircle(
        color = eyeColor,
        radius = eyeH * 0.25f,
        center = Offset(cx + eyeSpacing, eyeY)
    )
}

private fun DrawScope.drawEyebrows(cx: Float, cy: Float, r: Float, browId: String) {
    val browColor = Color(0xFF0F172A)
    val browY = cy - r * 0.18f
    val browSpacing = r * 0.42f

    // Mày trái (Kiếm mi xếch nhẹ)
    drawLine(
        color = browColor,
        start = Offset(cx - browSpacing + r * 0.18f, browY + r * 0.03f),
        end = Offset(cx - browSpacing - r * 0.18f, browY - r * 0.04f),
        strokeWidth = 3.5f,
        cap = StrokeCap.Round
    )
    // Mày phải
    drawLine(
        color = browColor,
        start = Offset(cx + browSpacing - r * 0.18f, browY + r * 0.03f),
        end = Offset(cx + browSpacing + r * 0.18f, browY - r * 0.04f),
        strokeWidth = 3.5f,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawNose(cx: Float, cy: Float, r: Float, noseId: String, shadowColor: Color) {
    val noseY = cy + r * 0.35f
    val nosePath = Path().apply {
        moveTo(cx - 2f, noseY - r * 0.15f)
        lineTo(cx + r * 0.04f, noseY)
        lineTo(cx - r * 0.06f, noseY + r * 0.04f)
    }
    drawPath(nosePath, color = shadowColor, style = Stroke(width = 2.5f, cap = StrokeCap.Round))
}

private fun DrawScope.drawMouthAndBeard(cx: Float, cy: Float, r: Float, mouthId: String) {
    val mouthY = cy + r * 0.68f
    val mouthColor = if (mouthId == "M2") Color(0xFFE11D48) else Color(0xFFBE123C) // Môi son
    // Vẽ khóe môi
    drawLine(
        color = mouthColor,
        start = Offset(cx - r * 0.16f, mouthY),
        end = Offset(cx + r * 0.16f, mouthY),
        strokeWidth = 3.5f,
        cap = StrokeCap.Round
    )

    // Nếu có râu (M4 ria mép, M5 râu dài)
    if (mouthId == "M5") {
        val beardPath = Path().apply {
            moveTo(cx - r * 0.2f, mouthY + r * 0.2f)
            cubicTo(
                cx - r * 0.15f, mouthY + r * 0.9f,
                cx + r * 0.15f, mouthY + r * 0.9f,
                cx + r * 0.2f, mouthY + r * 0.2f
            )
            close()
        }
        drawPath(beardPath, Color(0xFFE2E8F0)) // Râu trắng bạc tiên phong
    }
}

private fun DrawScope.drawFacialMark(cx: Float, cy: Float, r: Float, markId: String) {
    val markY = cy - r * 0.35f
    // Chu sa ấn đỏ rực giữa trán
    drawCircle(
        color = Color(0xFFDC2626),
        radius = r * 0.07f,
        center = Offset(cx, markY)
    )
}

private fun DrawScope.drawCostumeFront(cx: Float, cy: Float, r: Float, costumeColor: Color, costumeId: String) {
    // Vạt áo trước chéo chữ V
    val collarPath = Path().apply {
        moveTo(cx - r * 0.45f, cy + r * 0.85f)
        lineTo(cx, cy + r * 1.5f)
        lineTo(cx + r * 0.45f, cy + r * 0.85f)
        lineTo(cx + r * 1.5f, cy + r * 2.5f)
        lineTo(cx - r * 1.5f, cy + r * 2.5f)
        close()
    }
    drawPath(collarPath, costumeColor)
    // Viền cổ kim tuyến
    drawLine(
        color = Color(0xFFF59E0B),
        start = Offset(cx - r * 0.45f, cy + r * 0.85f),
        end = Offset(cx, cy + r * 1.5f),
        strokeWidth = 3f
    )
}

private fun DrawScope.drawFrontHair(cx: Float, cy: Float, r: Float, frontHairId: String, floatAnim: Float) {
    val hairColor = Color(0xFF1E293B)
    val bangPath = Path().apply {
        moveTo(cx - r * 0.95f, cy - r * 0.3f)
        // Mái chẻ ngôi tiêu sái bay nhẹ
        cubicTo(
            cx - r * 0.5f, cy - r * 0.8f,
            cx - r * 0.2f, cy - r * 0.4f,
            cx, cy - r * 0.2f + floatAnim * 0.3f
        )
        cubicTo(
            cx + r * 0.2f, cy - r * 0.4f,
            cx + r * 0.5f, cy - r * 0.8f,
            cx + r * 0.95f, cy - r * 0.3f
        )
        cubicTo(
            cx + r * 0.8f, cy - r * 1.15f,
            cx - r * 0.8f, cy - r * 1.15f,
            cx - r * 0.95f, cy - r * 0.3f
        )
        close()
    }
    drawPath(bangPath, hairColor)

    // Hai lọn tóc mai buông lơi
    val sideburnLeft = Path().apply {
        moveTo(cx - r * 0.85f, cy - r * 0.2f)
        cubicTo(cx - r * 1.0f, cy + r * 0.5f, cx - r * 0.7f, cy + r * 1.1f + floatAnim, cx - r * 0.6f, cy + r * 1.2f)
        lineTo(cx - r * 0.75f, cy + r * 0.2f)
        close()
    }
    val sideburnRight = Path().apply {
        moveTo(cx + r * 0.85f, cy - r * 0.2f)
        cubicTo(cx + r * 1.0f, cy + r * 0.5f, cx + r * 0.7f, cy + r * 1.1f + floatAnim, cx + r * 0.6f, cy + r * 1.2f)
        lineTo(cx + r * 0.75f, cy + r * 0.2f)
        close()
    }
    drawPath(sideburnLeft, hairColor)
    drawPath(sideburnRight, hairColor)
}

private fun DrawScope.drawHeadwear(cx: Float, cy: Float, r: Float, headwearId: String, floatAnim: Float) {
    // Đạo quan ngọc bích / Mũ miện
    val crownY = cy - r * 1.05f + floatAnim * 0.2f
    val crownPath = Path().apply {
        moveTo(cx - r * 0.3f, crownY)
        lineTo(cx - r * 0.2f, crownY - r * 0.4f)
        lineTo(cx, crownY - r * 0.5f)
        lineTo(cx + r * 0.2f, crownY - r * 0.4f)
        lineTo(cx + r * 0.3f, crownY)
        close()
    }
    drawPath(crownPath, Color(0xFF10B981)) // Ngọc bích
    // Trâm cài xuyên ngang
    drawLine(
        color = Color(0xFFF59E0B),
        start = Offset(cx - r * 0.45f, crownY - r * 0.2f),
        end = Offset(cx + r * 0.45f, crownY - r * 0.2f),
        strokeWidth = 3f,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawFloatingArtifact(cx: Float, cy: Float, r: Float, artifactId: String, floatAnim: Float) {
    // Phi kiếm huyền phù lơ lửng bên vai phải
    val swordX = cx + r * 1.4f
    val swordY = cy + r * 0.2f + floatAnim * 1.5f

    rotate(18f, pivot = Offset(swordX, swordY)) {
        // Lưỡi kiếm
        drawRect(
            color = Color(0xFFE2E8F0),
            topLeft = Offset(swordX - 3.5f, swordY - r * 0.9f),
            size = Size(7f, r * 1.2f)
        )
        // Chuôi kiếm
        drawRect(
            color = Color(0xFFF59E0B),
            topLeft = Offset(swordX - 10f, swordY + r * 0.3f),
            size = Size(20f, 6f)
        )
        drawLine(
            color = Color(0xFF991B1B),
            start = Offset(swordX, swordY + r * 0.36f),
            end = Offset(swordX, swordY + r * 0.65f),
            strokeWidth = 4f
        )
    }
}
