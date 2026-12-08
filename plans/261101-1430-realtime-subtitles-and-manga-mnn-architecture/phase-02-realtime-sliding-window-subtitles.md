# Phase 02: Bộ Điều Phối Phụ Đề Realtime Song Song (Sliding Window)

Status: ⬜ Pending
Dependencies: Phase 01

## Objective
Xây dựng kiến trúc xử lý phụ đề theo luồng cuốn chiếu thời gian thực (Sliding Window Pipeliner), bóc tách và dịch từng chunk 10s - 15s song song với video đang chạy thay vì bắt người dùng chờ nạp toàn bộ video.

## Implementation Steps
1. [ ] **Tạo `VideoRealtimeSubtitlePipeliner.kt`**:
   - Quản lý luồng xử lý phụ đề thời gian thực theo cửa sổ trích xuất `[windowStartMs, windowEndMs]`.
   - Lắng nghe vị trí phát `playbackPositionMs` từ MediaPlayer (chu kỳ 500ms).
   - Tự động bóc tách chunk đầu tiên `0s - 15s` ngay khi phát:
     - Dùng MediaMetadataRetriever / MediaCodec lấy các khung hình trong khoảng thời gian đó.
     - Nhận diện hardsub bằng `PaddleOcrNative` MNN (<20ms/frame).
     - Đưa từng câu thoại vừa nhận diện qua `QuickTranslator` (<5ms) dịch tức thì sang tiếng Việt.
     - Cập nhật trực tiếp vào danh sách `activeSubtitleCues` để `FloatingSubtitleOverlay` hiển thị ngay từ giây đầu tiên.
2. [ ] **Cơ chế Prefetch Cuốn Chiếu**:
   - Khi video đang phát ở `5s`, pipeliner tự động nạp tiếp chunk `15s - 45s` trong nền.
   - Khi người dùng tua (Seek) đến vị trí `T`:
     - Huỷ chunk cũ đang xử lý.
     - Ưu tiên bóc tách ngay cửa sổ `[T - 1s, T + 20s]` để phụ đề xuất hiện ngay lập tức tại vị trí mới.
3. [ ] **Lưu Cache Phụ Đề Cục Bộ**:
   - Khi hoàn tất từng chunk, tự động ghi các cue vào bộ nhớ đệm SQLite / file cache để lần mở sau không cần xử lý lại.

## Files to Create/Modify
- `app/src/main/java/io/legado/app/help/media/subtitle/VideoRealtimeSubtitlePipeliner.kt`
- `app/src/main/java/io/legado/app/help/media/subtitle/VideoHardsubOcrExtractor.kt`
- `app/src/main/java/io/legado/app/ui/media/player/MediaPlayerViewModel.kt`

## Test Criteria
- Khi bấm play video, phụ đề xuất hiện ngay trong 1-2 giây đầu tiên (không cần đợi tải hết video).
- Khi tua video đến bất kỳ đoạn nào, phụ đề tại vị trí đó xuất hiện sau <1.5 giây.
