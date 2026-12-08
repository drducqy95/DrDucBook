# Phase 04: Kiểm Thử Đơn Vị, Build Debug APK & Cài Đặt Lên Huawei

## Mục Tiêu
Kiểm thử tự động các thuật toán mới, biên dịch và xác minh trực tiếp trên thiết bị Huawei.

## Tasks Cụ Thể
- [ ] Task 4.1: Viết Unit Test `VideoSubtitleExtractionTuningTest.kt` kiểm tra:
  - Vùng crop tỷ lệ 0.62f - 0.95f bao phủ tọa độ các câu thoại đáy màn hình.
  - Hàm `isGarbageOcrNoise` giữ lại các câu thoại 1 chữ hợp lệ ("对", "好", "走").
- [ ] Task 4.2: Chạy kiểm thử đơn vị với `./gradlew.bat :app:testAppDebugUnitTest`.
- [ ] Task 4.3: Build APK debug `assembleAppDebug` và cài đặt lên Huawei Nova HBN-LX9 bằng ADB.
- [ ] Task 4.4: Theo dõi logcat xác nhận pipeline chạy trơn tru với video online và đếm số lượng câu phụ đề được phát hiện.
