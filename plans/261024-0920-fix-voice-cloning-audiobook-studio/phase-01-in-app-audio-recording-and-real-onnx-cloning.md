# Phase 01: In-App Audio Recording & Real ONNX Voice Cloning

Status: ⬜ Pending
Dependencies: None

## Objective
Tích hợp tính năng thu âm trực tiếp bằng micro trong ứng dụng (3-10 giây) và nâng cấp `VieNeuVoiceCloner` chạy suy luận thật qua `speaker_encoder.onnx` để trích xuất 192-d speaker embedding thực tế thay vì dùng số ngẫu nhiên giả lập.

## Detailed Requirements

### 1. In-App Microphone Recording UI & Logic
- File: `app/src/main/java/io/legado/app/ui/config/tts/clone/VoiceCloningDialog.kt`
- Sử dụng `rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission())` xin quyền `Manifest.permission.RECORD_AUDIO`.
- Tạo `AudioRecorderHelper` hoặc tích hợp `MediaRecorder` / `AudioRecord` ghi âm mono 16-bit PCM hoặc WAV 16kHz/24kHz lưu tạm vào file cache `cacheDir/cloning_sample.wav`.
- Trạng thái thu âm:
  - `IDLE`: Nút "Bắt đầu thu âm (3-10s)" và nút phụ "Chọn tệp âm thanh có sẵn".
  - `RECORDING`: Đang thu âm, có đồng hồ bấm giờ (00:01 -> 00:10). Tự động dừng khi đạt 10 giây. Nút "Dừng thu âm" khả dụng sau khi thu tối thiểu 3 giây.
  - `RECORDED`: Hiển thị thời lượng mẫu âm đã ghi, nút "Nghe thử mẫu", nút "Thu âm lại", nút "Đổi tệp".
- Hỗ trợ nghe thử bằng `MediaPlayer` trước khi bấm tạo giọng.

### 2. Real ONNX Speaker Embedding Extraction
- File: `app/src/main/java/io/legado/app/model/tts/VieNeuVoiceCloner.kt`
- Kiểm tra file `speaker_encoder.onnx` trong thư mục model VieNeu Nano (`files/tts_models/7669656e65752d6e616e6f31/speaker_encoder.onnx`).
- Đọc các mẫu âm thanh PCM từ file WAV tham chiếu (đã thu âm hoặc import).
- Chuyển đổi audio sang Mel Spectrogram 80 bins (hoặc acoustic frames) làm input `input` shape `[1, sequence_length, 80]`.
- Khởi tạo `OrtEnvironment` và `OrtSession` cho `speaker_encoder.onnx`.
- Thực thi `session.run(mapOf("input" to melTensor))` để nhận output `output` shape `[1, 192]`.
- Lưu 192 giá trị float thật vào `voices/<voiceId>/speaker.emb.txt`.
- Đọc hoặc trích xuất `ref_codes.txt` và cập nhật trường presets trong `voices_v3_nano.json` và `tts-model.json`.
- Ghi nhận `LocalTtsVoice(id = nextVoiceId, name = cleanName)`.

## Files to Modify / Create
- `app/src/main/java/io/legado/app/ui/config/tts/clone/VoiceCloningDialog.kt`
- `app/src/main/java/io/legado/app/model/tts/VieNeuVoiceCloner.kt`
- `app/src/main/java/io/legado/app/model/tts/AudioFeatureExtractor.kt` (nếu cần tính mel spectrogram / wav parser)

## Test Criteria
- [ ] Mở Dialog tạo giọng: Có nút thu âm, xin quyền micro thành công.
- [ ] Bấm thu âm: Bộ đếm giây chạy mượt mà từ 0 đến 10s. Sau 3s nút Dừng sáng lên.
- [ ] Bấm Dừng: Có thể bấm Nghe lại âm thanh thu được.
- [ ] Bấm "Bắt đầu tạo giọng AI": Chạy ONNX inference, tạo ra file `speaker.emb.txt` chứa 192 số float thật.
- [ ] Giọng mới xuất hiện ngay lập tức trong danh sách giọng VieNeu Nano.
