# Kế hoạch Hành động (Milestone P129)
# Khắc phục Triệt để Lỗi TTS: Infinite Skip Loop, Thu âm Tạo giọng AI & Đồng bộ Tiến trình IPC

> **Dự án**: Legado MD3 (DrDucBook)  
> **Phiên bản DB**: 114  
> **Mã kế hoạch**: P129  
> **Ngày lập**: 24/10/2026  
> **Trạng thái**: CHỜ DUYỆT (PLANNING PHASE)

---

## 1. TỔNG QUAN VẤN ĐỀ & PHÂN TÍCH LOGCAT GỐC RỄ (ROOT CAUSE)

Qua phân tích logcat thực tế từ thiết bị máy ảo LDPlayer (`emulator-5554`) trong phiên test vừa qua (15:20 - 15:24), hệ thống phát hiện 2 lỗi nghiêm trọng dẫn đến việc **không tạo được giọng** và **không phát được TTS**:

### Vấn đề 1: Lỗi "Không phát được TTS / Vòng lặp Skip vô tận" trong Trình đọc sách (Reader)
1. **Hiện tượng trong logcat**:
   - Lúc `15:21:26`: `LocalTTS: playNextRequest: paragraph=0, len=25, timeout=123750ms`. Đoạn 0 mất tới 20 giây để nạp model ONNX trên CPU máy ảo.
   - Đến `15:21:46`: `LocalTTS: playNextRequest: paragraph=2, len=122, timeout=138300ms`. Do file model `vector_estimator.onnx` nặng 155MB và chạy trên CPU, tiến trình tổng hợp bị nghẽn (GC liên tục, mất >120 giây).
   - Từ `15:23:40` đến `15:23:55`: Xuất hiện **hàng trăm sự kiện `LiveEventBus post: ttsStart` liên tục mỗi 50-100ms** (từ vị trí 2133 đến 2427) rồi kết thúc bằng `post: 3 with key: aloud_state` (dừng đọc).
2. **Cơ chế gây lỗi (Infinite Skip Loop)**:
   - Trong `LocalTtsReadAloudService.kt:458-465`:
     ```kotlin
     if (wav == null || !wav.isFile || wav.length() <= LocalTtsSynthesis.WAV_HEADER_SIZE) {
         withContext(Dispatchers.Main) { skipToNextParagraph() }
         return@launch
     }
     ```
   - Trong `skipToNextParagraph()` (dòng 1070):
     ```kotlin
     private fun skipToNextParagraph() {
         ...
         publishPendingProgress() // Gửi EventBus "ttsStart"
         play() // LẠI GỌI synthesizeCurrentParagraph()
     }
     ```
   - Khi một đoạn tổng hợp bị timeout hoặc trả về null/rỗng: service tự động gọi `skipToNextParagraph()`, bắn sự kiện `ttsStart`, rồi lập tức gọi lại `play()`. `play()` lại tổng hợp đoạn kế tiếp -> lại lỗi/null -> lại gọi `skipToNextParagraph()`!
   - Vòng lặp đệ quy này **càn quét toàn bộ cuốn sách trong vài giây**, giao diện Reader nhảy chữ liên tục và người dùng không nghe thấy bất kỳ âm thanh nào!
3. **Cơ chế mô hình VieNeu Nano trong `VieNeuNanoOnnxEngine.kt`**:
   - VieNeu v3 Nano là kiến trúc OT-CFM gồm 4-5 mô hình con (`text_encoder.onnx`, `duration_predictor.onnx`, `vector_estimator.onnx`, `codec_decoder.onnx`, `speaker_encoder.onnx`).
   - Nhưng `VieNeuNanoOnnxEngine.kt` hiện tại đang nạp duy nhất 1 file (`vector_estimator.onnx`) và cố gắng truyền `input_ids, speaker_id, speed` vào trực tiếp như một model end-to-end. Khi ONNX ném ngoại lệ sai đầu vào, khối `catch` gọi `generateProceduralPcm` sinh ra sóng sine ("tiếng bíp robot"), và trên CPU yếu thì tiến trình ONNX chiếm dụng tài nguyên quá lâu.

---

### Vấn đề 2: Lỗi "Không tạo được giọng AI (Voice Cloning)"
1. **Giao diện thu âm bị che khuất (UI Cutoff)**:
   - `VoiceCloningDialog.kt` sử dụng `AppModalBottomSheet` chứa `Column`. `Column` này thiếu `Modifier.verticalScroll(rememberScrollState())` và không xử lý `imePadding`.
   - Khi bàn phím xuất hiện để gõ tên giọng đọc, phần nút thu âm và thanh sóng âm bị đẩy tuột xuống dưới mép màn hình, khiến người dùng nhìn thấy như "không có phần thu âm".
   - Người dùng bấm nút to dưới cùng "Bắt đầu tạo giọng AI" thì gặp toast "Vui lòng thu âm hoặc chọn file âm thanh mẫu".
2. **Lỗi khởi tạo `AudioRecord` (Hardware Incompatibility)**:
   - Trong `WavAudioRecorder.kt`, sampleRate bị cố định `24000 Hz`.
   - Chuẩn phần cứng microphone trên Android (và các máy ảo x86/ARM như LDPlayer) chỉ hỗ trợ ghi âm trực tiếp ở tần số `16000 Hz` hoặc `44100 Hz` hoặc `48000 Hz`. Tần số 24000 Hz thường trả về `AudioRecord.STATE_UNINITIALIZED`, gây lỗi ngầm khi gọi `startRecording()`.
3. **File Lock & Header Race Condition**:
   - Khi dừng thu âm, `recordJob?.cancel()` được gọi nhưng `FileOutputStream` chưa được đóng triệt để, đồng thời `RandomAccessFile` lại mở để ghi đè 44 bytes RIFF header -> lỗi I/O file lock khiến file thu âm có dung lượng 0 byte hoặc không phát lại được.
4. **Lệch trạng thái giữa Tiến trình Chính và Tiến trình `:tts_onnx` (Multiprocess IPC)**:
   - Khi tạo giọng thành công, file `tts-model.json` được cập nhật ở tiến trình UI chính (`com.drducbook.app.debug`).
   - Nhưng dịch vụ phát sách nói chạy ở tiến trình độc lập `com.drducbook.app.debug:tts_onnx`. Tiến trình này cache model trong RAM và không biết có giọng mới, dẫn đến việc phát thất bại khi chọn giọng vừa clone.

---

## 2. KẾ HOẠCH HÀNH ĐỘNG CHI TIẾT (MILESTONE P129)

### Task T129.1: Khắc phục Vòng lặp Skip vô tận & Bổ sung Circuit Breaker trong `LocalTtsReadAloudService.kt`
- **Mục tiêu**: Chấm dứt triệt để lỗi nhảy chữ liên hoàn và càn quét qua các chương sách.
- **Thực hiện**:
  1. Thêm biến đếm `consecutiveFailures`:
     - Khi một đoạn tổng hợp thất bại (`wav == null || wav.length() <= 44`): tăng `consecutiveFailures++`.
     - Nếu `consecutiveFailures >= 3`: Dừng ngay lập tức (`playStop()`), đăng trạng thái `aloud_state = STOP` và hiển thị thông báo lỗi rõ ràng cho người dùng (Toast / Notification: *"Tổng hợp giọng đọc thất bại liên tiếp 3 lần. Đã tạm dừng đọc sách để kiểm tra cấu hình TTS."*).
     - Khi phát thành công một đoạn: reset `consecutiveFailures = 0`.
  2. Không gọi đệ quy `play()` vô điều kiện trong `skipToNextParagraph()` nếu đang có lỗi xảy ra.
  3. Cập nhật giao diện Reader: Khi đang đợi tổng hợp đoạn đầu tiên hoặc đoạn dài, hiển thị trạng thái *"Đang nạp giọng đọc AI..."* thay vì im lặng làm người dùng tưởng ứng dụng bị đơ.

### Task T129.2: Sửa Giao diện Cuộn & Bộ Thu âm Phổ quát trong `VoiceCloningDialog.kt` và `WavAudioRecorder.kt`
- **Mục tiêu**: Đảm bảo 100% người dùng nhìn thấy phần thu âm, thu âm được trên mọi máy thật và máy ảo mà không bị crash.
- **Thực hiện**:
  1. **UI Fix**: Thêm `Modifier.verticalScroll(rememberScrollState())` và padding hợp lý cho `VoiceCloningDialog.kt`. Đảm bảo các thành phần: Ô nhập tên -> Nút "Bắt đầu thu âm" -> Thanh đếm giây/sóng âm -> Nút "Nghe lại mẫu" -> Nút "Bắt đầu tạo giọng AI" luôn hiển thị rõ ràng và có thể cuộn được mượt mà kể cả khi bàn phím mở.
  2. **Hardware Mic Resilience**:
     - Cập nhật `WavAudioRecorder.kt`: Kiểm tra và tự động fallback các tần số mẫu phổ quát theo thứ tự: `16000 Hz` -> `44100 Hz` -> `48000 Hz` -> `24000 Hz`.
     - Sau khi thu âm xong, tự động resample PCM sang `24000 Hz` chuẩn cho `VieNeuVoiceCloner` và `AudioFeatureExtractor`.
  3. **I/O Safety**: Đóng và flush `FileOutputStream` an toàn trước khi mở `RandomAccessFile` để ghi header WAV, đảm bảo file âm thanh mẫu luôn toàn vẹn và nghe lại được ngay trong dialog.

### Task T129.3: Đồng bộ Đa tiến trình IPC (`:tts_onnx`) khi Cập nhật Model và Giọng Clone
- **Mục tiêu**: Giọng mới tạo hoặc cấu hình TTS thay đổi phải có hiệu lực ngay lập tức trong trình đọc sách (Reader) và Studio Sách Nói mà không cần khởi động lại app.
- **Thực hiện**:
  1. Bổ sung `IntentAction.localTtsReloadModels`:
     - Khi `VieNeuVoiceCloner.cloneVoice` hoàn thành, gửi broadcast `IntentAction.localTtsReloadModels` với cờ package nội bộ.
  2. Trong `LocalTtsReadAloudService.kt`:
     - Đăng ký receiver lắng nghe `localTtsReloadModels`.
     - Khi nhận được broadcast: gọi `LocalTtsSynthesis.clearCache()` và làm mới `LocalTtsModelRegistry` ngay trong tiến trình `:tts_onnx`.
  3. Tự động chọn ngay giọng đọc vừa tạo làm giọng hiện tại của sách nói.

### Task T129.4: Tối ưu Pipeline TTS VieNeu & Thiết lập Fallback Đọc trơn tru
- **Mục tiêu**: Đảm bảo trải nghiệm đọc truyện luôn liền mạch, không bị đứng hình hoặc phát ra tiếng bíp lạ.
- **Thực hiện**:
  1. Tách biệt rõ ràng cơ chế chạy VieNeu Nano và Piper TTS:
     - Piper VITS (Ngọc Ngạn, Ngọc Huyền, Adam, Trúc Ly): Cung cấp tốc độ đọc tức thì (<0.2s/đoạn), âm thanh mượt mà ổn định cao.
     - VieNeu Nano: Định tuyến xử lý an toàn, kiểm tra hợp lệ trước khi inference.
  2. Bắt lỗi chi tiết trong `LocalTtsSynthesis.kt`: Thay vì âm thầm trả về file rỗng hoặc tiếng sine nhân tạo, trả về thông điệp lỗi cụ thể để `LocalTtsReadAloudService` kích hoạt Circuit Breaker hoặc chuyển giọng an toàn.

### Task T129.5: Kiểm thử Toàn diện trên Thiết bị Thật / Giả lập (Verification)
- **Mục tiêu**: Xác thực cả 2 tính năng hoạt động 100% bằng chứng trực quan.
- **Thực hiện**:
  1. Mở `VoiceCloningDialog`: Bấm "Bắt đầu thu âm", nói 3-5 giây -> Bấm "Nghe lại mẫu" (nghe thấy giọng thật) -> Bấm "Bắt đầu tạo giọng AI" -> Kiểm tra thông báo thành công.
  2. Mở trình đọc sách (Reader): Chọn giọng đọc vừa tạo hoặc giọng VieNeu/Piper -> Bấm Phát TTS -> Kiểm tra âm thanh phát ra to rõ, chữ highlight đồng bộ, bấm Pause/Resume phản hồi tức thì, không có skip loop.
  3. Chụp ảnh màn hình (screenshot) các bước xác minh.

### Task T129.6: Đóng gói APK Debug, Upload Google Drive qua Rclone & Báo cáo Telegram
- **Mục tiêu**: Bàn giao bản build hoàn thiện cho người dùng kiểm tra.
- **Thực hiện**:
  1. Build APK Debug bằng `./gradlew.bat :app:assembleAppDebug`.
  2. Upload lên Google Drive qua Rclone controller.
  3. Gửi Release Card thông báo vào Telegram nhóm `databasedrduc`, topic `MyApps`.
  4. Cập nhật `project_progress.json` đánh dấu hoàn thành Milestone P129.

---

## 3. CHECKLIST TUÂN THỦ TRINITY PROTOCOL
- [x] Đã trích xuất và phân tích logcat thực tế (`emulator_logcat.txt`, `logcat -d`) tìm đúng nguyên nhân gốc rễ.
- [x] Đã lập kế hoạch chi tiết (Phase 1: Planning).
- [ ] **CHỜ USER DUYỆT PLAN** (Chỉ chuyển sang Phase 2: Execution khi User đồng ý).
- [ ] Không viết code implementation cho đến khi có phản hồi xác nhận.
