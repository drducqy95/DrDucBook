# Phase 03: Smart Cache Merging & 1-Tap Toggle UI Control

Status: ⬜ Pending
Dependencies: Phase 02

## Objective
Xử lý triệt để xung đột giữa phụ đề đã lưu trong cache và luồng quét trực tiếp; bổ sung nút chuyển đổi 1 chạm trực quan trên UI.

## Problem Statement
1. `MediaPlayerViewModel.kt` kiểm tra nếu `cachedSubtitles.size >= 3` thì bỏ qua `startRealtimeSubtitlePipeline()`, khiến các tập phim có cache cũ bị thiếu không bao giờ được quét bổ sung tự động.
2. Nút `[AI Realtime ⚡]` trên UI hiện chỉ mở bottom sheet tùy chọn STT thay vì bật/tắt trực tiếp, gây nhầm lẫn cho người dùng.

## Implementation Steps
1. [ ] Sửa logic nạp video trong `MediaPlayerViewModel.load()`:
   - Nếu có `cachedSubtitles`: Nạp vào để hiển thị ngay lập tức (không để người dùng phải chờ).
   - ĐỒNG THỜI, nếu `autoRealtimeSubtitles` đang BẬT: VẪN KHỞI CHẠY `startRealtimeSubtitlePipeline()` để tiếp tục quét các câu thoại mới/bổ sung trong suốt quá trình phát!
   - Khi phát hiện câu thoại mới, hệ thống tự động gộp (merge & de-duplicate) vào danh sách phụ đề hiện tại và lưu cập nhật lại cache.
2. [ ] Nâng cấp nút UI `[AI Realtime ⚡]`:
   - Bấm 1 chạm: Bật hoặc Tắt trực tiếp tính năng AI Realtime (`ToggleRealtimeSubtitles(!state.isRealtimePipelining)`).
   - Nhấn giữ (Long click): Mở BottomSheet tùy chỉnh nâng cao (`ShowSttOptionsSheet(true)`).

## Test Criteria
- Mở tập phim đã có cache cũ, phụ đề cũ hiện ngay và luồng AI Realtime vẫn tiếp tục chạy để bổ sung các câu còn thiếu.
- Bấm vào nút `AI Realtime ⚡` chuyển đổi trạng thái Bật/Tắt tức thì, hiển thị thông báo Toast xác nhận rõ ràng.
