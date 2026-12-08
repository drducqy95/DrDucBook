# Phase 04: TTS Audiobook Immersive UI (Giao Diện Sách Nói Toàn Màn Hình Tương Tự vBook)

Status: ⬜ Pending
Dependencies: Phase 01, Phase 02, Phase 03

## Objective
Xây dựng **Chế độ Sách nói (Audiobook Mode)** chuyên dụng toàn màn hình bằng Jetpack Compose khi người dùng nghe TTS, tương tự vBook và các ứng dụng sách nói cao cấp (Storytel, Audible). Cho phép chuyển đổi 1 chạm mượt mà giữa chế độ "Đọc trang chữ" và chế độ "Nghe sách nói".

## Requirements

### Functional
- [ ] **Nút chuyển đổi chế độ 1 chạm (Mode Switcher)**:
  - Bổ sung nút "Giao diện Sách nói" trong `ReadAloudSheet.kt` và thanh công cụ khi đang đọc.
  - Bấm vào lập tức chuyển sang màn hình `TtsAudiobookScreen` mà không làm ngắt quãng âm thanh đang phát.
- [ ] **Thiết kế Giao diện `TtsAudiobookScreen` (Material 3 Expressive)**:
  - **Phần trên**: TopAppBar kính mờ (Glassmorphism) với nút quay lại trang đọc, tên sách, tên tác giả, nút Cài đặt TTS và nút Hẹn giờ ngủ.
  - **Phần giữa (Visual & Text Sync)**:
    - Bìa sách nghệ thuật với hiệu ứng đĩa quay (Vinyl disc rotation) khi đang phát và đứng yên khi tạm dừng, nền mờ tự nhiên (blurred ambient glow) trích xuất từ màu chủ đạo bìa sách.
    - Hoặc tùy chọn chuyển sang **Khung cuộn lời/văn bản (Karaoke Synced Text View)**: Hiển thị các đoạn văn bản xung quanh, đoạn đang đọc nổi bật ở giữa với cỡ chữ lớn, tự động cuộn mượt mà theo tiến độ đọc. Bấm vào đoạn nào -> TTS nhảy tới đọc đoạn đó ngay.
  - **Phần dưới (Player Controls)**:
    - Thanh trượt tiến độ chương (SeekBar) hiển thị thời gian / vị trí ký tự trong chương.
    - Cụm nút bấm media lớn: `[Tua lùi 15s / Đoạn trước]`, `[Chương trước]`, `[Play/Pause cỡ lớn nổi bật]`, `[Chương sau]`, `[Tua tới 15s / Đoạn sau]`.
    - Hàng phím tiện ích nhanh: Chọn tốc độ đọc (sử dụng component Precision Stepper ở Phase 1), Chọn giọng đọc/Engine, Nút BGM Mixer (Phase 06), Nút danh sách mục lục (TOC).
- [ ] **Nút quay lại Đọc chữ**:
  - Bấm nút Back hoặc icon "Chế độ đọc chữ": Màn hình đọc chữ lập tức mở ra đúng trang và đúng vị trí câu đang phát âm.

### Non-Functional
- Giao diện 60fps mượt mà, hỗ trợ cả màn hình dọc và xoay ngang (Landscape).

## Implementation Steps
1. [ ] Xây dựng Contract & State: `TtsAudiobookContract.kt` và `TtsAudiobookViewModel.kt`.
2. [ ] Xây dựng Composable `TtsAudiobookScreen.kt`:
   - `AudiobookCoverDiscVisual`: Bìa sách xoay + hiệu ứng mờ nền.
   - `AudiobookTextLyricScroller`: Danh sách đoạn cuộn mượt mà theo `nowSpeak`.
   - `AudiobookMediaControlPanel`: Cụm phím điều khiển đa phương tiện cỡ lớn.
3. [ ] Đăng ký Route `MainRouteTtsAudiobook` trong hệ thống Navigation 3 của `MainActivity` / `ReadBookActivity`.
4. [ ] Thêm nút điều hướng chuyển đổi trong `ReadAloudSheet.kt`.
5. [ ] Đảm bảo đồng bộ trạng thái hai chiều giữa `TtsAudiobookViewModel` và `ReadBook`.

## Files to Create/Modify
- `app/src/main/java/io/legado/app/ui/book/audio/tts/TtsAudiobookContract.kt` (Tạo mới)
- `app/src/main/java/io/legado/app/ui/book/audio/tts/TtsAudiobookViewModel.kt` (Tạo mới)
- `app/src/main/java/io/legado/app/ui/book/audio/tts/TtsAudiobookScreen.kt` (Tạo mới)
- `app/src/main/java/io/legado/app/ui/book/read/sheet/ReadAloudSheet.kt` (Chỉnh sửa)
- `app/src/main/java/io/legado/app/ui/book/read/ReadBookActivity.kt` (Chỉnh sửa)
- `app/src/main/java/io/legado/app/ui/main/MainNavKey.kt` (Chỉnh sửa)
- `app/src/main/java/io/legado/app/ui/main/MainNavGraph.kt` (Chỉnh sửa)

## Test Criteria
- [ ] Khi đang đọc, bấm icon "Sách nói" trên thanh nổi: Chuyển sang `TtsAudiobookScreen`, âm thanh đọc tiếp tục liên tục không bị gián đoạn.
- [ ] Đĩa bìa sách xoay nhịp nhàng khi phát, dừng lại khi bấm Pause.
- [ ] Danh sách chữ cuộn mượt theo từng đoạn đang đọc.
- [ ] Bấm vào một đoạn khác trong danh sách: Giọng đọc lập tức chuyển sang đoạn đó.
- [ ] Bấm nút quay lại: Trở về giao diện đọc sách thông thường đúng vị trí đoạn vừa nghe.
