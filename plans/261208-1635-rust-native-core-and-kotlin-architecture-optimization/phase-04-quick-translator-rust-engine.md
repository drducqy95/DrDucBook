# Phase 04: Engine QuickTranslator Zero-Heap, T2S & Hậu Xử Lý DFA

- **Trạng thái:** ⏸️ Kotlin Bridge, `cargo check -p qt-engine` & 19 JVM Parity Tests PASS — Chờ kiểm chứng `cargo test` & 3-ABI `cargo-ndk` trên CI Linux
- **Phụ thuộc:** [Phase 01](phase-01-unified-rust-foundation-ci-16kb.md)
- **Mức độ rủi ro:** Cao (Logic ngữ pháp tiếng Việt, `LuatNhan`, ưu tiên từ điển Project và ánh xạ song ngữ phức tạp — kiểm soát chặt bằng FeatureFlag + Bộ Golden Differential Parity Test 1:1)

## 1. Mục Tiêu (Objective)
Triệt tiêu hoàn toàn nút thắt cổ chai CPU & GC Thrashing lớn nhất toàn ứng dụng (`QuickTranslationRepository.kt` — 5.372 dòng, `ERR_0040`) bằng crate `qt-engine` trong `libdrduc_native.so`:
1. **Truy cập Zero-Copy trực tiếp định dạng nhị phân `QTDCT001` (`.qtdict`):** Hỗ trợ cả file tải ngoài (`memmap2` qua file path) lẫn gói tích hợp không nén trong `assets/` (`AssetFileDescriptor` → `DirectByteBuffer` qua `GetDirectBufferAddress`). Đọc trực tiếp khóa `u16` Little-Endian (băm FNV-1a 32-bit `basis = -2128831035`, `prime = 16777619`) và slice thẳng chuỗi đích UTF-8 (`&[u8]`) từ vùng nhớ ánh xạ mà **không tốn bất kỳ khóa `synchronized(targetCache)` hay cấp phát `ByteArray`/`String` trung gian nào**.
2. **Double-Array Aho-Corasick / Trie cho Từ Điển Project & External Pack:** Thay thế `FastTermMapLookup` (vốn cắt `substring` và tạo `List<TermMatch>` tại mọi vị trí ký tự) bằng bộ máy trạng thái phẳng trong bộ nhớ native, quản lý qua opaque handle `jlong` có cache theo phiên bản từ điển truyện.
3. **Chuẩn hóa nguồn + T2S + `LuatNhan` + Hậu xử lý DFA:** Thực hiện chuẩn hóa NFC, sửa mojibake dấu chấm giữa `·`, chuyển Phồn → Giản (`t2s`), khớp mẫu slot `LuatNhan` (`{0}`, ràng buộc từ loại `TermPos`), tra âm Hán-Việt fallback và làm mượt ngữ pháp tiếng Việt (`VietnameseTranslationPostProcessor` + `QuickTranslationGrammarPolish`) bằng `regex-automata` tuyến tính $O(N)$.
4. **Ánh xạ song ngữ `translateMapped` không cấp phát Object qua JNI:** Trả về văn bản đích kèm mảng phẳng `IntArray` với bước nhảy 6 phần tử trên hệ tọa độ **UTF-16 code units (`Char`)** của Kotlin.

## 2. Yêu Cầu Kỹ Thuật (Requirements)

### Functional & Immunity Matrix (`ERR_0036`, `ERR_0040`, `ERR_0052`, `ERR_0055`, `ERR_0057`)
- [ ] **Thứ tự ưu tiên từ điển 100% tương thích (`ERR_0055`):**
  1. Từ điển Project / NER của truyện có kiểu tường minh (`NAME`, `PRONOUN`) là tối cao.
  2. Quy tắc sửa lỗi mục `VIETPHRASE` chung của Project khi Bundled Catalog có `CATALOG_NAME` đã duyệt cho cùng từ gốc.
  3. Longest-match trong cùng một tầng ưu tiên; ký tự Hán chưa có nghĩa rơi về âm Hán-Việt (`customPhonetics` → bảng Hán-Việt chuẩn).
- [ ] **Bảo toàn Markup & Tiêu đề chương (`ProtectedText` & `ChineseChapterHeadingParser`):**
  - Giữ nguyên thẻ HTML/EPUB (`<usehtml>`, `<img>`, placeholder) và định dạng tiêu đề chương (`Chương xxx: ...`).
- [ ] **Chuẩn hóa `cleanQuickDictionaryTarget` & `LuatNhan` (`ERR_0036`, `ERR_0052`):**
  - Xử lý chính xác nghĩa đầu tiên trước dấu `/` hoặc `|`, bỏ mục đánh dấu `QUICK_DICTIONARY_IGNORE_TARGET`, khớp đúng `LeadingSlotTemplateIndex` / `SourceTemplate` và đánh viết hoa đầu câu thông minh (`StatefulSentenceCapitalizer`).
- [ ] **Hệ tọa độ UTF-16 `Char` chính xác tuyệt đối cho `translateMapped` (`ERR_0057`):**
  - Mọi chỉ số trong `DisplaySourceSegment` trên Kotlin dùng đơn vị UTF-16 `Char` (`String.length`, surrogate pairs tính là `2`). Rust bắt buộc quy đổi byte offset UTF-8 sang UTF-16 `Char` offset (`ch.len_utf16()`) trước khi ghi vào mảng phẳng 6-int stride:
    `[sourceStart, sourceEnd, displayStart, displayEnd, Float.floatToRawIntBits(confidence), exactFlag] × N`.

### Non-Functional
- [ ] **Zero JVM Heap Thrashing (`ERR_0040`):** Số lượng object tạm (`TermMatch`, `TranslationCandidate`, `Substring`) sinh ra trên JVM Heap trong suốt quá trình dịch 1 chương giảm về `0` (chỉ cấp phát mảng UTF-8 đầu vào/đầu ra và 1 `IntArray` kết quả khi gọi `translateMapped`).
- [ ] **An toàn luồng (Thread-Safety):** Handle `QtPackHandle` dùng chung bất biến (`Arc<QtPack>`) cho phép nhiều coroutine dịch song song các chương khác nhau mà không block lẫn nhau (`0` mutex contention trên đường nóng).
- [ ] **Công tắc chuyển đổi tức thì:** Điều khiển qua `FeatureFlags.rustQuickTranslator` (kết hợp `DrDucNativeBridge.isAvailable`); nếu tắt hoặc gặp lỗi nạp pack, tự động rơi về engine Kotlin đã tách sạch mà không gián đoạn người đọc.

## 3. Thiết Kế Giao Tiếp Coarse-Grained JNI
```kotlin
// Trong DrDucNativeBridge (@Keep)
external fun qtOpenPackFromDirectBuffer(buffer: ByteBuffer, phoneticsUtf8: ByteArray): Long
external fun qtOpenPackFromFile(filePath: String, phoneticsUtf8: ByteArray): Long
external fun qtClosePack(packHandle: Long)

external fun qtCompileProjectOverlay(
    packHandle: Long,
    projectTermsTsvUtf8: ByteArray,
    customPhoneticsTsvUtf8: ByteArray,
): Long
external fun qtFreeProjectOverlay(overlayHandle: Long)

external fun qtTranslateChapter(
    packHandle: Long,
    overlayHandle: Long,
    rawTextUtf8: ByteArray,
    flags: Int,
): ByteArray

external fun qtTranslateChapterMapped(
    packHandle: Long,
    overlayHandle: Long,
    rawTextUtf8: ByteArray,
    flags: Int,
): QtNativeMappedResult // hoặc cặp (translatedUtf8: ByteArray, flatSegments: IntArray) qua thread-local / output holder
```

## 4. Các Bước Triển Khai (Implementation Steps)
1. [x] Cài đặt `qtdict_mmap.rs` đọc định dạng `QTDCT001` (header 32 byte, bảng bucket `u32`, entry header 12 byte, khóa UTF-16LE + FNV-1a, đích UTF-8 zero-copy + `clean_target`).
2. [x] Cài đặt `t2s.rs` & `normalize.rs` (NFC + sửa mojibake `·` giữa 2 chữ Hán + bảng chuyển Phồn → Giản `t2s_table.txt` trích từ `quick-transfer-core` kèm `EXCLUDE_KEYS` của `ChineseUtils.kt`).
3. [x] Cài đặt `overlay_trie.rs` (Flat UTF-16 Prefix Trie + O(1) bitmask cho `projectTerms` + `externalEntries` + reviewed name `ERR_0055`, kèm registry handle an toàn luồng và LRU 8 slot ở Kotlin).
4. [x] Cài đặt `qt2025_runtime.rs`, `luat_nhan.rs`, `lexical_dp.rs` và `post_polish.rs` (`RegexSet` DFA tuyến tính $O(N)$ + boundary-checked rules thay cho chuỗi regex quay lui).
5. [x] Cài đặt bộ quy đổi offset UTF-8 ↔ UTF-16 (`Utf16Text`) và đóng gói mảng `IntArray` 6-stride cho `translateMapped`.
6. [x] Mở 9 hàm JNI trong `crates/ffi-android/src/qt_jni.rs` + `DrDucNativeBridge.kt` và tích hợp vào `QuickTranslationRepository.kt` dưới cờ `FeatureFlags.isRustQuickTranslatorActive()`.
7. [x] Xây dựng `QuickTranslationRustParityTest.kt` chạy đối chiếu Golden Corpus (`ERR_0036`, `ERR_0052`, `ERR_0055`, `ERR_0057`), `cargo check --tests` (0 warnings) & vượt qua 19/19 JVM tests cùng `QuickTranslationGrammarParityTest`, `QuickTranslationLatinSpacingTest`, `DrDucNativeBridgeTest`.

## 5. Danh Sách File Tạo Mới / Chỉnh Sửa
- `native/drduc-rust/crates/qt-engine/Cargo.toml`
- `native/drduc-rust/crates/qt-engine/src/{lib.rs, qtdict_mmap.rs, t2s.rs, normalize.rs, overlay_trie.rs, luat_nhan.rs, lexical_dp.rs, post_polish.rs, mapped_utf16.rs}`
- `native/drduc-rust/crates/ffi-android/src/qt_jni.rs`
- `modules/native-core/src/main/java/io/legado/app/nativecore/DrDucNativeBridge.kt`
- `app/src/main/java/io/legado/app/constant/FeatureFlags.kt`
- `app/src/main/java/io/legado/app/data/repository/QuickTranslationRepository.kt`
- `app/src/test/java/io/legado/app/data/repository/QuickTranslationRustParityTest.kt` (tạo mới)

## 6. Tiêu Chí Kiểm Thử (Test Criteria)
- [ ] `cargo test -p qt-engine` pass 100% (bao gồm test parser `QTDCT001`, FNV-1a UTF-16LE hash, `LuatNhan`, UTF-16 surrogate offset mapping).
- [ ] `QuickTranslationRustParityTest` đạt **100% tương đương ngữ nghĩa & bảo toàn offset `DisplaySourceSegment`** trên toàn bộ test cases hồi quy (`ERR_0036`, `ERR_0052`, `ERR_0055`, `ERR_0057`), không có bất kỳ lỗi `IndexOutOfBoundsException` nào khi highlight câu/từ song ngữ.
- [ ] Đo benchmark trên chương 5.000 chữ Hán: thời gian dịch giảm tối thiểu **5×**, cấp phát JVM Heap giảm **> 80%**.

---
Next Phase: [Phase 05: Giải Nén DictZip Zero-Alloc & Lọc Replace Rules Đa Mẫu](phase-05-dictzip-and-replace-rules-dfa.md)
