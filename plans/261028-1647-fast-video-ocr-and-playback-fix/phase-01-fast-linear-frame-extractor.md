# Phase 01: Fast Linear Frame Extractor (Hardware Accelerated)

Status: ⬜ Pending
Dependencies: None

## 1. Objective
Chuyển đổi hoàn toàn cơ chế lấy khung hình từ `MediaMetadataRetriever` (tốn 18 phút) sang **Linear Hardware Decoding** bằng `MediaExtractor` + `MediaCodec` + `ImageReader`:
- Tốc độ xử lý: từ 18 phút xuống còn **3 - 6 giây** cho tập phim 144s.
- Lấy mẫu chính xác theo thời gian `presentationTimeUs` thực tế của frame.
- Cung cấp cơ chế tự động fallback về `MediaMetadataRetriever` nếu thiết bị gặp lỗi codec lạ.

## 2. Requirements

### Functional
- Đọc video file qua `MediaExtractor`, chọn video track (`video/avc`, `video/hevc`).
- Khởi tạo `MediaCodec.createDecoderByType(mime)`.
- Sử dụng `ImageReader` hoặc giải mã tuần tự trực tiếp:
  - Nếu `presentationTimeUs >= nextTargetTimeUs`: kết xuất frame, crop vùng phụ đề (60%-77% cho video dọc, 70%-95% cho video ngang), đưa vào ML Kit.
  - Nếu `presentationTimeUs < nextTargetTimeUs`: gọi `codec.releaseOutputBuffer(index, false)` để bỏ qua ngay trong 0.001ms.
- Tốc độ quét: $sampleIntervalMs = 1000ms$ (1 giây / frame) $\rightarrow$ chỉ 144 frame cho 144s.
- Hỗ trợ hủy tác vụ ngay lập tức (`isActive` check) khi người dùng bấm Hủy hoặc thoát màn hình.

### Non-Functional
- Tiết kiệm RAM: Không giữ Bitmap trong bộ nhớ, tái chế ngay sau khi OCR.
- Tiết kiệm CPU: Không seek giật lùi, tận dụng phần cứng giải mã GPU/VPU của SoC.

## 3. Files to Modify
- `app/src/main/java/io/legado/app/help/media/subtitle/VideoHardsubOcrExtractor.kt`

## 4. Test Criteria
- Thời gian bóc tách toàn bộ Tập 2 (144s) trên LDPlayer giảm xuống dưới 10 giây.
- Bóc tách đầy đủ 20+ câu thoại.
