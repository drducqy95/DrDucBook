# Phase 03: Audio DSP, PCM Encoder & NLP/TTS Tokenizers

- **Trạng thái:** ⬜ Pending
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
- [ ] **Mel-Spectrogram (`N_FFT = 512`, `HOP_LENGTH = 160`, `N_MELS = 80`, `20..8000 Hz`):** Khớp chính xác cửa sổ Hann, ma trận Mel filterbank, `ln(max(energy, 1e-5))` và chuẩn hóa zero-mean theo từng kênh Mel như `AudioFeatureExtractor.kt` hiện tại để `speaker_encoder.onnx` tạo vector giọng clone đồng nhất.
- [ ] **ZeroTTS BPE Tokenizer:** Nạp `tokenizer.json`, dùng hàng đợi ưu tiên / bảng rank băm phẳng thay cho vòng lặp quét lại toàn chuỗi $O(N^2)$, bọc `<bos>` (`1`) và `<eot>` (`2`) khớp 100% ID đầu ra.
- [ ] **BERT WordPiece Tokenizer (`DrDucNerOnnxEngine`):** Nạp `vocab.txt`, trả về mảng phẳng gồm `inputIds`, `attentionMask` và cặp `(startChar, endChar)` quy đổi chuẩn sang đơn vị **UTF-16 `Char` code units (`ch.len_utf16()`)** cho từng token để không làm lệch vị trí highlight thực thể CJK/Latin hay emoji surrogate pairs.
- [ ] **VieNeu Phonemizer Rules (`ERR_0091`, `ERR_0092`, `ERR_0095`):** Bảo toàn quy tắc đổi trọng âm phụ `ˌ` → trọng âm chính `ˈ`, chuyển dấu ba chấm hội thoại `...` / `…` thành dấu phẩy nghỉ nhịp `, `, đọc số thập phân/phần trăm tiếng Việt tự nhiên.

### Non-Functional
- [ ] Sai số tuyệt đối lớn nhất (max abs error) của mảng Mel-Spectrogram giữa Rust (`f32`) và Kotlin (`Double`) `< 1e-4f`.
- [ ] Token IDs và character offsets của BPE & WordPiece phải khớp **100% tuyệt đối** trên toàn bộ bộ test tiếng Trung, tiếng Việt, tiếng Anh, Pinyin và emoji/ký tự đặc biệt.

## 3. Các Bước Triển Khai (Implementation Steps)
1. [ ] Cài đặt `mel_dsp.rs` (`realfft`) và `pcm_norm.rs` trong `native/drduc-rust/crates/audio-nlp`.
2. [ ] Cài đặt `wordpiece.rs` và `bpe.rs` trong `crates/audio-nlp` với quản lý opaque handle `jlong` (`RwLock<Slab<Arc<...>>>` tương thích cả 32-bit `armeabi-v7a` lẫn 64-bit) để giữ bộ từ vựng trong bộ nhớ native mà không phải nạp lại qua JNI mỗi câu.
3. [ ] Cài đặt `vieneu_rules.rs` cho nhánh rule-based G2P tiếng Việt.
4. [ ] Khai báo các phương thức JNI trong `DrDucNativeBridge.kt` và tích hợp vào `AudioFeatureExtractor.kt`, `AudiobookEncoder.kt`, `ZeroTtsBpeTokenizer.kt`, `BertWordPieceTokenizer.kt`, `VieNeuPhonemizer.kt` kèm nhánh fallback Kotlin.
5. [ ] Viết bộ unit test đối chiếu từng thành phần (`BertWordPieceTokenizerTest`, `DrDucNerEngineTest`, `VieNeuVoiceClonerTest`, `AudioFeatureExtractorParityTest`).

## 4. Danh Sách File Tạo Mới / Chỉnh Sửa
- `native/drduc-rust/crates/audio-nlp/Cargo.toml`
- `native/drduc-rust/crates/audio-nlp/src/{lib.rs, mel_dsp.rs, pcm_norm.rs, wordpiece.rs, bpe.rs, vieneu_rules.rs}`
- `modules/native-core/src/main/java/io/legado/app/nativecore/DrDucNativeBridge.kt`
- `app/src/main/java/io/legado/app/model/tts/AudioFeatureExtractor.kt`
- `app/src/main/java/io/legado/app/model/audiobook/AudiobookEncoder.kt`
- `app/src/main/java/io/legado/app/model/tts/ZeroTtsBpeTokenizer.kt`
- `app/src/main/java/io/legado/app/model/nlp/BertWordPieceTokenizer.kt`
- `app/src/main/java/io/legado/app/model/tts/VieNeuPhonemizer.kt`
- `app/src/test/java/io/legado/app/model/tts/AudioDspAndTokenizerParityTest.kt` (tạo mới)

## 5. Tiêu Chí Kiểm Thử (Test Criteria)
- [ ] Toàn bộ test sẵn có `BertWordPieceTokenizerTest`, `DrDucNerEngineTest`, `VieNeuVoiceClonerTest`, `LocalTtsModelImporterTest` pass 100%.
- [ ] `AudioDspAndTokenizerParityTest` xác nhận sai số Mel `< 1e-4f` và token IDs khớp 100%.

---
Next Phase: [Phase 04: Engine QuickTranslator Zero-Heap, T2S & Hậu Xử Lý DFA](phase-04-quick-translator-rust-engine.md)
