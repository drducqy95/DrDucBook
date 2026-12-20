# Phase 06: Khép Kín Clean Architecture (`0` Vi Phạm), Room Projections, Compose MVI & Tách God Classes

- **Trạng thái:** ⬜ Pending
- **Phụ thuộc:** Phase 01–05

## 1. Mục Tiêu (Objective)
Đưa số vi phạm ranh giới kiến trúc Clean Architecture (`domain -> ui` và `data -> ui`) về **con số `0` tuyệt đối**, bịt toàn bộ các truy vấn Room `SELECT *` trên bảng chứa blob/HTML lớn gây nguy cơ tràn `CursorWindow` 2 MB, chuẩn hóa 100% `@Stable *UiState` dùng `ImmutableList`/`ImmutableSet`/`ImmutableMap`, gỡ `BaseViewModel(Application)` khỏi 8 Compose ViewModels, gộp 15 `BaseComposeActivity` lẻ vào `MainNavGraph` Navigation 3, và tách an toàn lớp Delegate đầu tiên của 3 God classes lớn nhất (`ReadBookViewModel`, `QuickTranslationRepository`, `AiToolRepository`).

## 2. Yêu Cầu Kỹ Thuật (Requirements)

### Functional
- [ ] **Zero-Violation Clean Architecture (`domain -> ui == 0` & `data -> ui == 0`):**
  - Chuyển 32 model/enum mô phỏng game đang đặt nhầm trong `ui/game/GameContract.kt` sang `domain/game/core/model/` và `domain/game/east/model/` (giữ `typealias` tương thích tại `ui/game/`).
  - Chuyển 6 đối tượng cấu hình `SharedPreferences` (`TranslationConfig`, `ThemeConfig`, `CoverConfig`, `ReadConfig`, `ImportBookConfig`, `OtherConfig`) từ `ui/config/**` về `help/config/`, đồng thời tạo `TranslationSettingsGateway` và `ChangeSourceSettingsGateway` cho tầng `domain/usecase/`.
  - Xóa 2 import chết (`AiChatBookResultUi` trong `AiChatGenerationUseCase.kt`, `TranslationConfig` trong `QuickTranslationRepository.kt`) và thay tham số UI (`AiChatMessageUi`, `BookUiItem`, `SearchScope`) bằng model thuần domain.
  - Nâng cấp `CleanArchitectureBoundaryTest.kt`: quét toàn bộ nội dung tệp bằng regex `\bio\.legado\.app\.ui\.` (bắt cả FQN inline) và khóa cứng trần `== 0` cho cả `domain/` lẫn `data/`.
- [ ] **Room CursorWindow Projections cho 6 nhóm DAO lớn:**
  - `BookChapterDao`: tạo projection `BookChapterTocItem` (bỏ `variable`, `resourceUrl`, fragment IDs) cho luồng TOC/tìm kiếm truyện nhiều nghìn chương; bỏ/phân trang `getAll()`.
  - `RssSourceDao`: tạo `@DatabaseView` / projection `RssSourcePart` (bỏ ~30 cột JS/CSS/rule lớn) cho các luồng danh sách `flowAll`/`flowSearch`/`flowEnabled`.
  - `AiArtifactDao`: tạo `AiArtifactSummary` (bỏ `output`, `errorMessage`) cho luồng theo dõi trạng thái theo sách.
  - `AiChatDao`: giới hạn cửa sổ tin nhắn chọn lọc & tạo projection metadata nhánh không kéo `partsJson`.
  - `RssArticleDao` & `RssStarDao`: bỏ cột `content` HTML đầy đủ khỏi danh sách feed và danh sách yêu thích.
  - `AiCustomToolDao` & `SourceCheckDao`: bỏ `SELECT *` kéo `manifestJson`/`testOutputJson` và thay `getRunsForCleanup()` bằng câu lệnh `DELETE` SQL trực tiếp.
- [ ] **Chuẩn hóa Compose MVI & Hợp nhất Navigation 3:**
  - Chuyển toàn bộ 22 `@Stable *UiState` còn dùng `List`/`Set`/`Map` thô sang `ImmutableList`/`ImmutableSet`/`ImmutableMap` và bổ sung bài kiểm tra tự động trong `CleanArchitectureBoundaryTest`.
  - Chuyển 8 Compose ViewModels (`AboutViewModel`, `ImportBookViewModel`, `ChangeCoverViewModel`, `RssArticlesViewModel`, `RssSortViewModel`, `RssFavoritesViewModel`, `ReadRssViewModel`, `RuleSubViewModel`) sang kế thừa trực tiếp `ViewModel()`.
  - Hợp nhất 15 `BaseComposeActivity` lẻ (4 Activity trùng route `BookInfo`, `Search`, `SourceHealth`, `VbookImport` + 11 Activity Compose đơn giản như `AllBookmark`, `BookInfoEdit`, `KindleSend`, `Toc`, `TxtTocRule`, `TxtTocRulePreview`, `Dict`, `DictRule`, `ReplaceRule`, `RssSource`, `BookStoryMemory`) vào `MainNavGraph` Navigation 3; giữ riêng `CrashReportActivity` để cô lập lỗi khởi động.
- [ ] **Phẫu thuật God Classes có kiểm soát (Đợt 1 — Zero Regression):**
  - Tách `ReaderHttpTtsImportDelegate`, `ReaderHighlightRuleDelegate` và `ReaderQuickDictionaryDelegate` khỏi `ReadBookViewModel.kt` (9.200 dòng).
  - Tách `QtPackLoader` khỏi `QuickTranslationRepository.kt` (5.657 dòng).
  - Tách danh mục JSON Schema & `AiToolHandler` registry khỏi `AiToolRepository.kt` (4.174 dòng).

### Non-Functional
- [ ] Giữ tương thích tuyệt đối với các deep-link / `Intent` bên ngoài (nếu Activity nào có `intent-filter` công khai trong `AndroidManifest.xml`, chuyển thành trampoline mỏng đẩy route vào `MainActivity` hoặc giữ alias an toàn không phá hợp đồng `CompatibilityCorpusTest`).

## 3. Các Bước Triển Khai (Implementation Steps)
1. [ ] Di chuyển các model mô phỏng game từ `ui/game/GameContract.kt` sang `domain/game/**/model/` (kèm `typealias` tại `ui/game/`).
2. [ ] Di chuyển 6 `*Config` singletons từ `ui/config/**` sang `help/config/`, tạo `TranslationSettingsGateway` + `ChangeSourceSettingsGateway` nối qua Koin `di/appModule.kt`, và tách `AiChatMessageUi` / `BookUiItem` / `SearchScope` khỏi `domain/usecase/`.
3. [ ] Siết `CleanArchitectureBoundaryTest.kt`: quét `\bio\.legado\.app\.ui\.` trên toàn nội dung tệp của `domain/` và `data/` với ngưỡng `== 0`.
4. [ ] Thiết kế & cập nhật 6 nhóm Room Projections (`BookChapterTocItem`, `RssSourcePart`, `AiArtifactSummary`, `AiChatBranchMeta`, `RssArticleListItem`/`RssStarListItem`, `SourceCheckDao` SQL cleanup) — nếu thêm `@DatabaseView` mới thì gộp chung vào migration `v116` của Phase 05 để chỉ tăng schema đúng 1 phiên bản sạch sẽ.
5. [ ] Chuyển đổi 22 `@Stable *UiState` sang `kotlinx.collections.immutable.*` và thêm test kiến trúc cấm thuộc tính `List<`/`Set<`/`Map<` trực tiếp trong `@Stable data class *UiState`.
6. [ ] Chuyển 8 Compose ViewModels từ `BaseViewModel(Application)` sang `ViewModel()` (tiêm `Context` / dependencies chuẩn qua Koin `appViewModelsModule.kt`).
7. [ ] Đăng ký các `MainRoute*` còn thiếu trong `MainNavKey.kt` & `MainNavGraph.kt`, chuyển toàn bộ điểm gọi `startActivity<...>()` nội bộ sang điều hướng `MainNavigator`, và thu gọn/gỡ 15 `BaseComposeActivity` dư thừa khỏi `AndroidManifest.xml` (đối chiếu kỹ `compat/contracts/deep-links.json`).
8. [ ] Tách các Delegate độc lập khỏi `ReadBookViewModel.kt`, `QuickTranslationRepository.kt` và `AiToolRepository.kt` kèm unit tests bảo vệ hành vi.
9. [ ] Chạy toàn bộ bộ kiểm thử local (`CleanArchitectureBoundaryTest`, `DatabaseMigrationIntegrityTest`, `CompatibilityCorpusTest`, `MainNavigatorTest`, toàn bộ `:app:testAppDebugUnitTest`, `scan-secrets.py`, `verify-apk-16kb-alignment.py`).
10. [ ] Cập nhật báo cáo tổng kết `plans/261220-0715-feature-completion-mnn-vbook-game-and-clean-arch/reports/p206-completion-report.md`, cập nhật `project_progress.json` & `.brain/session.json`, push và xác minh **Auto Build APK** CI xuất bản bản Release xanh 100%.

## 4. Danh Sách Tệp Tạo Mới / Chỉnh Sửa (Files to Create/Modify)
- `app/src/main/java/io/legado/app/domain/game/**/model/*` & `ui/game/GameContract.kt` — Tách 32 model game về domain
- `app/src/main/java/io/legado/app/help/config/*Config.kt` & `domain/gateway/*SettingsGateway.kt` — Dọn sạch `data -> ui` và `domain -> ui`
- `app/src/main/java/io/legado/app/data/dao/{BookChapterDao,RssSourceDao,AiArtifactDao,AiChatDao,RssArticleDao,RssStarDao,AiCustomToolDao,SourceCheckDao}.kt` — Room Projections chống tràn `CursorWindow`
- `22` tệp `*Contract.kt` / `*ViewModel.kt` — Chuẩn hóa `ImmutableList`/`ImmutableSet`/`ImmutableMap` trong `@Stable *UiState`
- `8` tệp Compose `*ViewModel.kt` & `di/appViewModelsModule.kt` — Bỏ kế thừa `BaseViewModel(Application)`
- `app/src/main/java/io/legado/app/ui/main/{MainNavKey,MainNavGraph,MainNavigator}.kt` & `AndroidManifest.xml` — Hợp nhất 15 `BaseComposeActivity`
- `ReadBookViewModel.kt`, `QuickTranslationRepository.kt`, `AiToolRepository.kt` (+ các file `*Delegate.kt` / `*Handler.kt` tách ra)
- `app/src/test/java/io/legado/app/architecture/CleanArchitectureBoundaryTest.kt` — Khóa cứng `0` vi phạm Clean Architecture & `0` raw collections trong `@Stable *UiState`

## 5. Tiêu Chí Kiểm Thử (Test Criteria)
- [ ] `CleanArchitectureBoundaryTest` PASS với:
  - `domain -> ui` (kể cả FQN inline) `== 0`
  - `data -> ui` (kể cả FQN inline) `== 0`
  - `domain -> Android UI` `== 0`
  - `100%` `external fun` có `@Keep`
  - `100%` `*UiState` có `@Stable`/`@Immutable` VÀ `0` thuộc tính top-level dùng `List`/`Set`/`Map` khả biến/không bất biến.
- [ ] Toàn bộ ~1.800+ unit tests trên Linux CI pass 100%, R8 Release APK build thành công và xuất bản GitHub Release mới.
