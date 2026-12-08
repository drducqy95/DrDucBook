# Phase 04: Unit Testing & LDPlayer Live Verification

## Mục tiêu:
Xác thực tính ổn định và tính đúng đắn trên cả môi trường máy host (JUnit JVM) và thiết bị Android thực tế (LDPlayer `emulator-5554`).

---

## Chi tiết kiểm thử:

### 1. Host Unit Tests (JVM)
- Chạy `:app:testAppDebugUnitTest --tests "io.legado.app.model.tts.VieNeuPhonemizerTest"`:
  - 13/13 test cases đạt 100% parity với Sea-G2P.
  - Test case `testTargetSentenceP135SeaG2pParity`:
    *"Nhìn thấy tất cả mọi người vào chỗ, thôn trưởng hài lòng mắt nhìn tất cả mọi người."*
    $\rightarrow$ `ɲˈi2n tˈəɪɜ t̪ˈəɜt̪ kˈaː4 mˌɔ6j ŋˈyə2j vˈaː2w tʃˈo5, tˈon tʃˈyə4ŋ hˈaː2j lˈɔ2ŋ mˈaɜt̪ ɲˈi2n t̪ˈəɜt̪ kˈaː4 mˌɔ6j ŋˈyə2j.`
- Bổ sung unit test cho `TtsTextSplitterTest` kiểm tra hàm `splitIntoClauses()` với các câu ghép phức.

### 2. Live Verification Trên LDPlayer `emulator-5554`
- Xóa toàn bộ cache audio cũ:
  `adb shell "rm -rf /sdcard/Android/data/com.drducbook.app.debug/cache/local_tts_audio/*"`
- Biên dịch và cài đặt APK mới:
  `.\gradlew.bat assembleAppDebug`
  `adb install -r -d app/build/outputs/apk/app/debug/app-app-x86_64-debug.apk`
- Mở truyện *"Ta Tại Võng Du Bên Trong Làm Npc"*, Chương 05, Đoạn 16.
- Bật TTS đọc trực tiếp đoạn 16.
- Lấy tệp WAV mới sinh từ emulator:
  `adb pull /sdcard/Android/data/com.drducbook.app.debug/cache/local_tts_audio/<hash>.wav ./latest_para16.wav`
- Phân tích thời lượng và biên độ RMS để xác nhận từ `"mắt nhìn"` đã được phát âm đầy đủ, rõ ràng và không bị nuốt chữ.
