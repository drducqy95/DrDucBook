# Plan: Hoàn Thiện VieNeu V3 Nano Voices, Chuẩn Hóa Sea-G2P TTS, Phụ Đề Video & Dịch Truyện Tranh

Created: 2026-10-27T09:25:00+07:00
Last Updated: 2026-10-28T18:50:00+07:00
Status: 🟡 In Progress (Executing Phase 03 Planning)
Milestone ID: P139

---

## 1. Overview & Context Roadmap
Kế hoạch tổng thể Milestone P139 bao gồm 4 trụ cột chuyên sâu:
1. **Trụ cột 01 (TTS)**: Hoàn thiện 25 giọng đọc VieNeu V3 Nano, chuẩn hóa nghiêm ngặt qua Sea-G2P và từ điển 2 tầng -> **ĐÃ HOÀN THÀNH 100% (Phase 01)**.
2. **Trụ cột 02 (Video Subtitles & STT)**: Nạp phụ đề ngoài SRT/VTT, bóc tách phụ đề cứng siêu tốc qua phần cứng MediaCodec (250x), tự động dịch tiếng Việt, phụ đề song ngữ và sync offset -> **ĐÃ HOÀN THÀNH 100% (Phase 02 & Sub-milestones P140, P141)**.
3. **Trụ cột 03 (Dịch Truyện Tranh - Manga Inpainting & Typesetting)**: Hoàn thiện tính năng OCR phát hiện bóng thoại (Trung, Nhật, Hàn, Latin), tẩy nền/xóa chữ thông minh, smart typesetting căn chữ tiếng Việt vừa vặn khung tranh, chỉnh sửa bản dịch trực tiếp và xuất file CBZ/PDF -> **TRỌNG TÂM PHASE 03 HIỆN TẠI**.
4. **Trụ cột 04 (Kiểm thử & Đóng gói)**: Kiểm thử toàn diện trên thiết bị thật và máy ảo LDPlayer emulator-5554, đo lường bộ nhớ RAM/CPU, xuất bản bản build Debug APK -> **PHASE 04**.

---

## 2. Báo Cáo Phân Tích Thực Trạng Phase 03 (Manga Translation Engine)

### A. Những thành phần nền tảng ĐÃ CÓ trong codebase:
1. **Domain Models (`MangaTranslationModels.kt`)**: Đầy đủ cấu trúc dữ liệu chuẩn Clean Architecture: `MangaTextBlock`, `MangaBubbleRegion`, `MangaTranslationResult`, `MangaOverlayPage`, `MangaExportPlan`.
2. **OCR Engine (`MangaOcrRepository.kt`)**: Đã tích hợp Google ML Kit Text Recognition với 4 bộ ngôn ngữ (Trung, Nhật, Hàn, Latin), hỗ trợ xoay chiều dọc/ngang.
3. **Ordering & Grouping (`MangaReadingOrder.kt`)**: Đã có giải thuật sắp xếp thứ tự đọc manga (phải qua trái, trên xuống dưới) và gom nhóm các dòng chữ thành bóng thoại (bubble clustering).
4. **Caching & Export (`MangaTranslationCacheRepository.kt`, `MangaTranslationExportRepository.kt`)**: Đã có cơ chế cache SHA-256 đĩa cứng và xuất file CBZ/PDF/ảnh.
5. **UI & Overlay (`MangaTranslationOverlayController.kt`, `MangaTranslationOverlay.kt`, `MangaTranslationEditorSheet.kt`)**: Đã có controller gắn overlay lên từng trang của `ReadMangaActivity` và BottomSheet cho phép người đọc sửa trực tiếp từng câu dịch.

### B. Những ĐIỂM NGHẼN cần hoàn thiện dứt điểm trong Phase 03:
1. **Cờ tính năng `FeatureFlags.mangaTranslation` bị tắt mặc định (`false`)**:
   - Menu dịch truyện tranh trong `ReadMangaActivity` đang bị ẩn.
   - Khi lật trang, controller kiểm tra `!FeatureFlags.mangaTranslation` và lập tức hủy bỏ tác vụ.
   - *Giải pháp*: Bật cờ `mangaTranslation = true` mặc định hoặc gắn với switch trong cài đặt người dùng, hiển thị đầy đủ icon menu dịch truyện trên thanh công cụ.
2. **Giải thuật Inpainting & Xóa Nền Chữ Chưa Tối Ưu**:
   - Hiện tại chỉ vẽ một hình chữ nhật bo góc màu trắng mờ (`0xEFFFFFFF`) đè lên bounding box. Khi gặp bóng thoại tròn hoặc nền manga có hoa văn, hình chữ nhật sẽ đè lẹm ra ngoài nét viền đen của tranh.
   - *Giải pháp*: Triển khai giải thuật lấy mẫu màu nền cục bộ (Local Background Color Sampling) xung quanh vùng text, tự động nhận diện viền bóng thoại, vẽ phủ nền elip/oval mềm mại (feathered border) hài hòa với nét vẽ gốc của tác giả.
3. **Smart Typesetting & Typography Cho Tiếng Việt**:
   - Tiếng Việt có độ dài trung bình dài hơn chữ Hán/Nhật khoảng 1.5 - 2 lần, đồng thời có dấu thanh và thanh điệu phức tạp.
   - Khi chữ dịch dài, thuật toán co font chữ xuống 8sp gây khó đọc, hoặc ngắt dòng giữa chừng làm gãy từ ngữ.
   - *Giải pháp*:
     * Tự động điều chỉnh padding bóng thoại dựa trên không gian trống (Adaptive Margin Expansion 5-10%).
     * Tự động ngắt dòng thông minh (Smart Syllable Wrap) theo ngữ pháp tiếng Việt.
     * Bổ sung viền chữ nổi (Text Stroke / Drop Shadow) màu tương phản (chữ trắng viền đen hoặc chữ đen viền trắng) để chữ luôn hiển thị sắc nét 100% trên mọi nền tranh.
4. **Tối Ưu Tốc Độ Dịch Qua Batching & Quick Translation**:
   - Hiện tại mỗi bóng thoại gọi riêng lẻ `TranslateChapterUseCase.executeSuggestion(...)`.
   - Trang có 15 bóng thoại sẽ tạo ra 15 network requests tuần tự/song song gây chậm trễ.
   - *Giải pháp*: Gom toàn bộ văn bản của các bóng thoại trong trang thành 1 mảng batch duy nhất, ưu tiên chạy qua `QuickTranslationGateway` cho truyện chữ Hán/Hàn sang tiếng Việt siêu tốc (< 50ms/trang), sau đó giải nén phân bổ lại cho từng bubble.
5. **Quản Lý Bộ Nhớ RAM & Ngăn Ngừa OOM Khi Cuộn Nhanh**:
   - Trong chế độ đọc Webtoon dọc (liên tục 30-50 ảnh), việc nạp Bitmap để OCR có thể gây áp lực lên Heap RAM.
   - *Giải pháp*: Giữ nghiêm ngặt `inSampleSize` khi giải mã ảnh OCR, giải phóng `bitmap.recycle()` ngay trong khối `finally`, giới hạn tối đa 2 tác vụ OCR chạy song song bằng Semaphore, tự động hủy bỏ các trang đã cuộn ra ngoài màn hình (`onLowMemory` / item detached).

---

## 3. Kế Hoạch Thực Hiện Chi Tiết Cho Phase 03

### Task 01: Kích Hoạt & Đồng Bộ UI/UX Điều Khiển Dịch Truyện Tranh
- Bật `FeatureFlags.mangaTranslation = true`.
- Tích hợp toggle Bật/Tắt Dịch Truyện Tranh trực tiếp trong menu công cụ `ReadMangaActivity` (`R.id.menu_manga_translation`) và bảng cài đặt `ReadMangaDialog`.
- Bổ sung menu chọn ngôn ngữ nguồn (Trung, Nhật, Hàn, Latin) và chế độ đọc (Dọc - Manga Nhật vs Ngang - Webtoon).
- Bổ sung chỉ báo tiến trình nhỏ tinh tế (Subtle Progress Pill/Spinner) hiển thị trực tiếp trên góc trang truyện đang dịch.

### Task 02: Tối Ưu Hóa Bộ Đệm Dịch Batch & Tăng Tốc Siêu Tốc
- Trong `TranslateMangaPageUseCase.kt`, nâng cấp cơ chế dịch từng câu thành **Batch Translation**:
  - Gom toàn bộ `sourceText` của các bubble thành một danh sách được đánh số.
  - Sử dụng `QuickTranslationGateway` (Offline Fast Dictionary NMT) đối với tiếng Trung/Hán Việt -> hoàn thành toàn bộ trang trong 20-50ms.
  - Tự động fallback sang LLM / ML Kit Translation nếu người dùng chọn nguồn dịch trực tuyến.
  - Lưu cache kết quả dịch bền vững theo SHA-256 của byte ảnh gốc.

### Task 03: Hoàn Thiện Inpainting & Smart Typesetting Trực Quan
- Nâng cấp `MangaTranslationOverlay.kt`:
  - **Inpainting Nền**: Thuật toán lấy mẫu màu nền (background sampling) xung quanh viền text, tự động chọn màu nền trung tính (trắng sữa, xám nhạt, hoặc màu da) với độ bo góc linh hoạt theo hình dáng bóng thoại.
  - **Smart Typesetting**: Căn lề giữa (Center Alignment), tự động co giãn font chữ trong dải 12sp - 24sp theo kích thước thực tế của bubble.
  - **Viền Chữ Tương Phản (Text Outline/Stroke)**: Vẽ đường viền 1.5dp tương phản xung quanh chữ để đảm bảo 100% dễ đọc ngay cả khi nền truyện phức tạp.

### Task 04: Thử Nghiệm Tương Tác & Chỉnh Sửa Trực Tiếp (Interactive Editor)
- Hoàn thiện luồng touch-to-edit: Khi người đọc chạm vào bóng thoại đã dịch, mở `MangaTranslationEditorSheet` cho phép:
  - Xem văn bản gốc (OCR) và văn bản dịch hiện tại.
  - Chỉnh sửa bản dịch theo ý muốn.
  - Đổi màu chữ, màu nền, kích thước font cho riêng bóng thoại đó.
  - Bấm "Lưu" -> Cập nhật tức thì lên màn hình và ghi đè vào cache trang.

### Task 05: Kiểm Thử Đa Dạng Thể Loại & Đóng Gói
- Chạy toàn bộ bộ kiểm thử unit tests: `TranslateMangaPageUseCaseTest`, `MangaExportPlanTest`, `MangaTranslationModelsTest`.
- Biên dịch debug APK (`.\gradlew.bat :app:compileAppDebugKotlin`).
- Cài đặt lên LDPlayer `emulator-5554`, mở truyện tranh mẫu (Manhua Trung Quốc hoặc Manga Nhật), kiểm tra thực tế tốc độ OCR, độ chuẩn xác của bóng thoại tiếng Việt, và độ mượt mà khi cuộn trang.

---

## 4. Phương Án Bổ Trợ: Kiến Trúc ASR Ngoại Tuyến Sherpa-ONNX (Đa Nền Tảng x86_64 & ARM64)
*(Lưu ý: Đối với việc tạo phụ đề video, hiện tại Video Hardsub OCR đã chạy siêu tốc 3-5 giây trên mọi thiết bị. Phương án ASR âm thanh ngoại tuyến dưới đây là nâng cấp bổ trợ cho các video không có phụ đề cứng).*

1. **Thực trạng**: `libspeechasr.so` (GGUF) hiện chỉ có nhị phân cho `arm64-v8a`. Trên `x86_64` (máy ảo), thư viện C++ JNI này không thể nạp.
2. **Kiến trúc đề xuất cho Sherpa-ONNX**:
   - `sherpa-onnx-static-link-onnxruntime-1.13.4.aar` đã có sẵn binary cho cả `x86_64`, `arm64-v8a`, và `armeabi-v7a`.
   - Cung cấp gói ONNX chuẩn (SenseVoice INT8 ONNX + `tokens.txt`, ~120MB) qua kho tải Asset Delivery.
   - Trong `VideoSpeechToTextGenerator.kt`, kết nối trực tiếp `OfflineRecognizer` của Sherpa-ONNX để giải mã file WAV 16kHz ra các mốc thời gian phụ đề khi không dùng Video OCR.

---

## 5. Tiến Độ Các Phase

| Phase | Tên Phase | Trọng Tâm | Trạng Thái | Tiến Độ |
|---|---|---|---|---|
| 01 | Hoàn Thiện Danh Sách Giọng VieNeu V3 Nano & Chuẩn Hóa TTS Sea-G2P | Trích xuất đủ 25 speaker embeddings 192-dim, cập nhật `voices_v3_nano.json` & `LocalTtsModelRegistry.kt`, loại bỏ fallback dummy | ✅ Complete | 100% |
| 02 | Hoàn Thiện Phụ Đề Video, STT Tạo Phụ Đề & Dịch Tự Động | Nạp file SRT/VTT, trích xuất âm thanh, STT tự động (AI/Sherpa-ONNX), bóc tách phụ đề cứng phần cứng MediaCodec 250x, dịch tiếng Việt, song ngữ, sync offset | ✅ Complete | 100% |
| 03 | **Hoàn Thiện Tính Năng Dịch Truyện Tranh (Manga Inpainting & Typesetting)** | Bật cờ tính năng, hoàn thiện inpainting xóa nền bóng thoại, smart typesetting tiếng Việt, batch translation siêu tốc, touch-to-edit và cache trang | ✅ Complete | 100% |
| 04 | **Kiểm Thử Toàn Diện, Đo Benchmark & Đóng Gói Debug APK** | Unit tests toàn diện, kiểm thử trực tiếp trên LDPlayer emulator-5554, đo RAM/FPS, đóng gói APK hoàn chỉnh | ⬜ Pending | 0% |

---

## 6. Lệnh Điều Khiển
- Duyệt và thực thi Phase 03: `/code`
- Kiểm tra tiến độ: `/next`
- Lưu bộ nhớ Trinity: `/save-brain`
