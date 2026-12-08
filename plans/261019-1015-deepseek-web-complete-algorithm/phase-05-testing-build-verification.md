# Phase 05: Unit Test, Biên Dịch APK Debug & Kiểm Thử Live

Status: ⬜ Pending
Dependencies: Phase 04

## Objective
Viết toàn bộ Unit Test cho bộ giải PoW và pipeline xử lý, thực hiện kiểm tra biên dịch Kotlin, đóng gói APK Debug, cài đặt lên thiết bị kiểm thử và xác nhận hoạt động thực tế trên giao diện Chatbot và Dịch truyện.

## Requirements

### Functional
- [ ] Unit Test `DeepSeekPowSolverTest.kt`:
  - Kiểm tra tính toán băm Keccak-256 / SHA3-256 với các test vectors chuẩn.
  - Kiểm tra hàm `solve()` tìm ra đúng `answer` với `difficulty` thực tế.
  - Kiểm tra đóng gói Base64 JSON `DeepSeekPowResponse`.
- [ ] Unit Test `DeepSeekWebHandlerTest.kt`:
  - Bổ sung mock cho `create_pow_challenge` và xác nhận header `x-ds-pow-response` xuất hiện trong request gửi đi.
  - Kiểm tra xử lý lỗi HTTP 200 JSON và chuyển đổi reasoning/content.
- [ ] Biên dịch & Build:
  - Biên dịch Kotlin: `.\gradlew.bat :app:compileAppDebugKotlin`.
  - Chạy test suite: `.\gradlew.bat test --tests "io.legado.app.data.repository.ai.*"`.
  - Đóng gói APK Debug: `.\gradlew.bat assembleAppDebug`.
- [ ] Triển khai & Xác minh:
  - Cài đặt APK lên emulator hoặc thiết bị Android.
  - Thử nghiệm gửi tin nhắn trực tiếp qua Chatbot với DeepSeek Web và xác nhận câu trả lời stream hiển thị đầy đủ trên màn hình.
  - Chụp ảnh màn hình bằng chứng thành công.
  - Upload file APK lên Google Drive & gửi báo cáo kèm link chia sẻ về Telegram group `databasedrduc`.

## Implementation Steps
1. [ ] Viết `DeepSeekPowSolverTest.kt` trong `app/src/test/java/io/legado/app/data/repository/ai/`.
2. [ ] Cập nhật `DeepSeekWebHandlerTest.kt`.
3. [ ] Chạy lệnh gradle test.
4. [ ] Build APK Debug và cài đặt qua adb.
5. [ ] Thực hiện chat kiểm thử và lưu artifact ảnh chụp màn hình.

## Files to Create/Modify
- `app/src/test/java/io/legado/app/data/repository/ai/DeepSeekPowSolverTest.kt` (Create)
- `app/src/test/java/io/legado/app/data/repository/ai/DeepSeekWebHandlerTest.kt`

## Test Criteria
- [ ] 100% Unit Tests trong package AI repository đều Passed.
- [ ] App khởi động bình thường, không crash.
- [ ] Chatbot DeepSeek Web trả lời mượt mà, bóc tách suy nghĩ CoT và nội dung rõ ràng.
