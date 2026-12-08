# Phase 03: Studio UI Overhaul: Searchable Bookshelf & Full TTS Models / Voices

Status: ⬜ Pending
Dependencies: Phase 02

## Objective
Sửa lỗi giao diện tab Tạo Sách Nói trong Studio:
1. Loại bỏ nested LazyColumn cao 160.dp, thêm tìm kiếm truyện, cho phép cuộn xem và chọn toàn bộ danh sách truyện trên giá sách.
2. Cho phép cuộn ngang danh sách Model TTS để không bị tràn màn hình cắt cụt.
3. Bỏ giới hạn `take(6)` ở danh sách giọng để hiển thị đầy đủ 100% các giọng VieNeu Nano (11 giọng preset) cùng các giọng clone của người dùng.

## Detailed Requirements

### 1. Fix Bookshelf Selection UI
- File: `app/src/main/java/io/legado/app/ui/audiobook/studio/AudiobookStudioScreen.kt`
- Hiện tại: `LazyColumn(modifier = Modifier.fillMaxWidth().height(160.dp))` nằm bên trong `LazyColumn(contentPadding = PaddingValues(16.dp))`. Điều này gây xung đột gesture cuộn trong Compose, làm người dùng không thể cuộn xem các sách bên dưới.
- Khắc phục:
  - Thêm ô tìm kiếm truyện: `bookSearchQuery` (lọc theo tên truyện hoặc tác giả).
  - Thiết kế thành phần chọn truyện trực quan:
    - Hiển thị sách đang chọn dạng Card nổi bật (Ảnh bìa, tên truyện, tác giả, số chương).
    - Nút "Đổi truyện khác" mở ra một ModalBottomSheet hoặc Dialog chọn truyện (`BookSelectionSheet`) cuộn toàn màn hình với thanh tìm kiếm nhanh.
    - Hoặc hiển thị danh sách dạng Column phẳng (không lồng LazyColumn) hiển thị tối đa 5 cuốn mới nhất kèm nút "Xem tất cả giá sách (X truyện)".

### 2. Full TTS Model Selection Row
- File: `app/src/main/java/io/legado/app/ui/audiobook/studio/AudiobookStudioScreen.kt`
- Hiện tại: `Row(horizontalArrangement = Arrangement.spacedBy(8.dp))` không có cuộn ngang nên khi có nhiều model (VieNeu Nano, Piper, Valtec, ZeroTTS...) thì các model sau bị cắt khỏi mép màn hình.
- Khắc phục:
  - Thêm `Modifier.horizontalScroll(rememberScrollState())` cho hàng Model TTS.
  - Hiển thị badge số lượng giọng bên cạnh mỗi model (ví dụ: `VieNeu Nano (11 giọng)`).

### 3. Full Voices Display (Remove `take(6)`)
- File: `app/src/main/java/io/legado/app/ui/audiobook/studio/AudiobookStudioScreen.kt`
- Hiện tại: `model.voices.take(6).forEach { voice ->` cắt bỏ toàn bộ từ giọng thứ 7 trở đi. Các giọng như Trúc Ly, Anh Khôi, Minh Quân, Mạnh Dũng và giọng clone đều bị biến mất.
- Khắc phục:
  - Xóa bỏ hoàn toàn `.take(6)`.
  - Hiển thị danh sách giọng trong một `Row` có `Modifier.horizontalScroll(rememberScrollState())` hoặc `FlowRow` tự động xuống dòng gọn gàng.
  - Gắn nhãn hoặc biểu tượng đặc biệt cho các giọng Clone tự tạo (ví dụ: `[Clone] Giọng Mỹ Linh`).

## Files to Modify
- `app/src/main/java/io/legado/app/ui/audiobook/studio/AudiobookStudioScreen.kt`
- `app/src/main/java/io/legado/app/ui/audiobook/studio/AudiobookStudioContract.kt` (nếu cần thêm state lọc sách)

## Test Criteria
- [ ] Mở tab Tạo sách nói: Có thể tìm kiếm và chọn bất kỳ truyện nào trên giá sách.
- [ ] Danh sách model TTS cuộn ngang mượt mà, thấy đầy đủ VieNeu Nano, Piper, Valtec...
- [ ] Khi chọn VieNeu Nano: Hiển thị đầy đủ tất cả các giọng (Minh Quân, Trúc Ly, Adam, Ái Hân, v.v.) và các giọng Clone, không còn bị giới hạn 6 giọng.
