# Plan: Chuyển Hóa Rust Native Core (`libdrduc_native.so`) & Tái Cấu Trúc Tối Ưu Toàn Diện DrDucBook

- **Mã kế hoạch:** `261208-1635-rust-native-core-and-kotlin-architecture-optimization`
- **Milestone:** `P204`
- **Thời gian tạo:** `2026-12-08T16:35:00+07:00`
- **Trạng thái:** 🟡 `PLANNING_COMPLETE_AWAITING_APPROVAL` (Chờ duyệt trước khi `/code`)
- **Kiến trúc:** Antigravity Trinity Protocol v1.0 (Clean Architecture + Coarse-Grained Rust JNI + Zero-Heap Memory Mapping)

---

## 1. Kết Quả Kiểm Tra & Rà Soát Kiến Trúc (Audit & Gap Analysis)

Qua rà soát sâu toàn bộ mã nguồn Android (`:app`, `:modules:vieneu-tts`, `native/`), lịch sử lỗi miễn dịch (`all_global_errors.jsonl`) và pipeline GitHub Actions CI, bản kế hoạch này đã bổ sung và khóa chặt **6 lỗ hổng kỹ thuật quan trọng** mà một bản chuyển đổi Rust thông thường dễ bỏ sót:

1. **Chuẩn 16 KB Memory Page Size bắt buộc cho `targetSdk = 37` (Android 15/16/17):**
   - `app/build.gradle.kts` đang đặt `compileSdk = 37`, `targetSdk = 37`. Nếu file `.so` biên dịch từ Rust chỉ căn lề ELF 4 KB mặc định, ứng dụng sẽ lỗi `dlopen failed: empty/missing DT_HASH` hoặc từ chối nạp thư viện trên thiết bị Android đời mới dùng trang nhớ 16 KB.
   - **Khóa thiết kế:** Cấu hình `.cargo/config.toml` ép buộc `-C link-arg=-Wl,-z,max-page-size=16384` cho tất cả target Android và kiểm chứng tự động bằng `llvm-readelf -l` (`Align 0x4000`).
2. **Đồng bộ đủ 3 ABI (`arm64-v8a`, `armeabi-v7a`, `x86_64`) + Host JVM Library cho Unit Tests:**
   - Hiện tại `:modules:vieneu-tts` mới chỉ build `arm64-v8a` và `x86_64`, trong khi `app/build.gradle.kts` (`splits.abi`) phát hành thêm APK `armeabi-v7a` và `universal`.
   - **Khóa thiết kế:** Biên dịch đủ 3 target Android (`aarch64-linux-android`, `armv7-linux-androideabi`, `x86_64-linux-android`), kèm cơ chế fallback Kotlin an toàn khi chạy trên môi trường JVM thuần chưa nạp native lib (hoặc build host `.dll`/`.so` cho `./gradlew test`).
3. **Gom chung vào 1 thư viện Rust duy nhất (`libdrduc_native.so`) & Dọn trùng lặp `.so`:**
   - Nếu tách nhiều crate `cdylib` riêng lẻ, mỗi file `.so` sẽ nhúng trùng lặp Rust `std` + unwinding (~500–800 KB/file × 3 ABI).
   - Ngoài ra, phát hiện `app/src/main/jniLibs/arm64-v8a/libaudiocpp.so` (3,64 MB) đang nằm trùng với `libaudiocpp.so` do CMake trong `:modules:vieneu-tts` sinh ra.
   - **Khóa thiết kế:** Tổ chức Cargo Workspace tại `native/drduc-rust/` nhưng xuất **1 `cdylib` hợp nhất `libdrduc_native.so`** (`lto = "thin"`, `codegen-units = 1`, `panic = "abort"`, `strip = "symbols"`) bọc qua module Gradle `:modules:native-core`, đồng thời dọn file `.so` trùng lặp.
4. **Thiết kế Coarse-Grained JNI (Chống Chatty-JNI & Zero-Copy):**
   - Tuyệt đối không gọi JNI theo từng từ hoặc từng câu ngắn (chi phí chuyển đổi UTF-16 `jstring` ↔ Modified UTF-8 sẽ triệt tiêu tốc độ của Rust).
   - Truyền cả chương văn bản (UTF-8 `ByteArray` hoặc Direct `ByteBuffer` cho cả `AssetFileDescriptor` không nén trong APK lẫn file ngoài), truyền trực tiếp đường dẫn file cho các tác vụ I/O lớn (`mmap` `.qtdict`, `.dict.dz`, `.mp4`), và đóng gói kết quả `DisplaySourceSegment` của `translateMapped` thành mảng phẳng `IntArray` 6-stride trên hệ tọa độ **UTF-16 `Char`** (`[srcStart, srcEnd, dispStart, dispEnd, confidenceBits, exactFlag] × N`) thay vì cấp phát hàng nghìn object Kotlin từ C-ABI.
5. **Hệ Miễn Dịch Lỗi Lịch Sử (`all_global_errors.jsonl` Immunity Matrix):**
   - `ERR_0006` (*R8 ProGuard Obfuscation SIGABRT trên JNI*): Mọi class JNI bridge phải gắn `@Keep` và khai báo cứng `-keep class io.legado.app.nativecore.** { *; }` trong `app/proguard-rules.pro`, kiểm chứng bằng build `assembleAppRelease`.
   - `ERR_0040` (*QuickTranslation GC Thrashing*): Đưa toàn bộ bảng tra `.qtdict`, `t2s` và bộ đệm match ra ngoài JVM heap (`0 KB` rác ngắn hạn mỗi chương).
   - `ERR_0036`, `ERR_0052`, `ERR_0055`, `ERR_0057` (*Sai lệch ngữ pháp LuatNhan, đại từ, NFC Unicode, ưu tiên từ điển Project*): Bắt buộc có **Bộ Test Đối Chiếu Tương Đương 1:1 (Differential Parity Harness)** giữa Rust và Kotlin trước khi bật mặc định.
   - `ERR_0076` (*DeepSeek PoW 40301*): Khóa test vector thực tế của `DeepSeekHashV1` (Keccak-f[1600]).
   - `ERR_0091`, `ERR_0092`, `ERR_0095` (*Nuốt chữ TTS, trọng âm phụ `ˌ` → `ˈ`, dấu chấm lửng hội thoại, lọc va chạm từ tiếng Việt*): Giữ nguyên 100% quy chuẩn chuẩn hóa âm vị khi hợp nhất vào Rust.
   - `ERR_0098` (*CENC ClearKey subsample & khôi phục 4CC `encv`/`enca` → `frma`*): Bảo toàn chính xác xử lý `senc` flags `0x02` và ghi đè atom `stsd`.
6. **Phân định ranh giới rõ ràng (Không chuyển Rust tràn lan):**
   - **KHÔNG chuyển sang Rust:** `TextChapterLayout.kt` (phụ thuộc Android `StaticLayout`/`TextPaint`), `AnalyzeByRegex.kt` (cần tương thích 100% cú pháp Java `Pattern` backreference/lookaround của nguồn sách Legado), `HachimiOnnxTranslator.kt` & `DrDucNerOnnxEngine.kt` (đã chạy native C++ ONNX Runtime), và các ViewModel/UseCase điều phối UI (`ReadBookViewModel.kt`, `TranslateChapterUseCase.kt`, `AiToolRepository.kt`). Các file này sẽ được refactor tách module sạch bằng Kotlin ở Phase 06.

---

## 2. Sơ Đồ Kiến Trúc Tổng Thể

```mermaid
flowchart TD
    subgraph KotlinLayer["Tầng Ứng Dụng Android (Kotlin / Clean Architecture)"]
        QT["QuickTranslationRepository\n(Facade mỏng + Fallback)"]
        CP["ContentProcessor\n(Replace Rules Dispatcher)"]
        DICT["DictdManager & DictZipReader"]
        TTS["VieNeuPhonemizer / ZeroTts / AudioFeatureExtractor"]
        MEDIA["CencMp4Decryptor & DeepSeekPowSolver"]
        NER["DrDucNerOnnxEngine (ORT)"]
    end

    subgraph Bridge["Module :modules:native-core (@Keep JNI Bridge + FeatureFlag Fallback)"]
        JNI["DrDucNativeBridge\nCoarse-Grained UTF-8 / DirectByteBuffer / Flat IntArray"]
    end

    subgraph RustCore["Cargo Workspace: native/drduc-rust → libdrduc_native.so (16KB Aligned)"]
        R_QT["crate: qt-engine\nmemmap2 .qtdict + Double-Array Trie + t2s + LuatNhan + DFA Polish"]
        R_TEXT["crate: text-rules\naho-corasick multi-literal + regex-automata DFA + miniz_oxide DictZip"]
        R_DSP["crate: audio-nlp\nrealfft SIMD Mel-80 + PCM norm + BPE/WordPiece Tokenizers"]
        R_CRYPTO["crate: media-crypto\nMP4 CENC mmap AES-128-CTR (ARMv8) + Rayon Keccak-f1600 PoW"]
    end

    QT --> JNI
    CP --> JNI
    DICT --> JNI
    TTS --> JNI
    MEDIA --> JNI
    NER --> JNI

    JNI --> R_QT
    JNI --> R_TEXT
    JNI --> R_DSP
    JNI --> R_CRYPTO
```

---

## 3. Lộ Trình 6 Phases Thực Thi

| Phase | Tên Giai Đoạn | Phạm Vi Cốt Lõi | Rủi Ro | Trạng Thái | Tiến Độ |
|---|---|---|---|---|---|
| **01** | [Hạ Tầng Rust Native Core, 3-ABI, 16KB Page & CI](phase-01-unified-rust-foundation-ci-16kb.md) | Khởi tạo `native/drduc-rust` + `:modules:native-core`, R8 `@Keep`, 16KB ELF align, dọn trùng `libaudiocpp.so`, tích hợp `cargo-ndk` 3 ABI lên local & GitHub Actions | Thấp | ✅ Done | 100% |
| **02** | [Crypto, CENC MP4 Mmap Decryptor & DeepSeek PoW](phase-02-crypto-media-pow-native.md) | Chuyển `CencMp4Decryptor` (AES-128-CTR mmap 1-call JNI) và `DeepSeekPowSolver` (Keccak-f[1600] đa luồng) sang Rust kèm fallback | Thấp | ✅ Done | 100% |
| **03** | [Audio DSP, PCM Encoder & NLP/TTS Tokenizers](phase-03-audio-dsp-tts-tokenizers.md) | Chuyển `AudioFeatureExtractor` (80-Mel `realfft`), chuẩn hóa PCM `AudiobookEncoder`, `ZeroTtsBpeTokenizer` ($O(N \log N)$), `BertWordPieceTokenizer` và thống nhất fallback `VieNeuPhonemizer` | Trung bình | ✅ Done | 100% |
| **04** | [Engine QuickTranslator Zero-Heap, T2S & Hậu Xử Lý DFA](phase-04-quick-translator-rust-engine.md) | Chuyển core tra từ `.qtdict` (`memmap2` + Flat UTF-16 Trie), `t2s`, `LuatNhan`, `QuickTranslationGrammarPolish` DFA và `translateMapped` phẳng `IntArray` sang Rust; `cargo check` + 19/19 JVM Parity Tests PASS | Cao (Kiểm soát bằng FeatureFlag + Parity Suite) | 🔄 In Progress (Awaiting CI `cargo test`) | 90% |
| **05** | [Giải Nén DictZip Zero-Alloc & Lọc Replace Rules Đa Mẫu](phase-05-dictzip-and-replace-rules-dfa.md) | Chuyển `DictZipReader` sang `miniz_oxide` buffer tái sử dụng; gom literal `ReplaceRule` trong `ContentProcessor` bằng 1-pass `aho-corasick` + regex DFA an toàn (tự động fallback Java `Pattern` khi có backreference/lookaround) | Trung bình | ⬜ Pending | 0% |
| **06** | [Tái Cấu Trúc God Classes Kotlin & Benchmark Toàn Diện](phase-06-kotlin-god-class-modularization-and-benchmarks.md) | Tách nhỏ `QuickTranslationRepository.kt` (5.372 dòng), `ReadBookViewModel.kt` (386 KB), `AiToolRepository.kt` (202 KB), `TranslateChapterUseCase.kt` (177 KB), `TextChapterLayout.kt` (79 KB); đo benchmark RAM/CPU/APK size & chốt Release | Thấp | ⬜ Pending | 0% |

---

## 4. Chỉ Số Mục Tiêu Định Lượng (Target KPIs)

- **Bộ nhớ JVM Heap khi nạp & dịch QuickTranslator:** Giảm **60% – 85%** lượng cấp phát đối tượng ngắn hạn (`TermMatch`, `String` cắt lát), triệt tiêu hiện tượng GC pause (`ERR_0040`) khi cuộn đọc liên tục và dịch batch.
- **Tốc độ dịch QuickTranslator & Lọc Replace Rules:** Tăng tốc **5× – 12×** trên chương dài (3.000 – 10.000 chữ) và khi bật >50 `ReplaceRule`.
- **Giải mã Video CENC MP4 (100–300 MB) & DeepSeek PoW:** Nhanh hơn **4× – 8×**, giảm số lần qua biên JNI từ hàng chục nghìn lần xuống **1 lần duy nhất**.
- **Voice Cloning Mel-Spectrogram & BPE/WordPiece Tokenization:** Nhanh hơn **5× – 10×**, `0` boxing `Long`/`Pair` trên JVM.
- **Tương thích thiết bị & Kích thước APK:** Hỗ trợ đủ `arm64-v8a`, `armeabi-v7a`, `x86_64`; đạt chuẩn **16 KB page size** cho Android 15–17 (`targetSdk = 37`); phần tăng thêm của `libdrduc_native.so` giữ dưới **1,5 MB / ABI** (đồng thời thu hồi **3,64 MB** nhờ dọn `libaudiocpp.so` trùng ở `arm64-v8a`).

---

## 5. Lệnh Điều Phối Nhanh (Trinity Commands)
- Bắt đầu triển khai Phase 01 (sau khi duyệt): `/code phase-01`
- Kiểm tra task tiếp theo: `/next`
- Chạy kiểm thử đối chiếu: `/test`
- Lưu trạng thái bộ nhớ dài hạn: `/save-brain`
