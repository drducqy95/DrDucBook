# Báo cáo Hoàn thành Milestone P206 — DrDucBook `v1.0.59`

**Ngày hoàn tất:** 2026-12-20  
**Commit nguồn:** `cd1e457` (P206), `6b204bc` (loại `flatbuffers` sample wrapper jar), `a65181e` (cập nhật 2 test)  
**CI Run:** [Auto Build APK #50609638931](https://github.com/drducqy95/DrDucBook/actions/runs/50609638931) — **PASS toàn tuyến**  
**Release:** [DrDucBook v1.0.59](https://github.com/drducqy95/DrDucBook/releases/tag/v1.0.59)

## 1. Hạng mục đã hoàn thành & kiểm chứng

### Phase 01 — Rust `text-rules` Hot-Path & `DictZip` LRU
- Gắn nhãn `rule_indices`/`rule_index` trong `replace_engine.rs`, thêm `apply_with_matches`, `encode_apply_result_binary`, JNI `nativeDictZipMeta`, `nativeCompileReplacePipeline`, `nativeApplyCompiledReplacePipeline`, `nativeFreeReplacePipeline`.
- Tái cấu trúc `ContentProcessor` với cache `CompiledReplacePlan` ref-counted, phân đoạn quy tắc tương thích Rust và bỏ chạy kép.
- Gỡ mở `RandomAccessFile` dư thừa trên `DictZipReader` khi có Rust handle, bổ sung skip GZIP `FNAME`/`FCOMMENT`/`FHCRC` cho fallback JVM, thêm LRU 4 slot ở `DictdManager`.
- **CI Rust 3-ABI:** `Summary: checked=2, warnings=0, failures=0`.

### Phase 02 — Local AI `alibaba/MNN 3.6.2` C++ JNI (16 KB) & Registry/Import
- Xác thực commit `498882a2781b4a0385e3dcd0042c751cf8708143` và SHA-256 `2cebdb1b177caa09ac667cf6b7a3a76f919fa76ce78691364e7cf14b86e76ae5` trong `scripts/setup-native-runtimes.sh`.
- Tích hợp `mnn_llm_jni.cpp` + `MnnLlmNativeBridge.kt` + CMake tĩnh (`MNN_SEP_BUILD=OFF`, `MNN_SME2=OFF`, `MNN_LLM_BUILD_DEMO=OFF`, `LLM_SUPPORT_HTTP_RESOURCE=OFF`, `-Wl,-Bsymbolic`, `-Wl,-z,max-page-size=16384`).
- Xử lý định tuyến & import cho `Qwen2.5-0.5B Story MNN` và `Spark-1.7B Story MNN` (`NlpModelRegistry`, `NlpModelImporter`, `AssetDeliveryImportRepository`, `LocalAiEngineRepository`, `LocalAiTranslationRepository`).
- **Xác nhận trong APK `v1.0.59`:**
  - `lib/arm64-v8a/libmnn_llm_jni.so`: **`min_align=0x4000` (3.81 MB)**
  - `lib/x86_64/libmnn_llm_jni.so`: **`min_align=0x4000` (4.44 MB)**

### Phase 03 — Hệ sinh thái VBook `TRANSLATOR` End-to-End
- Thêm `VbookTranslatorEngine`, `VbookTranslatorGateway`, `VbookTranslatorRepository`, binding DI, `VbookPluginImporter.peekPluginKind`.
- Mở khóa `VbookPluginKind.TRANSLATOR` ở `VbookImportRepository`, tích hợp `TranslateChapterUseCase`, `ReaderContentMode.VBOOK_TRANSLATOR`, `ReadBook`, `ReadBookMenuBar`, `ReadBookViewModel`, `BookSourceActivity` auto-routing, và màn cấu hình `TranslationConfigScreen`.
- Cập nhật `CompatibilityCorpusTest`, `TranslationConstantsTest` và bổ sung `VbookTranslatorEngineTest`.

### Phase 04 — Reader, Theme, Replace, Cronet & Web UX
- `ThemeImportExport`: đọc `content://` SAF URI (giới hạn an toàn 15 MB).
- `BgTextConfigSheet`: lưới thumbnail nền `assets/bg/` nạp bất đồng bộ bằng `produceState`.
- `ReplaceRuleScreen`: thay `/*TODO*/` bằng hộp thoại hướng dẫn tiếng Việt; dọn TODO cũ ở `ThemeConfigScreen`.
- `CronetCoroutineInterceptor`: hoàn thiện `waitForDone` với `CompletableFuture` & timeout/cancel.
- `modules/web`: xử lý đếm ngược `HTTP 429 Retry-After` và mở lại Pairing khi WS đóng với mã `1008`/`4001`/`4401`; rebuild `vue-tsc` + `vite build` và sync vào `app/src/main/assets/web/vue/`.

### Phase 05 — Lưu trữ Game Tu Tiên (Room `v116`) & Công tắc Workspace
- Bổ sung `GameSaveSlotEntity` + `GameSaveSlotSummary`, `GameSaveDao`, `GameSaveGateway`, `GameSaveRepository`, `GameWorldSaveSnapshot` (`ImmutableListTypeAdapterFactory` + keep rules R8).
- Nâng `AppDatabase` từ `115` -> `116` (`migration_115_116`, xuất schema `116.json`), tích hợp `Backup.kt`/`Restore.kt` (`game_save_slots.json`).
- Bổ sung tự động lưu debounce 1.5s + 3 ô lưu thủ công (`GameSaveSlotsSheet`) trong `GameHubScreen` / `GameViewModel`.
- Bật mặc định `ENABLE_GAME_MODULE = true` trên Debug & Release và thêm công tắc ẩn/hiện trong `OtherConfigScreen` (`PreferKey.showWorkspaceGameModule`).

### Phase 06 — Clean Architecture Zero-Violation
- Tách 34 mô hình Game (`FacilityActionUi`..`CharacterUi`, `NpcUi`, `createDefaultKungfuList`) sang `domain/game/core/model/GameDomainModels.kt` với `typealias` tương thích ngược ở `ui/game/GameContract.kt`.
- Chuyển `PrefDelegates` và 14 đối tượng `*Config` (`DownloadCacheConfig`, `TranslationConfig`, `ThemeConfig`, `CoverConfig`, `ReadConfig`, `ReadDataConfig`, `ReadInteractionConfig`, `ReadMenuConfig`, `ReadRenderConfig`, `ReadTtsConfig`, `ImportBookConfig`, `OtherConfig`, `ChangeSourceConfig`, `ObservableSourceConfig`) + `SearchScope` về `help/config/` và `help/book/` kèm `typealias` tại vị trí cũ.
- Tách `AiChatHistoryItem` và `BookshelfExportItem`, xóa import thừa ở `QuickTranslationRepository` và `AiChatGenerationUseCase`.
- Siết `CleanArchitectureBoundaryTest` quét toàn bộ file với `\bio\.legado\.app\.ui\.`: **`domain -> ui == 0` và `data -> ui == 0`**.

## 2. Kết quả kiểm định & Artifacts Release `v1.0.59`
- **Secret Scan:** `5 allow-listed`, `0 unapproved`.
- **Rust 3-ABI Core:** `checked=2, warnings=0, failures=0`.
- **Unit Tests (CI):** PASS toàn bộ (~1,801 tests, `0` lỗi).
- **16 KB ELF Alignment:** `Summary: checked=106, warnings=10, failures=0` (chỉ cảnh báo đúng 5 thư viện prebuilt bên ngoài cũ).
- **Release APKs:**
  - `drducbook-1.0.59-arm64-v8a.apk` (`113,236,317` bytes)
  - `drducbook-1.0.59-x86_64.apk` (`122,570,102` bytes)
  - `drducbook-1.0.59-universal.apk` (`182,395,495` bytes)

## 3. Hạng mục Phase 06 để lại cho đợt tiếp theo (`P207`)
- Chuyển đổi 55 thuộc tính `List`/`Set`/`Map` thô trong 22 lớp `@Stable *UiState` sang `kotlinx.collections.immutable.*`.
- Di chuyển 8 Compose ViewModel từ `BaseViewModel(Application)` sang `ViewModel()`.
- Gộp 11 `BaseComposeActivity` còn lại vào `MainNavGraph` Navigation 3.
- Bổ sung Room summary projection cho `RssSourceDao`, `AiChatDao`, `AiArtifactDao`, `BookChapterDao`, `AiCustomToolDao`, `SourceCheckDao`.
- Tách delegate đợt đầu cho `ReadBookViewModel`, `QuickTranslationRepository`, `AiToolRepository`.
