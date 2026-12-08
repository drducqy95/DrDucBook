# Phase 05: Biên Dịch APK, Xác Minh Kích Thước & Kiểm Thử Trên Emulator-5554

Milestone: P127  
Mục Tiêu: Xác minh kích thước APK tăng thực tế tương ứng với mô hình nhúng, cài đặt lên thiết bị, kiểm tra hiển thị dung lượng thật và chạy thử tính năng đọc & clone giọng.

---

## 1. Các Bước Thực Hiện

1. **Biên Dịch APK**:
   - Chạy lệnh Gradle biên dịch bản Debug: `.\gradlew.bat :app:assembleAppDebug`.
   - Hoặc biên dịch bản Release: `.\gradlew.bat :app:assembleAppRelease`.
2. **Kiểm Tra Kích Thước APK (APK Size Verification)**:
   - So sánh dung lượng file `.apk` trước và sau khi nhúng mô hình:
     + Trước: Debug x86_64 ~ 255 MB, Universal Release ~ 194 MB.
     + Sau: Debug x86_64 ~ 575 MB, Universal Release ~ 515 MB (tăng ~320 MB khớp với bộ trọng số).
   - Kiểm tra nội dung APK bằng script: xác nhận thư mục `assets/tts_models/vieneu_nano/` có đầy đủ 8 tệp.
3. **Cài Đặt Lên Thiết Bị LDPlayer (`emulator-5554`)**:
   - `adb install -r app/build/outputs/apk/app/debug/app-app-x86_64-debug.apk`
   - Khởi động ứng dụng `com.drducbook.app.debug`.
4. **Kiểm Tra & Xác Minh Trên Thiết Bị**:
   - Mở màn hình `Cài đặt TTS`:
     + Xác nhận "VieNeu TTS v3 Nano" hiển thị dung lượng thật: **320.8 MiB** (hoặc ~281.7 MiB), hoàn toàn không còn `0.0 MiB`.
   - Kiểm tra thư mục trên thiết bị qua adb:
     + `run-as com.drducbook.app.debug ls -lh files/tts_models/7669656e65752d6e616e6f31`
     + Xác nhận các tệp `.onnx` có kích thước thật tương ứng.
   - Thử nghiệm phát âm thanh TTS với các giọng tích hợp sẵn.
   - Chụp ảnh màn hình làm bằng chứng nghiệm thu.
