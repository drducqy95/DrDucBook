# Plan: Khắc phục Triệt để Hiện tượng Mất chữ khi Chuyển TTS (Milestone P131)

Created: 2026-10-25T14:15:00+07:00
Status: 🟢 Completed (100%)
Milestone: P131

## 1. Bối cảnh & Hiện tượng (Problem Statement)
Người dùng kiểm tra bản build debug TTS VieNeu v3 Nano trên LDPlayer và phát hiện:
> **"Có hiện tượng mất chữ khi chuyển TTS."**

Sau khi phân tích sâu logcat hệ thống thực tế và mã nguồn kiến trúc TTS trong `LocalTtsReadAloudService.kt`, `VieNeuNanoOnnxEngine.kt`, `TtsTextSplitter.kt`, và `ReadAloud.kt`, chúng tôi xác định được **4 nguyên nhân gốc rễ cốt lõi** dẫn đến hiện tượng mất chữ:

### 🔴 Nguyên nhân 1: Race Condition & Double-Seek giữa `queueNextMediaItemIfReady` và `playNextRequest`
- **Cơ chế lỗi:** Khi ExoPlayer phát hết các đoạn có sẵn trong hàng đợi và rơi vào `STATE_ENDED`:
  - `onPlaybackStateChanged(STATE_ENDED)` kích hoạt `playNextRequest(paragraph N)`.
  - Đồng thời, tác vụ prefetch nền hoàn thành tổng hợp đoạn N và gọi `queueNextMediaItemIfReady(paragraph N, wav)`.
  - Cả 2 luồng đều can thiệp vào ExoPlayer trên Main thread: `queueNextMediaItemIfReady` vừa nạp item, gọi `seekToDefaultPosition` và `play()`; ngay sau đó `playNextRequest` cũng hoàn thành, kiểm tra thấy trạng thái chưa đồng bộ hoặc playlist index thay đổi, tiếp tục gọi `player.seekToDefaultPosition` hoặc `player.clearMediaItems(); player.setMediaItem()`.
  - **Hậu quả:** Đoạn văn mới vừa phát được 0.1s - 0.5s (tương đương 1-3 chữ đầu tiên) thì bị ngắt, seek lại hoặc giật đè, khiến người nghe thấy **chữ đầu đoạn bị nuốt hoặc mất hẳn**!

### 🔴 Nguyên nhân 2: Ngưỡng Silence Trimming (`thresh = 0.01f`) quá cao trong `trimAndFade`
- **Cơ chế lỗi:** Trong `VieNeuNanoOnnxEngine.kt`:
  ```kotlin
  val thresh = 0.01f // ~ -40 dB
  var lead = 0
  while (lead < wav.size && kotlin.math.abs(wav[lead]) < thresh) {
      lead++
  }
  ```
  - Trong âm học tiếng Việt, các phụ âm vô thanh mở đầu từ (như `th`, `s`, `x`, `kh`, `ph`, `ch`, `h`, `t`, `k`, `c`) có biên độ sóng âm ban đầu rất nhỏ (< 0.008f).
  - Ngưỡng `0.01f` (-40 dB) quá cao đã coi các phụ âm này là khoảng lặng (silence) và **cắt gọt mất đầu từ**!
  - Thêm vào đó, dải `fadeSamples` 5ms cosine ramp áp đè lên đầu làm triệt tiêu năng lượng của các âm này.
  - **Hậu quả:** Khi bắt đầu đoạn mới hoặc chunk mới, từ đầu tiên bị mất phụ âm đầu (ví dụ: *"Thân"* nghe thành *"ân"*, *"Sớm"* nghe thành *"ớm"*, *"Khi"* nghe thành *"i"*, *"Chỉ"* nghe thành *"ỉ"*).

### 🔴 Nguyên nhân 3: `pos = page.chapterPosition - paragraph.chapterPosition` cắt xén đoạn văn khi bấm "Đọc to"
- **Cơ chế lỗi:** Trong `ReadAloud.kt`:
  ```kotlin
  if (!readAloudByPage && startPos == 0 && page != null && initialParagraphIndex in paragraphs.indices) {
      pos = (page.chapterPosition - paragraphs[initialParagraphIndex].chapterPosition).coerceAtLeast(0)
  }
  ```
  - Khi người dùng đang ở một trang sách và bấm nút "Đọc to", nếu đoạn văn đầu trang bắt đầu từ cuối trang trước, `pos` tính ra khoảng cách chênh lệch ký tự (ví dụ: 80 ký tự).
  - `LocalTtsReadAloudService` nhận `paragraphStartPos = pos` và thực hiện `source.substring(start)`.
  - **Hậu quả:** TTS cắt phăng 80 ký tự đầu tiên của đoạn văn và chỉ đọc phần còn lại từ giữa câu/giữa từ! Người dùng lập tức thấy **mất chữ/cụt câu ngay khi bấm chuyển sang TTS**.

### 🔴 Nguyên nhân 4: Chunking quá nhỏ (`MAX_CHUNK_CHARS = 140`) xé vụn câu văn và cắt sai dấu câu
- **Cơ chế lỗi:** 
  - `MAX_CHUNK_CHARS = 140` trong `VieNeuNanoOnnxEngine` là quá ngắn đối với một câu văn miêu tả thông thường (trung bình 150-220 ký tự).
  - `clauseRegex` trong `TtsTextSplitter` chứa ký tự ngoặc kép `\"“”`, khiến các câu mở đầu bằng lời thoại `"... "` bị cắt rời dấu ngoặc kép thành 1 mảnh riêng biệt hoặc ngắt nhịp giữa chừng.
  - Mỗi lần nối chunk trong cùng 1 đoạn, `trimAndFade` lại cắt đầu/đuôi và chèn thêm 80ms silence làm mất liên kết âm điệu tự nhiên.

---

## 2. Kế hoạch Triển khai & Kết quả (Execution Phases)

| Phase | Tên Phase | Mục tiêu | Trạng thái |
|-------|-----------|----------|------------|
| 01 | **Atomic Player Session Coordinator** | Hợp nhất luồng phát, triệt tiêu xung đột giữa `playNextRequest` và `queueNextMediaItemIfReady`, chặn double-seek | ✅ HOÀN THÀNH |
| 02 | **Acoustic Silence Trimming Refinement** | Hạ ngưỡng silence xuống an toàn (`thresh = 0.003f` ~ -50 dB), tăng lead padding 45ms, bảo toàn 100% phụ âm vô thanh | ✅ HOÀN THÀNH |
| 03 | **Start-Position Paragraph Boundary Preservation** | Sửa logic khởi động TTS trong `ReadAloud.kt` & service: luôn đọc từ đầu câu/đoạn trọn vẹn, không cắt xén | ✅ HOÀN THÀNH |
| 04 | **Smart Chunking & Punctuation Boundary Tuning** | Nâng ngưỡng chunk lên 220 ký tự, tinh chỉnh regex ngắt câu thông minh không xé lẻ lời thoại và ngoặc kép | ✅ HOÀN THÀNH |
| 05 | **Comprehensive Unit & Audio Waveform Tests** | Viết test kiểm tra tính toàn vẹn ký tự từ đầu vào đến đầu ra, test audio onset energy không bị cắt | ✅ HOÀN THÀNH |
| 06 | **Thực nghiệm trên LDPlayer & Xác thực Logcat** | Test trực tiếp trên LDPlayer, xác nhận không còn hiện tượng mất chữ ở cả 2 trường hợp (chuyển sang TTS & chuyển giữa các đoạn) | ✅ HOÀN THÀNH |
| 07 | **Build Release APK & Dispatch Telegram** | Biên dịch Debug APK mới, upload Google Drive và gửi báo cáo vào nhóm Telegram `databasedrduc` (Topic `MyApps`) | ✅ HOÀN THÀNH |

---

## 3. Tech Stack & Files to Modify
- **Ngôn ngữ:** Kotlin 2.1, Jetpack Compose, AndroidX Media3 / ExoPlayer 1.8.0
- **Files chính cần sửa:**
  1. `app/src/main/java/io/legado/app/service/LocalTtsReadAloudService.kt` (Phase 01 & Phase 03)
  2. `app/src/main/java/io/legado/app/model/tts/VieNeuNanoOnnxEngine.kt` (Phase 02 & Phase 04)
  3. `app/src/main/java/io/legado/app/model/tts/TtsTextSplitter.kt` (Phase 04)
  4. `app/src/main/java/io/legado/app/model/ReadAloud.kt` (Phase 03)
  5. `app/src/test/java/io/legado/app/model/tts/VieNeuTextIntegrityTest.kt` (Phase 05 - New test)
