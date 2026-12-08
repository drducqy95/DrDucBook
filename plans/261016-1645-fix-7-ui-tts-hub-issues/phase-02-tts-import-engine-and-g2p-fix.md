# PHASE 02 — KHẮC PHỤC LỖI NHẬP MODEL TTS & BỘ LUẬN ÂM ĐA NGỮ G2P

> **Mục tiêu:**
> 1. Sửa lỗi trích xuất tensor âm thanh trong `PiperDirectOnnxEngine` bằng `FloatBuffer` native, loại bỏ triệt để lỗi casting và audio rỗng.
> 2. Khắc phục xung đột ưu tiên trong `CascadingG2pFrontend`: Ngăn chặn Tier 3b (English Rule LTS) nuốt chửng các từ tiếng Việt không dấu.
> 3. Chuẩn hóa câu kiểm tra thử (`PROBE_TEXT`) có dấu tiếng Việt chuẩn và ghi log chẩn đoán chi tiết trong `LocalTtsModelImporter`.

---

## 1. NGUYÊN NHÂN GỐC RỄ & PHÂN TÍCH KỸ THUẬT

### A. Lỗi ép kiểu mảng Tensor trong `PiperDirectOnnxEngine`
- `PiperDirectOnnxEngine.kt:181`:
  ```kotlin
  val outputValue = outputs[0].value
  samples = extractAudioSamples(outputValue)
  ```
  Hàm `extractAudioSamples` chỉ kiểm tra `Array<*>` và `FloatArray`. Trong ONNX Runtime Java, khi model Piper VITS trả về tensor dạng `[1, 1, samples]`, `outputs[0]` là một `OnnxTensor`. Việc gọi `.value` ép runtime phải copy tensor thành mảng Java nhiều chiều (`Array<Array<FloatArray>>`), dễ sinh mảng rỗng `FloatArray(0)` nếu chiều tensor lệch.
- **Giải pháp chuẩn:** Đọc trực tiếp bộ nhớ native thông qua `(outputs[0] as? OnnxTensor)?.floatBuffer`:
  ```kotlin
  val tensor = outputs[0] as? OnnxTensor
  if (tensor != null) {
      val fb = tensor.floatBuffer
      val arr = FloatArray(fb.remaining())
      fb.get(arr)
      arr
  }
  ```

### B. Xung đột G2P trong `CascadingG2pFrontend`
- `CascadingG2pFrontend.kt:124`:
  ```kotlin
  // Tier 3b: English Rule-based Letter-to-Sound check
  if (word.length >= 2 && word.all { it in 'a'..'z' }) {
      EnglishRuleG2pEngine.phonemize(word)?.let { return it }
  }
  ```
  Khi từ đưa vào là `"xin"`, `"chao"`, `"toi"`, `"di"` (các từ tiếng Việt không dấu):
  Vì toàn bộ ký tự nằm trong `'a'..'z'`, `EnglishRuleG2pEngine.phonemize(word)` luôn trả về âm vị tiếng Anh (ví dụ `/z/ /ih/ /n/`) thay vì để chuyển xuống Tier 5 (`phonemizeVietnameseSyllable`).
  Khi các phoneme tiếng Anh lạ này đưa vào Model Piper Tiếng Việt (chỉ có bảng âm vị tiếng Việt), model không tìm thấy phoneme ID tương ứng và bỏ qua hoặc sinh audio rỗng!
- **Giải pháp:**
  1. Chỉ áp dụng `EnglishRuleG2pEngine` khi từ chứa các đặc trưng ngữ âm tiếng Anh rõ rệt (hậu tố `-tion`, `-sion`, `-ing`, `-ed`, `-ly`, `-ment`, `-ness`, phụ âm ghép `sh`, `th`, `wh`, `ck`, hoặc các nguyên âm đôi tiếng Anh `ee`, `oo`, `ea`), hoặc nếu không phải là một âm tiết tiếng Việt hợp lệ (`isValidVietnameseSyllable`).
  2. Đưa Tier 5 (Native Vietnamese phonemizer) lên kiểm tra trước hoặc hỗ trợ fallback thông minh nếu model đích là tiếng Việt.

### C. `PROBE_TEXT` & Validation trong `LocalTtsModelImporter`
- `LocalTtsModelImporter.kt:563` đang dùng `PROBE_TEXT = "Xin chao."` không dấu.
- Cần đổi thành tiếng Việt có dấu chuẩn xác: `PROBE_TEXT = "Xin chào bạn đọc."`
- Trong `validateProbeSamples`, ghi log chi tiết:
  ```kotlin
  internal fun validateProbeSamples(samples: FloatArray) {
      android.util.Log.i("LocalTtsImporter", "Probe samples count: ${samples.size}, maxAbs=${samples.maxOfOrNull { kotlin.math.abs(it) } ?: 0f}")
      if (samples.isEmpty() || samples.all { it == 0f } || samples.any { !it.isFinite() }) {
          throw IOException("Model TTS không vượt qua kiểm tra tổng hợp thử (samples=${samples.size})")
      }
  }
  ```

---

## 2. KẾ HOẠCH TRIỂN KHAI CHI TIẾT

1. **Cập nhật `PiperDirectOnnxEngine.kt`:**
   - Thay thế cơ chế trích xuất audio bằng `tensor.floatBuffer`.
   - Bổ sung log số lượng sample âm thanh tổng hợp được.
2. **Cập nhật `CascadingG2pFrontend.kt`:**
   - Bổ sung hàm kiểm tra đặc trưng tiếng Anh `looksLikeEnglishWord(word)` thay vì chỉ kiểm tra `all { it in 'a'..'z' }`.
   - Đảm bảo các âm tiết tiếng Việt phổ thông không dấu (`xin`, `chao`, `nguyen`, `nam`, `viet`,...) được nhận diện chính xác là âm vị tiếng Việt.
3. **Cập nhật `LocalTtsModelImporter.kt`:**
   - Đổi `PROBE_TEXT` thành `"Xin chào bạn đọc."`
   - Bổ sung log chẩn đoán chi tiết trong `probeRuntime` và `validateProbeSamples`.
4. **Kiểm thử trực tiếp trên LDPlayer:**
   - Import file `legado-tts-piper-ngochuyennew-20260721.zip`.
   - Xác nhận logcat báo `probeRuntime validated successfully!` và model xuất hiện trong danh sách sẵn sàng đọc.

---

## 3. TIÊU CHÍ NGHIỆM THU (ACCEPTANCE CRITERIA)

1. [ ] Import thành công gói model Piper TTS (ví dụ Ngọc Huyền / Vivos) từ file zip trên thiết bị/giả lập mà không còn gặp lỗi `IOException: Model TTS không vượt qua kiểm tra tổng hợp thử`.
2. [ ] Bộ luận âm `CascadingG2pFrontend` phân biệt chính xác từ tiếng Việt và tiếng Anh, không làm méo âm các từ tiếng Việt không dấu.
3. [ ] Các bài kiểm thử đơn vị `PiperLiveSynthesisTest` và `LocalTtsModelImporterTest` vượt qua 100%.
