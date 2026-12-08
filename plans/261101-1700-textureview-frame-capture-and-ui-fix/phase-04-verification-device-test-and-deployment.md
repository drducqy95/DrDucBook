# Phase 04: Kiểm Thử, Build Debug & Deploy Huawei

## Mục tiêu
Biên dịch không lỗi, cài đặt lên thiết bị Huawei Nova (`2FK0224429001286`) và kiểm chứng trực tiếp phụ đề bóc tách theo thời gian thực trên video trực tuyến.

## Các bước thực hiện
1. **Kiểm tra biên dịch**:
   `.\gradlew.bat :app:compileAppDebugKotlin`
2. **Đóng gói APK Debug**:
   `.\gradlew.bat assembleAppDebug`
3. **Cài đặt lên điện thoại Huawei**:
   `adb -s 2FK0224429001286 install -r "app\build\outputs\apk\app\debug\app-app-arm64-v8a-debug.apk"`
4. **Khởi chạy & Giám sát Logcat**:
   `adb -s 2FK0224429001286 logcat -s VRealtimeSub:I MediaPlayerViewModel:I`
5. **Đánh giá kết quả**:
   - Giao diện điều khiển hiển thị chuẩn đẹp, không còn cột dọc lỗi.
   - Khi video phát, logcat in ra các dòng trích xuất PaddleOCR MNN và QuickTranslator dịch tiếng Việt liên tục theo từng giây video.
