# Phase 02: Tầng 2 - Default TTS Synthesis & Core Phonetics Engine

Status: ⬜ Pending  
Dependencies: Phase 01

---

## 1. Objective

Triển khai hoàn thiện **Tầng 2 (Tầng Mặc Định Của TTS)**:
- Động cơ cốt lõi TTS tiếp nhận văn bản thuần tiếng Việt đã được xử lý sạch sẽ từ Tầng 1.
- Sửa triệt để các lỗi ngữ âm tiếng Việt trong `VieNeuPhonemizer.kt`:
  - Map tường minh phụ âm đầu `x` $\to$ `s` (token 30), chấm dứt hoàn toàn lỗi đọc sai `rất xa` $\to$ `rất kha`, `làng xóm` $\to$ `làng khóm`, `dã xà` $\to$ `dã khà`.
  - Map phụ âm cuối `c` $\to$ `k` (token 19), khắc phục hiện tượng nuốt âm ở các từ `được` $\to$ `ɗˈyə6k`, `việc` $\to$ `vˈiɛ6k`, `các` $\to$ `kˈaːɜk`.
  - Xử lý chuẩn xác vần âm đệm `oanh`, `oach` (glide `w` + nucleus `ɛ`).
  - Whitelist từ viết hoa đọc liền (`FLAG`, `BOSS`, `BUFF`, `BUG`, `DROP`, `SOLO`, `VIP`, `PRO`...) khỏi hàm `expandAcronyms`.
  - Nâng cấp fallback `syllabifyForeignWord` theo Maximum Onset Principle chuẩn ($V_1 C_1 C_2 V_2 \to V_1 C_1 + C_2 V_2$) cho các từ ngoại lai lạ nằm ngoài từ điển.
- Bảo vệ an toàn luồng ONNX Runtime trong `VieNeuNanoOnnxEngine.kt`:
  - Khóa Mutex đồng bộ hóa chu trình tổng hợp `synthesizeInternal` với các thao tác `stop`, `pause`, và `idleUnloadJob`.
  - Kiểm tra `coroutineContext.ensureActive()` trước và sau từng giai đoạn ONNX (TextEncoder $\to$ DurationPredictor $\to$ VectorEstimator ODE steps $\to$ CodecDecoder).
  - Chấm dứt triệt để lỗi crash native C++ `SIGSEGV` (`SEGV_MAPERR`).

---

## 2. Requirements

### Functional
- [ ] Cập nhật `VieNeuPhonemizer.kt`:
  - Ánh xạ `rest.startsWith("x") -> { initial = "s"; rest = rest.substring(1) }`.
  - Ánh xạ phụ âm cuối `"c" to "k"`.
  - Xử lý vần `oanh`, `oach`.
  - Bổ sung acronym whitelist.
  - Cải tiến Maximum Onset Principle cho `syllabifyForeignWord`.
- [ ] Cập nhật `VieNeuNanoOnnxEngine.kt`:
  - Bổ sung `private val sessionMutex = Mutex()`.
  - Bao bọc `synthesizeInternal` và `unloadSessions()` bằng `sessionMutex.withLock`.
  - Thêm kiểm tra `coroutineContext.ensureActive()` trong vòng lặp Euler ODE 10 steps.

### Non-Functional (Safety & Stability)
- [ ] An toàn luồng: 0 xung đột race-condition giữa luồng synthesis và luồng dọn dẹp bộ nhớ.
- [ ] Ổn định native: Không có ngoại lệ SIGSEGV khi người dùng bấm Pause/Stop/Next liên tục.
- [ ] Độ trung thực ngữ âm: Các từ tiếng Việt có `x`, `c` cuối phát âm tròn vành rõ chữ 100%.

---

## 3. Implementation Steps

1. **Step 1: Tinh Chỉnh G2P Ngữ Âm Tiếng Việt (`VieNeuPhonemizer.kt`)**
   - Định tuyến phụ âm đầu: Thêm nhánh kiểm tra `x` gán `initial = "s"`.
   - Ánh xạ phụ âm cuối: Cập nhật bảng `finalConsonantMap` chuyển `c` thành `k`.
   - Cập nhật quy tắc âm đệm: Bổ sung logic xử lý cho vần `oanh` và `oach`.
   - Thêm `val READ_AS_WORD_ACRONYMS = setOf("FLAG", "BOSS", "BUFF", "BUG", "DROP", "SOLO", "VIP", "PRO", "TOP", "MID", "BOT", "MAP", "GAME", "AUTO")` để không tách rời từng chữ cái.

2. **Step 2: An Toàn Luồng ONNX Runtime (`VieNeuNanoOnnxEngine.kt`)**
   - Tích hợp `kotlinx.coroutines.sync.Mutex`.
   - Đồng bộ hóa các hàm `synthesize`, `stop`, `release` và `unloadSessions()`.
   - Tối ưu hóa việc ngắt sớm coroutine: Nếu coroutine bị cancel, lập tức giải phóng `OrtSession.Result` và thoát an toàn.

---

## 4. Files to Create/Modify

- `app/src/main/java/io/legado/app/model/tts/VieNeuPhonemizer.kt` - Sửa G2P ngữ âm tiếng Việt & acronym whitelist (Modify)
- `app/src/main/java/io/legado/app/model/tts/VieNeuNanoOnnxEngine.kt` - Mutex an toàn luồng & chống crash SIGSEGV (Modify)
- `app/src/test/java/io/legado/app/model/tts/VieNeuPhonemizerTest.kt` - Unit tests kiểm tra chuỗi IPA phonemes (Modify)

---

## 5. Test Criteria

- [ ] Phụ âm `x`: Các từ `xa`, `xem`, `xinh`, `xóm`, `xuất`, `dã xà`, `rất xa` sinh phoneme `'s'` (token 30).
- [ ] Phụ âm cuối `c`: `được` $\to$ `ɗˈyə6k`, `việc` $\to$ `vˈiɛ6k`, `các` $\to$ `kˈaːɜk`.
- [ ] Vần `oanh`/`oach`: Phát âm đúng ngữ âm không bị nuốt âm.
- [ ] Acronym whitelist: `FLAG`, `BOSS`, `BUFF` không bị spell-out thành từng chữ cái.
- [ ] Stress test ONNX: Bấm Stop/Pause 50 lần liên tục khi đang đọc không gây sập ứng dụng.

---
Next Phase: `phase-03-verification-and-release.md`
