# Phase 03: Khép Kín Rust Native Core (`qt-engine` Zero-Heap, Host JNI Parity & `text-rules`)

- **Trạng thái:** ⬜ Pending
- **Phụ thuộc:** [Phase 02](phase-02-64bit-abi-16kb-page-size-and-native-packaging.md)
- **Mức độ rủi ro:** Trung bình (Kiểm soát chặt bằng Host JNI Differential Parity Harness)

## 1. Mục Tiêu (Objective)
1. Khắc phục triệt để 4 thiếu sót của `P204 Phase 04`: (a) biên dịch thư viện Rust cho Host JVM (`drduc_native.dll` / `libdrduc_native.so`) để bộ test đối chiếu trên `./gradlew test` thực sự gọi vào Rust; (b) tự động hóa Gradle hook cho `:modules:native-core`; (c) xóa bỏ hiện tượng nạp kép `QuickPack` JVM + Rust `QtPack` gây tốn gấp đôi RAM; (d) đồng bộ 100% logic `postProcessToken` giữa Rust và Kotlin.
2. Hoàn thiện trọn vẹn `P204 Phase 05` (crate `text-rules`): giải nén `DictZipReader` không cấp phát rác bằng `miniz_oxide` + LRU chunk cache và lọc `ReplaceRule` đa mẫu tốc độ cao bằng `aho-corasick` + `regex-automata` DFA (thay thế vòng lặp `runBlocking` + hẹn giờ `appCtx.restart()` nguy hiểm trong `RegexExtensions.kt`).

## 2. Danh Mục Yêu Cầu & Bước Triển Khai (Implementation Steps)

### A. Hạ Tầng Host JNI cho JVM Tests & Tự Động Hóa Gradle `:modules:native-core`
1. [ ] **Biên dịch Host Native Library cho `./gradlew test`:**
   - Cập nhật `native/drduc-rust` và `modules/native-core/build.gradle.kts` để khi chạy task `test*UnitTest`, nếu máy có `cargo`, tự động build `cargo build --release -p ffi-android` cho host OS (Windows `.dll` / Linux `.so` / macOS `.dylib`) và truyền `-Djava.library.path=...` vào `Test` tasks của `:modules:native-core` và `:app`.
   - Thêm assertion tường minh trong `DrDucNativeBridgeTest` và `QuickTranslationRustParityTest` để xác minh `DrDucNativeBridge.isAvailable == true` khi chạy cổng Parity CI.
2. [ ] **Tích hợp Gradle Build Hook cho Android `jniLibs`:**
   - Bổ sung task Gradle tùy chọn / tự động kiểm tra trong `modules/native-core/build.gradle.kts` gọi `cargo-ndk` cho `arm64-v8a` và `x86_64` khi thư mục `jniLibs` trống (hoặc cảnh báo rõ ràng khi thiếu toolchain thay vì âm thầm tạo APK thiếu `libdrduc_native.so`).

### B. Khắc Phục Lỗi Nạp Kép RAM & Đồng Bộ `qt-engine` 1:1
3. [ ] **Triệt tiêu Dual-Heap Loading trong `QuickTranslationRepository`:**
   - Tái thiết kế luồng `pack()` (`QuickTranslationRepository.kt:3180-3245`): Khi `FeatureFlags.isRustQuickTranslatorActive()` trả về `true`, nạp trực tiếp file `.qtdict` (`mmap`) và các file overlay (`Names`, `VietPhrase`, `LuatNhan`, `Pronouns`, project terms) vào Rust `QtPack` **mà không xây dựng và giữ cây `baseTrie` / `QuickPack` khổng lồ trên JVM Heap** (chỉ nạp bản JVM `QuickPack` lười biếng `lazy` khi native không khả dụng hoặc trong chế độ chạy test đối chiếu).
4. [ ] **Đồng bộ 100% Hậu Xử Lý Mức Token (`postProcessToken`) trong `qt-engine`:**
   - Bổ sung bước `post_process_token` trên từng token không phải tiêu đề trong `native/drduc-rust/crates/qt-engine/src/{post_polish.rs, mapped_utf16.rs}` trước khi ghép đoạn và gọi `post_process_full_text`, khớp chính xác với `QuickTranslationRepository.kt:238-248`.
5. [ ] **Mở rộng Bộ Test Đối Chiếu Thực Tế (`QuickTranslationRustParityTest`):**
   - Chạy so sánh đầu ra `translate` và `translateMapped` (cả chuỗi hiển thị lẫn mảng tọa độ UTF-16 `DisplaySourceSegment` với emoji surrogate pairs, thẻ `<usehtml>`, dấu chấm giữa `·`, số thập phân, LuatNhan và từ điển Project) trực tiếp giữa Rust JNI và Kotlin Reference.

### C. Triển Khai Crate `text-rules` (`DictZipReader` & `ReplaceRule` Multi-Pattern Engine)
6. [ ] **Giải nén `DictZip` Zero-Alloc + 4-Chunk LRU trong Rust:**
   - Cài đặt bộ đọc `.dict.dz` dùng `miniz_oxide` (raw deflate) kèm bộ đệm 4-chunk LRU tái sử dụng trong `native/drduc-rust/crates/text-rules/src/dictzip.rs` và xuất cầu JNI qua `ffi-android`.
   - Kết nối vào `DictZipReader.kt:111-125` (giữ nhánh `java.util.zip.Inflater` làm fallback an toàn), chấm dứt việc cấp phát ~118 KB `ByteArray` mỗi lần tra từ điển offline.
7. [ ] **Bộ máy Lọc `ReplaceRule` Đa Mẫu (`aho-corasick` + Safe DFA Regex):**
   - Cài đặt bộ biên dịch batch rule trong `native/drduc-rust/crates/text-rules/src/replace_engine.rs`:
     - Gom các chuỗi literal thuần liền kề xử lý nhanh qua `aho-corasick` / single-pass scan.
     - Thực thi các biểu thức chính quy tương thích tuyến tính bằng `regex-automata` / `regex` crate (đảm bảo thời gian $O(N)$, không bao giờ catastrophic backtracking).
     - Tự động đánh dấu fallback về Kotlin cho các rule chứa `@js:`, lookaround (`(?=...)`, `(?<=...)`), hoặc backreference trong pattern (`\1`).
8. [ ] **Loại bỏ cơ chế `runBlocking` + `appCtx.restart()` nguy hiểm trong `ContentProcessor` / `RegexExtensions.kt`:**
   - Kết nối batch `ReplaceRule` của `ContentProcessor.kt` sang `DrDucNativeBridge`; đối với các rule regex phức tạp phải fallback về Java `Pattern`, sử dụng `CharSequence` có kiểm tra deadline hủy an toàn (`InterruptibleCharSequence`) thay vì tạo `runBlocking` + `handler.postDelayed { appCtx.restart() }` giết cứng toàn bộ ứng dụng sau 3 giây (`RegexExtensions.kt:41-84`).
9. [ ] **Viết Bộ Test Đối Chiếu `DictZipAndReplaceRuleParityTest`:**
   - Kiểm chứng kết quả đọc `.dict.dz` ngẫu nhiên qua biên giới nhiều chunk và kiểm chứng 100+ tổ hợp `ReplaceRule` (literal, regex group `$1`, Unicode CJK/Tiếng Việt, rule chứa `@js:` và backreference) khớp 1:1 với hành vi chuẩn của Legado.

## 3. Danh Sách File Tạo Mới / Chỉnh Sửa
- `native/drduc-rust/crates/qt-engine/src/{lib.rs, post_polish.rs, mapped_utf16.rs}`
- `native/drduc-rust/crates/text-rules/{Cargo.toml, src/lib.rs, src/dictzip.rs, src/replace_engine.rs}`
- `native/drduc-rust/crates/ffi-android/src/{lib.rs, qt_jni.rs, text_rules_jni.rs}`
- `modules/native-core/build.gradle.kts`
- `modules/native-core/src/main/java/io/legado/app/nativecore/DrDucNativeBridge.kt`
- `app/src/main/java/io/legado/app/data/repository/QuickTranslationRepository.kt`
- `app/src/main/java/io/legado/app/help/dict/DictZipReader.kt`
- `app/src/main/java/io/legado/app/help/book/ContentProcessor.kt`
- `app/src/main/java/io/legado/app/utils/RegexExtensions.kt`
- `app/src/test/java/io/legado/app/data/repository/QuickTranslationRustParityTest.kt`
- `app/src/test/java/io/legado/app/help/book/DictZipAndReplaceRuleParityTest.kt`

## 4. Tiêu Chí Kiểm Thử (Test Criteria)
- [ ] `cargo test --workspace` xanh 100% (0 warnings).
- [ ] `./gradlew test --tests "*ParityTest*"` nạp thành công thư viện Rust trên Host JVM (`DrDucNativeBridge.isAvailable == true`) và pass 100%.
- [ ] Đo heap JVM xác nhận khi bật `rustQuickTranslator`, cây `QuickPack` Kotlin không còn bị cấp phát trên JVM Heap.

---
Next Phase: [Phase 04: Giải Phóng Cold-Start Main Thread, `PrefDelegate` Demux, Concurrency & Room v115](phase-04-cold-start-concurrency-prefdelegate-and-room-db.md)
