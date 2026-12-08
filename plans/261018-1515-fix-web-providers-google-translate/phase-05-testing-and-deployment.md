# Phase 05: Kiểm Thử Toàn Diện, Biên Dịch APK & Cài Đặt Lên Thiết Bị Huawei

Status: ⬜ Pending
Dependencies: Phase 01, Phase 02, Phase 03, Phase 04

## Objective
Thực thi toàn bộ bộ kiểm thử tự động (Unit Tests), biên dịch bản phát hành thử nghiệm Gradle Debug APK, cài đặt trực tiếp lên thiết bị Huawei HBN-LX9 qua ADB, chụp ảnh màn hình và trích xuất logcat để xác nhận 100% các lỗi đã được xử lý triệt để.

## Implementation Steps
1. **Kiểm Thử Đơn Vị (Unit Tests)**:
   - Chạy test kiểm tra `GoogleTranslateWebClientTest` (kiểm tra xoay vòng key, singleflight coalescing, pronoun neutralizer).
   - Chạy test kiểm tra `AiRouterViewModelTest` (kiểm tra luồng `completeWebLogin` lưu token thành công khi `editor == null`).
   - Chạy test kiểm tra `TranslationConfigTest` và `AiAccountPoolManagerTest`.
2. **Kiểm Tra Biên Dịch Mã Nguồn (Compilation Gate)**:
   - Chạy lệnh `.\gradlew.bat :app:compileAppDebugKotlin` để đảm bảo không có bất kỳ lỗi cú pháp hoặc mismatch kiểu dữ liệu nào.
3. **Đóng Gói Debug APK**:
   - Chạy `./gradlew assembleAppDebug` tạo gói `app-app-arm64-v8a-debug.apk`.
4. **Triển Khai & Kiểm Chứng Trên Thiết Bị Thật (Huawei HBN-LX9)**:
   - Cài đặt APK mới nhất lên thiết bị Huawei (`adb -s 2FK0224429001286 install -r ...`).
   - Khởi chạy ứng dụng:
     - Mở Web AI -> Dán token ChatGPT Web -> Kiểm tra token được lưu và badge chuyển sang xanh 🟢.
     - Mở Muse.AI -> Kiểm tra giao diện nhập Base URL proxy và thông báo hướng dẫn vượt Cloudflare.
     - Mở WebLoginSheet -> Kiểm tra thao tác vuốt cuộn không bị giật, nút ⛶ Fullscreen và nút Dán 1 chạm + Test Token.
     - Mở Cài đặt Dịch -> Chọn Google Translate -> Mở Quản lý Pool 20 Keys và bấm Kiểm tra kết nối.
     - Vào Trình đọc sách -> Chọn chế độ Google Translate và xác nhận văn bản dịch mượt mà, xưng hô trung tính chuẩn QT.
   - Chụp ảnh màn hình live và trích xuất logcat xác nhận trạng thái hoàn tất.

## Test Criteria
- [ ] `compileAppDebugKotlin` hoàn tất thành công 100%.
- [ ] APK cài đặt thành công lên Huawei HBN-LX9 (`Success`).
- [ ] Chụp ảnh minh chứng tất cả 4 màn hình: (1) ChatGPT Web lưu token thành công; (2) Muse.AI cấu hình Base URL rõ ràng; (3) WebLoginSheet trực quan không giật; (4) Cài đặt Dịch có Quản lý Pool Google Translate 20 keys và test dịch thực tế.
