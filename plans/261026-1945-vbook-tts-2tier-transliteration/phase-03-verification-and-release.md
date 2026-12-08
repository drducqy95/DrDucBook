# Phase 03: Verification, Benchmarking & Release

Status: ⬜ Pending  
Dependencies: Phase 01, Phase 02

---

## 1. Objective

- Kiểm thử toàn diện qua bộ Unit Tests tự động (đo đạc tốc độ xử lý Tầng 1, tính chính xác của các quy tắc ngữ cảnh `km/h`, độ chính xác của từ điển Vbook 17.7k từ, bộ lọc va chạm tiếng Việt, và bộ phân tích cú pháp đa định dạng).
- Kiểm thử thực tế trên LDPlayer `emulator-5554` đang kết nối: Phát đọc trực tiếp Chương 4 truyện *Quái Vật Đồ Giám: Từ Goblin Huyết Mạch Bắt Đầu* (`com.drducbook.app.debug:tts_onnx`).
- Xác nhận các từ nhạy cảm (`FLAG`, `Lynn`, `Wenjin Trấn`, `Goblin`, `dã xà`, `rất xa`, `80 km/h`, `——`) đọc trơn tru, chuẩn ngữ điệu, không mất chữ, không crash.
- Đóng gói file APK Debug/Release arm64, upload Google Drive qua Rclone và gửi thông báo Release Card chi tiết lên Telegram Topic MyApps (@Drduc_bot).

---

## 2. Requirements

### Functional
- [ ] Chạy `./gradlew test --tests "io.legado.app.help.text.TtsWordProcessorTest"` đạt 100% PASS.
- [ ] Chạy `./gradlew test --tests "io.legado.app.model.tts.VieNeuPhonemizerTest"` đạt 100% PASS.
- [ ] Compile APK: `./gradlew assembleAppDebug` hoặc `./gradlew assembleAppNoR8`.
- [ ] Cài đặt APK lên thiết bị LDPlayer `emulator-5554` qua `adb install -r`.
- [ ] Mở truyện *Quái Vật Đồ Giám* Chương 4, kích hoạt Reader TTS và nghe kiểm tra các đoạn:
  - Đoạn 1: *"chen vào nhiều như vậy FLAG, Lynn thậm chí một trận cho là..."*
  - Đoạn 3: *"trên cây treo dã xà"* (nghe rõ `dã xà`, không phải `dã khà`).
  - Đoạn 4: *"đi ra thôn rất xa"* (nghe rõ `rất xa`, không phải `rất kha`).
  - Đoạn 9: *"Wenjin Trấn —— một tòa thu hoạch được Nam Phương Valenia..."* (nghe rõ `oen din`, ngắt nhịp thở 150ms tại em-dash).
- [ ] Giám sát Logcat của tiến trình `:tts_onnx` đảm bảo 0 lỗi nuốt âm và 0 crash native.
- [ ] Upload file APK hoàn thiện lên Google Drive qua Rclone: `rclone copy <apk_path> gdrive:DrDucBook/Builds/`.
- [ ] Gửi thông báo Telegram Release Card kèm link tải và danh sách tính năng tới Telegram topic MyApps.

---

## 3. Implementation Steps

1. **Step 1: Automated Unit Testing**
   - Chạy test suite đo tốc độ Tầng 1: Đảm bảo $< 0.1$ms trên máy chủ build.
   - Kiểm tra các assertions:
     - `TtsWordProcessor.process("80 km/h tại TP.HCM")` $\to$ `"80 ki lô mét trên giờ tại Thành phố Hồ Chí Minh"`.
     - `TtsWordProcessor.process("chen vào làng xóm rất xa")` $\to$ `"chen vào làng xóm rất xa"` (không đổi `chen` $\to$ `trần`, không đổi `xa` $\to$ `kha`).
     - `TtsWordProcessor.process("Lynn cắm FLAG trước mặt Goblin BOSS")` $\to$ `"lin cắm ph lác trước mặt góp lin bót"`.

2. **Step 2: Deployment & On-Device Testing**
   - Build và cài đặt APK lên LDPlayer:
     `.\gradlew.bat :app:assembleAppDebug`
     `adb -s emulator-5554 install -r app\build\outputs\apk\app\debug\app-app-debug.apk`
   - Dùng script điều khiển LDPlayer mở app và kiểm tra phát đọc audio thực tế.
   - Chụp màn hình tiến trình phát TTS lưu vào artifacts.

3. **Step 3: Packaging, Rclone Upload & Telegram Notification**
   - Đổi tên file APK theo chuẩn: `DrDucBook_v1.0_P133_Vbook_TTS_2Tier_Debug.apk`.
   - Upload file APK bằng Rclone và lấy link chia sẻ công khai.
   - Gửi tin nhắn qua Telegram Bot bridge (@Drduc_bot) thông báo hoàn thành Milestone P133.

---

## 4. Test Criteria

- [ ] Toàn bộ Unit Tests PASS 100%.
- [ ] Thiết bị LDPlayer phát đọc liên tục Chương 4 không ngắt quãng.
- [ ] Không có bất kỳ cảnh báo nuốt âm nào trong Logcat.
- [ ] Link Google Drive tải APK hoạt động tốt.
- [ ] Tin nhắn Telegram được gửi thành công tới topic MyApps.

---
Done Milestone P133
