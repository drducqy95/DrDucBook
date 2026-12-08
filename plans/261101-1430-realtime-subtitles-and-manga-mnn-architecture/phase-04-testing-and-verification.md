# Phase 04: Kiểm Thử Tích Hợp & Xác Minh Benchmark

Status: ⬜ Pending
Dependencies: Phase 03

## Objective
Kiểm thử toàn diện các luồng: Unit test thuật toán `e2d`, test sliding window subtitle pipeliner, compile check `:app:compileAppDebugKotlin`, đóng gói APK debug mới và kiểm tra trên thiết bị thực tế.

## Implementation Steps
1. [ ] **Unit Tests**:
   - Viết Unit test cho thuật toán gom cụm `e2d`: phân loại dòng đứng/ngang, điều kiện ghép bóng thoại, tách trang đôi.
   - Viết Unit test cho `VideoRealtimeSubtitlePipeliner`: mô phỏng cửa sổ trích xuất 0s-15s, kiểm tra emit cue tức thì khi tua video.
2. [ ] **Compile Check**:
   - Chạy `.\gradlew.bat :app:compileAppDebugKotlin` xác nhận không có lỗi cú pháp hay cảnh báo không mong muốn.
   - Chạy `.\gradlew.bat :app:testAppDebugUnitTest` xác nhận vượt qua toàn bộ unit tests.
3. [ ] **Cập nhật Trinity State**:
   - Cập nhật `project_progress.json` đánh dấu hoàn thành Milestone `P149`.

## Test Criteria
- Toàn bộ unit tests PASSED.
- Biên dịch thành công 100%.
- Không có lỗi rò rỉ bộ nhớ hoặc đơ giật UI khi cuộn truyện tranh hoặc tua video.
