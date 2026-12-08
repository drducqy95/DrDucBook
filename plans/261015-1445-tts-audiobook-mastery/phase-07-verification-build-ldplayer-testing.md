# Phase 07: Verification & LDPlayer Live Testing (Kiểm Thử Tổng Hợp, Build APK & Live Verification)

Status: ⬜ Pending
Dependencies: Phase 01, Phase 02, Phase 03, Phase 04, Phase 05, Phase 06

## Objective
Thực thi kiểm thử hồi quy tự động, biên dịch APK debug, cài đặt trực tiếp lên giả lập LDPlayer `emulator-5554` và xác thực toàn diện trên thiết bị thật các tính năng mới theo yêu cầu của User.

## Requirements

### Test Matrix
1. **Kiểm thử Vi sai Tốc độ & Độ cao (Phase 01)**:
   - Thử nghiệm bấm nút `[-]` và `[+]` từng bước nhảy 0.05x.
   - Thử nghiệm mở Dialog nhập số trực tiếp (ví dụ: `1.25x`), xác nhận giọng đọc thay đổi ngay tức thì.
2. **Kiểm thử Bôi đen & Đồng bộ Highlight (Phase 02)**:
   - Mở chương truyện có nhiều ký hiệu đặc biệt, dấu câu, emoji.
   - Quan sát vệt bôi đen: Đảm bảo không bị nhảy trước hoặc tụt lại so với âm thanh phát ra loa.
3. **Kiểm thử Chuyển đoạn & Chuyển chương (Phase 03)**:
   - Cho chạy tự động liên tục qua 5 chương truyện khác nhau.
   - Xác nhận chuyển đoạn không bị khựng/kẹt, chuyển sang chương kế tiếp mượt mà 100%.
4. **Kiểm thử Giao diện Sách nói (Audiobook Mode) (Phase 04)**:
   - Bấm chuyển đổi từ Reader sang Audiobook: Xác nhận bìa sách xoay nghệ thuật, danh sách chữ cuộn mượt mà theo đoạn đang đọc.
   - Bấm vào đoạn chữ bất kỳ trong danh sách cuộn -> kiểm tra TTS nhảy tới đọc đoạn đó.
   - Bấm quay lại chế độ đọc chữ -> kiểm tra trở về đúng trang sách.
5. **Kiểm thử Từ điển Phát âm & Khử rác TTS (Phase 05)**:
   - Thêm quy tắc thay thế từ ngữ phát âm và kiểm tra trên đoạn văn bản thực tế.
   - Thử nghiệm văn bản chứa link web -> kiểm tra TTS tự động bỏ qua không đọc link.
6. **Kiểm thử Nhạc nền BGM Mixer (Phase 06)**:
   - Bật nhạc nền mưa rơi: Kiểm tra nhạc nền phát lặp êm dịu song song với giọng đọc.
   - Kiểm tra hiệu ứng tự động hạ âm lượng (audio ducking) khi giọng nói cất lên.

## Implementation Steps
1. [ ] Chạy toàn bộ test suite Kotlin: `./gradlew test --tests "io.legado.app.model.ReadAloud*"`.
2. [ ] Biên dịch Kotlin: `.\gradlew.bat :app:compileAppDebugKotlin`.
3. [ ] Đóng gói APK: `.\gradlew.bat assembleAppDebug`.
4. [ ] Cài đặt lên LDPlayer: `adb -s emulator-5554 install -r app\build\outputs\apk\app\debug\app-app-debug.apk`.
5. [ ] Mở ứng dụng, thao tác trực tiếp trên giao diện và chụp ảnh màn hình làm bằng chứng kiểm thử (Verification Artifacts).

## Test Criteria
- [ ] Tất cả Unit Tests và Compile check đạt 100% PASS.
- [ ] Ứng dụng chạy mượt mà trên LDPlayer, không phát sinh ANR hoặc crash ngoại lệ.
- [ ] Đạt chuẩn Parity và vượt trội vBook trên tất cả các tiêu chí trải nghiệm người dùng.
