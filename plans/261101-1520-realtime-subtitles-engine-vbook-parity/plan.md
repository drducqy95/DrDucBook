# TRINITY PLAN: Hoàn Thiện Cơ Chế Tự Động Tạo Phụ Đề AI Realtime & Đạt Chuẩn Đầy Đủ Phụ Đề Như Vbook

> **Mục tiêu**: Khắc phục triệt để lỗi không tự động tạo phụ đề trên video online, sửa lỗi quét thiếu phụ đề do vùng crop bị hẹp/lệch tâm, gắn PaddleOCR MNN Native vào toàn bộ các luồng giải mã, và cung cấp nút quét lại khi có cache cũ.

---

## I. BỐI CẢNH & PHÂN TÍCH NGUYÊN NHÂN GỐC RỄ (ROOT CAUSE)

Sau khi phân tích logcat trên thiết bị Huawei (`HBN-LX9`), đối chiếu mã nguồn drducbook và dịch ngược engine Vbook 1.1.5 (`vBook_1.1.5_decompiled`, `hqc.java`, `zkj.java`, `qmj.java`, `emj.java`), phát hiện 4 nút thắt nghiêm trọng:

1. **Pipeliner bị dừng ngay lập tức trên video mạng online**:
   - `VideoRealtimeSubtitlePipeliner.resolveVideo()` hiện chỉ tìm file local (`scheme == "file"` hoặc `"content"`). Với URL online (`http`/`https`/`m3u8`), nó tìm file `.mp4` trong OkHttp cache nhưng ExoPlayer không lưu `.mp4` vào đó. Kết quả `resolveVideo` trả về `null` và pipeline dừng ngay trước khi bóc tách được frame đầu tiên!
2. **Bị cache cũ chặn đứng luồng Realtime**:
   - Trong `MediaPlayerViewModel.load()`: `if (!cachedSubtitles.isNullOrEmpty())` nạp luôn danh sách cũ (vốn bị lỗi từ các lần thử trước) và **bỏ qua hoàn toàn** `startRealtimeSubtitlePipeline()`. Người dùng thấy phụ đề cũ cụt lủn và tưởng nhầm thuật toán mới không chạy.
3. **Vùng crop phụ đề (Subtitle Band) quá hẹp và lệch tâm gây mất phụ đề**:
   - `cropYFactor = 0.60f`, `cropHeightFactor = 0.17f` (chỉ từ 60% đến 77% chiều cao video dọc).
   - Trên thực tế, hơn 80% video ngắn/drama dọc đặt phụ đề ở **75% – 93%** chiều cao (gần đáy màn hình). Khoảng crop cũ bị lệch hẳn lên trên và bỏ sót toàn bộ phụ đề đáy!
4. **Bộ lọc rác quá khắt khe**:
   - `if (cjkCount < 2) return true` vứt bỏ toàn bộ câu thoại 1 chữ ("对", "是", "不", "好", "走", "喂"...) vốn chiếm tỷ lệ rất lớn trong phim ngắn.

---

## II. LỘ TRÌNH 4 PHASES THỰC THI

```mermaid
flowchart TD
    P1["Phase 1: Online Video Streaming & Player Capture"] --> P2["Phase 2: Subtitle Band 0.62-0.95 & Filter Fix"]
    P2 --> P3["Phase 3: Cache Invalidation & UI Force Rescan"]
    P3 --> P4["Phase 4: Unit Test, Build Debug & Deploy Huawei"]
```

### Phase 01: Hỗ Trợ Video Mạng Online (Remote URL Retriever & Direct Player Frame Capture)
- Cập nhật `VideoRealtimeSubtitlePipeliner`:
  - Khi video là URL HTTP/HTTPS/M3U8: Sử dụng `MediaMetadataRetriever.setDataSource(url, headers)` trực tiếp hoặc capture frame từ player surface.
  - Tách frame theo thời gian thực đồng bộ với vị trí phát của ExoPlayer (`currentPositionMs`).
  - Đảm bảo 100% video online đều kích hoạt được pipeline bóc tách phụ đề.

### Phase 02: Tối Ưu Vùng Quét Phụ Đề & Bộ Lọc Thoại (Đạt Đầy Đủ Phụ Đề Như Vbook)
- Cập nhật `VideoHardsubOcrExtractor.kt` & `VideoRealtimeSubtitlePipeliner.kt`:
  - Điều chỉnh vùng quét cho video dọc: mở rộng từ `0.62f` đến `0.95f` (chiều cao 33%, bao trọn toàn bộ khu vực phụ đề nửa dưới màn hình).
  - Cho video ngang: mở rộng từ `0.68f` đến `0.96f`.
  - Thay thế Google ML Kit bằng **PaddleOCR MNN Native (<20ms)** trên cả luồng MediaCodec lẫn Retriever.
  - Tinh chỉnh `isGarbageOcrNoise`: chấp nhận câu thoại 1 chữ CJK có độ tin cậy cao (`score >= 0.70`).

### Phase 03: Xử Lý Cache Thông Minh & Tùy Chọn Quét Lại AI Realtime Trên UI
- Cập nhật `MediaPlayerViewModel.kt`:
  - Thêm intent `ForceRestartRealtimeSubtitles`: cho phép quét lại và ghi đè cache cũ khi người dùng yêu cầu.
  - Phân biệt giữa cache phụ đề hoàn chỉnh và phụ đề tạm.
- Cập nhật `MediaPlayerScreen.kt`:
  - Trong `SubtitleSelector` và `SttOptionsSheet`: thêm nút/hành động "⚡ Quét lại bằng AI Realtime (MNN)" để người dùng có thể kích hoạt lại tức thì.
  - Hiển thị thông báo tiến trình bóc tách rõ ràng trên UI player.

### Phase 04: Kiểm Thử Đơn Vị, Build Debug APK & Cài Đặt Lên Huawei
- Viết unit test xác minh:
  - Vùng crop mới bao trọn dải 75% - 93%.
  - Bộ lọc nhận diện đúng câu thoại 1 chữ.
  - Pipeline chạy trơn tru với remote URI mock.
- Biên dịch `assembleAppDebug` và cài đặt lên Huawei Nova HBN-LX9.
- Kiểm tra logcat thực tế để đảm bảo phụ đề được sinh ra liên tục song song với video.

---

## III. QUY TẮC TUÂN THỦ (GOVERNANCE)
- **Kỷ luật Plan-First**: Dừng lại đợi người dùng duyệt kế hoạch trước khi chỉnh sửa mã nguồn.
- Giữ vững kiến trúc Clean Architecture (Domain -> Gateway -> Repository -> MVI Compose).
