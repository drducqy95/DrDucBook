# Phase 02: Crypto, CENC MP4 Mmap Decryptor & DeepSeek PoW

- **Trạng thái:** ✅ Done (`DrDucBook v1.0.47` — CI Run `48054387302`, Rust 8/8 `media-crypto` + 6/6 `ffi-android` + 10/10 JVM tests PASS)
- **Phụ thuộc:** [Phase 01](phase-01-unified-rust-foundation-ci-16kb.md)
- **Mức độ rủi ro:** Thấp (Thuật toán xác định 100%, dễ kiểm chứng bit-exact)

## 1. Mục Tiêu (Objective)
Chuyển hai tác vụ tính toán mật mã học & xử lý nhị phân nặng nhất trong luồng Media/AI Web sang crate `media-crypto` của Rust:
1. **`CencMp4Decryptor`:** Parse cây atom ISO-BMFF/MP4 (`moov`/`trak`/`stbl`/`senc`/`tenc`/`stsz`/`stco`/`co64`/`stsc`) và giải mã ClearKey AES-128-CTR trực tiếp trên file `mmap` bằng tập lệnh phần cứng ARMv8 AES chỉ với **1 lần gọi JNI duy nhất cho cả file video**.
2. **`DeepSeekPowSolver`:** Giải bài toán Proof-of-Work `DeepSeekHashV1` (hoán vị Keccak-f[1600] tùy biến 23-round / 24-round) đa luồng trong Rust, giảm thời gian chờ phản hồi đầu tiên (TTFT) và tiết kiệm pin khi chat/dịch qua DeepSeek Web.

## 2. Yêu Cầu Kỹ Thuật (Requirements)

### Functional
- [x] **MP4 CENC ClearKey (`ERR_0098` Immunity):**
  - Hỗ trợ cả file progressive MP4 tiêu chuẩn và fragmented MP4 (`moof`/`traf`/`trun`/`senc` nếu gặp), xử lý đúng cả `stco` (32-bit) lẫn `co64` (64-bit).
  - Hỗ trợ đúng `defaultIvSize` (8 byte và 16 byte), cờ `senc` `0x02` (subsamples: giữ nguyên `BytesOfClearData`, chỉ giải mã nối tiếp khối `BytesOfProtectedData` trên cùng dòng keystream CTR của sample đó).
  - Khôi phục chính xác mã codec 4CC gốc từ `sinf -> frma` (`encv` → `avc1`/`hvc1`, `enca` → `mp4a`).
- [x] **DeepSeek PoW (`ERR_0076` Immunity):**
  - Tương thích tuyệt đối định dạng prefix `"${salt}_${expireAt}_"`, ngưỡng `maxNonce = max(difficulty, 144_000)` và **chuỗi 3 tầng tìm kiếm của `DeepSeekHashV1`** trong `DeepSeekPowSolver.kt`: (1) 23 rounds `startRound = 1..23`, `padByte = 0x06` → (2) fallback 23 rounds `startRound = 1..23`, `padByte = 0x01` → (3) fallback 24 rounds `startRound = 0..23`, `padByte = 0x06` (tuyệt đối không dùng nhầm hàm thư viện SHA3-256 24-round cố định).
  - Hỗ trợ chia dải nonce đa luồng (giới hạn 2–4 worker threads phù hợp CPU di động, dừng tức thì bằng `AtomicBool` ngay khi 1 luồng tìm thấy nonce).
- [x] **Fallback an toàn:** Khi `DrDucNativeBridge.isAvailable == false` hoặc tắt `FeatureFlags.rustNativeCore`, tự động chạy code Kotlin hiện tại mà không đổi chữ ký hàm public (kèm safe-guard khi `appCtx` chưa khởi tạo trong pure JUnit tests).

### Non-Functional
- [x] `CencMp4Decryptor` không đọc toàn bộ video hàng trăm MB vào RAM; sử dụng `memmap2` (`<= 512 MiB`) hoặc streaming chunked I/O với bộ nhớ đệm < 2 MB.
- [x] Output file `.mp4` giải mã từ Rust khớp byte-for-byte (SHA-256 identical) với bản giải mã từ Kotlin `CencMp4Decryptor` trên cùng bộ test vector (cả unit tests Rust và differential test JVM).

## 3. Các Bước Triển Khai (Implementation Steps)
1. [x] Cài đặt module `cenc_mp4.rs` trong `native/drduc-rust/crates/media-crypto` sử dụng `aes = "0.8"`, `ctr = "0.9"`, `memmap2 = "0.9"` (kèm streaming fallback cho file > 512 MiB / kiến trúc 32-bit).
2. [x] Cài đặt module `deepseek_pow.rs` trong `crates/media-crypto` với chuỗi 3 tầng Keccak-f[1600] và `std::thread::scope`.
3. [x] Mở 2 hàm JNI trong `crates/ffi-android` (`nativeDecryptCencMp4File`, `nativeSolveDeepSeekPow`) và `DrDucNativeBridge.kt`.
4. [x] Nối `CencMp4Decryptor.kt` và `DeepSeekPowSolver.kt` gọi qua `DrDucNativeBridge` (kèm bản vá `findBoxOrFallback` + `cipher.update` subsample CTR & fallback `java.util.Base64`), tự động fallback về implementation Kotlin sẵn có nếu native chưa nạp.
5. [x] Viết Rust unit tests + Kotlin differential tests kiểm chứng bit-exact.

## 4. Danh Sách File Tạo Mới / Chỉnh Sửa
- `native/drduc-rust/crates/media-crypto/Cargo.toml`
- `native/drduc-rust/crates/media-crypto/src/lib.rs`
- `native/drduc-rust/crates/media-crypto/src/cenc_mp4.rs`
- `native/drduc-rust/crates/media-crypto/src/deepseek_pow.rs`
- `native/drduc-rust/crates/ffi-android/src/lib.rs`
- `modules/native-core/src/main/java/io/legado/app/nativecore/DrDucNativeBridge.kt`
- `app/src/main/java/io/legado/app/help/media/CencMp4Decryptor.kt`
- `app/src/main/java/io/legado/app/data/repository/ai/DeepSeekPowSolver.kt`
- `app/src/test/java/io/legado/app/data/repository/ai/DeepSeekPowSolverTest.kt`
- `app/src/test/java/io/legado/app/help/media/CencMp4DecryptorParityTest.kt` (tạo mới)

## 5. Tiêu Chí Kiểm Thử (Test Criteria)
- [x] `DeepSeekPowSolverTest` (5/5), `CencMp4DecryptorTest` (3/3), `CencMp4DecryptorParityTest` (1/1) và `DrDucNativeBridgeTest` (1/1) pass 100% trên JVM.
- [x] `cargo test -p media-crypto` + `cargo ndk` kiểm chứng nhánh Rust chạy thực tế qua JNI (Run `48054387302`: 8 passed `media-crypto`, 6 passed `ffi-android`, 3 ABI 16KB aligned).

---
Next Phase: [Phase 03: Audio DSP, PCM Encoder & NLP/TTS Tokenizers](phase-03-audio-dsp-tts-tokenizers.md)
