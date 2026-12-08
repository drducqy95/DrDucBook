# Plan: P134 - Tối Ưu Hóa Toàn Diện Engine TTS: Khắc Phục Triệt Để Lỗi Nhảy Đoạn/Mất Chữ & Đồng Bộ Kiến Trúc Vbook

Created: 2026-10-26T21:45:00+07:00
Status: 🟡 Planning / In Review
Target Process: `com.drducbook.app.debug:tts_onnx` & `com.drducbook.app.debug`
Target Device: LDPlayer `emulator-5554` (Android 14, x86_64)

---

## 1. Executive Summary & Root Cause Analysis

Qua việc phân tích sâu logcat thực tế vừa phát sinh trên thiết bị LDPlayer kết hợp giải mã kỹ thuật đảo ngược (Reverse Engineering) từ `vBook_1.1.1.apk` và mã nguồn Vbook, chúng tôi đã xác định chính xác **3 nguyên nhân gốc rễ (Root Causes)** dẫn đến hiện tượng "mất chữ" (word-dropping / paragraph cutting) và độ trễ trong TTS của DrDucBook:

### 1.1. Root Cause 1: Lỗi Cắt Ngang Đoạn Đang Phát Trong ExoPlayer Queue (`LocalTtsReadAloudService.kt`)
- **Triệu chứng:** Đoạn văn đang đọc dở (ví dụ mới đọc được 2–3 giây trong tổng số 12.78 giây) thì đột ngột bị ngắt và nhảy cóc sang đoạn tiếp theo.
- **Nguyên nhân chính xác:** Tại dòng 563 của `LocalTtsReadAloudService.kt`:
  ```kotlin
  player.addMediaItem(mediaItem)
  val newIndex = player.mediaItemCount - 1
  if (player.playbackState == Player.STATE_ENDED || player.currentMediaItemIndex != newIndex) {
      player.seekToDefaultPosition(newIndex)
      player.prepare()
  }
  ```
  Khi ExoPlayer đang phát đoạn $N$ (`currentMediaItemIndex = 0`), tiến trình prefetch hoặc luồng tổng hợp nền nạp tiếp đoạn $N+1$ vào cuối hàng đợi (`newIndex = 1`). Điều kiện `player.currentMediaItemIndex != newIndex` (`0 != 1`) **LUÔN LUÔN ĐÚNG**!
  Hậu quả: Lệnh `player.seekToDefaultPosition(newIndex)` bị kích hoạt ngay lập tức, **CẮT NGANG THÔ BẠO** đoạn đang phát để nhảy sang đoạn mới!

### 1.2. Root Cause 2: Xung Đột Kép Khi Chuyển Đoạn Giữa `onPlaybackStateChanged` và `onMediaItemTransition`
- **Triệu chứng:** Khi một đoạn phát hết, ứng dụng gửi 2 lần sự kiện cập nhật vị trí, dẫn đến nhảy cóc qua 1 đoạn hoặc lặp lại đoạn vừa phát.
- **Nguyên nhân:** ExoPlayer khi bật `player.play()` với playlist nhiều hơn 1 item sẽ **TỰ ĐỘNG** chuyển sang track kế tiếp và kích hoạt callback `onMediaItemTransition(nextItem, REASON_AUTO)`. Tuy nhiên, trong `onPlaybackStateChanged(STATE_ENDED)`, mã nguồn lại tiếp tục gọi thủ công `player.seekToDefaultPosition(nextIndex)` và gọi `onParagraphTransition(nextPara)` lần thứ hai, tạo ra race-condition giữa luồng sự kiện ExoPlayer và luồng coroutine quản lý.

### 1.3. Root Cause 3: Nguy Cơ Mất Từ Tại Ranh Giới Chunking (`TtsTextSplitter.kt`)
- **Triệu chứng:** Các đoạn văn dài hơn 260 ký tự khi bị chia nhỏ thành các chunk qua `TtsTextSplitter.kt` có thể bị mất từ ở điểm ngắt nếu chứa số thập phân, tỷ lệ (`6. 33`, `1/14`), hoặc dấu gạch ngang em-dash.

---

## 2. Kiến Trúc Tham Chiếu Từ Vbook (`vBook_1.1.1.apk`)

Phân tích `vBook_1.1.1.apk` cho thấy:
1. **Quản lý hàng đợi âm thanh:** Vbook sử dụng kiến trúc tuần tự không dùng seek cưỡng bức khi đang phát. Việc chuẩn bị âm thanh được buffer vào cache trước, và audio player chỉ nhận lệnh chuyển đoạn khi track hiện tại đã hoàn tất 100% thời lượng.
2. **Theo dõi vị trí chữ (Offset Tracking):** Vbook triển khai lớp `nf2` (`CharSequence`) bọc từng ký tự bằng tuple `wpc(char, originalIndex)` kết hợp thuật toán tìm kiếm đa chuỗi **Aho-Corasick Automaton**, giúp thay thế đồng thời hàng nghìn từ vựng với độ phức tạp $O(N)$ mà không làm sai lệch vị trí con trỏ tô sáng (Highlight).
3. **Engine VieNeu C++ Native:** Vbook tích hợp `libvieneutts.so` + `libaudiocpp.so` chạy trực tiếp mô hình GGUF `vieneu-v3-turbo.gguf` với tập lệnh tăng tốc NEON/AVX.

---

## 3. Phân Kỳ Triển Khai (Phases Breakdown)

| Phase | Tên Giai Đoạn | Mục Tiêu | Trạng Thái |
|-------|--------------|----------|------------|
| **Phase 1** | **Khắc Phục Triệt Để Lỗi ExoPlayer Queue & Chấm Dứt Mất Chữ** | Sửa `playNextRequest`, loại bỏ seek cưỡng bức khi đang phát; đồng bộ hóa cơ chế `onMediaItemTransition` đơn nhất | 🟡 Pending Review |
| **Phase 2** | **Nâng Cấp `TtsTextSplitter` & Bảo Vệ Ranh Giới Từ** | Đảm bảo không bao giờ cắt vụn câu ở các từ viết tắt, số thập phân, tỷ lệ; ghép nối âm thanh gapless giữa các chunk | ⚪ Pending |
| **Phase 3** | **Kiểm Thử Thực Tế Trên LDPlayer & Đóng Gói Release** | Test trực tiếp trên Chương 4 truyện *Quái Vật Đồ Giám*, đo logcat xác nhận 0 mất chữ, upload Drive & Telegram | ⚪ Pending |

---

## 4. Chi Tiết Kỹ Thuật Từng Phase

Xem các file chi tiết:
- [Phase 1: Fix ExoPlayer Queue Race Conditions](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/plans/261026-2145-fix-tts-word-skipping-and-vbook-alignment/phase-01-fix-exoplayer-queue-race-conditions.md)
- [Phase 2: Harden Text Splitter & Synthesis](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/plans/261026-2145-fix-tts-word-skipping-and-vbook-alignment/phase-02-harden-text-splitter-and-synthesis.md)
- [Phase 3: Vbook Alignment & Verification](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/plans/261026-2145-fix-tts-word-skipping-and-vbook-alignment/phase-03-vbook-engine-alignment-and-benchmarking.md)
