# Phase 01: Tối Ưu Đường Nóng Native Rust `text-rules`, `DictZip` LRU & Build Guard

- **Trạng thái:** ⬜ Pending
- **Phụ thuộc:** Không (nền tảng hiệu năng cho Reader & Dictionary)

## 1. Mục Tiêu (Objective)
Khắc phục triệt để 2 lỗi hiệu năng/dữ liệu nghiêm trọng trong dây nối Kotlin ↔ Rust crate `text-rules` (`ContentProcessor.kt` chạy kép toàn bộ Regex sau khi Rust khớp và biên dịch lại DFA mỗi chương; `DictdManager.kt` + `DictZipReader.kt` mở/đóng handle mỗi lần tra từ khiến LRU 4-chunk đạt 0% hit rate và sai lệch offset GZIP `FNAME` ở nhánh JVM fallback), đồng thời dọn file crash dump JIT `replay_pid25220.log` và bổ sung cơ chế bảo vệ đóng gói `libdrduc_native.so` cho bản build local.

## 2. Yêu Cầu Kỹ Thuật (Requirements)

### Functional
- [ ] `ContentProcessor` sử dụng trực tiếp kết quả văn bản từ Rust `text-rules` VÀ nhận danh sách chỉ số các `ReplaceRule` đã khớp để cập nhật `effectiveReplaceRules` mà không chạy lại vòng lặp Regex Kotlin.
- [ ] Hỗ trợ danh sách rule hỗn hợp: chia thành các phân đoạn liên tiếp tương thích Rust (Aho-Corasick / DFA) xen kẽ với các rule đặc thù Kotlin (`@js:`, backreferences `\1..\9`, lookaround) thay vì hủy toàn bộ batch khi gặp 1 rule phức tạp.
- [ ] Giữ cache handle pipeline đã biên dịch (`nativeCompileReplacePipeline` / `nativeFreeReplacePipeline`) theo chữ ký tập rule để không phải biên dịch lại DFA trên từng chương, đồng thời mở rộng cho `applyReplaceRulesToHtmlBlock` và `BookChapter.getDisplayTitle`.
- [ ] `DictdManager` quản lý pool `DictZipReader` sống theo đường dẫn chuẩn + `lastModified` (có đóng khi đổi tệp/xả bộ nhớ); `DictZipReader` không mở `RandomAccessFile` JVM khi `rustHandle > 0L` và nhánh fallback Kotlin bỏ qua đúng các trường tùy chọn GZIP `FNAME` (`0x08`), `FCOMMENT` (`0x10`), `FHCRC` (`0x02`).

### Non-Functional
- [ ] An toàn bộ nhớ JNI: mọi `external fun` mới đều nằm trong class có `@Keep`, kiểm tra con trỏ `handle != 0L` và đồng bộ hóa vòng đời đóng handle (`AtomicLong` / `RwLock`) tránh use-after-free khi đổi rule/từ điển đa luồng.
- [ ] Dọn sạch `replay_pid25220.log` khỏi thư mục gốc và thêm cảnh báo rõ ràng (hoặc task tự build khi có `cargo-ndk`) trong `modules/native-core/build.gradle.kts`.

## 3. Các Bước Triển Khai (Implementation Steps)
1. [ ] Xóa `replay_pid25220.log` tại thư mục gốc workspace.
2. [ ] Nâng cấp `native/drduc-rust/crates/text-rules/src/replace_engine.rs` và `crates/ffi-android/src/text_rules_jni.rs`:
   - Bổ sung API biên dịch & lưu handle pipeline (`compile_pipeline` -> handle `i64`, `apply_compiled_pipeline`, `free_pipeline`).
   - Trả về gói nhị phân `[u32 matched_count][u32 matched_rule_idx...][utf8_output_bytes]` để phía Kotlin lấy cả chuỗi kết quả lẫn danh sách rule đã kích hoạt trong 1 lần gọi JNI duy nhất.
3. [ ] Khai báo JNI mới có `@Keep` trong `modules/native-core/src/main/java/io/legado/app/nativecore/DrDucNativeBridge.kt` kèm lớp kết quả `NativeReplaceBatchResult(val text: String, val matchedIndices: IntArray)`.
4. [ ] Tái cấu trúc `app/src/main/java/io/legado/app/help/book/ContentProcessor.kt` (và `BookChapter.kt`):
   - Chia danh sách `ReplaceRule` thành chuỗi `ReplaceExecutionStep` (`RustCompiledSpan` cho các rule thuần literal/DFA liên tiếp và `KotlinSingleRule` cho rule `@js:` / backreference).
   - Cache handle đã biên dịch theo hash tập rule; gán trực tiếp `mContent = stepResult.text` và ghi nhận `effectiveReplaceRules` từ `matchedIndices`.
   - Áp dụng cùng bộ thực thi cho `applyReplaceRulesToHtmlBlock` (văn bản giữa các thẻ EPUB) và `BookChapter.getDisplayTitle`.
5. [ ] Sửa `app/src/main/java/io/legado/app/help/dict/DictZipReader.kt`:
   - Chỉ khởi tạo `RandomAccessFile` và bảng chunk JVM khi `rustHandle == 0L`.
   - Bổ sung logic nhảy qua `FNAME` (đọc tới byte `0`), `FCOMMENT` (đọc tới byte `0`) và `FHCRC` (2 bytes) theo đúng chuẩn RFC 1952 giống `dictzip.rs:98-106`.
6. [ ] Cập nhật `app/src/main/java/io/legado/app/help/dict/DictdManager.kt`:
   - Thêm cache LRU giới hạn (ví dụ tối đa 4 từ điển mở đồng thời, tự làm mới nếu `file.lastModified()` hoặc `file.length()` đổi) thay cho `DictZipReader(file).use { ... }` mỗi lần tra cứu.
7. [ ] Cập nhật `modules/native-core/build.gradle.kts`: kiểm tra sự tồn tại của `src/main/jniLibs/arm64-v8a/libdrduc_native.so` trong `preBuild` — tự gọi `cargo ndk` nếu công cụ có sẵn trên máy hoặc in cảnh báo rõ ràng để tránh âm thầm đóng gói thiếu `.so` khi build local.
8. [ ] Viết/mở rộng unit tests kiểm định parity & hiệu năng.

## 4. Danh Sách Tệp Tạo Mới / Chỉnh Sửa (Files to Create/Modify)
- `native/drduc-rust/crates/text-rules/src/replace_engine.rs` — Lưu handle pipeline & xuất danh sách `matched_indices`
- `native/drduc-rust/crates/ffi-android/src/text_rules_jni.rs` — JNI entrypoints cho compiled replace pipeline
- `modules/native-core/src/main/java/io/legado/app/nativecore/DrDucNativeBridge.kt` — Cầu nối JNI `@Keep`
- `modules/native-core/build.gradle.kts` — Guard kiểm tra / hỗ trợ build `libdrduc_native.so`
- `app/src/main/java/io/legado/app/help/book/ContentProcessor.kt` — Thực thi segmented Rust spans + cache handle, chấm dứt lỗi chạy kép
- `app/src/main/java/io/legado/app/data/entities/BookChapter.kt` — Nối pipeline thay thế tiêu đề chương
- `app/src/main/java/io/legado/app/help/dict/DictZipReader.kt` — Tách lazy JVM fallback & sửa offset GZIP `FNAME`/`FCOMMENT`/`FHCRC`
- `app/src/main/java/io/legado/app/help/dict/DictdManager.kt` — Pool cache LRU cho `DictZipReader`
- `app/src/test/java/io/legado/app/help/dict/DictZipAndReplaceRuleParityTest.kt` — Test GZIP `FNAME` header, mixed `@js:` + Rust spans, `effectiveReplaceRules` tracking & reader reuse

## 5. Tiêu Chí Kiểm Thử (Test Criteria)
- [ ] Tạo tệp `.dict.dz` giả lập chuẩn RFC 1952 có đủ cờ `FEXTRA (RA)` + `FNAME` + `FCOMMENT` + `FHCRC`: nhánh JVM fallback giải nén chính xác 100% chuỗi UTF-8 ở nhiều chunk khác nhau.
- [ ] Danh sách rule gồm `[Rust Literal, Rust Regex, Kotlin @js:, Rust Literal]`: kết quả đầu ra và danh sách `effectiveReplaceRules` khớp 100% với bản chuẩn, các rule Rust không bị chạy lại bằng `java.util.regex.Pattern`.
- [ ] `CleanArchitectureBoundaryTest` xác nhận mọi `external fun` mới vẫn giữ đủ `@Keep`, và Rust test trên Linux CI pass 100%.

---
Next Phase: [phase-02-local-ai-mnn-llm-import-and-jni-runtime.md](phase-02-local-ai-mnn-llm-import-and-jni-runtime.md)
