# Phase 05: LDPlayer Verification on Real Novels

Status: 🟡 Planned
Owner: VieNeu TTS Audio Specialist & QA
Dependencies: Phase 04

## 1. Mục tiêu
Thực nghiệm trực tiếp bản build debug trên LDPlayer `emulator-5554`:
1. Kiểm tra danh mục voice trong cài đặt TTS: Chỉ nạp sẵn VieNeu Nano (9 giọng + clone), Valtec và Piper nằm trong danh sách "Model có thể tải về".
2. Kiểm tra tính năng nhập từ điển `.txt` / `.md` từ giao diện "Quy tắc thay thế từ TTS".
3. Chạy đọc phát âm thực tế hai truyện *Hokage: Cái Này Uchiha* (Chương 1) và *Tận Thế Tại Usa* (Chương 33).

## 2. Các bước Thực hiện
1. Biên dịch APK debug: `.\gradlew.bat :app:assembleAppDebug`
2. Cài đặt APK vào emulator: `adb -s emulator-5554 install -r app/build/outputs/apk/app/x86_64/debug/app-app-x86_64-debug.apk`
3. Mở cài đặt TTS:
   - Kiểm tra Voice Selector: Xác nhận chỉ hiển thị model VieNeu Nano kèm 9 preset sạch sẽ.
   - Kiểm tra Catalog: Xác nhận Valtec hiển thị trong danh sách tải về.
4. Mở màn hình "Thay thế từ phát âm TTS":
   - Thử nghiệm nhập file `hokage_dict.txt` (hoặc `.md`) chứa `Uchiha = U chi ha`, `Jin = Zin`, `USA = U Ét A`.
   - Xác nhận các quy tắc xuất hiện đầy đủ trong danh sách.
5. Quay lại trình đọc truyện và bật TTS:
   - Nghe đọc câu `"Chiến tranh tàn khốc để không ít nhẫn giả gia đình đều tổn thất thành viên"`: Xác nhận `tranh` và `thành` mượt mà, không khựng.
   - Nghe đọc câu `"Đội Cảnh Vệ Uchiha đội"`: Xác nhận `Uchiha` được đọc trơn tru là `"U chi ha"` với thời lượng đầy đủ > 1.0s.
6. Chụp ảnh màn hình LDPlayer làm bằng chứng nghiệm thu (`tts_reading_p132.png`).

## 3. Tiêu chí Hoàn thành
- Logcat ghi nhận thời lượng audio đầy đủ, không có warning rụng token.
- Âm thanh phát ra tròn vành rõ chữ cả từ tiếng Việt và tên riêng ngoại ngữ.
