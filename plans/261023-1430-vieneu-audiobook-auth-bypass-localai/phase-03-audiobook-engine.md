# Phase 03: Audiobook Generation Engine, Dual Encoder (MP3/M4A) & Cache Management

Status: ⬜ Pending  
Dependencies: Phase 02  

---

## 1. Mục Tiêu (Objective)
Xây dựng engine xuất sách nói hoàn chỉnh:
- Tổng hợp văn bản các chương bằng bất kỳ model TTS nào được chọn (VieNeu Turbo, VieNeu Nano, Piper, ZeroTTS...), mã hóa thành file âm thanh chất lượng cao hỗ trợ **cả hai định dạng: MP3 và M4A/AAC**.
- Phân chia mỗi file là 1 chương độc lập, gom nhóm theo thư mục tên truyện, kèm playlist M3U và metadata manifest.
- **Tự động bỏ qua các chương đã có file cache** khi tạo sách nói hàng loạt.
- **Tự động xóa file cũ và ghi đè file mới** khi người dùng thay đổi giọng đọc.
- **Hỗ trợ xuất file sách nói** ra bộ nhớ ngoài qua SAF hoặc đóng gói chia sẻ.

---

## 2. Kiến Trúc Kỹ Thuật

### 2.1. Cấu Trúc Lưu Trữ Sách Nói
Mỗi truyện được lưu trong thư mục riêng:
```
/sdcard/DrDucBook/Audiobooks/[Tên_Truyện]/
├── Chương 001 - Bắt đầu cuộc hành trình.mp3 (hoặc .m4a)
├── Chương 002 - Gặp gỡ bất ngờ.mp3
├── ...
├── playlist.m3u
└── audiobook_manifest.json
```
- **Quy tắc đặt tên file**: `Chương [Số_Thứ_Tự_Format_3_hoặc_4_chữ_số] - [Tên_Chương].[ext]`
- **`audiobook_manifest.json`**:
  ```json
  {
    "bookName": "Tru Tiên",
    "bookAuthor": "Tiêu Đỉnh",
    "bookUrl": "https://...",
    "coverUrl": "https://...",
    "ttsModelId": "vieneu-v3-nano",
    "voiceId": 0,
    "voiceName": "Minh Quân Pro",
    "speed": 1.0,
    "format": "mp3",
    "bitrateKbps": 128,
    "totalChapters": 90,
    "generatedAt": 1729690000000,
    "chapters": [
      {
        "index": 0,
        "title": "Chương 1: Thanh Vân Môn",
        "fileName": "Chương 001 - Thanh Vân Môn.mp3",
        "durationMs": 425000,
        "sizeBytes": 6800000,
        "ttsModelId": "vieneu-v3-nano",
        "voiceId": 0
      }
    ]
  }
  ```

### 2.2. Dual Audio Encoder: MP3 & M4A/AAC
- Tạo `AudiobookEncoder.kt`:
  - **Chế độ MP3**: Sử dụng Android `MediaCodec` với MIME `audio/mpeg` (hoặc LAME lightweight wrapper) xuất ra MP3 bitrate 128k, 192k hoặc 256k.
  - **Chế độ M4A (AAC)**: Sử dụng Android native `MediaCodec` với MIME `audio/mp4a-latm` kết hợp `MediaMuxer` đóng gói container MP4 (`.m4a`). Cho chất lượng âm thanh trong trẻo ở bitrate 64k, 96k hoặc 128k, tiết kiệm 40% dung lượng bộ nhớ.
  - Hỗ trợ cả định dạng **WAV PCM** không nén cho studio master.

### 2.3. Quy Tắc Quản Lý Cache Thông Minh
1. **Bỏ qua chương đã có (Smart Skip in Batch Export)**:
   - Khi chạy tạo dải chương (ví dụ: chương 1 $\to$ chương 50):
   - Trước khi tổng hợp chương `k`, kiểm tra `AudiobookStorage.isChapterCached(bookUrl, k, currentModelId, currentVoiceId)`:
   - Nếu file âm thanh đã tồn tại và khớp model + voice $\to$ **Tự động BỎ QUA**, không tốn CPU tổng hợp lại.
   - Chỉ tổng hợp các chương chưa có hoặc bị lỗi.
2. **Xóa file cũ, ghi đè file mới khi đổi giọng (Voice Invalidation & Replacement)**:
   - Khi người dùng cấu hình giọng đọc mới (hoặc model mới) cho truyện/chương đó:
   - `AudiobookStorage.invalidateAndPrepareChapter(bookUrl, chapterIndex, newModelId, newVoiceId)`:
   - Nếu phát hiện file cũ được tạo bởi model/giọng khác $\to$ **Xóa file audio cũ**, tổng hợp lại bằng giọng mới và ghi đè file mới vào manifest.

### 2.4. Xuất File Sách Nói (Audiobook Export & Sharing)
- Cung cấp API `AudiobookExporter.exportAudiobook()`:
  - Cho phép người dùng chọn thư mục đích trên thẻ nhớ / bộ nhớ máy qua **Storage Access Framework (SAF)** `ACTION_OPEN_DOCUMENT_TREE`.
  - Copy toàn bộ các file audio của truyện + file `playlist.m3u` sang thư mục đã chọn.
  - Hỗ trợ đóng gói nhanh thành file `.zip` để chia sẻ qua Zalo, Telegram, Google Drive.

### 2.5. Foreground Service Quản Lý Tiến Trình (`AudiobookExportService`)
- Kế thừa `android.app.Service` với Foreground Notification:
  - Hiển thị thanh tiến trình %: `Xuất chương 5/50 (10%) - Ước tính còn 4 phút`.
  - Nút hành động: `Tạm dừng`, `Tiếp tục`, `Hủy`.
- Tự động tích hợp `TtsWordProcessor` và `TtsTextSplitter` chia nhỏ văn bản.

---

## 3. Files Cần Tạo Mới / Sửa Đổi
- `app/src/main/java/io/legado/app/model/audiobook/AudiobookStorage.kt`
- `app/src/main/java/io/legado/app/model/audiobook/AudiobookEncoder.kt`
- `app/src/main/java/io/legado/app/model/audiobook/AudiobookExporter.kt`
- `app/src/main/java/io/legado/app/service/AudiobookExportService.kt`
- `app/src/main/java/io/legado/app/domain/model/AudiobookModels.kt`

---

## 4. Test Criteria
- [ ] Xuất 5 chương lần đầu $\to$ Tạo 5 file audio MP3/M4A.
- [ ] Bấm xuất lại dải 5 chương đó $\to$ Service nhận diện đã có file, tự động bỏ qua (skip) cả 5 chương trong 0.1s.
- [ ] Đổi giọng đọc từ Minh Quân sang Trúc Ly và xuất lại $\to$ Tự động xóa 5 file cũ, tạo 5 file mới với giọng Trúc Ly.
- [ ] Bấm nút "Xuất file sách nói" $\to$ Lưu thành công thư mục hoặc file ZIP qua SAF ra bộ nhớ ngoài.
