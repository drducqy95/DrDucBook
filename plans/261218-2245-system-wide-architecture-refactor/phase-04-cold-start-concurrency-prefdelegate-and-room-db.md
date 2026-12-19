# Phase 04: Giải Phóng Cold-Start Main Thread, `PrefDelegate` Demux, Concurrency & Room v115

- **Trạng thái:** ⬜ Pending
- **Phụ thuộc:** [Phase 03](phase-03-rust-native-core-completion-and-host-jni-parity.md)
- **Mức độ rủi ro:** Cao (Tác động trực tiếp đến luồng khởi động ứng dụng, cơ chế lưu cấu hình và nâng cấp schema Room v114 → v115; cần test kỹ `MigrationTestHelper`)

## 1. Mục Tiêu (Objective)
1. Đưa toàn bộ tác vụ đọc đĩa, phân tích CSV 17.719 dòng, mở cơ sở dữ liệu Room, chạy 18 câu lệnh ghi SQL và giải mã Bitmap nền ra khỏi Main Thread trong `App.onCreate()` và `BaseActivity.initTheme()`.
2. Tái kiến trúc `PrefDelegate` từ **459 `CoroutineScope` độc lập + 459 vòng lặp `collect` DataStore** thành **1 Shared Supervisor Scope duy nhất + 1 luồng DataStore Demultiplexer** an toàn luồng với Compose Snapshot.
3. Triệt tiêu các lệnh `runBlocking` nguy hiểm trên luồng UI/Service (`BaseService.onCreate`, `AppConfig`, `LocalConfig`, `CoverAlbumRepository`) và vá các scope thiếu `SupervisorJob()` / bị rò rỉ.
4. Chuẩn hóa Room Database lên **Version 115**: chuyển 4 lệnh `UPDATE` quét toàn bảng mỗi lần mở DB thành migration một lần, sửa xung đột khai báo trùng migration `82 -> 83`, thay các truy vấn `Flow` `SELECT *` dễ nổ `CursorWindow` (2 MB) bằng projection/view gọn nhẹ, và thiết lập lộ trình khóa `.allowMainThreadQueries()`.

## 2. Danh Mục Yêu Cầu & Bước Triển Khai (Implementation Steps)

### A. Tối Ưu Hóa Cold-Start `App.onCreate()` (Zero Main-Thread Disk/DB Block)
1. [ ] **Chuyển `TtsWordProcessor` sang nạp lười biếng bất đồng bộ (`Dispatchers.IO`):**
   - Gỡ bỏ lời gọi đồng bộ `TtsWordProcessor.ensureInitialized()` trên Main Thread trước `super.onCreate()` tại `App.kt:155, 164`.
   - Khởi chạy nạp nền bất đồng bộ trên `Dispatchers.IO` (dùng `Deferred`/`Mutex` chỉ đợi tại luồng tổng hợp âm thanh TTS khi thực sự phát câu đầu tiên), tách bạch khỏi luồng vẽ khung hình đầu tiên của `MainActivity`.
2. [ ] **Tối ưu nạp cấu hình giao diện & Giải mã hình nền bất đồng bộ:**
   - Chuyển việc đọc JSON của `ReadStyleRepository` (`ReadBookConfig.ensureSnapshotStateInitialized`), `AppearanceRepository` và `BitmapFactory.decodeFile(...)` (`App.kt:167-190`, `BaseActivity.kt:188-206`) sang nạp bất đồng bộ / bộ nhớ đệm nhẹ, hiển thị màu nền chủ đạo tức thì trong frame đầu tiên mà không khóa UI Thread.

### B. Tái Kiến Trúc `PrefDelegate` & Diệt `runBlocking` / Unmanaged Scopes
3. [ ] **Hợp nhất `PrefDelegate` về 1 Shared Settings Dispatcher (`459 -> 1`):**
   - Sửa `app/src/main/java/io/legado/app/ui/config/PrefDelegate.kt`:
     - Thay 459 `CoroutineScope(Dispatchers.IO)` lẻ tẻ bằng **1 `ApplicationSettingsScope` (`SupervisorJob() + Dispatchers.IO`)** dùng chung.
     - Thay 459 bộ thu `appCtx.dataStore.data.collect` bằng **1 `StateFlow<Preferences>` chia sẻ duy nhất** (`stateIn`), chỉ phát thông báo tới đúng key thay đổi và cập nhật `_value` (`MutableState`) an toàn trên `Dispatchers.Main.immediate` (hoặc snapshot lock chuẩn).
4. [ ] **Xóa bỏ `runBlocking` trên Main Thread trong `BaseService`, `AppConfig`, `LocalConfig` & `CoverAlbumRepository`:**
   - Trong `BaseService.kt:48-58`: đọc giá trị cache đồng bộ nhanh từ bộ nhớ đệm `SharedPreferences` / `StateFlow.value` đã nạp sẵn thay vì gọi 2 lần `runBlocking` DataStore trong `Service.onCreate()`.
   - Thay thế các getter/setter `runBlocking` trong `AppConfig.kt:303-316, 528-536`, `LocalConfig.kt:31-59` và khối `init` của `CoverAlbumRepository.kt:55-72` bằng bộ đệm in-memory đồng bộ với ghi nền bất đồng bộ (`DsSync` không chặn luồng gọi).
5. [ ] **Vá các lỗ hổng Structured Concurrency:**
   - Hủy `preferenceWriteScope` trong `SearchViewModel.onCleared()` (hoặc chuyển thẳng sang `viewModelScope.launch(Dispatchers.IO)`).
   - Bổ sung `SupervisorJob()` cho 4 engine ONNX TTS (`ZeroTtsOnnxEngine.kt`, `VieNeuNanoOnnxEngine.kt`, `ValtecOnnxTtsEngine.kt`, `PiperDirectOnnxEngine.kt`) để 1 câu lỗi không làm chết vĩnh viễn engine.
   - Sửa `FlowEventBusExt.kt:17` (không tạo `CoroutineScope` mới mỗi lần gọi) và bỏ việc truyền `lifecycleScope.coroutineContext[Job]!!` vào `runBlocking` tại `HttpReadAloudService.kt:418`.

### C. Nâng Cấp & Chuẩn Hóa Room Database (`v114 -> v115`)
6. [ ] **Tạo `migration_114_115` & làm sạch `AppDatabase.dbCallback.onOpen()`:**
   - Di chuyển 4 câu lệnh `UPDATE` quét toàn bảng (`book_sources`, `rssSources`, `httpTTS`) từ `AppDatabase.kt:374-388` sang `DatabaseMigrations.migration_114_115` để chỉ chạy 1 lần duy nhất khi nâng cấp; sửa lỗi thiếu `@` trước `Language("sql")` tại `AppDatabase.kt:317` và tối ưu kiểm tra nhóm sách mặc định để `onOpen()` hoàn tất dưới 2 ms.
7. [ ] **Sửa khai báo trùng Migration `82 -> 83` & xuất schema `RemoteBookCacheDatabase`:**
   - Loại bỏ bản khai báo trùng giữa `@AutoMigration(from = 82, to = 83)` (`AppDatabase.kt:201`) và `DatabaseMigrations.migration_82_83` (`DatabaseMigrations.kt:23`) sau khi đối chiếu `schemas/114.json`.
   - Bật `exportSchema = true` cho `RemoteBookCacheDatabase.kt`.
8. [ ] **Chống tràn `CursorWindow` (2 MB) bằng Bounded Projections / Database Views:**
   - Chuyển `BookSourceDao.flowSourceContextCandidates`, `flowHomepageModules`, `flowExploreSources` (`BookSourceDao.kt:26-27, 88-100`) từ `SELECT * FROM book_sources` sang truy vấn chỉ lấy các cột cần thiết hoặc dùng `BookSourcePart`.
   - Chuyển các `Flow` danh sách trong `RssArticleDao.kt`, `RssStarDao.kt`, `AiArtifactDao.kt`, `AiChatDao.kt` sang projection bỏ cột văn bản/HTML lớn (chỉ tải `content`/`output` chi tiết khi mở xem mục cụ thể) hoặc áp dụng `LIMIT`/phân trang hợp lý.
9. [ ] **Bổ sung phiên bản `suspend` cho các DAO cốt lõi & Cảnh báo Main-Thread DB:**
   - Bổ sung/chuẩn hóa các phương thức `suspend` cho những thao tác ghi/truy vấn nặng thường dùng trên `BookDao`, `BookSourceDao`, `BookChapterDao`, `ReplaceRuleDao`, `TtsWordReplaceDao`.
   - Thiết lập chế độ kiểm soát: tắt `.allowMainThreadQueries()` khi chạy bộ kiểm thử mới (hoặc gắn StrictMode thread policy cảnh báo ở bản Debug trước khi gỡ hoàn toàn sau khi dọn sạch các điểm gọi trực tiếp từ UI ở Phase 05–06).
10. [ ] **Viết kiểm thử `MigrationTestHelper` cho Room `114 -> 115` và Unit Test cho `PrefDelegate`:**
    - Đảm bảo nâng cấp dữ liệu thật từ v114 lên v115 an toàn tuyệt đối và `PrefDelegate` đồng bộ chính xác đa luồng mà không sinh thêm coroutine thừa.

## 3. Danh Sách File Tạo Mới / Chỉnh Sửa
- `app/src/main/java/io/legado/app/App.kt`
- `app/src/main/java/io/legado/app/base/{BaseActivity.kt, BaseService.kt}`
- `app/src/main/java/io/legado/app/help/text/TtsWordProcessor.kt`
- `app/src/main/java/io/legado/app/ui/config/PrefDelegate.kt`
- `app/src/main/java/io/legado/app/help/config/{AppConfig.kt, LocalConfig.kt, ReadBookConfig.kt}`
- `app/src/main/java/io/legado/app/data/repository/CoverAlbumRepository.kt`
- `app/src/main/java/io/legado/app/ui/book/search/SearchViewModel.kt`
- `app/src/main/java/io/legado/app/model/tts/{ZeroTtsOnnxEngine.kt, VieNeuNanoOnnxEngine.kt, ValtecOnnxTtsEngine.kt, PiperDirectOnnxEngine.kt}`
- `app/src/main/java/io/legado/app/service/HttpReadAloudService.kt`, `app/src/main/java/io/legado/app/utils/FlowEventBusExt.kt`
- `app/src/main/java/io/legado/app/data/{AppDatabase.kt, DatabaseMigrations.kt, RemoteBookCacheDatabase.kt}`
- `app/src/main/java/io/legado/app/data/dao/{BookSourceDao.kt, BookDao.kt, RssArticleDao.kt, RssStarDao.kt, AiArtifactDao.kt, AiChatDao.kt, ReplaceRuleDao.kt}`
- `app/schemas/io.legado.app.data.AppDatabase/115.json`

## 4. Tiêu Chí Kiểm Thử (Test Criteria)
- [ ] Cold-start `App.onCreate()` không còn mở `AppDatabase` và không đọc file CSV 17.719 dòng trên Main Thread.
- [ ] Số lượng coroutine thường trực do `PrefDelegate` tạo ra giảm từ ~459 xuống `1` collector chia sẻ; test đồng bộ SP ↔ DataStore ↔ Compose `State` pass 100%.
- [ ] Test Room migration `114 -> 115` và truy vấn danh sách 5.000 `BookSource` không vượt ngưỡng `CursorWindow` 2 MB.

---
Next Phase: [Phase 05: Vá Lỗi P0/P1 UI, Edge-to-Edge `AppScaffold`, Nav3 & Xóa 116 XML / 4 Dead Deps](phase-05-ui-p0-fixes-edge-to-edge-nav3-and-orphan-cleanup.md)
