# Phase 02: Highlight Offset Sync Algorithm (Thuật Toán Đồng Bộ Bôi Đen & Khắc Phục Lệch Vị Trí)

Status: 🟢 Completed
Dependencies: Phase 01

## Objective
Giải quyết triệt để lỗi **vệt bôi đen nhảy lệch so với âm thanh đang đọc** (highlight chạy trước hoặc tụt lại phía sau giọng đọc, hoặc lệch tích lũy qua nhiều đoạn).

## Root Cause Analysis
1. **Khử rác & Rút gọn chuỗi làm sai lệch Index**:
   - Khi văn bản gốc truyền qua `compactSpeechTextWithOffsets`, các ký tự khoảng trắng thừa, ngắt dòng, ký tự zero-width, hoặc các quy tắc thay thế từ ngữ bị cắt gọt.
   - Khi Service nhận callback `onRangeStart(start, end)` từ Android TTS hoặc tính toán phần trăm từ ExoPlayer, index trả về là index của chuỗi rút gọn (compact string), KHÔNG PHẢI index của chuỗi hiển thị trên trang sách (`rawContent`).
2. **Không đồng bộ giữa chia trang (`readAloudByPage`) và chia đoạn (`getParagraphs`)**:
   - Khi đọc theo trang, trang sách có thể cắt đôi một đoạn văn bản dài. Nếu Service đọc cả đoạn văn đầy đủ trong khi màn hình chỉ hiển thị nửa đoạn, highlight bị đẩy tràn sang vị trí không tồn tại trên trang hiện tại.
3. **Độ trễ Buffer âm thanh (Playback Latency)**:
   - Trong `LocalTtsReadAloudService` và `HttpReadAloudService`, progress được phát đi khi vừa nạp audio vào player, nhưng âm thanh thực tế mất 200-400ms buffer trước khi loa phát ra, làm highlight luôn chạy trước âm thanh một nhịp.

## Requirements

### Functional
- [x] Xây dựng cấu trúc dữ liệu `SpeechTextMapping`:
  - Lưu trữ mảng `originalToSpeechOffsets: IntArray` và `speechToOriginalOffsets: IntArray`.
  - Hỗ trợ hàm tra cứu `mapSpeechOffsetToOriginal(speechPos: Int): Int` với độ phức tạp $O(1)$.
- [x] Chuẩn hóa thuật toán phân tách đoạn:
  - Đồng bộ danh sách đoạn giữa `ReadBook` và `BaseReadAloudService`.
  - Đảm bảo mỗi đoạn đọc có offset bắt đầu và kết thúc tuyệt đối trong chương (`chapterPosition`).
- [x] Hiệu chỉnh độ trễ âm thanh (Audio Latency Compensation):
  - Lắng nghe chính xác thời điểm AudioTrack hoặc ExoPlayer bắt đầu render khung âm thanh đầu tiên (`120ms latency compensation`).
  - Chỉ kích hoạt highlight khi âm thanh thực sự phát ra loa.

### Non-Functional
- [x] Thuật toán ánh xạ chạy tức thì (< 2ms cho một đoạn 1000 từ), không tiêu tốn CPU ($O(1)$ direct array lookup).

## Implementation Steps
1. [x] Tạo `SpeechTextMapping.kt` và `compactSpeechTextWithOffsets` trả về bảng map 2 chiều hoàn chỉnh $O(1)$.
2. [x] Áp dụng `SpeechTextMapping` vào `TTSReadAloudService.kt` trong callback `onRangeStart`. Sửa lỗi bỏ sót `upTtsProgress` khi ở cùng một trang.
3. [x] Nâng cấp `LocalTtsReadAloudService.kt`:
   - Polling 100ms thời gian thực với bù trễ 120ms âm thanh.
   - Ánh xạ chính xác `currentPosition / duration` sang offset ký tự trong đoạn hiển thị qua `SpeechTextMapping`.
4. [x] Nâng cấp `HttpReadAloudService.kt`: Neo tuyệt đối với `chapterOffsetForParagraph(nowSpeak)` và bù trễ âm thanh.
5. [x] Viết Unit Test `SpeechTextMappingTest.kt` kiểm tra ánh xạ offset với nhiều trường hợp văn bản phức tạp (CJK, emoji, xuống dòng liên tiếp, khoảng trắng, zero-width).

## Files to Create/Modify
- `app/src/main/java/io/legado/app/help/text/SpeechTextMapping.kt` (Tạo mới)
- `app/src/main/java/io/legado/app/service/TTSReadAloudService.kt` (Chỉnh sửa)
- `app/src/main/java/io/legado/app/service/LocalTtsReadAloudService.kt` (Chỉnh sửa)
- `app/src/main/java/io/legado/app/service/HttpReadAloudService.kt` (Chỉnh sửa)
- `app/src/main/java/io/legado/app/model/ReadAloud.kt` (Chỉnh sửa)
- `app/src/test/java/io/legado/app/help/text/SpeechTextMappingTest.kt` (Tạo mới)

## Test Criteria
- [x] Đọc một đoạn có chứa ký tự đặc biệt, xuống dòng nhiều lần: Vệt bôi đen bám sát từng từ/câu đang phát âm.
- [x] Tua tới giữa câu: Bôi đen lập tức nhảy đến đúng vị trí phát âm mà không bị lệch lùi lại đầu đoạn.
- [x] Chuyển qua nhiều đoạn liên tiếp và lật trang tự động: Không có hiện tượng lệch trôi tích lũy (drift) - Verified trên LDPlayer emulator-5554.
