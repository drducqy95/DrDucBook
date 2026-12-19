# Phase 07: Chuẩn Hóa Compose MVI / `@Stable` Toàn Diện & Hợp Nhất Điều Hướng `MainActivity`

- **Trạng thái:** ⬜ Pending
- **Phụ thuộc:** [Phase 06](phase-06-god-class-decomposition-clean-arch-and-modular-koin.md)
- **Mức độ rủi ro:** Trung bình

## 1. Mục Tiêu (Objective)
1. Đưa toàn bộ 93 `*UiState` và 90 Compose ViewModels về đúng chuẩn MVI/UDF và Compose Stability trong `AGENTS.md` (`@Stable`, `ImmutableList`/`ImmutableSet`/`ImmutableMap`, không phơi trực tiếp Room `@Entity` có trường `var`, kế thừa `androidx.lifecycle.ViewModel` thay vì `BaseViewModel`, không ghi `SharedPreferences` trực tiếp trên từng frame kéo `Slider`).
2. Tách ViewModel chuẩn MVI cho màn hình không ViewModel lớn nhất hệ thống (`TranslationConfigScreen.kt` — 1.755 dòng).
3. Hợp nhất 12 màn hình `BaseComposeActivity` đang đứng rời rạc vào `MainNavGraph` (Navigation 3) của `MainActivity` (giữ thin compatibility wrapper nếu còn caller từ View cũ), thay thế các `DialogFragment` đã có sẵn bản Compose tương đương và thu hẹp sự phụ thuộc vào `LiveEventBus`.

## 2. Danh Mục Yêu Cầu & Bước Triển Khai (Implementation Steps)

### A. Chuẩn Hóa Compose Stability (`@Stable` & Immutable Collections / UI Models)
1. [ ] **Gắn `@Stable` / `@Immutable` cho toàn bộ 13 `*UiState` còn thiếu:**
   - Cập nhật `BookInfoUiState`, `BookCacheManageUiState`, `ScopeUiState`, `BookshelfManageScreenUiState`, `ReadRecordOverviewUiState`, `ReadRecordUiState`, `SearchUiState`, `TxtTocRuleUiState`, `ReadConfigUiState`, `ReplaceRuleUiState`, `RssFavoritesUiState`, `RssSourceUiState`, `RuleSubUiState`.
2. [ ] **Chuyển 22 `*UiState` (55 thuộc tính) từ `List`/`Set`/`Map` sang `kotlinx.collections.immutable`:**
   - Nâng cấp `ListUiState<T>` (`ui/widget/components/list/`) và các Contract (`BookInfoContract`, `BookCacheManageViewModel`, `ReadRecordViewModel`, `AllBookmarkViewModel`, `BookshelfManageScreenViewModel`...) sang `ImmutableList`, `ImmutableSet`, `ImmutableMap` với `persistentListOf()` mặc định để loại bỏ recomposition thừa khi cuộn danh sách dài.
3. [ ] **Tách UI Model bất biến thay cho các Room `@Entity` có `var` trong 16 `*UiState` trọng tâm:**
   - Ánh xạ các entity có trường khả biến (`Book`, `BookSource`, `BookChapter`, `HighlightRule`, `HttpTTS`, `SearchBook`, `RssSource`...) sang các `@Immutable`/`@Stable` UI summary models nhẹ tại biên ViewModel.

### B. Chuẩn Hóa ViewModel MVI & Tách `TranslationConfigViewModel`
4. [ ] **Giải phẫu & cấp ViewModel MVI cho `TranslationConfigScreen.kt` (1.755 dòng):**
   - Tạo `TranslationConfigContract.kt` + `TranslationConfigViewModel.kt`, chuyển toàn bộ logic truy vấn sách, kiểm tra `GoogleTranslateWebClient`, `AiAccountPoolManager` và nạp model `HachimiOnnxModelImporter` ra khỏi Composable, đồng thời chia nhỏ UI thành các section component dễ bảo trì.
5. [ ] **Chuyển 30 Compose ViewModels khỏi `BaseViewModel` / `AndroidViewModel` sang `androidx.lifecycle.ViewModel()`:**
   - Gỡ sự phụ thuộc vào `Application` context trong ViewModel (thay toast/string formatting bằng `Effect` / string resource ID hoặc UseCase/Gateway), ưu tiên nhóm màn hình chính (`BookshelfViewModel`, `ExploreViewModel`, `RssViewModel`, `MyViewModel`, `BookInfoViewModel`, `ReadBookViewModel`, `BookshelfManageScreenViewModel`, `AudiobookStudioViewModel`...).
6. [ ] **Debounce thao tác kéo `Slider` & gom 124 điểm ghi trực tiếp `Config` trong UI về `onIntent`:**
   - Trong `ThemeConfigScreen.kt:643-756` (và `CustomThemeScreen.kt`, `OtherConfigScreen.kt`), cập nhật giá trị xem trước mượt ở local UI state trong lúc kéo (`onValueChange`) và chỉ ghi xuống `SharedPreferences`/DataStore khi nhả tay (`onValueChangeFinished`) hoặc qua debounce trong ViewModel.

### C. Hợp Nhất Điều Hướng Navigation 3, Thay Thế `DialogFragment` Trùng & Giảm `LiveEventBus`
7. [ ] **Đưa 12 màn hình `BaseComposeActivity` lẻ vào `MainNavGraph` (`MainRoute`):**
   - Đăng ký route Navigation 3 trong `MainNavKey.kt` & `MainNavGraph.kt` cho: `AllBookmark`, `BookInfoEdit`, `BookStoryMemory`, `Dict`, `DictRule`, `KindleSend`, `ReplaceRule`, `RssSource`, `Toc`, `TxtTocRule`, `TxtTocRulePreview` (giữ `CrashReportActivity` độc lập cho process crash handler).
   - Cập nhật các lời gọi điều hướng Compose-to-Compose (bao gồm `ExploreScreen.kt:1064` đang gọi `startActivity<SearchActivity>` và `ReadBookRouteScreen.kt:323` đang gọi `BookInfoActivity`) sang điều hướng nội bộ mượt mà trên `MainNavGraph`.
8. [ ] **Thay thế các `DialogFragment` cũ đang được mở từ màn hình Compose bằng Compose Sheet/Dialog sẵn có:**
   - Thay 21 điểm gọi `showDialogFragment` trong các màn hình Compose bằng các component Compose Material 3 / Miuix tương đương đã xây dựng (`GroupEditSheet`, `GroupManageSheet`, `PhotoSheet`, `ChangeChapterSourceSheet`, `ImportComponents`, `AppAlertDialog`) để đồng nhất 100% giao diện Liquid-Glass / Miuix.
   - Đánh giá chuyển `PhotoSheet.kt` từ `Glide` sang `Coil` (giảm trùng lặp cache RAM giữa Compose và Reader).
9. [ ] **Chuyển các kênh sự kiện nội bộ cốt lõi từ `LiveEventBus` (`autoClear(false)`) sang Typed `SharedFlow` / Repository `Flow`:**
   - Thay thế các cặp `postEvent` / `observeStickyForever` có ép kiểu mảng nguy hiểm (như `EventBus.UP_CONFIG` ép `ArrayList<Int>`) bằng `SharedFlow` định kiểu mạnh (`TypedAppEvents`), và tắt `lifecycleObserverAlwaysActive(true)` cho các kênh còn lại chỉ phục vụ Activity View cũ.

## 3. Danh Sách File Tạo Mới / Chỉnh Sửa
- `app/src/main/java/io/legado/app/ui/config/translation/{TranslationConfigContract.kt, TranslationConfigViewModel.kt, TranslationConfigScreen.kt}`
- `app/src/main/java/io/legado/app/ui/config/themeConfig/ThemeConfigScreen.kt`
- `app/src/main/java/io/legado/app/ui/main/{MainNavKey.kt, MainNavGraph.kt}`
- `app/src/main/java/io/legado/app/ui/main/explore/ExploreScreen.kt`, `app/src/main/java/io/legado/app/ui/book/read/ReadBookRouteScreen.kt`
- Các file `*Contract.kt` và `*ViewModel.kt` trong danh sách chuẩn hóa `@Stable` / `ImmutableList` / `ViewModel()`
- `app/src/main/java/io/legado/app/help/event/TypedAppEvents.kt` & `App.kt`

## 4. Tiêu Chí Kiểm Thử (Test Criteria)
- [ ] Bật xuất báo cáo Compose Compiler (`stabilityConfiguration` / metrics) xác nhận toàn bộ `*UiState` trên các tab chính (`Bookshelf`, `Explore`, `Rss`, `My`, `BookInfo`, `ReadBook`, `Search`, `AiRouter`) được đánh dấu **`stable`**.
- [ ] Điều hướng giữa `Explore` → `Search`, `ReadBook` → `BookInfo` → `BookInfoEdit` → `Toc` → `AllBookmark` → `ReplaceRule` diễn ra hoàn toàn trong `MainActivity` với hiệu ứng predictive back mượt mà.
- [ ] Kéo liên tục các thanh trượt blur/opacity trong `ThemeConfigScreen` đạt 60/120 FPS, không còn spam I/O DataStore trên từng frame.

---
Next Phase: [Phase 08: Kiểm Thử Vùng Rủi Ro Cao, Tách Route `KtorServer` & Benchmark Chốt Release](phase-08-test-hardening-web-modularization-and-release-benchmarks.md)
