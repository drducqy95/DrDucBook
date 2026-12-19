# Phase 06: Giải Phẫu God Classes, Tái Thiết Ranh Giới Clean Architecture & Modular Koin DI

- **Trạng thái:** ⬜ Pending
- **Phụ thuộc:** [Phase 05](phase-05-ui-p0-fixes-edge-to-edge-nav3-and-orphan-cleanup.md)
- **Mức độ rủi ro:** Trung bình (Pure Structural Refactor — Zero Behavior Change, kiểm chứng biên dịch và unit test sau từng bước tách)

## 1. Mục Tiêu (Objective)
1. Giải phẫu 6 cụm God Classes lớn nhất hệ thống (`ReadBookViewModel` 9.200 dòng, `QuickTranslationRepository` 5.639 dòng, `AiToolRepository` 4.174 dòng, `TranslateChapterUseCase` 3.950 dòng, `ReadBookMenuBar` 3.529 dòng, `TextChapterLayout` 1.963 dòng) thành các Coordinator / Collaborator đơn nhiệm gọn sạch.
2. Xóa bỏ hoàn toàn **44 import phụ thuộc ngược `domain -> ui`**, **14 import phụ thuộc ngược `data -> ui`**, và các lời gọi trực tiếp `appDb` / `AppCompatActivity` bên trong `domain/`.
3. Bọc an toàn luồng cho các singleton trạng thái `ReadBook` và `AudioPlay` (triệt tiêu rò rỉ static `Context` `@SuppressLint("StaticFieldLeak")`).
4. Phân tách `di/appModule.kt` (919 dòng) thành các Koin Feature Modules rõ ràng, sửa lỗi đăng ký trùng 5 DAO / thiếu `SearchContentHistoryDao`, gỡ vòng lặp `getOrNull()` và tách module khởi động siêu nhẹ riêng cho tiến trình `:tts_onnx`.

## 2. Danh Mục Yêu Cầu & Bước Triển Khai (Implementation Steps)

### A. Giải Phẫu 6 Cụm God Classes (Zero Behavior Change)
1. [ ] **Phân tách `QuickTranslationRepository.kt` (5.639 dòng) → gói `data/repository/quicktranslation/`:**
   - `QuickTranslationRepository.kt` (< 450 dòng): Facade triển khai `QuickTranslationGateway`, điều phối Rust JNI (`DrDucNativeBridge`) và nhánh fallback.
   - `QuickPackModels.kt`, `MappedQtDictLookup.kt`, `LuatNhanTemplateEngine.kt`, `QuickTranslationPostProcessors.kt`, `QuickCatalogResolver.kt`.
2. [ ] **Phân tách `ReadBookViewModel.kt` (9.200 dòng) & `ReadBookMenuBar.kt` (3.529 dòng):**
   - Giữ nguyên public contract `ReadBookUiState` / `ReadBookIntent` / `ReadBookEffect`, trích xuất các Coordinator chuyên biệt trong `ui/book/read/coordinator/`:
     - `ReadBookTranslationCoordinator.kt` (dịch chương, song ngữ, prefetch, sửa bản dịch).
     - `ReadBookTtsMediaCoordinator.kt` (đọc to TTS, đồng bộ câu, sách nói).
     - `ReadBookStoryWikiCoordinator.kt` (trích xuất thực thể NER, Story Memory, QuickDict selection).
     - `ReadBookHighlightBookmarkCoordinator.kt` (bookmark, highlight rules, tìm kiếm trong sách, đồng bộ tiến độ WebDAV).
   - Tách `ReadBookMenuBar.kt` thành các file thành phần con trong `ui/book/read/menubar/` (`ReaderTopBar.kt`, `ReaderBottomBar.kt`, `ReaderTranslationControlBar.kt`, `ReaderReadAloudBar.kt`, `ReaderChapterScrubber.kt`).
3. [ ] **Phân tách `AiToolRepository.kt` (4.174 dòng) theo miền công cụ (`data/repository/ai/tools/`):**
   - Giữ nguyên 100% tên tool và JSON schema cho AI Router, chia các handler vào: `BookshelfAiTools.kt`, `BookSourceAiTools.kt`, `TranslationGlossaryAiTools.kt`, `AuthoringWikiAiTools.kt`, với `AiToolRepository.kt` làm Registry mỏng (giảm từ 26 tham số constructor xuống danh sách `AiToolGroupHandler`).
4. [ ] **Phân tách `TranslateChapterUseCase.kt` (3.950 dòng) & `TextChapterLayout.kt` (1.963 dòng):**
   - Trong `domain/usecase/translation/`: tách `ChapterChunkPlanner.kt`, `TranslationEngineFallbackRouter.kt`, `BilingualParagraphAssembler.kt`, `TranslationQualityRepairer.kt` (và thay lệnh gọi trực tiếp `okHttpClient` bằng Gateway interface).
   - Trong `ui/book/read/page/provider/`: tách phần tiền xử lý đoạn văn/ảnh EPUB (bảo toàn 100% logic `<usehtml>` Milestone `P173`) và bộ đo hình học Ruby/trang ra khỏi `TextChapterLayout.kt`.

### B. Khôi Phục Ranh Giới Clean Architecture & An Toàn Luồng State Holders
5. [ ] **Cắt sạch 44 import `domain -> ui` & các phụ thuộc `AppCompatActivity` / `appDb` trong `domain/`:**
   - Di chuyển các kiểu dữ liệu dùng chung (`ReadPeriod`, `ReadBookRanking`, cấu hình enum dịch/đổi nguồn, model `game`) về `domain/model/`, để tầng `ui/` import từ `domain/model/` (hoặc map sang `UiState` ở ViewModel như `ReadRecordOverviewViewModel`) thay vì để UseCase tạo `UiState`.
   - Gỡ tham số `AppCompatActivity` khỏi `ExploreKindUiUseCase.kt:3` (thay bằng callback/effect điều hướng trên UI) và thay 7 điểm gọi thẳng `appDb` trong `ChangeSourceSearchUseCase.kt` & `TranslationStoryMemoryUseCase.kt` bằng Gateway.
6. [ ] **Cắt sạch 14 import `data -> ui`:**
   - Đổi projection `BookShelfItem` trong `BookDao.kt:16` thành DTO thuộc `data/model/` hoặc `domain/model/`; gỡ interface UI `SelectableItem` khỏi Room entities `HighlightTagRule.kt` và `TagGroupRule.kt`; chuyển các hằng cấu hình bị `data/repository/*` đọc từ `ui.config.*` xuống tầng cấu hình hạ tầng/domain.
7. [ ] **Khử Rò Rỉ `Context` & Đảm Bảo An Toàn Luồng cho `AudioPlay` và `ReadBook`:**
   - Xóa `@SuppressLint("StaticFieldLeak")`, `var activityContext: Context?` và `var serviceContext: Context?` khỏi `AudioPlay.kt:32-55` (gửi lệnh tới Service qua application context / typed flow state).
   - Thay thế các tập hợp không đồng bộ (`arrayListOf`, `hashSetOf`, `hashMapOf`) bị truy cập đa luồng trong `ReadBook.kt:86-148` bằng cấu trúc đồng bộ hóa an toàn (`ConcurrentHashMap` / `StateFlow` bất biến).
8. [ ] **Dọn các điểm gọi trực tiếp `appDb` ngay trong thân `@Composable` & `MainNavGraph`:**
   - Chuyển 10 điểm gọi thẳng `appDb` trong `BookshelfManageScreen.kt:1448`, `RssArticlesCompose.kt:116`, `TranslationConfigScreen.kt:1495` và `MainNavGraph.kt:161-166, 995, 1015, 1127` về ViewModel / Repository tương ứng, tiến tới tắt hoàn toàn `.allowMainThreadQueries()` ở các luồng đã chuẩn hóa.

### C. Tái Tổ Chức Koin DI Theo Feature Modules
9. [ ] **Chia tách `di/appModule.kt` (919 dòng) thành các Module chuyên biệt trong `di/`:**
   - Tách thành: `networkAndInfraModule`, `bookshelfAndReaderModule`, `translationAndNlpModule`, `aiRouterAndAgentModule`, `ttsAndMediaModule`, `gameModule`, `appViewModelsModule`.
   - Xóa 5 khai báo DAO trùng lặp trong `appModule.kt:376-380`, bổ sung `SearchContentHistoryDao` vào `appDatabaseModule.kt`, thay các chỗ lạm dụng `getOrNull()` che vòng lặp bằng tách interface nhỏ (`AiTextProvider`), và đổi các ViewModel dùng positional parameters dễ vỡ sang typed parameter wrapper.
10. [ ] **Tách Đồ Thị Koin Nhẹ Riêng Cho Tiến Trình `:tts_onnx`:**
    - Trong `App.kt:146-157`, tiến trình `:tts_onnx` chỉ nạp `appDatabaseModule` + `ttsProcessModule` (chứa đúng các dependency TTS/ONNX/Settings cần thiết) thay vì khởi tạo toàn bộ 320 bindings của tiến trình giao diện chính.

## 3. Danh Sách File Tạo Mới / Chỉnh Sửa
- `app/src/main/java/io/legado/app/data/repository/quicktranslation/*`
- `app/src/main/java/io/legado/app/ui/book/read/coordinator/*`, `app/src/main/java/io/legado/app/ui/book/read/menubar/*`, `ReadBookViewModel.kt`
- `app/src/main/java/io/legado/app/data/repository/ai/tools/*`, `AiToolRepository.kt`
- `app/src/main/java/io/legado/app/domain/usecase/translation/*`, `TranslateChapterUseCase.kt`
- `app/src/main/java/io/legado/app/ui/book/read/page/provider/*`, `TextChapterLayout.kt`
- 18 file trong `domain/` và 14 file trong `data/` có import ngược lên `ui/`
- `app/src/main/java/io/legado/app/model/{ReadBook.kt, AudioPlay.kt}`
- `app/src/main/java/io/legado/app/di/{appDatabaseModule.kt, networkAndInfraModule.kt, bookshelfAndReaderModule.kt, translationAndNlpModule.kt, aiRouterAndAgentModule.kt, ttsAndMediaModule.kt, gameModule.kt, appViewModelsModule.kt}` & `App.kt`

## 4. Tiêu Chí Kiểm Thử (Test Criteria)
- [ ] Bài test kiến trúc `CleanArchitectureBoundaryTest` quét mã nguồn xác nhận: **`0` import `io.legado.app.ui.*` bên trong `domain/` và `data/`**, **`0` import `AppCompatActivity` trong `domain/`**.
- [ ] Unit test kiểm định đồ thị Koin (bao gồm cả cấu hình tiến trình chính và tiến trình `:tts_onnx`) khởi tạo thành công toàn bộ definitions, không còn trùng lặp DAO.
- [ ] Toàn bộ bộ test hiện hữu của QuickTranslator, Reader, AI Router, Story Memory và TTS chạy xanh 100%.

---
Next Phase: [Phase 07: Chuẩn Hóa Compose MVI / `@Stable` Toàn Diện & Hợp Nhất Điều Hướng `MainActivity`](phase-07-compose-mvi-stability-and-activity-consolidation.md)
