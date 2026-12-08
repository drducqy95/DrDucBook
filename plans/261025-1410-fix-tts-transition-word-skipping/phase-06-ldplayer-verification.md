# Phase 06: End-to-End Verification on LDPlayer emulator-5554
Status: ⬜ Pending
Dependencies: Phase 05

## Objective
Xác thực thực nghiệm trên môi trường máy ảo LDPlayer `emulator-5554` (Android 14, x86_64), đảm bảo trải nghiệm nghe TTS mượt mà, không nuốt chữ, không giật cục ở cả 2 kịch bản: chuyển sang TTS và chuyển tiếp liên tục giữa các đoạn.

## Implementation Steps
1. [ ] Biên dịch bản build x86_64: `.\gradlew.bat assembleAppDebug`
2. [ ] Cài đặt lên LDPlayer: `adb -s emulator-5554 install -r app/build/outputs/apk/app/debug/app-app-x86_64-debug.apk`
3. [ ] Khởi động ứng dụng và kiểm tra kịch bản 1:
   - Mở truyện ở trang giữa (Page 2 hoặc Page 3).
   - Bấm nút "Đọc to".
   - Nghe và ghi nhận: Câu đầu tiên phát lên có trọn vẹn từ đầu câu hay không.
4. [ ] Kiểm tra kịch bản 2:
   - Cho TTS đọc liên tục qua ít nhất 10 đoạn văn.
   - Quan sát logcat: Không xuất hiện double-seek, không bị ngắt timeline giữa chừng, không nuốt chữ ở điểm giao giữa 2 đoạn.
5. [ ] Chụp ảnh màn hình minh chứng quá trình đọc liên tục.

## Test Criteria
- Trải nghiệm đọc tự nhiên, 100% các từ được phát âm rõ ràng, không có cảm giác bị hụt chữ hay nuốt chữ đầu câu.
