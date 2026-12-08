# Phase 05: Giải Nén DictZip Zero-Alloc & Lọc Replace Rules Đa Mẫu (Hybrid DFA)

- **Trạng thái:** ⬜ Pending
- **Phụ thuộc:** [Phase 01](phase-01-unified-rust-foundation-ci-16kb.md)
- **Mức độ rủi ro:** Trung bình (Cần bảo toàn tuyệt đối thứ tự áp dụng tuần tự của `ReplaceRule`, danh sách `effectiveReplaceRules` và các rule chứa `@js:` / PCRE backreference)

## 1. Mục Tiêu (Objective)
Tăng tốc và loại bỏ rác bộ nhớ cho 2 luồng xử lý văn bản chạy liên tục khi đọc sách và tra từ điển offline qua crate `text-rules`:
1. **`DictZipReader` (`RFC 1952 FEXTRA 'RA'`):** Hiện tại mỗi lần tra 1 mục từ trong `offline_dict.db` (992.962 mục từ, `ERR_0119`), `DictZipReader.kt` phải `new Inflater(true)` + cấp phát `ByteArray(chlen * 2)` (~118 KB) + `compressedBuf` trên JVM Heap. Chuyển sang Rust với `miniz_oxide`, bảng chunk header nạp 1 lần vào handle native và **LRU Cache 4 chunks đã giải nén + vùng đệm tái sử dụng** ngoài JVM Heap.
2. **`ContentProcessor` Batch Replace Rules (Triệt tiêu chi phí `runBlocking` + ReDoS):**
   - Hiện tại trong `RegexExtensions.kt`, **mỗi một `ReplaceRule` có `isRegex = true`** đều gọi `runBlocking` + `Coroutine.async(IO)` + `MainHandler.postDelayed(timeout)` (thậm chí gọi `appCtx.restart()` nếu regex treo quá 3 giây!). Khi người dùng bật 50–200 rule lọc rác/watermark, hàng trăm lần chuyển ngữ cảnh coroutine và cấp phát `StringBuffer` gây trễ mở chương rõ rệt.
   - Chuyển sang cơ chế **Hybrid Compiled Rule Plan** trong Rust: gom các dải rule tương thích tuyến tính thành 1 lần gọi JNI duy nhất, giữ nguyên 100% thứ tự tuần tự, danh sách `effectiveReplaceRules` và tự động nhường các rule đặc thù (`@js:`, lookaround, backreference) về Kotlin.

## 2. Yêu Cầu Kỹ Thuật (Requirements)

### Functional
- [ ] **Native `DictZipReader`:**
  - Parse chuẩn Gzip header (`0x1f 0x8b`, method `8`, `FEXTRA` flag `0x04`) và subfield `'R' 'A'` (`chlen`, `chcnt`, mảng `chunkSizes` 16-bit LE và `chunkOffsets` 64-bit).
  - Hỗ trợ đọc slice vắt qua ranh giới nhiều chunk liên tiếp (`offset`, `length`), trả về đúng `ByteArray(actualRead)` như `DictZipReader.kt` hiện tại.
  - Giữ LRU cache nhỏ (4 chunks × ~58 KB ≈ ~232 KB native RAM cho mỗi file `.dict.dz` đang mở) để khi tra nhiều từ gần nhau theo thứ tự B-Tree không phải giải nén lặp lại cùng một chunk.
- [ ] **Hybrid Replace Rules Execution Plan (Bảo toàn 100% ngữ nghĩa `ContentProcessor.kt`):**
  - Phân loại danh sách `List<ReplaceRule>` đang bật thành chuỗi các phân đoạn thực thi theo **đúng thứ tự người dùng sắp xếp**:
    1. **`RustRuleSegment` (Đa số > 95% rules thực tế):** Gồm các rule literal (`isRegex == false`) và các rule regex tương thích otomát hữu hạn (`isRegex == true`, **không** bắt đầu bằng `@js:`, **không** chứa backreference `\1..\9`/`\k<` trong pattern, và **không** chứa lookaround `(?=`, `(?!`, `(?<=`, `(?<!`).
    2. **`KotlinFallbackRule`:** Các rule có `replacement.startsWith("@js:")` (cần Rhino `ScriptBindings` với `result`, `chapter`, `book`) hoặc dùng cú pháp PCRE lookaround/backreference nâng cao → chạy qua nhánh `CharSequence.replace(...)` hiện hữu.
  - **Bảo toàn ngữ nghĩa tuần tự (Cascading Rules) + Tốc độ Aho-Corasick Pre-Filter:**
    - Bên trong một `RustRuleSegment`, gom các nhóm rule literal liên tiếp vào một otomát `aho-corasick` làm bộ lọc nhanh (`is_match`): nếu cả khối 50 rule literal không xuất hiện trong văn bản chương, bỏ qua trong 1 lần quét $O(N)$ duy nhất; nếu có hit, áp dụng tuần tự trên cặp buffer ping-pong tái sử dụng (`buf_a` ↔ `buf_b`) để đảm bảo rule sau thấy kết quả của rule trước y hệt Kotlin.
  - **Chuyển đổi cú pháp `replacement` chuẩn Java `Matcher.appendReplacement`:**
    - Chuyển đổi chính xác `$1`, `$10`, `${name}`, `\$` (literal `$`), `\\` (literal `\`) sang định dạng mở rộng của Rust `regex` để kết quả thế nhóm ngoặc khớp 100% với Java `Matcher.appendReplacement`.
  - **Báo cáo chính xác `effectiveReplaceRules`:**
    - Hàm JNI trả về cả mảng byte văn bản đã xử lý lẫn danh sách chỉ số (`matchedRuleIndices: IntArray`) của các rule thực sự làm thay đổi nội dung (`before != after`), để `ContentProcessor` điền vào `effectiveReplaceRules` phục vụ menu kiểm tra rule trong trình đọc.

### Non-Functional
- [ ] **Miễn nhiễm ReDoS 100%:** Toàn bộ regex chạy trong `RustRuleSegment` dùng động cơ DFA/PikeVM của crate `regex` với giới hạn `dfa_size_limit` / `size_limit` an toàn — cam kết độ phức tạp thời gian tuyến tính $O(N)$, không bao giờ treo luồng đọc hay kích hoạt `appCtx.restart()`.
- [ ] Cache kế hoạch biên dịch (`CompiledRuleBatch` handle) theo mã băm phiên bản của `titleReplaceRules` / `contentReplaceRules`; tự động hủy handle cũ khi gọi `ContentProcessor.upReplaceRules()`.

## 3. Các Bước Triển Khai (Implementation Steps)
1. [ ] Cài đặt `dictzip.rs` trong `native/drduc-rust/crates/text-rules` với `miniz_oxide::inflate` và 4-chunk LRU cache an toàn luồng.
2. [ ] Cài đặt `replace_plan.rs` trong `crates/text-rules`: bộ kiểm tra cú pháp regex DFA-safe, bộ dịch chuỗi thay thế Java `appendReplacement`, bộ lọc nhanh `aho-corasick` và vòng lặp thực thi ping-pong trả kèm `matched_indices`.
3. [ ] Khai báo JNI bridge trong `crates/ffi-android` và `DrDucNativeBridge.kt`:
   - `dictZipOpen(path: String): Long`, `dictZipRead(handle: Long, offset: Long, length: Int): ByteArray`, `dictZipClose(handle: Long)`
   - `replaceBatchCompile(patternsJsonOrBinary: ByteArray): Long`, `replaceBatchApply(planHandle: Long, textUtf8: ByteArray, outMatchedIndices: IntArray): ByteArray`, `replaceBatchFree(planHandle: Long)`
4. [ ] Tích hợp vào `DictZipReader.kt` và tạo `ReplaceRuleBatchExecutor.kt` gọi từ `ContentProcessor.kt` (cho cả nội dung chương thuần, tiêu đề và khối văn bản trong `useHtmlMap`), giữ fallback Kotlin tự động.
5. [ ] Viết bộ unit test đối chiếu `DictZipReaderParityTest` và `ReplaceRuleHybridParityTest`.

## 4. Danh Sách File Tạo Mới / Chỉnh Sửa
- `native/drduc-rust/crates/text-rules/Cargo.toml`
- `native/drduc-rust/crates/text-rules/src/{lib.rs, dictzip.rs, replace_plan.rs, java_replacement.rs}`
- `native/drduc-rust/crates/ffi-android/src/text_rules_jni.rs`
- `modules/native-core/src/main/java/io/legado/app/nativecore/DrDucNativeBridge.kt`
- `app/src/main/java/io/legado/app/help/dict/DictZipReader.kt`
- `app/src/main/java/io/legado/app/help/book/ReplaceRuleBatchExecutor.kt` (tạo mới)
- `app/src/main/java/io/legado/app/help/book/ContentProcessor.kt`
- `app/src/test/java/io/legado/app/help/dict/DictZipReaderParityTest.kt` (tạo mới)
- `app/src/test/java/io/legado/app/help/book/ReplaceRuleHybridParityTest.kt` (tạo mới)

## 5. Tiêu Chí Kiểm Thử (Test Criteria)
- [ ] `OrientalCoverAndDictTest` và `DictZipReaderParityTest` (bao gồm đọc mục từ đầu file, cuối file, mục từ dài vắt qua 2–3 chunks 58 KB) khớp byte-for-byte 100%.
- [ ] `ContentProcessorEpubTest` và `ReplaceRuleHybridParityTest` kiểm chứng đầy đủ: (a) chuỗi 100 literal + regex rules có phụ thuộc dây chuyền, (b) xen kẽ rule `@js:` và rule lookaround `(?<=...)`, (c) chuỗi thay thế `$1`, `\$`, `\\`, và (d) danh sách `effectiveReplaceRules` khớp 100% với bản chạy tuần tự Kotlin.

---
Next Phase: [Phase 06: Tái Cấu Trúc God Classes Kotlin & Benchmark Toàn Diện](phase-06-kotlin-god-class-modularization-and-benchmarks.md)
