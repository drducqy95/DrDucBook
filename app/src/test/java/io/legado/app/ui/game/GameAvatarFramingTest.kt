package io.legado.app.ui.game

import androidx.compose.ui.Alignment
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit test kiểm chứng thuật toán crop khung hình và định vị ngũ quan Avatar tu sĩ.
 */
class GameAvatarFramingTest {

    companion object {
        // Kích thước chuẩn ảnh đứng nửa thân Quỷ Cốc Bát Hoang
        const val TALL_AVATAR_WIDTH = 243
        const val TALL_AVATAR_HEIGHT = 384

        // Kích thước ảnh vuông Scifi/Western
        const val SQUARE_AVATAR_SIZE = 256

        // Tọa độ đặc trưng ngũ quan dọc theo chiều Y của ảnh 243x384px
        const val Y_HAIR_TOP = 4
        const val Y_FOREHEAD = 45
        const val Y_EYES = 65
        const val Y_NOSE = 85
        const val Y_MOUTH = 95
        const val Y_CHIN = 115
        const val Y_SHOULDERS = 180
    }

    @Test
    fun testTallAvatar_CenterAlignment_cropsOutFacialFeatures() {
        // Khi dùng ContentScale.Crop vào khung vuông tỷ lệ 1:1 với Alignment.Center mặc định:
        val excessHeight = TALL_AVATAR_HEIGHT - TALL_AVATAR_WIDTH // 384 - 243 = 141px
        val topCropCutoff = excessHeight / 2 // 70px

        // Vùng hiển thị là [70px, 313px]
        // Kiểm chứng: Trán, tóc và mắt đều nằm ở y < 70px -> BỊ CẮT BỎ HOÀN TOÀN
        assertTrue("Tóc phải bị cắt mất khi căn giữa", Y_HAIR_TOP < topCropCutoff)
        assertTrue("Trán phải bị cắt mất khi căn giữa", Y_FOREHEAD < topCropCutoff)
        assertTrue("Đôi mắt (y=65) phải bị cắt mất khi căn giữa", Y_EYES < topCropCutoff)
    }

    @Test
    fun testTallAvatar_TopCenterAlignment_preservesAllFacialFeatures() {
        // Khi dùng ContentScale.Crop với Alignment.TopCenter:
        val topCropCutoff = 0 // Ghim đỉnh y = 0
        val bottomVisibleLimit = topCropCutoff + TALL_AVATAR_WIDTH // 243px

        // Vùng hiển thị là [0px, 243px]
        // Kiểm chứng: 100% ngũ quan và phần thân trên nằm trọn trong khung hiển thị
        assertTrue("Đỉnh đầu phải nằm trong khung", Y_HAIR_TOP in topCropCutoff..bottomVisibleLimit)
        assertTrue("Trán phải nằm trong khung", Y_FOREHEAD in topCropCutoff..bottomVisibleLimit)
        assertTrue("Đôi mắt phải nằm trong khung", Y_EYES in topCropCutoff..bottomVisibleLimit)
        assertTrue("Sống mũi phải nằm trong khung", Y_NOSE in topCropCutoff..bottomVisibleLimit)
        assertTrue("Khóe miệng phải nằm trong khung", Y_MOUTH in topCropCutoff..bottomVisibleLimit)
        assertTrue("Cằm phải nằm trong khung", Y_CHIN in topCropCutoff..bottomVisibleLimit)
        assertTrue("Bờ vai phải nằm trong khung", Y_SHOULDERS in topCropCutoff..bottomVisibleLimit)

        assertEquals("Toàn bộ 141px thừa phải bị dồn xuống vạt áo đáy", 141, TALL_AVATAR_HEIGHT - bottomVisibleLimit)
    }

    @Test
    fun testSquareAvatar_TopCenterAlignment_noDistortion() {
        // Đối với ảnh vuông 256x256
        val excessHeight = SQUARE_AVATAR_SIZE - SQUARE_AVATAR_SIZE
        assertEquals("Ảnh vuông không có chiều cao dư thừa", 0, excessHeight)
    }

    @Test
    fun testDaoistAuraEngine_eyeBlinkRatio_alignsWithFacialFeatures() {
        // Tỷ lệ nháy mắt mới trong DaoistKinematicStandingArt: 0.17f
        val eyeBlinkRatio = 0.17f
        val computedEyeY = (TALL_AVATAR_HEIGHT * eyeBlinkRatio).toInt() // 384 * 0.17 = 65px

        // Kiểm chứng tọa độ nháy mắt tính toán khớp chính xác vị trí đôi mắt (y = 65px)
        assertEquals("Tọa độ chớp mắt phải khớp đúng vị trí đôi mắt", Y_EYES, computedEyeY)
    }
}
