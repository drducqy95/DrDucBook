# Phase 03: Boundary Clamping & AABB Bubble Collision Separation

## 1. Mục Tiêu
- Đảm bảo toàn bộ Bounding Box của bóng thoại và vùng vẽ chữ nằm gọn gàng 100% trong giới hạn trang ảnh manga `[0, 0, width, height]`.
- Giải quyết triệt để hiện tượng 2 bóng thoại liền kề bị chữ đè lên nhau gây lem luốc (như trong Ảnh 4 và Ảnh 8).

## 2. Chi Tiết Thực Thi

### 2.1 Boundary Clamping (Giới Hạn Biên Toàn Diện)
- Trong `MangaTranslationOverlay.kt`:
  ```kotlin
  fun RectF.clampToBounds(maxW: Float, maxH: Float) {
      if (left < 0f) {
          right -= left
          left = 0f
      }
      if (top < 0f) {
          bottom -= top
          top = 0f
      }
      if (right > maxW) {
          left -= (right - maxW)
          right = maxW
      }
      if (bottom > maxH) {
          top -= (bottom - maxH)
          bottom = maxH
      }
      left = left.coerceIn(0f, maxW)
      right = right.coerceIn(left, maxW)
      top = top.coerceIn(0f, maxH)
      bottom = bottom.coerceIn(top, maxH)
  }
  ```
- Sau khi tính `bubbleRect = RectF(bLeft - padX, bTop - padY, bRight + padX, bBottom + padY)`, luôn gọi `bubbleRect.clampToBounds(currentPage.width.toFloat(), currentPage.height.toFloat())`.

### 2.2 AABB Bubble Collision Detection & Separation
- **Tiền xử lý danh sách bóng thoại trước khi vẽ**:
  - Tạo cấu trúc dữ liệu `PreparedBubble`:
    ```kotlin
    data class PreparedBubble(
        val translation: MangaTranslationResult,
        val rect: RectF,
        val lines: List<String>,
        val textSize: Float,
    )
    ```
  - Quét va chạm giữa các cặp bóng thoại $(i, j)$:
    - Nếu `RectF.intersects(rectA, rectB)`:
      - Tính vùng giao nhau: $\text{overlapX} = \min(A.\text{right}, B.\text{right}) - \max(A.\text{left}, B.\text{left})$.
      - Tính $\text{overlapY} = \min(A.\text{bottom}, B.\text{bottom}) - \max(A.\text{top}, B.\text{top})$.
      - Nếu độ giao cắt nhỏ (dính viền padding): Thu hẹp padding của cả 2 bóng thoại theo trục giao cắt để tách rời ranh giới (Push separation).
      - Nếu độ giao cắt lớn (2 bóng thoại thoại nối đuôi nhau): Điều chỉnh tâm vẽ chữ của bóng thoại $A$ dịch nhẹ lên trên/trái, bóng thoại $B$ dịch nhẹ xuống dưới/phải, đảm bảo các dòng chữ không bao giờ đè lên nhau.

### 2.3 Canvas Clipping Bảo Vệ Tranh Truyện
- Khi vẽ từng bóng thoại:
  ```kotlin
  canvas.save()
  // Clip vào hình bo góc của bóng thoại hoặc bubbleRect
  canvas.clipRect(bubbleRect)
  // Vẽ nền mask trắng
  canvas.drawRoundRect(bubbleRect, rx, rx, backgroundPaint)
  // Vẽ chữ
  lines.forEach { line ->
      canvas.drawText(line, centerX, baseline, textPaint)
      baseline += lineHeight
  }
  canvas.restore()
  ```
- Đảm bảo kể cả khi có ngoại lệ, chữ cũng KHÔNG THỂ văng ra ngoài ranh giới `bubbleRect`.

## 3. Tiêu Chí Nghiệm Thu (Acceptance Criteria)
- [ ] Hai bóng thoại dính nhau như trong Ảnh 8 hiển thị chữ tách biệt rõ ràng, không có chữ nào đè lên chữ nào.
- [ ] Không có tọa độ âm hoặc vượt quá độ phân giải gốc của tranh manga.
