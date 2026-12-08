# Phase 06: Ambient BGM Mixer & Audio Ducking (Trình Trộn Nhạc Nền Thư Giãn & Tự Động Hạ Âm Lượng)

Status: ✅ Done
Dependencies: Phase 04

## Objective
Tích hợp tính năng phát nhạc nền thư giãn (Ambient Background Music) song song với giọng đọc TTS tương tự tính năng `SettingTTSBackgroundMusicRoute` của vBook. Giúp người dùng trải nghiệm nghe truyện nhập tâm và thư giãn tối đa (mưa rơi, piano nhẹ, lofi, tiếng sóng biển hoặc nhạc tải về máy).

## Requirements

### Functional
- [x] **Trình quản lý Nhạc nền `TtsBgmPlayer`**:
  - Quản lý MediaPlayer chuyên phát các luồng âm thanh lặp mượt mà (looping).
  - Trạng thái: Bật/Tắt, Chọn track nhạc, Âm lượng BGM (0% đến 100%).
- [x] **Cơ chế Tự động Hạ âm lượng (Audio Ducking) & Fade**:
  - Khi giọng đọc TTS bắt đầu phát âm: Nhạc nền tự động giảm âm lượng xuống 35% so với mức thiết lập để làm nổi bật giọng đọc.
  - Khi giọng đọc tạm dừng hoặc kết thúc: Nhạc nền tự động tăng mượt mà trở lại mức ban đầu (Fade-in / Fade-out mượt qua Coroutine trong 300ms).
  - Khi bấm Pause / Stop TTS: Nhạc nền tạm dừng/dừng theo TTS.
  - Hỗ trợ cả TTS tiến trình chính và tiến trình phụ IPC `:tts_onnx` qua `LocalTtsBridgeReceiver`.
- [x] **Danh mục Âm thanh Ambient tích hợp sẵn**:
  - Tự động tổng hợp âm thanh thủ tục (Procedural Sound Generation) thành các file WAV chất lượng cao chuẩn PCM 16-bit 44.1kHz:
    1. Thiên nhiên êm dịu (Gentle Ambient Harmonic Pad)
    2. Mưa rơi thư giãn (Ambient Pink-Noise Rain)
    3. Sóng biển êm đềm (Ocean Waves Sub-Bass Surge)
  - Hỗ trợ chọn tệp âm thanh bất kỳ từ bộ nhớ thiết bị (`.mp3`, `.m4a`, `.ogg`, `.flac`, `.wav`).
- [x] **Giao diện Điều khiển BGM**:
  - Mục cấu hình "Nhạc nền" trong Cài đặt TTS (`TtsModelManagerScreen`): Công tắc bật/tắt, PrecisionStepper âm lượng (0-100%), danh sách chọn bài hát và nút nghe thử (Preview).
  - Thành phần giao diện tái sử dụng `TtsBgmSettingSheet.kt` cho cả Cài đặt TTS và giao diện Sách nói `TtsAudiobookScreen`.
  - Nút điều chỉnh BGM nhanh ngay trong giao diện Sách nói `TtsAudiobookScreen`.

### Non-Functional
- [x] Không gây nghẽn luồng âm thanh chính, giải phóng tài nguyên triệt để khi thoát TTS.

## Implementation Steps
1. [x] Xây dựng `io/legado/app/model/audio/TtsBgmPlayer.kt` hỗ trợ looping, procedural sound generation và volume animation ducking.
2. [x] Thêm các biến cấu hình BGM vào `ReadConfig.kt` (`ttsBgmEnabled`, `ttsBgmVolume`, `ttsBgmPath`, `ttsBgmTracksJson`).
3. [x] Liên kết `TtsBgmPlayer` với vòng đời của `TTSReadAloudService.kt`, `HttpReadAloudService.kt`, `LocalTtsReadAloudService.kt` và IPC broadcast receiver.
4. [x] Xây dựng giao diện `TtsBgmSettingSheet.kt` và tích hợp vào `TtsModelManagerScreen.kt` cùng `TtsAudiobookScreen.kt`.
5. [x] Viết Unit Test `TtsBgmManagerTest.kt` xác nhận ducking math, volume clamping, waveform amplitude và track selection.
6. [x] Biên dịch, cài đặt APK debug lên emulator-5554 và kiểm thử thực tế trên LDPlayer.

## Files Created/Modified
- `app/src/main/java/io/legado/app/model/audio/TtsBgmPlayer.kt` (Hoàn thiện Ducking + Procedural Audio)
- `app/src/main/java/io/legado/app/ui/config/readConfig/ReadConfig.kt` (Bổ sung BGM prefs)
- `app/src/main/java/io/legado/app/service/TTSReadAloudService.kt` (Ducking hooks)
- `app/src/main/java/io/legado/app/service/HttpReadAloudService.kt` (Ducking hooks)
- `app/src/main/java/io/legado/app/service/LocalTtsReadAloudService.kt` (Ducking hooks)
- `app/src/main/java/io/legado/app/receiver/LocalTtsBridgeReceiver.kt` (IPC broadcast ducking)
- `app/src/main/java/io/legado/app/ui/config/tts/bgm/TtsBgmSettingSheet.kt` (Tạo mới Reusable Sheet)
- `app/src/main/java/io/legado/app/ui/config/tts/TtsModelManagerContract.kt` (BGM State & Intents)
- `app/src/main/java/io/legado/app/ui/config/tts/TtsModelManagerViewModel.kt` (BGM Handlers)
- `app/src/main/java/io/legado/app/ui/config/tts/TtsModelManagerScreen.kt` (BGM UI Section)
- `app/src/main/java/io/legado/app/ui/book/audio/tts/TtsAudiobookScreen.kt` (BGM Controls & Sheet)
- `app/src/test/java/io/legado/app/model/tts/TtsBgmManagerTest.kt` (Unit Tests)

## Test Criteria
- [x] Bật BGM: Nhạc nền phát lặp êm dịu song song với giọng đọc.
- [x] Giọng đọc nói: Nhạc nền tự động giảm âm nhẹ nhàng (ducking xuống 35%), nghe rõ giọng đọc.
- [x] Giọng đọc nghỉ giữa 2 câu hoặc tạm dừng: Nhạc nền tăng âm lượng mượt mà trở lại (100%).
- [x] Bấm Pause TTS: Giọng đọc tạm dừng, nhạc nền unduck mượt mà; bấm Play TTS: tiếp tục đọc và BGM duck êm ái.
- [x] Cả Cài đặt TTS và Giao diện Sách nói đồng bộ trạng thái BGM 100%.
