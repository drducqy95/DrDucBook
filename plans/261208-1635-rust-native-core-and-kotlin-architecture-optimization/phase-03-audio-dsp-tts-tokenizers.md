# Phase 03: Audio DSP, PCM Encoder & NLP/TTS Tokenizers

- **Trạng thái:** ✅ Done (`DrDucBook v1.0.47` — CI Run `48054387302`, Rust 2/2 `audio-nlp` + 6/6 `ffi-android` + 27/27 JVM tests PASS)
- **Phụ thuộc:** [Phase 01](phase-01-unified-rust-foundation-ci-16kb.md)
- **Mức độ rủi ro:** Trung bình (Cần khớp sai số dấu phẩy động `< 1e-4` cho Mel-Spectrogram và khớp token ID 100% cho BPE/WordPiece)

## 1. Mục Tiêu (Objective)
Tối ưu hóa toàn bộ chuỗi tiền xử lý/hậu xử lý âm thanh và ngôn ngữ tự nhiên cho hệ thống Sách Nói (TTS), Voice Cloning và NER thông qua crate `audio-nlp`:
1. **`AudioFeatureExtractor`:** Chuyển phép biến đổi STFT + 80-bin Log-Mel Spectrogram (hiện đang chạy vòng lặp `DoubleArray` Kotlin thuần) sang `realfft` (`f32` SIMD/NEON).
2. **`AudiobookEncoder` PCM Conversion:** Chuyển bước tìm đỉnh (peak-normalization), clamping và lượng hóa `FloatArray` → PCM 16-bit Little-Endian sang vòng lặp vector hóa trong Rust.
3. **`ZeroTtsBpeTokenizer` & `BertWordPieceTokenizer`:** Loại bỏ thuật toán BPE $O(N^2)$ cấp phát `Pair<String, String>` và `Map<String, Long>` boxing trên JVM; chuyển sang bộ mã hóa Rust trả thẳng `LongArray` (`jlongArray`) qua JNI.
4. **Hợp nhất `VieNeuPhonemizer` Rule-Based Fallback:** Đưa bộ quy tắc chuyển âm vị tiếng Việt không cần file từ điển vào Rust để thống nhất 1 nguồn logic duy nhất, bảo toàn các bản vá `ERR_0091`, `ERR_0092`, `ERR_0095`.

## 2. Yêu Cầu Kỹ Thuật (Requirements)

### Functional
- [x] **Mel-Spectrogram (`N_FFT = 512`, `HOP_LENGTH = 160`, `N_MELS = 80`, `20..8000 Hz`):** Khớp chính xác cửa sổ Hann, ma trận Mel filterbank, `ln(max(energy, 1e-5))` và chuẩn hóa zero-mean theo từng kênh Mel như `AudioFeatureExtractor.kt` hiện tại để `speaker_encoder.onnx` tạo vector giọng clone đồng nhất.
- [x] **ZeroTTS BPE Tokenizer:** Nạp từ `tokenizer.json` (đóng gói binary blob 1 lần từ Gson parser tương thích cả Android lẫn pure JVM), dùng bảng băm cặp số nguyên `u32` + vòng gộp tái sử dụng buffer thay cho cấp phát `Pair<String, String>` trên JVM, bọc `<bos>` (`1`) và `<eot>` (`2`) khớp 100% ID đầu ra.
- [x] **BERT WordPiece Tokenizer (`DrDucNerOnnxEngine`):** Nạp `vocab.txt`, trả về mảng phẳng gồm `inputIds`, `tokenTypeIds` và cặp `(startChar, endChar)` quy đổi chuẩn sang đơn vị **UTF-16 `Char` code units (`ch.len_utf16()`)** cho từng token để không làm lệch vị trí highlight thực thể CJK/Latin hay emoji surrogate pairs.
- [x] **VieNeu Phonemizer Rules (`ERR_0091`, `ERR_0092`, `ERR_0095`):** Bảo toàn quy tắc đổi trọng âm phụ `ˌ` → trọng âm chính `ˈ`, chuyển dấu ba chấm hội thoại `...` / `…` thành dấu phẩy nghỉ nhịp `, `, đọc số thập phân/phần trăm tiếng Việt tự nhiên.

## 3. Các Bước Triển Khai (Implementation Steps)
1. [x] Cài đặt `mel_dsp.rs` (`realfft = "3.4"`, chính xác `f64`) và `pcm_norm.rs` trong `native/drduc-rust/crates/audio-nlp`.
2. [x] Cài đặt `wordpiece.rs` và `bpe.rs` trong `crates/audio-nlp` với handle registry an toàn luồng (`Mutex<HashMap<i64, Arc<...>>>` + `AutoCloseable` giải phóng trong `ZeroTtsOnnxEngine` / `DrDucNerOnnxEngine`).
3. [x] Cài đặt `vieneu_rules.rs` cho nhánh rule-based G2P tiếng Việt không regex bloat.
4. [x] Khai báo 10 phương thức JNI trong `crates/ffi-android/src/audio_nlp_jni.rs` + `DrDucNativeBridge.kt` và tích hợp vào `AudioFeatureExtractor.kt`, `AudiobookEncoder.kt`, `ZeroTtsBpeTokenizer.kt`, `BertWordPieceTokenizer.kt`, `VieNeuPhonemizer.kt` kèm `FeatureFlags.isRustNativeActive()` fallback Kotlin.
5. [x] Viết bộ unit test đối chiếu toàn diện `AudioDspAndTokenizerParityTest.kt` và chạy cùng các test hiện hữu.

## 4. Danh Sách File Tạo Mới / Chỉnh Sửa
- `native/drduc-rust/crates/audio-nlp/Cargo.toml`
- `native/drduc-rust/crates/audio-nlp/src/{lib.rs, mel_dsp.rs, pcm_norm.rs, wordpiece.rs, bpe.rs, vieneu_rules.rs}`
- `native/drduc-rust/crates/ffi-android/src/{lib.rs, audio_nlp_jni.rs}`
- `modules/native-core/src/main/java/io/legado/app/nativecore/DrDucNativeBridge.kt`
- `app/src/main/java/io/legado/app/constant/FeatureFlags.kt`
- `app/src/main/java/io/legado/app/model/tts/AudioFeatureExtractor.kt`
- `app/src/main/java/io/legado/app/model/audiobook/AudiobookEncoder.kt`
- `app/src/main/java/io/legado/app/model/tts/ZeroTtsBpeTokenizer.kt`
- `app/src/main/java/io/legado/app/model/tts/ZeroTtsOnnxEngine.kt`
- `app/src/main/java/io/legado/app/model/nlp/BertWordPieceTokenizer.kt`
- `app/src/main/java/io/legado/app/model/nlp/DrDucNerOnnxEngine.kt`
- `app/src/main/java/io/legado/app/model/tts/VieNeuPhonemizer.kt`
- `app/src/test/java/io/legado/app/model/tts/AudioDspAndTokenizerParityTest.kt` (tạo mới)

## 5. Tiêu Chí Kiểm Thử (Test Criteria)
- [x] Toàn bộ 27/27 tests thuộc `AudioDspAndTokenizerParityTest`, `BertWordPieceTokenizerTest`, `DrDucNerEngineTest`, `VieNeuVoiceClonerTest`, `VieNeuPhonemizerTest` pass 100% trên JVM.
- [x] `cargo test -p audio-nlp` & `cargo ndk` kiểm chứng nhánh Rust trên CI Linux (Run `48054387302`: 2 passed `audio-nlp`, 6 passed `ffi-android`, 0 warnings, 3 ABI built & 16KB aligned).

---
Next Phase: [Phase 04: Engine QuickTranslator Zero-Heap, T2S & Hậu Xử Lý DFA](phase-04-quick-translator-rust-engine.md)
