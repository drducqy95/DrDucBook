# Plan: Khắc Phục Lỗi Tạo Phụ Đề & Bóc Tách Phụ Đề Cứng (Video Hardsub OCR)

Created: 2026-10-28T15:05:00+07:00
Status: 🟡 In Progress
Author: Trinity Architect

## 1. Overview
Khắc phục triệt để lỗi không tạo được phụ đề trong trình phát Media Player của app:
1. Sửa vùng Crop tọa độ nhận dạng phụ đề cứng (Video Hardsub OCR) cho phim ngắn dọc 9:16 (từ 73% xuống đúng dải 62% - 73%).
2. Khử nhiễu thông minh các đạo cụ (vé số, tờ rơi, bảng hiệu) nằm ngoài dải thoại.
3. Hỗ trợ xoay video chuẩn (`METADATA_KEY_VIDEO_ROTATION`).
4. Tối ưu thuật toán lấy frame `MediaMetadataRetriever` đảm bảo tốc độ bóc tách nhanh (3-5s cho tập 90s) nhưng không bị mất mốc thoại.
5. Cung cấp cơ chế Auto-Fallback sang STT Audio (Whisper / Sherpa-ONNX) nếu video không có phụ đề cứng in sẵn.
6. Cải thiện UX/UI thông báo tiến trình và kết quả rõ ràng, thân thiện cho người dùng.

## 2. Báo Cáo Nguyên Nhân Gốc Rễ & Giải Pháp Hoàn Chỉnh (Root Cause Analysis & Universal Solution)

### A. Nguyên nhân không bóc tách được hết phụ đề & lệch thời điểm (Tập 2):
1. **Lỗi `OPTION_CLOSEST_SYNC` (Keyframe Snapping):**
   - Video MP4 web stream của Hongguo chỉ có Keyframe (I-frame) mỗi 2-4 giây.
   - Khi gọi `retriever.getScaledFrameAtTime(..., OPTION_CLOSEST_SYNC, ...)`, API này luôn nhảy cóc tới I-frame gần nhất và bỏ qua toàn bộ P-frame/B-frame ở giữa.
   - Hậu quả: Toàn bộ các câu thoại ngắn xuất hiện ở P/B-frame bị bỏ qua (chỉ bắt được 5 câu/144s). Mốc thời gian bị nhảy cóc trước hoặc sau 1.5s - 2.5s (ví dụ câu "难道" xuất hiện lúc 24.0s bị gán mốc 22.0s do I-frame nằm ở 22.0s).
   - **Giải pháp:** Đổi sang `OPTION_CLOSEST` làm phương thức giải mã chính (với scale down $360..540 \times 640..960$ để giữ tốc độ siêu nhanh 25ms/frame).

2. **Lỗi dải Crop chưa thích nghi video ngang & cắt cụt chân chữ Hán:**
   - Trong Tập 1, phụ đề nằm ở $64.5\% - 69.5\%$.
   - Trong Tập 2, phụ đề nằm ở $69.2\% - 73.9\%$.
   - Dải crop cũ cố định dừng ở $73.0\%$ đã chém đứt nét dưới của các chữ Hán (`了`, `活`, `瘸`, `腿`), khiến OCR nhận dạng thiếu chữ.
   - Đồng thời, video chiều ngang (16:9, 21:9 cinemascope) có phụ đề ở dải $70\% - 95\%$ (thanh đen letterbox hoặc mép dưới), không thể dùng chung dải của video dọc.

3. **Cơ chế Crop thích ứng toàn diện (Universal Adaptive Crop):**
   - Tự động phát hiện tỷ lệ khung hình (`aspectRatio = width / height`):
     - **Portrait ($9:16$, $aspect < 0.75$):** $60\% - 77\%$ chiều cao (phủ trọn cả Tập 1 lẫn Tập 2, không bao giờ bị cắt chân chữ).
     - **Landscape ($16:9$, $21:9$, $aspect > 1.33$):** $70\% - 95\%$ chiều cao (phủ cả phụ đề thường và phụ đề letterbox cinemascope).
     - **Square / Trung gian ($4:3$, $1:1$):** $66\% - 90\%$ chiều cao.
   - Giữ nguyên tỷ lệ chiều rộng/chiều cao khi scale down khung hình (`scaleFactor = 1, 2, 4`), triệt tiêu méo mó hình học.

4. **Căn chuẩn mốc thời gian phụ đề:**
   - Đặt `stepMs = 600ms` cho video ngắn (< 3 phút).
   - `currentStart = item.timeMs` (không trừ nửa bước nhảy).
   - `currentEnd = item.timeMs + stepMs`.
   - `finalEnd = maxOf(currentEnd, safeMinEnd).coerceAtMost(nextItem.timeMs)`.
   - Kết quả: Khi nhân vật mở miệng nói, phụ đề lập tức hiện ra, không bao giờ hiện sớm trước khi nói.

---

## 3. Các Phases Thực Hiện

| Phase | Tên Phase | Nội dung chính | Trạng thái |
|---|---|---|---|
| 01 | **Calibration & Crop Tuning** | Căn chỉnh dải Crop OCR chuẩn: dọc 9:16 (62% - 73%), ngang 16:9 (78% - 92%); xử lý rotation metadata | ⬜ Pending |
| 02 | **Extraction Engine Optimization** | Tối ưu thuật toán quét frame (adaptive step 800ms, fallback hybrid sync); khử nhiễu Text | ⬜ Pending |
| 03 | **Auto Fallback & UX Feedback** | ViewModel tự động chuyển sang STT Audio nếu OCR không có text; cải thiện dialog/toast thông báo | ⬜ Pending |
| 04 | **End-to-End Verification** | Xóa cache cũ, build APK, cài đặt lên LDPlayer emulator-5554, quét phụ đề Tập 1 & 2, kiểm tra khớp timeline | ⬜ Pending |

---

## 4. Chi Tiết Từng Phase

### Phase 01: Calibration & Crop Tuning
- **Files:** `app/src/main/java/io/legado/app/help/media/subtitle/VideoHardsubOcrExtractor.kt`
- **Nội dung:**
  - Kiểm tra `METADATA_KEY_VIDEO_ROTATION` để xác định đúng chiều dọc/ngang khi video bị xoay 90/270 độ.
  - Video dọc (9:16): `cropY = bH * 0.62f`, `cropHeight = bH * 0.11f` (vùng 62% - 73%).
  - Video ngang (16:9): `cropY = bH * 0.78f`, `cropHeight = bH * 0.14f` (vùng 78% - 92%).
  - Chiều rộng: `cropX = bW * 0.05f`, `cropWidth = bW * 0.90f`.

### Phase 02: Extraction Engine Optimization
- **Files:** `app/src/main/java/io/legado/app/help/media/subtitle/VideoHardsubOcrExtractor.kt`
- **Nội dung:**
  - Tối ưu bước nhảy thời gian `stepMs`: 800ms cho video ngắn (< 5 phút), 1200ms cho video dài.
  - Giữ nguyên cơ chế căn giữa timestamp `(timeMs - stepMs / 2).coerceAtLeast(0L)` và `minDuration = 1000L` để phụ đề hiển thị khớp và dễ đọc.
  - Bộ lọc rác: loại bỏ watermark, icon, ký tự đặc biệt không phải câu thoại.

### Phase 03: Auto Fallback & UX Feedback
- **Files:** `app/src/main/java/io/legado/app/ui/media/player/MediaPlayerViewModel.kt`
- **Nội dung:**
  - Khi người dùng chọn chế độ `AUTO` hoặc `VIDEO_OCR`: nếu OCR trả về 0 mốc phụ đề (do video không có hardsub), tự động hỏi hoặc fallback sang nhận dạng âm thanh `sttGenerator.generate()`.
  - Cập nhật log chi tiết từng công đoạn vào `AppLog`.
  - Hiển thị Toast / Snackbar thông báo rõ kết quả: số lượng câu phụ đề đã bóc tách và dịch thành công.

### Phase 04: End-to-End Verification
- **Thao tác:**
  - Xóa cache phụ đề cũ trên máy ảo LDPlayer.
  - Compile và assemble APK debug: `./gradlew assembleAppDebug`.
  - Cài đặt APK vào emulator `emulator-5554`.
  - Mở phim Hồng Quả, bấm "Tạo STT" -> "Bóc tách phụ đề cứng (Video OCR)".
  - Chụp màn hình xác thực: tiến trình quét báo tìm thấy các mốc phụ đề, phụ đề tiếng Việt hiển thị chuẩn xác, khớp thời gian hội thoại của diễn viên.
  - Cập nhật `all_global_errors.jsonl` và `project_progress.json`.
