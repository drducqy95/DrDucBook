# Plan: Hoàn Thiện Kiến Trúc Dịch Truyện Tranh MNN & Tự Động Tạo/Dịch Phụ Đề Realtime Song Song Video

Created: 2026-11-01T14:33:00+07:00
Status: 🟡 In Progress (Awaiting User Approval)
Target Milestone: P149

## 1. Problem Analysis & Root Cause

Dựa trên kiểm tra thực tế codebase và phản ánh của người dùng:
1. **Dịch truyện tranh (Manga Translation)**:
   - **Vấn đề 1 (Nút thắt hiệu năng PNG)**: Trong `MangaTranslationOverlayController.kt`, hàm `toOcrBytes()` nén drawable sang PNG 100% tốn tới 300ms - 800ms trên thiết bị di động, sau đó lại giải nén lại ở `MangaOcrRepository` gây lãng phí CPU/RAM nghiêm trọng.
   - **Vấn đề 2 (Thuật toán gom cụm cũ)**: `MangaReadingOrder.groupIntoBubbles` chưa áp dụng thuật toán `e2d.java` của Vbook (phân tách dòng chữ ngang vs dọc, điều kiện liên kết khoảng cách dòng `<= 2.0 * line_height`, tách đôi trang hai mặt).
   - **Vấn đề 3 (Âm thầm fallback ML Kit)**: `MangaOcrRepository` chưa đảm bảo giải nén sẵn model MNN khi người dùng vừa mở truyện, dẫn tới kiểm tra `isMnnOcrAvailable()` ban đầu bị false và âm thầm fallback sang Google ML Kit cũ; thiếu tùy chọn trong UI cho phép người dùng chọn rõ Engine (MNN Siêu Tốc vs ML Kit).
2. **Tạo phụ đề video thời gian thực (Realtime Video Subtitles)**:
   - **Vấn đề 1 (Chưa có tính năng tự động)**: Người dùng phải vào menu bấm "Tạo STT" hoặc chọn thủ công. Khi mở video (đặc biệt phim ngắn TikTok / Hồng Quả), app không tự động nhận diện và dịch ngay.
   - **Vấn đề 2 (Xử lý toàn bộ dạng khối tuần tự)**: `extractCues` và `sttGenerator` xử lý tuần tự toàn bộ video từ 0 đến cuối file, sau đó mới chạy `translate` cả tập, khiến người dùng phải chờ 15s - 30s mới có phụ đề.
   - **Cơ chế Pipelined Streaming chuẩn Vbook**: Cần cơ chế **Sliding Window Realtime**:
     - Chunk 1 (0s - 15s): Bóc tách và dịch tức thì bằng QuickTranslator (<5ms) để hiển thị phụ đề ngay từ giây đầu tiên khi video bắt đầu phát.
     - Chunk tiếp theo (15s - 45s, 45s - hết): Xử lý song song trong nền cuốn chiếu theo thanh tiến trình phát của video.
     - Tua video (Seek): Tự động ưu tiên xử lý ngay cửa sổ thời gian tại vị trí tua mới `[seekPos, seekPos + 20s]`.

---

## 2. Technical Architecture & Design

### A. Manga Pipeline Optimization
- **Trực tiếp Bitmap/IntArray**: Truyền trực tiếp `Bitmap` hoặc nén JPEG nhanh (quality 80) thay vì nén PNG 100%.
- **Preload MNN Model**: Khởi tạo và giải nén model MNN ngầm ngay khi vào `ReadMangaActivity` để không bị trễ trang đầu.
- **Thuật toán `e2d` Clustering**: Tích hợp thuật toán gom cụm bóng thoại chuẩn Vbook:
  - Phân tách dòng chữ đứng (vertical) và ngang (horizontal).
  - Ghép cụm theo độ trùng lặp trục hoành/trục tung và khoảng cách dòng `< 2.0 * height`.
- **UI Menu Truyện Tranh**: Bổ sung công tắc "Tự động dịch khi cuộn trang" và lựa chọn "Engine OCR: PaddleOCR MNN (Khuyên dùng) / Google ML Kit".

### B. Realtime Video Subtitle Streaming
- **Auto-Detect & Auto-Generate**: Khi mở video, nếu chưa có phụ đề và người dùng bật "Tự động phụ đề AI", app tự động khởi động pipeline realtime.
- **Chunked Subtitle Processor (`VideoRealtimeSubtitlePipeliner`)**:
  - Quét từng dải khung hình 10s - 15s quanh vị trí phát `playbackPositionMs`.
  - Nhận diện hardsub bằng MNN OCR (<50ms/frame).
  - Dịch ngay từng câu qua `QuickTranslator` (<5ms) và cập nhật tức thì vào `activeSubtitleCues`.
  - `FloatingSubtitleOverlay` hiển thị phụ đề nổi đồng bộ theo thời gian thực mà không làm gián đoạn việc phát video.

---

## 3. Phases Overview

| Phase | Tên Phase | Trọng tâm | Trạng thái |
|---|---|---|---|
| **01** | **Tối ưu Pipeline OCR Truyện Tranh & Thuật toán e2d** | Bỏ nén PNG thừa, tích hợp thuật toán gom bóng thoại `e2d`, preload MNN model | ⬜ Chờ duyệt |
| **02** | **Bộ Điều Phối Phụ Đề Realtime Song Song (Sliding Window)** | Tạo `VideoRealtimeSubtitlePipeliner` bóc tách và dịch từng chunk 15s song song video | ⬜ Chờ duyệt |
| **03** | **Cấu Hình Tự Động & Điều Khiển UI Player / Reader** | Bật tự động phụ đề khi mở video, thêm toggle settings trong Player & Manga Reader | ⬜ Chờ duyệt |
| **04** | **Kiểm Thử Tích Hợp & Xác Minh Benchmark** | Kiểm tra độ trễ <100ms, test seek video, test cuộn truyện tranh mượt mà | ⬜ Chờ duyệt |

---

## 4. Quick Commands
- Bắt đầu thực thi: Duyệt kế hoạch bằng phản hồi `ok` hoặc `/code`
