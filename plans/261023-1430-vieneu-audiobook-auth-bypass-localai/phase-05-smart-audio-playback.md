# Phase 05: Smart Audio Playback (Auto-Cache on Listen, Voice Invalidation & Local Stream)

Status: ⬜ Pending  
Dependencies: Phase 03, Phase 04  

---

## 1. Mục Tiêu (Objective)
Tối ưu hóa vòng lặp trải nghiệm nghe đọc:
1. **Tự động lưu khi nghe xong 1 chương (Auto-cache on Listen)**: Khi người dùng nghe xong 1 chương sách (chuyển đổi TTS sang sách nói), file audio của chương đó tự động được tổng hợp và lưu vào Studio sách nói để phát lại lần sau mà không cần tổng hợp mới.
2. **Xóa file cũ, ghi đè file mới khi đổi giọng (Voice Invalidation)**: Khi người dùng thay đổi giọng đọc cho cuốn sách/chương đó, hệ thống tự động xóa file audio cũ và ghi đè bằng file mới của giọng mới.
3. **Phát trực tiếp từ file local có sẵn**: Khi mở đọc chương đã có file, app phát ngay lập tức từ file local (0ms latency, 0% CPU AI), fallback sang live TTS nếu chưa có.

---

## 2. Thiết Kế Kỹ Thuật & Luồng Xử Lý (Flow)

### 2.1. Luồng Tự Động Lưu Khi Nghe Xong Chương (Auto-cache on Listen)
```
[User Bật Đọc/Nghe Chương N bằng TTS]
                 │
                 ▼
[Thu thập các đoạn audio PCM đã phát trong chương]
                 │
                 ▼
      [Khi nghe hết Chương N]
                 │
                 ▼
[AudiobookStorage.saveChapterAudio(bookUrl, chapterIndex, pcmData, modelId, voiceId)]
                 │
                 ▼
[Tự động mã hóa thành file Chương [Index].mp3/.m4a lưu vào Studio Sách Nói]
                 │
                 ▼
[Cập nhật audiobook_manifest.json của truyện]
```
- Nhờ cơ chế này, người dùng chỉ cần nghe đọc truyện một lần, toàn bộ các chương đã nghe sẽ tự động trở thành sách nói offline trong Studio mà không cần phải thực hiện thao tác xuất thủ công!

### 2.2. Cơ Chế Xóa Cũ - Ghi Đè Mới Khi Đổi Giọng (Voice Invalidation)
- Trong `AudiobookStorage.kt`:
  - Mỗi file chương được lưu kèm metadata: `ttsModelId`, `voiceId`, `format`.
  - Khi người dùng đổi sang giọng đọc khác (ví dụ: chuyển từ giọng `Minh Quân` sang giọng `Ngọc Ngạn`):
  - Khi chương đó được nghe lại bằng giọng mới (hoặc xuất lại trong Studio):
    ```kotlin
    val cachedInfo = AudiobookStorage.getChapterInfo(bookUrl, chapterIndex)
    if (cachedInfo != null && (cachedInfo.voiceId != currentVoiceId || cachedInfo.modelId != currentModelId)) {
        // Đổi giọng đọc -> Xóa file cũ
        AudiobookStorage.deleteChapterAudioFile(bookUrl, chapterIndex)
        // Lưu file mới của giọng mới
        AudiobookStorage.saveChapterAudio(...)
    }
    ```
  - Đảm bảo file audio offline luôn luôn đồng nhất với giọng đọc người dùng đang lựa chọn, không bị lẫn lộn giọng cũ.

### 2.3. Phát Trực Tiếp Từ File Sẵn Có (Smart Local Playback)
- Trong `LocalTtsReadAloudService.kt` và `TtsAudiobookViewModel.kt`:
  - Trước khi gọi inference:
    ```kotlin
    val localAudioFile = AudiobookStorage.getValidChapterAudioFile(bookUrl, chapterIndex, currentModelId, currentVoiceId)
    if (localAudioFile != null && localAudioFile.exists()) {
        // Phát ngay lập tức file audio offline qua ExoPlayer
        playLocalMediaFile(localAudioFile)
        return
    }
    // Chưa có file hoặc khác giọng -> Chạy Live TTS
    synthesizeRealTime()
    ```
  - Tiết kiệm pin tối đa, CPU hoạt động ở mức < 3%, không bị nóng máy khi nghe sách nói dài tập.

### 2.4. Trạng Thái UI Badge Trên Mục Lục (TOC)
- Trong `BookInfoActivity` / `TocScreen`:
  - Hiển thị icon tai nghe nhỏ màu xanh bên cạnh các chương đã có file audio sẵn trong Studio.

---

## 3. Files Cần Sửa Đổi / Tạo Mới
- `app/src/main/java/io/legado/app/service/LocalTtsReadAloudService.kt`
- `app/src/main/java/io/legado/app/ui/book/audio/tts/TtsAudiobookViewModel.kt`
- `app/src/main/java/io/legado/app/model/audiobook/AudiobookStorage.kt`
- `app/src/main/java/io/legado/app/ui/book/toc/TocItemUi.kt`

---

## 4. Test Criteria
- [ ] Mở 1 chương sách, nghe đọc bằng TTS đến hết chương $\to$ File audio của chương đó tự động xuất hiện trong Studio Sách Nói.
- [ ] Bấm nghe lại chương đó $\to$ Phát ngay từ file local trong 0.1s, không tốn CPU suy luận.
- [ ] Đổi giọng đọc sang giọng khác và nghe lại $\to$ File audio cũ bị xóa, file mới với giọng mới được ghi đè.
- [ ] Tạo sách nói hàng loạt $\to$ Tự động bỏ qua các chương đã được tự động lưu trước đó.
