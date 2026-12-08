package io.legado.app.ui.game.widget

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage

/**
 * Component hiển thị Avatar chuẩn hóa cho toàn bộ module Game (Tu Chân / Bát Hoang / Đa Vũ Trụ).
 *
 * ĐẶC TÍNH QUAN TRỌNG:
 * Mặc định sử dụng [Alignment.TopCenter] để ghim đỉnh ảnh vào mép trên khung hình.
 * Điều này triệt tiêu 100% hiện tượng các ảnh tu sĩ tỷ lệ đứng 243x384 (1:1.58) bị cắt mất
 * đầu/mắt/mũi/miệng khi hiển thị trong khung hình vuông/tròn tỷ lệ 1:1.
 */
@Composable
fun GameAvatar(
    avatarUrl: String,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    border: BorderStroke? = null,
    shape: Shape = CircleShape,
    backgroundColor: Color = Color(0xFF1E293B),
    alignment: Alignment = Alignment.TopCenter,
    contentScale: ContentScale = ContentScale.Crop,
    onClick: (() -> Unit)? = null
) {
    val boxModifier = modifier
        .clip(shape)
        .background(backgroundColor)
        .then(if (border != null) Modifier.border(border, shape) else Modifier)
        .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)

    Box(
        modifier = boxModifier,
        contentAlignment = Alignment.Center
    ) {
        if (avatarUrl.isNotBlank()) {
            AsyncImage(
                model = avatarUrl,
                contentDescription = contentDescription,
                modifier = Modifier.fillMaxSize(),
                contentScale = contentScale,
                alignment = alignment
            )
        }
    }
}

/**
 * Overload tiện lợi nhận trực tiếp borderColor và borderWidth
 */
@Composable
fun GameAvatar(
    avatarUrl: String,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    borderColor: Color,
    borderWidth: Dp = 2.dp,
    shape: Shape = CircleShape,
    backgroundColor: Color = Color(0xFF1E293B),
    alignment: Alignment = Alignment.TopCenter,
    contentScale: ContentScale = ContentScale.Crop,
    onClick: (() -> Unit)? = null
) {
    GameAvatar(
        avatarUrl = avatarUrl,
        modifier = modifier,
        contentDescription = contentDescription,
        border = BorderStroke(borderWidth, borderColor),
        shape = shape,
        backgroundColor = backgroundColor,
        alignment = alignment,
        contentScale = contentScale,
        onClick = onClick
    )
}
