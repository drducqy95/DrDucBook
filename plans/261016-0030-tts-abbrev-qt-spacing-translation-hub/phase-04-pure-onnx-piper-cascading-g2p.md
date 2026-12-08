# Phase 04: Xây Dựng Hệ Thống Luận Âm Đa Ngữ Toàn Diện (Anh-Latin, Pháp, Đức, Ý, Nhật Hepburn, Hàn CJK) & Pure ONNX Piper Engine

Status: ⬜ Pending  
Dependencies: Phase 03  
Estimated Time: 2 sessions  

---

## 1. Mục Tiêu Chiến Lược & Định Hướng Kiến Trúc

Phase này thực hiện nâng cấp kiến trúc phát âm TTS, tối ưu hiệu năng và giải quyết bài toán đa ngữ:

1. **Tách ly `sherpa-onnx` khỏi vòng lặp phát âm TTS (Bảo lưu thư viện cho STT/ASR):**
   - **Giữ nguyên 100%:** Thư viện `app/libs/sherpa-onnx-static-link-onnxruntime-1.13.4.aar` và các khai báo dependency trong project **KHÔNG BỊ XÓA**, nhằm bảo lưu cho các tính năng Nhận dạng giọng nói (ASR - Automatic Speech Recognition), Nhận diện từ khóa (KWS), và Chuyển giọng nói thành văn bản (STT) trong tương lai.
   - **Tách ly khỏi vòng TTS:** Chu trình tổng hợp tiếng nói (TTS Synthesis) của Piper sẽ không gọi `com.k2fsa.sherpa.onnx.OfflineTts` nữa.
   - **Loại bỏ phụ thuộc `espeak-ng-data` trong TTS:** Piper TTS không còn cần nạp dữ liệu `espeak-ng-data` và không cần chạy hàm copy trùng lặp `PiperRuntimeAssets.ensureInstalled()` vào `context.filesDir` (giúp tiết kiệm ~36 MB disk runtime, tránh nghẽn I/O khi khởi động lần đầu).
2. **Xây dựng Pure ONNX Piper Engine (`PiperDirectOnnxEngine.kt`):**
   - Nạp trực tiếp 1 file `model.onnx` và 1 file `model.onnx.json` chuẩn Piper thông qua `ai.onnxruntime:onnxruntime-android:1.17.0` (đã có sẵn trong dự án và dùng chung với Valtec, QuickTranslation).
   - Trích xuất tự động `phoneme_id_map`, `sample_rate`, `scales` (`noise_scale`, `length_scale`, `noise_w`), `pad_id` = 0, `bos_id` = 1, `eos_id` = 2.
   - Đóng gói chuẩn xác 3 input tensors (`input`, `input_lengths`, `scales`) và phát âm thanh Producer - Consumer qua `AudioTrack` ở chế độ `MODE_STREAM`.
3. **Hiện thực hóa Hệ thống Luận âm Đa ngữ Toàn diện (Cascading Multilingual G2P):**
   - Hỗ trợ đầy đủ các ngữ hệ lớn: Tiếng Anh, Tiếng Pháp, Tiếng Đức, Tiếng Ý, Tiếng Nhật (chuẩn Hepburn), Tiếng Hàn (chuẩn CJK) và Tiếng Việt.
4. **Đột phá "Cầu Nối Hòa Âm Ngữ Âm" (Phonetic Harmonizer):**
   - **Giải quyết bài toán tương thích với Model Piper & Valtec hiện tại:** Vì các model hiện có trong app là model đơn ngữ tiếng Việt, việc đưa trực tiếp Raw IPA ngoại lai vào sẽ bị gán nhãn `UNK (ID 305)` hoặc thiếu token.
   - Bộ hòa âm (`PiperPhonemeHarmonizer.kt`) sẽ thông minh quy đổi các âm vị ngoại lai sang tập âm vị tiếng Việt tương thích 100% kèm nhịp ngắt vi mô `_` (pause ~40-60ms). Nhờ đó, cả Piper lẫn Valtec đều phát âm trơn tru, chuẩn ngữ điệu mà không bao giờ gặp lỗi thiếu token hay văng app!

---

## 2. Chi Tiết Kiến Trúc Luận Âm Đa Ngữ (Comprehensive Multilingual G2P)

```text
               VĂN BẢN TRUYỆN ĐẦU VÀO (Vi - En - Fr - De - It - Ja - Ko)
                                       │
                                       ▼
┌─────────────────────────────────────────────────────────────────────────────┐
│ 1. BỘ PHÂN LOẠI & ĐIỀU PHỐI ĐA NGỮ (CascadingG2pFrontend.kt)               │
├─────────────────────────────────────────────────────────────────────────────┤
│ Phân loại từng từ/cụm từ theo độ ưu tiên:                                  │
│ 1. Ký tự tiếng Việt có dấu (à, á, ả, ã, ạ, ơ, ư, đ...) ──► Vietnamese     │
│ 2. Tên tiếng Nhật (mẫu Morae, trường âm, từ Anime)      ──► JapaneseHepburn │
│ 3. Tên tiếng Hàn (Họ, tên đệm CJK, từ K-Drama)          ──► KoreanCJK       │
│ 4. Tiếng Pháp (ký tự é, è, ê, ç, cụm nguyên âm mũi)     ──► French          │
│ 5. Tiếng Đức (ký tự ä, ö, ü, ß, cụm sch, sp, st)        ──► German          │
│ 6. Tiếng Ý & Latin (c/g trước e/i, gn, gl, sc, zz)      ──► Italian         │
│ 7. Tiếng Anh & từ Latin còn lại                         ──► EnglishLatin    │
└──────────────────────────────────────┬──────────────────────────────────────┘
                                       │
                                       ▼
┌─────────────────────────────────────────────────────────────────────────────┐
│ 2. CÁC MODULE LUẬN ÂM CHUYÊN BIỆT (G2P Engines)                             │
├─────────────────────────────────────────────────────────────────────────────┤
│ • EnglishLatinPhonemizer: Tra en_lexicon.json (~30k từ) + Suffixes + LTS    │
│ • FrenchPhonemizer: Luật nguyên âm mũi (an, en, in, on, un), âm câm cuối    │
│ • GermanPhonemizer: Umlauts (ä, ö, ü, ß), cụm phụ âm ch, sch, sp/st         │
│ • ItalianPhonemizer: c/g trước e/i, ch/gh, gn, gl, sc, zz                   │
│ • JapaneseHepburnPhonemizer: Gojūon, Dakuon, Yōon, Sokuon '_', Trường âm   │
│ • KoreanPhonemizer: 19 Choseong, 21 Jungseong, 27 Batchim, Liaison          │
│ • VietnamesePhonemizer: Âm đầu + Vần + 6 Thanh điệu chuẩn                   │
└──────────────────────────────────────┬──────────────────────────────────────┘
                                       │
                                       ▼
┌─────────────────────────────────────────────────────────────────────────────┐
│ 3. BỘ HÒA ÂM NGỮ ÂM (PiperPhonemeHarmonizer.kt)                             │
├─────────────────────────────────────────────────────────────────────────────┤
│ 💡 MỤC TIÊU: Ánh xạ âm vị ngoại lai sang tập âm của Model Tiếng Việt       │
│ • Quy đổi phụ âm: /θ/ -> tʰ, /ð/ -> d, /ʃ/ -> s, /ʒ/ -> z, /tʃ/ -> c        │
│ • Quy đổi nguyên âm: /æ/ -> a, /ʌ/ -> ə, /ɔː/ -> ɔ, /eɪ/ -> e j             │
│ • Chèn token ngắt nhịp vi mô '_' giữa các âm tiết và chữ viết tắt           │
│ • OOV Safety Guard: Tuyệt đối không để lọt ký tự lạ ngoài phoneme_id_map    │
└──────────────────────────────────────┬──────────────────────────────────────┘
                                       │
                                       ▼
┌─────────────────────────────────────────────────────────────────────────────┐
│ 4. PURE ONNX PIPER ENGINE (PiperDirectOnnxEngine.kt)                        │
├─────────────────────────────────────────────────────────────────────────────┤
│ • Tokenizer: Chèn đệm '_' (0), '^' (1), '$' (2)                             │
│ • 3 Tensors: input [1, N], input_lengths [1], scales [3]                    │
│ • OrtSession: CPU Arena Allocator, 2-4 threads, Basic Opt                   │
│ • Producer-Consumer AudioStreamer: AudioTrack MODE_STREAM                   │
│ 🛡️ BẢO TỒN: Thư viện sherpa-onnx.aar giữ nguyên cho STT/ASR                 │
└─────────────────────────────────────────────────────────────────────────────┘
```

---

## 3. Đặc Tả Ngữ Âm Học Từng Ngôn Ngữ

### 3.1. Tiếng Anh & Latin (`EnglishLatinPhonemizer.kt`)
* **Tài nguyên:** `app/src/main/assets/tts/g2p/en_lexicon.json` chứa ~30.000 từ vựng phổ biến nhất (danh từ, động từ, thuật ngữ công nghệ, y tế, khoa học, đời sống).
* **Quy trình:**
  1. Tra cứu trực tiếp từ điển `en_lexicon.json`.
  2. Nếu không có (OOV): Tách hậu tố hình thái học (Morphological Suffix Stripping):
     - `-ing`: `running` $\rightarrow$ `run` + `/ɪŋ/`
     - `-ed`: `stopped` $\rightarrow$ `stop` + `/t/`; `landed` $\rightarrow$ `land` + `/ɪd/`
     - `-s` / `-es`: `cats` $\rightarrow$ `cat` + `/s/`; `dogs` $\rightarrow$ `dog` + `/z/`
     - `-ly`, `-tion`, `-ment`, `-ness`, `-able`, `-ful`, `-less`, `-er`, `-est`.
  3. Nếu vẫn không thấy: Áp dụng quy tắc ghép âm Letter-to-Sound (LTS) chuẩn Anh-Mỹ.

### 3.2. Tiếng Pháp (`FrenchPhonemizer.kt`)
* **Tài nguyên:** `app/src/main/assets/tts/g2p/latin_rules.json` (mục `french`).
* **Quy tắc:**
  - **Nguyên âm mũi (Voyelles nasales):**
    * `an`, `am`, `en`, `em` $\rightarrow$ `/ɑ̃/` (hòa âm sang `/a ŋ/` hoặc `/a n/`)
    * `in`, `im`, `ain`, `aim`, `ein` $\rightarrow$ `/ɛ̃/` (hòa âm sang `/e n/`)
    * `on`, `om` $\rightarrow$ `/ɔ̃/` (hòa âm sang `/o ŋ/`)
    * `un`, `um` $\rightarrow$ `/œ̃/` (hòa âm sang `/ə n/`)
  - **Nguyên âm ghép:** `ou` $\rightarrow$ `/u/`, `eau`/`au` $\rightarrow$ `/o/`, `ai`/`ei` $\rightarrow$ `/ɛ/`, `eu`/`œu` $\rightarrow$ `/ø/`.
  - **Dấu đặc thù:** `é` $\rightarrow$ `/e/`, `è`/`ê` $\rightarrow$ `/ɛ/`, `ç` $\rightarrow$ `/s/`.
  - **Phụ âm câm cuối từ (Consonnes muettes):** `d, p, s, t, x, z` đứng cuối từ câm (ví dụ: `Paris` $\rightarrow$ `/p a ʁ i/`, `petit` $\rightarrow$ `/p ə t i/`).
  - **Cụm phụ âm:** `ch` $\rightarrow$ `/ʃ/`, `gn` $\rightarrow$ `/ɲ/` (nh tiếng Việt), `qu` $\rightarrow$ `/k/`.

### 3.3. Tiếng Đức (`GermanPhonemizer.kt`)
* **Tài nguyên:** `app/src/main/assets/tts/g2p/latin_rules.json` (mục `german`).
* **Quy tắc:**
  - **Umlauts:** `ä` $\rightarrow$ `/ɛ/`, `ö` $\rightarrow$ `/ø/`, `ü` $\rightarrow$ `/y/`, `ß` $\rightarrow$ `/s/`.
  - **Phụ âm:** `w` $\rightarrow$ `/v/`, `v` $\rightarrow$ `/f/`, `z` $\rightarrow$ `/t s/`, `j` $\rightarrow$ `/j/`.
  - `sch` $\rightarrow$ `/ʃ/` (hòa âm sang `/s/`), `sp` đầu từ $\rightarrow$ `/ʃ p/`, `st` đầu từ $\rightarrow$ `/ʃ t/`.
  - `ch`: sau a, o, u $\rightarrow$ `/x/` (kh tiếng Việt); sau e, i, ä, ö, ü $\rightarrow$ `/ç/`.
  - **Nguyên âm đôi:** `ei` $\rightarrow$ `/aɪ/` (ai), `ie` $\rightarrow$ `/iː/` (i dài), `eu`/`äu` $\rightarrow$ `/ɔɪ/` (oi).

### 3.4. Tiếng Ý (`ItalianPhonemizer.kt`)
* **Tài nguyên:** `app/src/main/assets/tts/g2p/latin_rules.json` (mục `italian`).
* **Quy tắc:**
  - `c` trước e, i $\rightarrow$ `/tʃ/` (ch tiếng Việt); trước a, o, u $\rightarrow$ `/k/`.
  - `ch` trước e, i $\rightarrow$ `/k/` (ví dụ: `Chianti` $\rightarrow$ `/k j a n t i/`).
  - `g` trước e, i $\rightarrow$ `/dʒ/` (gi/d tiếng Việt); trước a, o, u $\rightarrow$ `/ɡ/`.
  - `gh` trước e, i $\rightarrow$ `/ɡ/`.
  - `gn` $\rightarrow$ `/ɲ/` (nh tiếng Việt), `gl` trước i $\rightarrow$ `/ʎ/`.
  - `sc` trước e, i $\rightarrow$ `/ʃ/`, `z`/`zz` $\rightarrow$ `/t s/` hoặc `/d z/` (`Pizza` $\rightarrow$ `/p i t s a/`).

### 3.5. Tiếng Nhật Chuẩn Hepburn Toàn Diện (`JapaneseHepburnPhonemizer.kt`)
* **Tài nguyên:** `app/src/main/assets/tts/g2p/ja_hepburn.json`.
* **Quy tắc:**
  1. **50 âm cơ bản & Biến âm (Gojūon, Dakuon, Handakuon):**
     - a, i, u, e, o
     - ka, ki, ku, ke, ko / ga, gi, gu, ge, go
     - sa, shi (/ʃi/), su, se, so / za, ji (/dʒi/), zu, ze, zo
     - ta, chi (/tʃi/), tsu (/tsɯ/), te, to / da, ji, zu, de, do
     - na, ni, nu, ne, no
     - ha, hi, fu (/ɸɯ/), he, ho / ba, bi, bu, be, bo / pa, pi, pu, pe, po
     - ma, mi, mu, me, mo
     - ya, yu, yo
     - ra, ri, ru, re, ro (/ɾ/)
     - wa, wo
  2. **Ảo âm (Yōon):** kya, kyu, kyo, sha, shu, sho, cha, chu, cho, nya, nyu, nyo, hya, hyu, hyo, mya, myu, myo, rya, ryu, ryo, gya, gyu, gyo, ja, ju, jo, bya, byu, byo, pya, pyu, pyo.
  3. **Âm ngắt (Sokuon - Phụ âm đôi):** `kk`, `tt`, `pp`, `ss`, `tch`, `cch`.
     - Tự động chèn token ngắt nhịp vi mô `_` (pause ~40ms) tạo độ nén hơi chuẩn (`Hokke` $\rightarrow$ `hô _ kê`).
  4. **Trường âm (Chōonpu):** `ou, oo, ō` $\rightarrow$ `/oː/`; `uu, ū` $\rightarrow$ `/uː/`; `ee, ei, ē` $\rightarrow$ `/eː/`; `aa, ā` $\rightarrow$ `/aː/`; `ii, ī` $\rightarrow$ `/iː/`.
  5. **Âm mũi (Hatsuon):** `n` cuối từ hoặc trước phụ âm $\rightarrow$ `/ɴ/` (trước p, b, m $\rightarrow$ `/m/`).
  6. **Từ điển tên nhân vật/thuật ngữ phổ biến:** `Naruto`, `Sasuke`, `Kakashi`, `Luffy`, `Zoro`, `Goku`, `Vegeta`, `Tanjiro`, `Nezuko`, `Itachi`, `Madara`, `Konoha`, `Sharingan`, `Rasengan`, `Bankai`, `Hokage`...

### 3.6. Tiếng Hàn Toàn Diện (`KoreanPhonemizer.kt`)
* **Tài nguyên:** `app/src/main/assets/tts/g2p/ko_cjk.json`.
* **Quy tắc:**
  1. **19 Phụ âm đầu (Choseong):** g/k, n, d/t, r/l, m, b/p, s, ng/câm, j, ch, k, t, p, h, kk, tt, pp, ss, jj.
  2. **21 Nguyên âm (Jungseong):** a, ya, eo (/ʌ/), yeo, o, yo, u, yu, eu (/ɯ/), i, ae, yae, e, ye, wa, wae, oe, wo, we, wi, ui.
  3. **27 Phụ âm cuối (Batchim):** k, n, t, l, m, p, ng và các batchim kép (ks, nj, nh, lg, lm, lb, ls, lt, lp, lh, bs).
  4. **Quy tắc nối âm & biến âm (Liaison & Assimilation):**
     - Nối âm (Liaison): `Seok-jin` $\rightarrow$ `Seo-kjin`.
     - Mũi hóa (Nasalization): k, t, p gặp m, n $\rightarrow$ ng, n, m.
     - Hóa lỏng (Liquidization): n gặp l $\rightarrow$ l-l.
  5. **Từ điển Họ & Tên Hàn Quốc:**
     - Họ: `Kim`, `Lee`, `Park`, `Choi`, `Jung`, `Kang`, `Cho`, `Yoon`, `Jang`, `Lim`, `Han`, `Oh`, `Seo`, `Shin`, `Kwon`, `Hwang`, `Ahn`, `Song`, `Ryu`, `Hong`...
     - Tên & Xưng hô: `Hyun`, `Joon`, `Woo`, `Hoon`, `Min`, `Jin`, `Seok`, `Tae`, `Kook`, `Oppa`, `Unnie`, `Noona`, `Hyung`, `Sunbae`, `Daebak`, `Maknae`, `Chaebol`...

---

## 4. Đặc Tả Pure ONNX Piper Engine (`PiperDirectOnnxEngine.kt`)

### 4.1. Khởi Tạo & Parse Cấu Hình
- Đọc `model.onnx.json`:
  * Lấy `sample_rate` (mặc định 22050Hz).
  * Lấy `phoneme_id_map` (Map ký hiệu IPA sang mảng ID số nguyên).
  * Lấy các hệ số âm thanh: `noise_scale` (mặc định 0.667), `length_scale` (1.0 / speed), `noise_w` (0.8).
  * Ký hiệu đặc biệt: `pad_id` = 0 (`_`), `bos_id` = 1 (`^`), `eos_id` = 2 (`$`).
- Khởi tạo `OrtEnvironment` và `OrtSession`:
  ```kotlin
  val options = OrtSession.SessionOptions().apply {
      setOptimizationLevel(OrtSession.SessionOptions.OptLevel.BASIC_OPT)
      setIntraOpNumThreads(2)
      setCPUArenaAllocator(true)
  }
  val session = environment.createSession(modelFile.absolutePath, options)
  ```

### 4.2. Chuẩn Hóa Chuỗi Token & Đóng Gói 3 Tensors
- Chuỗi âm vị sau khi qua G2P & Harmonizer:
  1. Thêm `bos_id` (1) vào đầu và `eos_id` (2) vào cuối.
  2. Chèn xen kẽ `pad_id` (0) giữa mọi âm vị (quy tắc bắt buộc của kiến trúc Piper VITS).
- Tạo 3 input tensors:
  ```kotlin
  // Tensor 1: input (Int64, shape [1, sequenceLength])
  val inputTensor = OnnxTensor.createTensor(
      environment,
      LongBuffer.wrap(tokensWithPadding),
      longArrayOf(1, sequenceLength.toLong())
  )

  // Tensor 2: input_lengths (Int64, shape [1])
  val inputLengthsTensor = OnnxTensor.createTensor(
      environment,
      LongBuffer.wrap(longArrayOf(sequenceLength.toLong())),
      longArrayOf(1)
  )

  // Tensor 3: scales (Float32, shape [3])
  val scalesTensor = OnnxTensor.createTensor(
      environment,
      FloatBuffer.wrap(floatArrayOf(noiseScale, lengthScale, noiseW)),
      longArrayOf(3)
  )
  ```
- Thực thi suy luận:
  ```kotlin
  val inputs = mapOf(
      "input" to inputTensor,
      "input_lengths" to inputLengthsTensor,
      "scales" to scalesTensor
  )
  val results = session.run(inputs)
  val audioTensor = results[0] as OnnxTensor
  val pcmFloatArray = extractPcmSamples(audioTensor)
  ```

### 4.3. Audio Streaming Queue (`PiperAudioStreamer.kt`)
- Chia câu theo dấu chấm, chấm phẩy, chấm than, hỏi chấm, xuống dòng đảm bảo mỗi chunk < 200 ký tự.
- Producer Coroutine: Suy luận ONNX trước 1-2 chunks và đẩy vào Kotlin `Channel<FloatArray>(capacity = 4)`.
- Consumer Coroutine: Khởi tạo `AudioTrack`:
  ```kotlin
  AudioTrack.Builder()
      .setAudioAttributes(AudioAttributes.Builder()
          .setUsage(AudioAttributes.USAGE_MEDIA)
          .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
          .build())
      .setAudioFormat(AudioFormat.Builder()
          .setEncoding(AudioFormat.ENCODING_PCM_FLOAT)
          .setSampleRate(sampleRate)
          .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
          .build())
      .setBufferSizeInBytes(bufferSize)
      .setTransferMode(AudioTrack.MODE_STREAM)
      .build()
  ```
  Nhận FloatArray từ Channel và ghi trực tiếp vào `AudioTrack.write(samples, 0, samples.size, AudioTrack.WRITE_BLOCKING)`.  
  * 🎯 **Ưu điểm:** Độ trễ phát âm thanh ban đầu cực thấp (< 250ms), âm thanh phát liên tục không bị khựng giữa các câu.

---

## 5. Danh Sách Files Cần Tạo / Sửa Đổi

### Assets mới:
- `app/src/main/assets/tts/g2p/en_lexicon.json` (Từ điển Anh - IPA thông dụng)
- `app/src/main/assets/tts/g2p/latin_rules.json` (Quy tắc ngữ âm Pháp, Đức, Ý)
- `app/src/main/assets/tts/g2p/ja_hepburn.json` (Bảng Morae Hepburn & tên Nhật)
- `app/src/main/assets/tts/g2p/ko_cjk.json` (Bảng Choseong, Jungseong, Batchim & tên Hàn)

### Mã nguồn Kotlin:
- `app/src/main/java/io/legado/app/model/tts/piper/CascadingG2pFrontend.kt`
- `app/src/main/java/io/legado/app/model/tts/piper/EnglishLatinPhonemizer.kt`
- `app/src/main/java/io/legado/app/model/tts/piper/JapaneseHepburnPhonemizer.kt`
- `app/src/main/java/io/legado/app/model/tts/piper/KoreanPhonemizer.kt`
- `app/src/main/java/io/legado/app/model/tts/piper/PiperPhonemeHarmonizer.kt`
- `app/src/main/java/io/legado/app/model/tts/piper/PiperConfig.kt`
- `app/src/main/java/io/legado/app/model/tts/piper/PiperDirectOnnxEngine.kt`
- `app/src/main/java/io/legado/app/model/tts/piper/PiperAudioStreamer.kt`
- `app/src/test/java/io/legado/app/model/tts/piper/CascadingG2pComprehensiveTest.kt`
- `app/src/test/java/io/legado/app/model/tts/piper/PiperDirectOnnxEngineTest.kt`

---

## 6. Tiêu Chí Nghiệm Thu
- [ ] Piper TTS chạy độc lập bằng ONNX Runtime Java, không gọi `sherpa-onnx` OfflineTts trong vòng lặp phát âm.
- [ ] Thư viện `sherpa-onnx.aar` vẫn tồn tại nguyên vẹn trong dự án sẵn sàng cho STT/ASR.
- [ ] Phát âm đúng tiếng Anh (`API`, `developer`, `computer`, `download`, `comfortable`).
- [ ] Phát âm đúng tiếng Pháp (`Bonjour`, `Paris`, `Champs-Élysées`, `croissant`).
- [ ] Phát âm đúng tiếng Đức (`Wagner`, `Volkswagen`, `Glocke`, `München`).
- [ ] Phát âm đúng tiếng Ý (`Chianti`, `Pizza`, `Spaghetti`, `Bolognese`).
- [ ] Phát âm đúng tên Nhật Hepburn (`Naruto`, `Sasuke`, `Kakashi`, `Tokyo`, `Hokke`, `Roppongi`).
- [ ] Phát âm đúng tên Hàn (`Park Seo Joon`, `Kim Tae Hyung`, `Song Hye Kyo`, `Oppa`, `Daebak`).
- [ ] Phát âm tiếng Việt chuẩn dấu, chuẩn thanh điệu, ngắt nhịp tự nhiên.
- [ ] Không crash app (SIGSEGV/OOV) khi gặp bất kỳ từ ngữ ngoại lai nào.
