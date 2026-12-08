# Plan: Studio Sách Nói - UI Translation, Layout Fix, Voice Cloning Registration & Chapter Playback

**Milestone:** P172  
**Created:** 2026-11-04  
**Status:** DRAFT (Awaiting User Approval)  
**Target Module:** `:app` (`io.legado.app.ui.audiobook.studio`, `io.legado.app.model.tts`, `io.legado.app.model.audiobook`)

---

## 1. Executive Summary

Dựa trên phân tích 3 ảnh giao diện đính kèm của người dùng và codebase thực tế của ứng dụng, hệ thống xác định 4 vấn đề cốt lõi cần giải quyết:
1. **Dịch tự động thông tin sách & chương trên UI**: Tiêu đề truyện ("阵问长生", "王妈在顾家当保姆后全家只会搞笑了"), tác giả, và tiêu đề chương ("第1章 墨画", "第2章 道碑",...) chưa được dịch tự động sang tiếng Việt trên bottom sheet chọn truyện và màn hình mục lục sách nói; đồng thời tác giả của sách "Umine the Island Inn" hiển thị chuỗi ISO timestamp (`2026-11-03T15:23:55.083Z`).
2. **Lỗi bố cục giao diện (Layout Squish & Overflow)**: Trong modal "Mục Lục: 阵问长生", tab filter `"Chưa tạo (1428)"` bị co bóp thành một cột dọc 1 ký tự (`C\nh\nư\na...`), và nút hành động `"Tạo 1428 chương t..."` bị tràn/cắt xén văn bản.
3. **Lỗi chức năng tạo giọng clone (Voice Cloning)**: Khi clone giọng mới qua `VoiceCloningDialog`, giọng mới không xuất hiện trong danh sách lựa chọn của Studio Sách Nói, và không chạy/tổng hợp được giọng mới do lưu sai thư mục mô hình hoạt động và không cập nhật tham chiếu state của ViewModel.
4. **Bổ sung chức năng Play cho sách ở Studio Sách Nói**: Bổ sung nút nghe thử (Play) cho từng chương riêng lẻ đã tạo audio ngay trong sheet mục lục, kèm thanh mini-player điều khiển và hỗ trợ phát tuần tự toàn bộ các chương trong truyện.

---

## 2. Root Cause Analysis

### 2.1 Issue 1: Untranslated Book & Chapter Metadata & Timestamp Author
- `AudiobookStudioViewModel` truy vấn trực tiếp từ `appDb.bookDao.all` và `appDb.bookChapterDao.getChapterList(book.bookUrl)`.
- Giao diện `AudiobookStudioScreen` hiển thị trực tiếp `book.name`, `book.author`, `ch.title` nguyên bản chữ Hán mà không thông qua `TranslateDynamicUiTextUseCase`.
- Thuộc tính `author` của sách nếu chứa chuỗi ngày giờ ISO hoặc trống không được chuẩn hóa, dẫn đến hiển thị thô `2026-11-03T15:23:55.083Z`.

### 2.2 Issue 2: Layout Squish on Filter Chips & Button Truncation
- Tại dòng 514 của `AudiobookStudioScreen.kt`, hàng chứa 3 `FilterChip` ("Tất cả", "Đã có audio", "Chưa tạo") sử dụng `Row(modifier = Modifier.fillMaxWidth())` không có `horizontalScroll(rememberScrollState())` hay `LazyRow`. Khi số lượng chương lớn (vd: `1428`), bề rộng vượt quá màn hình khiến Compose co bóp chip thứ 3 xuống còn ~30dp, ép các chữ cái xuống dòng đơn lẻ theo chiều dọc.
- Hàng nút hành động nhanh có chuỗi văn bản dài ("Tạo 1428 chương thiếu") chưa được tối ưu kích thước hoặc cuộn linh hoạt.

### 2.3 Issue 3: Voice Cloning Registration & Synthesis Failure
- Trong `VieNeuVoiceCloner.kt`, thư mục lưu trữ giọng clone bị gán cứng vào `File(root, NANO_MODEL_ID)`. Nếu mô hình VieNeu Nano/Turbo được lưu ở thư mục khác hoặc trong `external_assets`, các tệp đặc trưng (`speaker.emb.txt`, `ref_codes.txt`) bị ghi vào thư mục ảo không ăn khớp với đường dẫn thực tế `model.directoryPath` mà `VieNeuNanoOnnxEngine` và `VieNeuAudioCppTtsEngine` đọc.
- Trong `AudiobookStudioViewModel.kt`: Khi `loadData()` được gọi lại, `state.wizardSelectedModel ?: models.firstOrNull()` vẫn giữ tham chiếu model cũ trong `_uiState`, khiến danh sách `model.voices` trong UI không được cập nhật giọng mới.
- Chưa tự động chọn giọng mới vừa clone làm `wizardSelectedVoice`.

### 2.4 Issue 4: Missing Audio Playback in Audiobook Studio
- `AudiobookChapterDisplayItem` và `AudiobookStudioScreen` hiện chỉ có nút Download (Tải), Share (Chia sẻ), và Refresh (Tạo lại). Hoàn toàn thiếu nút Play để nghe thử chương vừa tạo.
- Chưa có bộ phát mini-player nội bộ (Play/Pause, Seek, Tua, Next/Prev) để phát nhanh từng chương hoặc phát tuần tự các chương của truyện.

---

## 3. Architecture & Implementation Plan

```mermaid
flowchart TD
    A["AudiobookStudioScreen"] -->|Intent| B["AudiobookStudioViewModel"]
    B -->|Fetch & Translate| C["TranslateDynamicUiTextUseCase"]
    B -->|Model & Voice List| D["LocalTtsModelRegistry"]
    B -->|Audio File Access| E["AudiobookStorage"]
    B -->|Local Playback| F["AudiobookStudioMediaPlayer"]
    G["VoiceCloningDialog"] -->|Clone Voice| H["VieNeuVoiceCloner"]
    H -->|Update active model dir| D
    H -->|Intent.VoiceCloned| B
```

### Phase Breakdown

- **Phase 01:** Dịch tự động tên sách, tác giả và tiêu đề chương trên UI Studio Sách Nói
  - Tích hợp `TranslateDynamicUiTextUseCase` vào `AudiobookStudioViewModel`.
  - Tự động dịch tên sách, tác giả, lọc bỏ chuỗi ISO date của tác giả.
  - Dịch theo lô (batch) tiêu đề chương khi mở mục lục truyện.
- **Phase 02:** Khắc phục lỗi bố cục Filter Chips và nút hành động trong Chapter Browser Sheet
  - Chuyển `Row` chứa Filter Chips thành `Row` có `Modifier.horizontalScroll(rememberScrollState())` (hoặc `LazyRow`).
  - Tối ưu hàng nút hành động nhanh, chống tràn và cắt xén chữ.
- **Phase 03:** Sửa lỗi đăng ký và kích hoạt giọng clone VieNeu Voice Cloning
  - Sửa `VieNeuVoiceCloner` để tìm đúng thư mục mô hình hoạt động từ `modelRegistry.list()`.
  - Thêm intent `AudiobookStudioIntent.VoiceCloned(voiceId)` để tải lại model và tự động chọn giọng mới.
  - Đồng bộ hoá `tts-model.json` và `voices_v3_nano.json`.
- **Phase 04:** Bổ sung tính năng phát âm thanh (Play) từng chương và tuần tự toàn bộ truyện
  - Thêm trạng thái phát nhạc vào `AudiobookStudioUiState`: `playbackPlayingIndex`, `playbackIsPlaying`, `playbackProgressMs`, `playbackDurationMs`.
  - Bổ sung nút Play/Pause tại từng item chương có audio trong `AudiobookChapterBrowserSheet`.
  - Thêm thanh Mini-Player ở đáy màn hình với slider tua, nút Play/Pause, Next/Prev.
  - Hỗ trợ chế độ phát tuần tự tự động sang chương tiếp theo khi hết chương (`onCompletion`).
- **Phase 05:** Unit test, build verification & regression check
  - Viết unit test kiểm tra dịch tiêu đề, lọc tác giả timestamp, đăng ký voice clone và logic phát tuần tự.
  - Compile Kotlin và chạy unit test suite để đảm bảo không có regression.

---

## 4. Acceptance Criteria

1. ✅ Mọi tên truyện, tác giả chữ Hán ("阵问长生", "观虚",...) và tiêu đề chương ("第1章 墨画" -> "Chương 1 Mặc Họa") được dịch tự động sang tiếng Việt mượt mà trên UI.
2. ✅ Tác giả sách nếu chứa chuỗi ngày giờ ISO (`2026-11-...`) được làm sạch, không hiển thị timestamp trên UI.
3. ✅ Tab filter "Chưa tạo (1428)" và nút hành động hiển thị đầy đủ, không bị co bóp thành 1 cột dọc và không bị cắt xén chữ.
4. ✅ Khi tạo giọng clone mới, giọng lập tức xuất hiện trong danh sách giọng đọc của Studio Sách Nói và được tự động chọn để sử dụng ngay; việc tổng hợp TTS với giọng clone chạy thành công.
5. ✅ Có nút Play/Pause trên từng chương đã có audio; bấm phát nghe được ngay lập tức kèm thanh mini-player; hỗ trợ phát tuần tự toàn bộ truyện.
6. ✅ Code tuân thủ MVI/UDF Clean Architecture, test unit pass 100%, compile không lỗi.
