# Phase 03: Smart Prefetch Supervisor & Non-blocking Mutex

Status: ⬜ Pending
Dependencies: Phase 01, Phase 02

## 1. Objective
Tối ưu hóa pipeline nạp trước (prefetch) để không hủy bỏ công việc đang chạy dở dang, hạn chế tranh chấp khóa mutex và tránh lãng phí tài nguyên CPU.

## 2. Requirements
### Functional
- Trong `triggerPrefetchPipeline()`:
  - Kiểm tra xem `currentlyPrefetchingIndex` có đang xử lý đoạn kế tiếp hợp lệ không (`targetIndex == nowSpeak + 1` hoặc đang nằm trong cửa sổ nạp trước).
  - Nếu coroutine đang tổng hợp một đoạn trong cửa sổ lookahead: KHÔNG gọi `prefetchJob?.cancel()`, cho phép nó hoàn thành và lưu file vào cache.
  - Chỉ hủy `prefetchJob` khi người dùng chủ động tua xa (seek) sang một đoạn hoàn toàn khác cách > 3 đoạn hoặc chuyển chương.
- Đảm bảo khi file WAV được lưu vào cache, callback sẽ thông báo cho `LocalTtsReadAloudService` trên Main thread để gọi `fillQueueFromCache()` ngay lập tức.

### Non-Functional
- Giới hạn tối đa 3-4 đoạn văn nạp trước trong bộ nhớ cache để tiết kiệm dung lượng ổ đĩa.
- Thuật toán LRU tự động dọn dẹp cache cũ hơn 30 phút.

## 3. Files to Modify
- `app/src/main/java/io/legado/app/service/LocalTtsReadAloudService.kt`
- `app/src/main/java/io/legado/app/model/tts/LocalTtsSynthesis.kt`

## 4. Test Criteria
- Logcat hiển thị prefetch chạy trơn tru, không có thông báo cancellation vô cớ.
- Cửa sổ hàng đợi luôn duy trì từ 2 đến 3 đoạn văn sẵn sàng trong ExoPlayer.
