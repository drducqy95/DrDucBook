# Master Plan: UI Localization, Offline QT Title Translation & UI Freeze Elimination, Explore Source Circular Avatar, Spaces Hub Expansion (Vbook Store, Health Check, Batch Translation Engine, Game Dispatcher) & Story Wiki Dynamic Translation

**Milestone ID:** `P84`  
**Status:** PLANNING  
**Created:** 2026-10-16T13:30:00+07:00  
**Target:** Android App Debug / Release (Compose + Clean Architecture)

---

## 1. Mục Tiêu & Bối Cảnh (Context & Objectives)

Dựa trên yêu cầu chi tiết từ người dùng kèm 5 hình ảnh thực tế ghi nhận hiện trạng ứng dụng:
1. **Bản địa hóa UI còn sót:** Nhiều thành phần UI vẫn hiển thị tiếng Trung / tiếng Anh (như nút lọc sách theo dự án ở Từ điển Quick Translator hiển thị tên Hán thô `诗仙，诗圣，镇国公！ 一月出长安`, tên nguồn sách trên thanh tiêu đề đầu đọc `爱下电子书`, tiêu đề chương trong sheet Dịch chương).
2. **Lỗi Offline QT & Treo UI khi dịch QT:**
   - Khi không có mạng (offline), tiêu đề chương không được dịch sang tiếng Việt bằng Quick Translator (vẫn giữ nguyên `第6章 比试开始`).
   - Quá trình dịch thuật bằng Quick Translator gây hiện tượng treo/đơ (freeze/jank) giao diện UI do các lời gọi chặn luồng (blocking) trên Main thread.
3. **Thu nhỏ block nguồn truyện tab Khám phá (`ExploreScreen.kt`):**
   - Chuyển đổi khối hiển thị tên nguồn từ dạng thẻ banner chữ nhật ngang to chiếm diện tích thành một nút tròn nhỏ (Avatar icon tròn) đặt ở góc phải. Khi click vào avatar thì hiển thị `BookSourceSelectSheet` để chọn nguồn như hiện tại.
4. **Mở rộng & Hoàn thiện mục Không gian (`Workspace`):**
   - **Kho nguồn Vbook:** Bổ sung tab kho nguồn trực tuyến Vbook với link cố định mặc định (tự động kết nối ngầm, ẩn, không cho sửa URL): `https://www.vbookext.me/api/plugin.json`, giao diện và tính năng duyệt/tải tương tự kho Legado.
   - **Quét sức khỏe nguồn (Health Check):** Tự động kích hoạt kiểm tra độ sống của nguồn (mạng, tìm kiếm, mục lục) ngay sau khi tải về từ kho trực tuyến (cho cả nguồn Legado và plugin Vbook) và thông báo kết quả cho user.
   - **Dịch hàng loạt (Batch Translation Engine):** Cho phép chọn Truyện, chọn Provider dịch, chọn phạm vi chương (mặc định tất cả, hoặc bắt đầu - kết thúc), chạy ngầm với Foreground Service / Notification. Dùng chung cache với Reader (dịch hàng loạt chỉ dịch và xuất ebook, không đọc). Ưu tiên tuyệt đối luồng Reader khi có tranh chấp cùng truyện cùng chương. Tự động chia sẻ và tái sử dụng cache hai chiều giữa Dịch hàng loạt và Dịch trước chương (Prefetch).
   - **Mục Game (Placeholder Dispatcher):** Tạo UI mục Game và Activity/Route điều phối (khung xương sẵn sàng cho RPG Cổ Chân Nhân).
   - **Dịch động UI chọn truyện Wiki:** Tên các truyện trong danh sách chọn xem Story Wiki được dịch động sang tiếng Việt mượt mà khi bật tính năng dịch động.

---

## 2. Kế Hoạch Triển Khai Chi Tiết (8 Phases)

```mermaid
flowchart TD
    P1["Phase 01: Bản địa hóa UI Tiếng Việt Toàn Diện"] --> P2["Phase 02: Sửa Lỗi Offline QT Title & Xóa Treo UI QT"]
    P2 --> P3["Phase 03: Thu Nhỏ Block Nguồn Khám Phá Thành Avatar Tròn Góc Phải"]
    P3 --> P4["Phase 04: Kho Nguồn Vbook Cố Định & Quét Sức Khỏe Sau Tải"]
    P4 --> P5["Phase 05: Động Cơ Dịch Hàng Loạt Chạy Ngầm & Đồng Bộ Cache Reader"]
    P5 --> P6["Phase 06: UI Game Placeholder & Activity Điều Phối"]
    P6 --> P7["Phase 07: Dịch Động Danh Sách Chọn Truyện Story Wiki"]
    P7 --> P8["Phase 08: Unit Tests, Biên Dịch Gradle & Cập Nhật State"]
```

---

### Phase 01: Bản Địa Hóa UI Tiếng Việt Toàn Diện (UI Localization)
- **Files can thiệp:**
  - `app/src/main/res/values-vi/strings.xml`
  - `app/src/main/res/values/strings.xml`
  - `app/src/main/java/io/legado/app/ui/config/translation/dictionary/QuickDictionaryManagerScreen.kt`
  - `app/src/main/java/io/legado/app/ui/config/translation/dictionary/QuickDictionaryManagerViewModel.kt`
  - `app/src/main/java/io/legado/app/ui/book/read/ReadBookViewModel.kt`
- **Nội dung thực thi:**
  1. Trong `QuickDictionaryManagerViewModel.kt`: Khi load danh sách sách (`getAllBooks`), tích hợp hàm dịch động tên sách `translateDynamicUiTextUseCase.executeBookName()` để các pill button và dialog chọn dự án hiển thị tên tiếng Việt dịch thay vì tiếng Hán thô (`诗仙，诗圣，镇国公！ 一月出长安` -> `Thi Tiên, Thi Thánh, Trấn Quốc Công! Một Tháng Ra Trường An`).
  2. Trong thanh tiêu đề đọc sách (`ReadBookActivity` / `ReadBookViewModel`): Tên nguồn gốc (ví dụ `爱下电子书`) được đối chiếu qua `sourceDisplayNames` hoặc dịch động sang tiếng Việt hiển thị trên header reader.
  3. Rà soát và dịch chuẩn 100% các chuỗi còn sót trong menu, dialog và các sheet dịch thuật.

---

### Phase 02: Khắc Phục Lỗi Dịch Tiêu Đề Offline & Triệt Tiêu Treo UI Khi Chạy QT (Offline QT Title & UI Freeze Elimination)
- **Files can thiệp:**
  - `app/src/main/java/io/legado/app/domain/usecase/TranslateDynamicUiTextUseCase.kt`
  - `app/src/main/java/io/legado/app/domain/usecase/TranslateChapterUseCase.kt`
  - `app/src/main/java/io/legado/app/data/repository/QuickTranslationRepository.kt`
  - `app/src/main/java/io/legado/app/ui/book/read/ReadBookViewModel.kt`
  - `app/src/main/java/io/legado/app/model/ReadBook.kt`
- **Nội dung thực thi:**
  1. **Lỗi Tiêu Đề Offline:**
     - Trong `TranslateDynamicUiTextUseCase.executeChapterTitle()`: Bổ sung `PROVIDER_QUICK_TRANSLATOR` vào danh sách đọc bản dịch cached (hiện tại chỉ check `PROVIDER_APP_AI` và `PROVIDER_LOCAL_AI`, bỏ quên `PROVIDER_QUICK_TRANSLATOR`).
     - Đảm bảo nhánh fallback QT (`execute(scopeKey = titleScopeKey, originalText = originalText)`) hoạt động hoàn toàn offline không gọi bất kỳ network check hay coroutine phụ thuộc bên ngoài nào.
     - Trong `ReadBookViewModel.kt:openTranslationSheet()`: Thay vì gán `chapterTitle = chapter.title` thô từ Room DB (gây hiện tượng như ảnh 2 hiển thị `第6章 比试开始`), thực hiện resolve tiêu đề đã dịch: `ReadBook.getDynamicChapterTitle(book.bookUrl, chapter.index) ?: translateChapterUseCase.executeDynamicChapterTitle(...)` để hiển thị tiếng Việt ngay khi mở sheet.
     - Trong `ReadBook.kt:contentLoadFinishAwait()`: Đồng bộ hóa logic lấy tiêu đề hiển thị với `contentLoadFinish()`, ưu tiên `dynamicChapterTitle(book.bookUrl, chapter.index)` để trang đầu tiên và thanh menu luôn hiển thị tiêu đề đã dịch.
  2. **Triệt Tiêu Treo UI Khi Dịch QT:**
     - Trong `QuickTranslationRepository.kt`: Loại bỏ triệt để các lời gọi `runBlocking(Dispatchers.Default)` tại dòng 165 và 325 vốn có thể gây khóa chết (deadlock) hoặc đóng băng luồng khi gọi từ Main thread hoặc coroutine Reader.
     - Đưa toàn bộ các tác vụ xử lý token song song vào `withContext(Dispatchers.Default)` hoặc luồng non-blocking.
     - Bổ sung cơ chế bảo vệ watchdog (timeout 5s) trong `QuickTranslationRepository` để tránh trường hợp vòng lặp regex hoặc so khớp từ điển bị treo vô hạn.

---

### Phase 03: Thu Nhỏ Block Nguồn Trên Tab Khám Phá Thành Avatar Tròn Góc Phải (Explore Source Circular Avatar)
- **Files can thiệp:**
  - `app/src/main/java/io/legado/app/ui/main/explore/ExploreScreen.kt`
  - `app/src/main/java/io/legado/app/ui/widget/components/explore/BookSourceAvatar.kt`
- **Nội dung thực thi:**
  1. Thay thế block `ExploreDiscoverySourceHeader` dạng thanh ngang to (`NormalCard` chiếm full-width ở đầu trang) thành một nút Avatar tròn nhỏ (`BookSourceAvatar` kích thước 40dp bo tròn `CircleShape`) đặt ở góc bên phải (bên cạnh hoặc ngay trên thanh thể loại chips).
  2. Hiển thị tooltip hoặc contentDescription với tên nguồn hiện tại.
  3. Khi click vào avatar tròn này -> Kích hoạt `showSourceSelectSheet = true` để mở `BookSourceSelectSheet` chọn nguồn sách như hiện tại.
  4. Giải phóng tối đa diện tích thẳng đứng của màn hình Khám phá để người dùng xem được nhiều sách hơn ngay khi mở tab.

---

### Phase 04: Kho Nguồn Vbook Cố Định & Quét Sức Khỏe Sau Tải (Vbook Source Hub & Health Check)
- **Files can thiệp:**
  - `app/src/main/java/io/legado/app/ui/book/source/hub/BookSourceHubContract.kt`
  - `app/src/main/java/io/legado/app/ui/book/source/hub/BookSourceHubViewModel.kt`
  - `app/src/main/java/io/legado/app/ui/book/source/hub/BookSourceHubScreen.kt`
  - `app/src/main/java/io/legado/app/data/repository/sourcehealth/SourceCheckEngine.kt`
- **Nội dung thực thi:**
  1. **Tích hợp Kho Nguồn Vbook:**
     - Thêm tab `BookSourceHubTab.VBOOK` vào `BookSourceHubContract.kt`.
     - Cấu hình URL mặc định cố định ẩn trong mã nguồn: `private const val DEFAULT_VBOOK_STORE_URL = "https://www.vbookext.me/api/plugin.json"`. Người dùng không cần và không thể sửa URL này.
     - Tự động nạp danh sách plugin Vbook trực tiếp qua `ImportVbookRegistryUseCase.loadRegistry()`, hiển thị danh sách: Tên extension, tác giả, phiên bản, mô tả, badge đã cài đặt/chưa cài đặt.
     - Hỗ trợ cài đặt đơn lẻ hoặc chọn cài đặt hàng loạt.
  2. **Quét Sức Khỏe Nguồn Tự Động (Health Check):**
     - Sau khi người dùng tải/cài đặt nguồn (áp dụng cho cả nguồn Legado và plugin Vbook): Tự động kích hoạt kiểm tra sức khỏe nền qua `SourceCheckEngine` / `BookSourceHealthProbeRepository` hoặc `VbookSourceHealthProbeRepository`.
     - Kiểm tra: 1) Kết nối mạng host; 2) Tìm kiếm sách thử nghiệm; 3) Bóc tách mục lục.
     - Hiển thị Toast / thông báo nổi cho user kết quả: "Nguồn [Tên] đã cài đặt thành công. Sức khỏe: Tốt (100ms) / Chậm / Lỗi kết nối".

---

### Phase 05: Động Cơ Dịch Hàng Loạt Độc Lập Chạy Ngầm (Batch Translation Engine & Service)
- **Files tạo mới / can thiệp:**
  - `app/src/main/java/io/legado/app/service/BatchTranslationService.kt` (Foreground Service)
  - `app/src/main/java/io/legado/app/model/translation/BatchTranslationCoordinator.kt`
  - `app/src/main/java/io/legado/app/ui/translation/batch/BatchTranslationContract.kt`
  - `app/src/main/java/io/legado/app/ui/translation/batch/BatchTranslationViewModel.kt`
  - `app/src/main/java/io/legado/app/ui/translation/batch/BatchTranslationScreen.kt`
  - `app/src/main/java/io/legado/app/ui/workspace/WorkspaceContract.kt`
  - `app/src/main/java/io/legado/app/ui/workspace/WorkspaceScreen.kt`
  - `app/src/main/java/io/legado/app/ui/main/MainNavGraph.kt`
  - `app/src/main/java/io/legado/app/ui/main/MainNavKey.kt`
- **Nội dung thực thi:**
  1. **UI Lựa Chọn & Thiết Lập:**
     - Thêm module `WorkspaceModule.BATCH_TRANSLATION` ("Dịch hàng loạt", icon: `AutoMode` / `Translate`) vào màn hình Không gian (`WorkspaceScreen.kt`).
     - Màn hình `BatchTranslationScreen`:
       - Chọn truyện từ kệ sách (Bookshelf Book Picker).
       - Chọn nhà cung cấp dịch thuật: Quick Translator, AI Router, Local AI, ML Kit, NMT.
       - Chọn phạm vi chương: Mặc định là "Tất cả các chương", hoặc cho phép bật switch chọn "Chương bắt đầu" - "Chương kết thúc".
       - Các nút điều khiển: "Bắt đầu dịch hàng loạt", "Tạm dừng", "Hủy".
       - Thanh tiến trình trực quan: Hiển thị Chương X/Y, %, Tốc độ (chương/phút), ETA dự kiến, và cửa sổ log trực tiếp.
       - Nút "Xuất Ebook": Xuất bản dịch đã hoàn thành ra file EPUB/TXT.
  2. **Kiến Trúc Dịch Ngầm & Chia Sẻ Cache:**
     - `BatchTranslationService` chạy dạng Foreground Service kèm Notification có action "Tạm dừng" / "Hủy".
     - Tái sử dụng `TranslateChapterUseCase.execute()` để toàn bộ kết quả dịch được ghi trực tiếp vào Room `AppDatabase` và disk cache `translationCacheGateway`.
     - **Bỏ Qua Chương Đã Có Cache:** Trước khi dịch chương $K$, kiểm tra xem provider đó đã có cache chưa. Nếu đã có cache -> tự động bỏ qua (skip), cập nhật số chương hoàn thành và tiếp tục chương tiếp theo tuần tự mà không tốn tài nguyên.
  3. **Cơ Chế Tranh Chấp & Ưu Tiên Reader (Priority Arbitration):**
     - Reader giữ quyền ưu tiên tối thượng (`READER_PRIORITY_LOCK`). Nếu Reader đang đọc hoặc dịch chương $K$, luồng Dịch hàng loạt nếu chạm đến chương $K$ sẽ tạm nhường hoặc đợi Reader hoàn tất.
     - Sau khi Reader dịch xong và ghi cache, Dịch hàng loạt lập tức tái sử dụng kết quả đó.
  4. **Tích Hợp Dịch Trước (Prefetch Synchronization):**
     - Tính năng dịch trước của Reader (`autoTranslateNextChapters`) khi chạy cùng provider sẽ tự động kiểm tra cache do Dịch hàng loạt tạo ra. Nếu đã có cache thì lập tức nạp vào reader mà không cần chạy lại tác vụ dịch.

---

### Phase 06: UI Game Placeholder & Activity Điều Phối (Game Module Scaffold)
- **Files tạo mới / can thiệp:**
  - `app/src/main/java/io/legado/app/ui/game/GameActivity.kt`
  - `app/src/main/java/io/legado/app/ui/game/GameHubScreen.kt`
  - `app/src/main/java/io/legado/app/ui/workspace/WorkspaceContract.kt`
  - `app/src/main/java/io/legado/app/ui/workspace/WorkspaceScreen.kt`
  - `app/src/main/java/io/legado/app/ui/main/MainNavGraph.kt`
  - `app/src/main/java/io/legado/app/ui/main/MainNavKey.kt`
  - `app/src/main/AndroidManifest.xml`
- **Nội dung thực thi:**
  1. Thêm `WorkspaceModule.GAME` vào danh sách module của Không gian ("Trò chơi / Mini-Game", icon: `SportsEsports`).
  2. Tạo `GameHubScreen.kt` chuẩn Material 3 Expressive:
     - Header: "Khu Vực Trò Chơi Tu Tiên".
     - Banner giới thiệu: "Cổ Chân Nhân RPG - Canon Mode (Arc 1: Thanh Mao Sơn)".
     - Trạng thái: "Tính năng đang trong giai đoạn tiền phát triển (In-Development)".
     - Scaffolding điều phối activity hoàn chỉnh để khi hoàn thiện logic game ở giai đoạn sau chỉ cần gắn SurfaceView engine.

---

### Phase 07: Dịch Động Danh Sách Chọn Truyện Story Wiki (Story Wiki Dynamic Book Translation)
- **Files can thiệp:**
  - `app/src/main/java/io/legado/app/ui/translation/memory/StoryWikiViewModel.kt`
  - `app/src/main/java/io/legado/app/ui/translation/memory/StoryWikiScreen.kt`
  - `app/src/main/java/io/legado/app/domain/model/StoryWikiSnapshot.kt`
- **Nội dung thực thi:**
  1. Trong `StoryWikiViewModel.kt`: Khi load các snapshot thư viện truyện (`observeLibraryWikiSnapshots()`), kiểm tra tên truyện (`bookName`). Nếu tên chứa CJK, tự động gọi `translateDynamicUiTextUseCase.executeBookName()` để lấy tên tiếng Việt tương ứng.
  2. Lưu tên hiển thị đã dịch vào trường `displayBookName: String` của `StoryWikiSnapshot` (hoặc map `bookDisplayNames: Map<String, String>`).
  3. Cập nhật `StoryWikiScreen.kt` (`StoryWikiBookCard` và top bar) hiển thị `displayBookName` tiếng Việt mượt mà.

---

### Phase 08: Kiểm Thử Đơn Vị, Biên Dịch Gradle & Cập Nhật State (Testing & Compilation)
- **Files tạo mới / can thiệp:**
  - `app/src/test/java/io/legado/app/domain/usecase/TranslateDynamicUiTextUseCaseTest.kt`
  - `app/src/test/java/io/legado/app/model/translation/BatchTranslationCoordinatorTest.kt`
  - `app/src/test/java/io/legado/app/ui/book/source/hub/BookSourceHubVbookTest.kt`
  - `project_progress.json`
- **Nội dung thực thi:**
  1. Viết bộ unit test xác minh:
     - Dịch tiêu đề chương offline bằng Quick Translator trả về kết quả tiếng Việt không có lỗi.
     - Loại bỏ hiện tượng blocking trên luồng chính khi chạy QT.
     - Kho nguồn Vbook tự động nạp từ URL mặc định cố định `https://www.vbookext.me/api/plugin.json`.
     - Dịch hàng loạt bỏ qua các chương đã có cache và chia sẻ cache hợp lệ với reader.
     - Story Wiki hiển thị tên truyện tiếng Việt dịch động.
  2. Chạy kiểm tra biên dịch Kotlin:
     `.\gradlew.bat :app:compileAppDebugKotlin`
  3. Cập nhật `project_progress.json` với milestone `P84` và các tasks hoàn tất.

---

## 3. Rủi Ro & Biện Pháp Kiểm Soát (Risk Mitigation)

| Rủi ro kỹ thuật | Mức độ | Biện pháp xử lý |
|---|---|---|
| Dịch hàng loạt tiêu tốn pin / RAM nền | Trung bình | Dùng `ForegroundService` có notification, giải phóng RAM sau mỗi batch 5 chương, tôn trọng chế độ tiết kiệm pin |
| Tranh chấp file cache giữa Reader và Batch | Thấp | Khóa `Mutex` trên từng file cache chương, Reader có cờ `readerPriority = true` buộc Batch chờ |
| Endpoint Vbook `vbookext.me` bị chặn hoặc đổi cert | Thấp | Link mặc định ẩn cố định, có fallback timeout và hiển thị thông báo lỗi thân thiện |
| Treo UI do nạp từ điển QT kích thước lớn | Trung bình | Tải từ điển hoàn toàn trên `Dispatchers.IO` / `Dispatchers.Default` có watchdog bảo vệ |

---

## 4. Kế Hoạch Xác Minh (Verification Plan)

- **Biên dịch:** `.\gradlew.bat :app:compileAppDebugKotlin` thành công 100% không có lỗi type/syntax.
- **Unit Tests:** Toàn bộ test suite liên quan đến `TranslateDynamicUiTextUseCaseTest`, `BatchTranslationCoordinatorTest`, `BookSourceHubVbookTest` đều PASS.
- **Kiểm thử trực quan (Manual / Artifact Review):**
  - Chụp màn hình tab Khám phá xác nhận avatar nguồn sách đã thu nhỏ tròn ở góc phải.
  - Chụp màn hình Không gian xác nhận đã có mục Kho nguồn Vbook, Dịch hàng loạt, và Game.
  - Kiểm tra mở sheet Dịch chương khi ngắt mạng (offline) xác nhận tiêu đề hiển thị tiếng Việt mượt mà.
