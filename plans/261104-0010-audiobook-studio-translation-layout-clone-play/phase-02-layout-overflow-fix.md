# Phase 02: Khắc Phục Lỗi Bố Cục Filter Chips & Nút Hành Động Trong Chapter Browser Sheet

**Files to modify:**
- `app/src/main/java/io/legado/app/ui/audiobook/studio/AudiobookStudioScreen.kt`

---

## 1. Mục tiêu
1. Ngăn chặn hiện tượng Filter Chip thứ 3 ("Chưa tạo (1428)") bị co hẹp thành 1 cột dọc 1 ký tự (`C\nh\nư\na...`).
2. Sửa lỗi nút hành động "Tạo 1428 chương t..." bị tràn hoặc cắt cụt văn bản.
3. Đảm bảo giao diện mục lục hiển thị đẹp mắt, cuộn ngang mượt mà trên tất cả các tỉ lệ màn hình điện thoại.

---

## 2. Chi tiết thực hiện

### 2.1 Sửa Filter Chips Row
- Hiện tại:
  ```kotlin
  Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
      FilterChip(...)
      FilterChip(...)
      FilterChip(...)
  }
  ```
- Khắc phục:
  Thêm cuộn ngang độc lập cho hàng filter chips:
  ```kotlin
  Row(
      modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
      FilterChip(...)
      FilterChip(...)
      FilterChip(...)
  }
  ```
  Nhờ đó, mỗi `FilterChip` sẽ đo đạc đúng kích thước nội dung tối thiểu của nó mà không bị ép co rút.

### 2.2 Sửa Quick Action Buttons Row
- Chuẩn hóa văn bản nút hành động ngắn gọn, rõ ràng:
  - `"Tạo $noAudioCount chương thiếu"` -> `"Tạo $noAudioCount chương còn lại"` hoặc `"Tạo $noAudioCount chương"`
  - Thêm icon nhận diện cho từng nút:
    - `"Xuất toàn bộ"` + `Icons.Default.FolderZip`
    - `"Tạo còn lại"` + `Icons.Default.AutoFixHigh`
    - `"Tạo lại tất cả"` + `Icons.Default.Refresh`
    - `"Phát toàn truyện"` + `Icons.Default.PlayArrow`
- Đảm bảo hàng nút cuộn ngang mượt mà không bao giờ bị cắt xén.
