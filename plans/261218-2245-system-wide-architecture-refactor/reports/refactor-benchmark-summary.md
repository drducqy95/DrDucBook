# Báo Cáo Kết Quả Refactor & Kiểm Chứng — Milestone P205

> **Ngày cập nhật:** 2026-12-19  
> **Kế hoạch gốc:** `plans/261218-2245-system-wide-architecture-refactor/plan.md`  
> **Môi trường local:** Windows, Ryzen 5 5500U, 15.4 GB RAM, JDK 21 (Temurin), Python 3.14, Rust 1.94.1 (`link.exe` MSVC & `cargo-ndk` chưa cài local), Go + `gomobile` (NDK 27).

## 1. Tổng hợp trước / sau (Verified Metrics)

| Hạng mục | Trước P205 | Sau P205 (Đã kiểm chứng) |
|---|---|---|
| Bí mật trong `BuildConfig` & CI public | `HF_DATASET_TOKEN`, `GOOGLE_DRIVE_API_KEY`, `GOOGLE_TRANSLATE_WEB_KEYS` | Đã gỡ hoàn toàn; `scan-secrets.py` exit `0` (5 allow-list, 0 unapproved) |
| `AppConfig.temporaryAuthBypass` | Không khóa release đầy đủ | Khóa chặt theo `BuildConfig.DEBUG` (mặc định `false`, setter no-op ở release); tách `AccountDebugBypass` cho domain test |
| `KtorServer` CORS / WebSocket / Pairing | `anyHost()`, CSWSH, thiếu khóa brute-force | `WebServiceOriginPolicy.isAllowedCorsOrigin`, Same-Origin trên WebSocket + HTTP, pairing bắt buộc cả LAN, lockout 5 lần / 15 phút (`429 Retry-After`) |
| Số file rác tại thư mục gốc | 357 file | 22 file (đã dọn 336 file vào `scratch/legacy-root-cleanup/`) |
| File XML / class chết | 68 layout + 48 menu orphan, `rhino-1.7.14.jar`, 4 dead deps, 5 dead Kotlin | Đã xóa toàn bộ + xóa duplicate `kotlinx.coroutines.android` |
| ABI 32-bit `armeabi-v7a` | Tồn tại trong `jniLibs`, Gradle, Cargo, CI | Đã gỡ bỏ hoàn toàn (thuần 64-bit `arm64-v8a`, `x86_64`) |
| `app/libs/go-webdav.aar` ELF `PT_LOAD` | 4 KB | `arm64-v8a` & `x86_64` đều `[16384, 16384, 16384, 16384]` |
| `app/src/main/jniLibs` ELF `PT_LOAD` | Có `armeabi-v7a` + `x86_64/libcloudflared.so` 4 KB | 10/11 OK (`arm64-v8a` 100% ≥ 16 KB); còn 1 binary ngoài `x86_64/libcloudflared.so` ở `0x1000` |
| JNI `@Keep` cho file có `external fun` | Thiếu ở 6 file | 7/7 file có `@Keep` (`CleanArchitectureBoundaryTest` PASS) |
| `PrefDelegate` scopes / collectors | 459 scope + 459 collector riêng lẻ | 1 `SharedPrefDataStoreHub` duy nhất |
| Cold-start Main Thread | `TtsWordProcessor` CSV/DB + `BitmapFactory.decodeFile` đồng bộ | Đẩy off-main thread qua `Coroutine.async` (kèm `inSampleSize = 4`) |
| `Room AppDatabase` | v114, trùng `AutoMigration(82->83)`, 4 full-table `UPDATE` trong `onOpen()` | v115, giữ manual `migration_82_83`, chuyển 4 `UPDATE` sang `migration_114_115`; `RemoteBookCacheDatabase` bật `exportSchema = true` |
| `Koin DI` | 914 dòng (`appModule.kt`) nạp toàn bộ ViewModel vào cả `:tts_onnx`, trùng 5 DAO | `appModule.kt` (619 dòng) + `appViewModelsModule.kt` (311 dòng, chỉ nạp ở main process); xóa 5 DAO trùng; thêm `SearchContentHistoryDao` |
| `KtorServer.kt` | 1.395 dòng | 1.239 dòng + `routes/KtorWebSocketRoutes.kt` (59 dòng) + `routes/KtorSessionRoutes.kt` (164 dòng) |
| `*UiState` thiếu `@Stable` / `@Immutable` | 13 class | 0 class (`CleanArchitectureBoundaryTest` PASS) |
| `SliderSettingItem.kt` | Nghi vấn ghi mỗi frame kéo slider | Đã kiểm chứng mã nguồn: chỉ gọi `onValueChange` tại `onValueChangeFinished` / `commitValue()` |
| Regex ReDoS (`RegexExtensions.kt`) | `runBlocking` + `appCtx.restart()` | `DeadlineCharSequence` cooperative timeout (đã verify `((a+)*)+b` cắt tại ~100 ms / 1,45M `charAt`, không kill process) |
| `QuickPack` Dual-Heap | Cấp phát cả Rust + JVM trie | Khi `rustPackHandle > 0L` bỏ qua cấp phát JVM trie/template/runtime |
| Thread-safety & leak (`ReadBook`, `ReadManga`, `AudioPlay`) | `arrayListOf` / `hashSetOf` / `hashMapOf` & giữ `activityContext`/`serviceContext` tĩnh | `ConcurrentHashMap.newKeySet()` / `ConcurrentHashMap` / `Collections.synchronizedList` & `WeakReference` + `appCtx` (gỡ `@SuppressLint("StaticFieldLeak")`) |

## 2. Kết quả kiểm thử Gate 3 (Đã xác minh)

1. `python scripts/security/scan-secrets.py` → **EXIT 0** (`5 allow-listed finding(s), 0 unapproved finding(s)`).
2. `python scripts/verify-apk-16kb-alignment.py app/src/main/jniLibs` → **10/11 OK** (`failures=1`: `x86_64/libcloudflared.so`).
3. Kiểm tra trực tiếp `PT_LOAD` trong `app/libs/go-webdav.aar` → **PASS** (`arm64-v8a` & `x86_64`: `[16384, 16384, 16384, 16384]`).
4. **Unit Tests (51/51 PASS trên tổng các lượt chạy đã xác minh):**
   - `:modules:native-core:testDebugUnitTest` (`DrDucNativeBridgeTest`): **1/1 PASS** (0.017s)
   - `:modules:rhino:testDebugUnitTest` (`RhinoSandboxSecurityTest`): **4/4 PASS** (0.278s)
   - `:modules:book:testDebugUnitTest` (`EpubRoundTripTest`): **2/2 PASS** (0.192s; bật `unitTests.isReturnDefaultValues = true` để bypass `android.util.Log` stub)
   - `:app:testAppDebugUnitTest` (7 test class):
     - `AccountAccessTest`, `WebServiceModelsTest`, `KtorServerSecurityTest`, `QuickTranslationRustParityTest`, `QuickTranslationGrammarParityTest` (**38/38 PASS** trong `task-748`, compile `:app:compileAppDebugKotlin` + `:app:compileAppDebugJavaWithJavac` 0 lỗi)
     - `CleanArchitectureBoundaryTest`: **3/3 PASS** (`task-763`; ratchet `domain->ui <= 44`, `data->ui <= 12`, `domain->Android UI <= 1`, 7/7 JNI `@Keep`, 0 `*UiState` thiếu `@Stable`/`@Immutable`)
     - `DictZipAndReplaceRuleParityTest`: **3/3 PASS** (`task-780`, 0.204s)
5. `cargo check -p text-rules -j 1` (từ Phase 03) → **PASS** (0 errors, 0 warnings).

## 3. Hạng mục còn chờ CI / Upstream / Đợt Refactor kế tiếp (Honest Gap List)

- **Upstream binary 4 KB chưa thể tự rebuild local:**
  - `app/src/main/jniLibs/x86_64/libcloudflared.so` (`0x1000`, `arm64-v8a` đã đạt `0x10000`).
  - `onnxruntime-extensions-android:0.13.0` (`libonnxruntime_extensions4j_jni.so`, `libortextensions.so`) — hiện là bản mới nhất trên Maven Central và được `HachimiOnnxTranslator.kt` sử dụng.
  - `jniLibs.useLegacyPackaging = true` vẫn **phải giữ** do Android 10+ SELinux `W^X` cấm `execve()` `libcloudflared.so` từ `filesDir`.
- **Chờ Linux CI / máy >16 GB RAM:**
  - `cargo test --workspace` và build host Rust `.so` cho `-PrequireNativeParity=true` (máy Windows local thiếu MSVC `link.exe` và `cargo-ndk`).
  - `assembleAppRelease` (R8 full shrink/minify) và `verify-apk-16kb-alignment.py` trên APK release cuối cùng.
- **Khuyến nghị bảo mật thủ công cho chủ repo:**
  - Xoay vòng (rotate/revoke) các token cũ (`HF_DATASET_TOKEN`, `GOOGLE_DRIVE_API_KEY`, `GOOGLE_TRANSLATE_WEB_KEYS`, khóa ký/credentials trong `.secrets/`) nếu từng xuất hiện trong APK release cũ hoặc lịch sử git.
- **Đợt Refactor kiến trúc kế tiếp (không thực hiện ồ ạt trong P205 để tránh regression):**
  - Giải phẫu dần các God classes (`ReadBookViewModel.kt`, `QuickTranslationRepository.kt`, `AiToolRepository.kt`, `TranslateChapterUseCase.kt`, `ReadBookMenuBar.kt`, `TextChapterLayout.kt`) và cắt giảm tiếp ratchet `domain->ui` (40) và `data->ui` (7) (`domain->Android UI` đã về **0**).
  - Rà soát thêm các projection còn lại (`RssSourceDao.flowAll()`, `AiArtifactDao`, `AiChatDao`), thêm `MigrationTestHelper` androidTest thực chạy SQLite 114→115 trên thiết bị, `PrefDelegate` unit test.
  - Chuyển `BaseViewModel` / `List -> ImmutableList` / hợp nhất 11 `BaseComposeActivity` vào `MainNavGraph`.

## 4. Cập nhật đợt 2 (2026-12-19 10:33)

- **Compose I/O off-main thread (13 điểm):** Đã đẩy toàn bộ I/O file/SAF đồng bộ khỏi Main Thread ở `TranslationConfigScreen.kt` (`LaunchedEffect`), `CharacterDossierSheet.kt` (`produceState`), và 11 `rememberLauncherForActivityResult` (`TxtRuleScreen`, `DictRuleScreen`, `HighlightTagRuleScreen`, `ReplaceRuleScreen`, `RssSourceScreen`, `GroupEditSheet`, `NavIconManageSheet`, `AiProviderConfigSheet`, `AiRouterScreen`, `WebLoginSheet`, `BookStoryMemoryScreen`).
- **Clean Architecture Boundary Ratchet (đã siết & PASS):**
  - `domain -> Android UI`: **1 → 0** (`ExploreKindJsExtensionsFactory` trong `ExploreKindUiUseCase`, nối qua `di/appModule.kt`).
  - `domain -> ui`: **44 → 40** (`ReadPeriod`, `ReadBookRanking`, `ReadRecordOverviewData` → `domain/model/ReadRecordOverviewModels.kt`, giữ `typealias` + `.toUiState()` ở UI).
  - `data -> ui`: **12 → 7** (`BookShelfItem`, `SearchResult` → `domain/model/`, giữ `typealias` + extension functions ở UI; cập nhật `BookDao`, `BookRepository`, `BookshelfRepository`, `SearchRepository`, `SearchContentRepository`).
- **Room CursorWindow & Migration Integrity:**
  - `BookSourceDao.flowSourceContextCandidates()` chuyển từ `SELECT *` sang projection 8 cột `BookSourceContextRow` cho `SourceDomainIndexRepository`.
  - Thêm `DatabaseMigrationIntegrityTest.kt` (2/2 PASS): kiểm tra `@Database(version = 115)`, không trùng migration, không còn `AutoMigration(82 -> 83)`, và verify đủ 4 lệnh `UPDATE` của `migration_114_115`.
- **Tổng kiểm thử đã xác minh (53/53 PASS):** 1 (`DrDucNativeBridgeTest`) + 4 (`RhinoSandboxSecurityTest`) + 2 (`EpubRoundTripTest`) + 46 (`:app` gồm `CleanArchitectureBoundaryTest` ngưỡng mới & `DatabaseMigrationIntegrityTest`).
