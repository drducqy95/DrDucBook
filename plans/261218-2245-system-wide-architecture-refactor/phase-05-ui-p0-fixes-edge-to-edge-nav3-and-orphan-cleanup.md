# Phase 05: Vá Lỗi P0/P1 UI, Edge-to-Edge `AppScaffold`, Nav3 & Xóa 116 XML / 4 Dead Deps

- **Trạng thái:** ⬜ Pending
- **Phụ thuộc:** [Phase 04](phase-04-cold-start-concurrency-prefdelegate-and-room-db.md)
- **Mức độ rủi ro:** Thấp

## 1. Mục Tiêu (Objective)
1. Xử lý dứt điểm 3 lỗi P0 trực tiếp trên giao diện Compose (`BookInfoEditActivity` gọi đệ quy `setContent`, `MediaPlayerRouteScreen` làm gãy Edge-to-Edge của `MainActivity`, `EffectiveReplacesSheet` ghi SQLite trực tiếp trên Main Thread).
2. Sửa lỗi hệ thống `AppScaffold` cắt mất `WindowInsets` đáy/ngang và dùng sai màu `contentColor`, khắc phục tràn lề `DownloadCenterScreen`, khôi phục callback mở trình phát video trên `BookInfoActivity`, chuẩn hóa ngăn xếp điều hướng `MainNavigator` / `BackHandler`, và đưa toàn bộ thao tác đọc file/URI đồng bộ trong 17 màn hình Compose sang `Dispatchers.IO`.
3. Xóa sạch **68 file layout XML mồ côi**, **48 file menu XML mồ côi**, các class/adapter chết và **4 thư viện Compose dư thừa 0 sử dụng** để giảm tốc độ sinh `ViewBinding` và dung lượng DEX.

## 2. Danh Mục Yêu Cầu & Bước Triển Khai (Implementation Steps)

### A. Vá 3 Lỗi P0 Tầng Compose
1. [ ] **Sửa lỗi đệ quy `setContent` trong `BookInfoEditActivity`:**
   - Trong `app/src/main/java/io/legado/app/ui/book/info/edit/BookInfoEditActivity.kt:15-31`, xóa lời gọi thừa `setContent { AppTheme { ... } }` bên trong `@Composable override fun Content()`, chỉ render trực tiếp `BookInfoEditScreen(...)` vì `BaseComposeActivity` đã thiết lập sẵn `setContent` và `AppTheme`.
2. [ ] **Bảo toàn Edge-to-Edge khi thoát Fullscreen Video trong `MediaPlayerRouteScreen`:**
   - Trong `app/src/main/java/io/legado/app/ui/media/player/MediaPlayerRouteScreen.kt:182-184`, giữ bất biến `WindowCompat.setDecorFitsSystemWindows(host.window, false)` và chỉ ẩn/hiện thanh hệ thống thông qua `WindowInsetsControllerCompat.hide/show(WindowInsetsCompat.Type.systemBars())`; đồng thời dọn bỏ các lời gọi deprecated `window.statusBarColor` / `SYSTEM_UI_FLAG_*` xung đột với `enableEdgeToEdge()` trong `BaseComposeActivity.kt:62-68`.
3. [ ] **Chuyển thao tác tắt `ReplaceRule` khỏi UI Thread trong `EffectiveReplacesSheet`:**
   - Trong `app/src/main/java/io/legado/app/ui/book/read/sheet/EffectiveReplacesSheet.kt:157-171`, bỏ đột biến trực tiếp `rule.isEnabled = false` và bỏ gọi thẳng `appDb.replaceRuleDao.insert(rule)` trên Main Thread; phát `Intent` về `ReadBookViewModel` lưu bản sao bất biến `rule.copy(isEnabled = false)` trên `Dispatchers.IO`.

### B. Sửa Hệ Thống Edge-to-Edge (`targetSdk = 37`), Điều Hướng Nav3 & Main-Thread File I/O
4. [ ] **Chuẩn hóa `AppScaffold` cho cả Material 3 Expressive & Miuix:**
   - Trong `app/src/main/java/io/legado/app/ui/widget/components/AppScaffold.kt:57, 66, 124-128, 175-179`:
     - Bổ sung tham số tường minh `hasFloatingBottomBar: Boolean = false` (chỉ bật `true` tại `MainScreen` nơi thực sự có thanh tab nổi), giữ nguyên đầy đủ `bottom`, `start`, `end` `WindowInsets` cho tất cả màn hình con còn lại.
     - Sửa giá trị mặc định `contentColor` phân nhánh đúng theo engine (`LegadoTheme.colorScheme` cho Material 3 vs `MiuixTheme.colorScheme` cho Miuix) thay vì truyền màu Miuix vào `contentColorFor` của Material 3.
     - Đổi `appearanceGateway.state.collectAsState()` sang `collectAsStateWithLifecycle()`.
5. [ ] **Bọc `AppScaffold` & khôi phục điều hướng cho `DownloadCenterScreen` và `BookInfoActivity`:**
   - Bổ sung `AppScaffold` + `GlassMediumFlexibleTopAppBar` + nút `TopBarNavigationButton(onBack)` và xử lý insets đầy đủ cho `DownloadCenterScreen.kt:56-69`.
   - Trong `BookInfoActivity.kt:21-56`, truyền đầy đủ `onOpenMediaPlayer` và các extra metadata (`name`, `author`, `origin`, `coverPath`) khớp với `MainNavGraph`.
6. [ ] **Sửa thứ tự `BackHandler` & hành vi xóa lịch sử của `MainNavigator`:**
   - Đặt thứ tự ưu tiên `BackHandler` trong `MainActivity.kt:351-353` để không cướp sự kiện đóng sheet/menu của màn hình con.
   - Trong `MainNavigator.kt:97-101` & `MainNavGraph.kt`, thêm cơ chế chống bấm đúp đẩy trùng route liên tiếp và bỏ lệnh `backStack.clear()` khi điều hướng sang màn hình cài đặt từ trong trình đọc/chat AI (bảo toàn back stack để người dùng bấm Back quay lại đúng chỗ đang đọc).
7. [ ] **Chuyển toàn bộ `ContentResolver` / `File.exists()` đồng bộ khỏi Composable & UI Callbacks:**
   - Đưa `File.exists()` ra khỏi thân `@Composable` (`CharacterDossierSheet.kt:191`, `TranslationConfigScreen.kt:163`, `BookSourceSelectSheet.kt:354` → tính toán qua `produceState` / ViewModel).
   - Chuyển 14 điểm đọc/ghi URI (`contentResolver.openInputStream` / `FileOutputStream`) trong `ActivityResultLauncher` của `DictRuleScreen`, `HighlightTagRuleScreen`, `ReplaceRuleScreen`, `RssSourceScreen`, `TxtRuleScreen`, `AiRouterScreen`, `WebLoginSheet`, `EbookEditorScreen`, `WritingScreen`, `GroupEditSheet`, `NavIconManageSheet` sang `withContext(Dispatchers.IO)` trong ViewModel.

### C. Thu Dọn Tài Nguyên Mồ Côi & Dependency Compose Chết
8. [ ] **Xóa 4 Dependency Compose Chết khỏi `app/build.gradle.kts` & `gradle/libs.versions.toml`:**
   - Gỡ 2 dòng import không dùng `androidx.compose.material.ExperimentalMaterialApi` trong `GlassCard.kt` và `SettingCard.kt`.
   - Xóa `libs.androidx.navigation.compose`, `libs.androidx.compose.ui.viewbinding`, `libs.accompanist.webview`, `libs.androidx.compose.material` và dòng khai báo trùng `libs.kotlinx.coroutines.android` + file thừa `modules/rhino/lib/rhino-1.7.14.jar`.
9. [ ] **Xóa 68 Layout XML Mồ Côi + 48 Menu XML Mồ Côi:**
   - Kiểm chứng chéo bằng script quét tham chiếu `R.layout.*`, `@layout/*`, `*Binding` và `R.menu.*`, `@menu/*` trên toàn bộ mã nguồn Kotlin/Java/XML/Manifest, sau đó xóa sạch 68 file layout và 48 file menu đã bỏ hoang sau di trú Compose.
10. [ ] **Dọn bỏ các Class/Adapter chết không còn tham chiếu:**
    - Xóa `HuggingFaceAssetManagerActivity.kt` (cùng khai báo thừa trong `AndroidManifest.xml:285`), `HistoryKeyAdapter.kt`, và 3 lớp cơ sở không còn lớp con (`VMBaseFragment.kt`, `BasePrefDialogFragment.kt`, `lib/prefs/fragment/PreferenceFragment.kt`).

## 3. Danh Sách File Tạo Mới / Chỉnh Sửa / Xóa Bỏ
- `app/build.gradle.kts`, `gradle/libs.versions.toml`, `app/src/main/AndroidManifest.xml`
- `app/src/main/java/io/legado/app/base/BaseComposeActivity.kt`
- `app/src/main/java/io/legado/app/ui/book/info/edit/BookInfoEditActivity.kt`
- `app/src/main/java/io/legado/app/ui/book/info/BookInfoActivity.kt`
- `app/src/main/java/io/legado/app/ui/media/player/MediaPlayerRouteScreen.kt`
- `app/src/main/java/io/legado/app/ui/book/read/sheet/EffectiveReplacesSheet.kt`
- `app/src/main/java/io/legado/app/ui/widget/components/AppScaffold.kt`
- `app/src/main/java/io/legado/app/ui/download/center/DownloadCenterScreen.kt`
- `app/src/main/java/io/legado/app/ui/main/{MainActivity.kt, MainScreen.kt, MainNavigator.kt, MainNavGraph.kt}`
- `app/src/main/java/io/legado/app/ui/widget/components/card/{GlassCard.kt, SettingCard.kt}`
- 17 màn hình Compose có I/O URI/File đồng bộ + xóa 68 file trong `app/src/main/res/layout*` & 48 file trong `app/src/main/res/menu/`

## 4. Tiêu Chí Kiểm Thử (Test Criteria)
- [ ] `.\gradlew.bat :app:compileAppDebugKotlin` và `assembleAppDebug` pass sạch 0 lỗi thiếu resource/ViewBinding.
- [ ] Mở `BookInfoEditActivity`, thoát fullscreen `MediaPlayerRouteScreen`, mở `DownloadCenterScreen`, điều hướng vào Settings từ `ReadBook` rồi bấm Back đều hoạt động chuẩn xác, không mất insets thanh điều hướng.
- [ ] Unit test cho `MainNavigator` xác nhận chống đẩy trùng route và bảo toàn back stack sâu.

---
Next Phase: [Phase 06: Giải Phẫu God Classes, Tái Thiết Ranh Giới Clean Architecture & Modular Koin DI](phase-06-god-class-decomposition-clean-arch-and-modular-koin.md)
