# Phase 05: TTS Word Replace & Pronunciation Dict (Từ Điển Phát Âm & Bộ Lọc Khử Rác TTS Chuyên Biệt)

Status: ⬜ Pending
Dependencies: Phase 02, Phase 04

## Objective
Xây dựng cơ sở dữ liệu và công cụ tiền xử lý **Từ điển Phát âm chuyên biệt cho TTS** (tương tự bảng `DbTTSWord` và `isInsertDefaultSkipWord` trong vBook) để khắc phục tình trạng phát âm sai số năm, từ viết tắt, tên riêng nước ngoài, hoặc đọc phải các ký tự rác trên web/chương truyện mà không làm ảnh hưởng đến văn bản đọc bằng mắt thường.

## Requirements

### Functional
- [ ] **Room DB Entity `TtsWordReplace`**:
  - `id: Long` (Auto-increment)
  - `word: String` (Từ/Cụm từ gốc hoặc Regex)
  - `replace: String` (Cách phát âm thay thế hoặc để rỗng để xóa bỏ)
  - `isRegex: Boolean` (Có phải biểu thức chính quy hay không)
  - `ignoreCase: Boolean` (Bỏ qua hoa thường)
  - `isEnabled: Boolean` (Bật/Tắt)
  - `order: Int` (Thứ tự ưu tiên xử lý)
- [ ] **Danh mục tiền xử lý mặc định (`DefaultTtsFilter`)**:
  - Tự động nhận diện và khử: Link web (`http...`, `www...`), các dấu phân cách rác (`---`, `***`, `===`), emoji biểu cảm, ký tự watermark lặp lại.
  - Chuyển đổi số năm thông minh (ví dụ: `2024` thành `hai không hai tư` hoặc `năm hai nghìn không trăm hai mươi tư` tùy ngữ cảnh).
  - Tùy chọn nút "Nạp quy tắc mẫu mặc định" trong cài đặt.
- [ ] **Tích hợp vào Pipeline `ReadAloud.kt`**:
  - Thực thi quy tắc thay thế âm đọc ngay trước khi gửi chuỗi âm thanh vào bất kỳ Service nào (`TTSReadAloudService`, `HttpReadAloudService`, `LocalTtsReadAloudService`).
  - Phối hợp với `SpeechTextMapping` (Phase 02) để không làm lệch vệt bôi đen hiển thị.
- [ ] **Giao diện Quản trị Từ điển Phát âm trong Cài đặt TTS**:
  - Tab / Màn hình con "Từ điển Phát âm & Khử rác TTS".
  - Thêm, sửa, xóa, tìm kiếm quy tắc, bật/tắt từng từ, nhập/xuất tệp JSON/TXT.

### Non-Functional
- Tốc độ xử lý quy tắc qua Aho-Corasick hoặc Regex đã biên dịch sẵn < 5ms cho toàn bộ chương.

## Implementation Steps
1. [ ] Tạo Room Entity `TtsWordReplace.kt` và DAO `TtsWordReplaceDao.kt`.
2. [ ] Thêm vào `AppDatabase` và viết Room Migration (version 106).
3. [ ] Xây dựng `TtsTextPreprocessor.kt`: Xử lý thay thế từ và khử rác, trả về văn bản tổng hợp giọng đọc.
4. [ ] Xây dựng Composable `TtsWordReplaceScreen.kt` và ViewModel trong tab Cài đặt TTS.
5. [ ] Viết Unit Test kiểm tra tính năng thay thế và lọc bỏ rác.

## Files to Create/Modify
- `app/src/main/java/io/legado/app/data/entities/TtsWordReplace.kt` (Tạo mới)
- `app/src/main/java/io/legado/app/data/dao/TtsWordReplaceDao.kt` (Tạo mới)
- `app/src/main/java/io/legado/app/data/AppDatabase.kt` (Chỉnh sửa)
- `app/src/main/java/io/legado/app/help/tts/TtsTextPreprocessor.kt` (Tạo mới)
- `app/src/main/java/io/legado/app/ui/config/tts/replace/TtsWordReplaceScreen.kt` (Tạo mới)
- `app/src/main/java/io/legado/app/ui/config/tts/replace/TtsWordReplaceViewModel.kt` (Tạo mới)
- `app/src/main/java/io/legado/app/model/ReadAloud.kt` (Chỉnh sửa)
- `app/src/test/java/io/legado/app/help/tts/TtsTextPreprocessorTest.kt` (Tạo mới)

## Test Criteria
- [ ] Thêm quy tắc: `DrDuc` -> `Bác sĩ Đức`, `2024` -> `hai không hai tư`: TTS phát âm chuẩn theo từ thay thế.
- [ ] Văn bản chứa link `https://truyen...`: TTS bỏ qua không đọc xướng địa chỉ web.
- [ ] Văn bản trên màn hình đọc chữ vẫn giữ nguyên `DrDuc` và link web, không bị biến dạng.
