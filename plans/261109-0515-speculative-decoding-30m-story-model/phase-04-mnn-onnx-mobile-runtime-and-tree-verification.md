# Phase 04: Dual-Format Mobile Export & Speculative Tree Runtime (MNN INT4 / ONNX INT8)

> **Mục tiêu:** Lượng tử hóa hỗn hợp (Mixed-Precision Quantization) toàn bộ mô hình **106.32M tham số ($d_{model}=1024, L=6$)** sang hai định dạng di động siêu nhẹ: **MNN Native Speculative Engine (Backbone INT4 Block-64 ~50.7 MB + 3 MTP Heads INT8 ~6.3 MB)** và **ONNX Runtime GenAI INT8 Fallback (~102 MB)**, kích hoạt bộ giải mã phỏng đoán Tree Verification ngay trên Android.

---

## 1. Chiến Lược Lượng Tử Hóa Hỗn Hợp Bảo Toàn Chất Lượng (Mixed-Precision AWQ)

Đối với mô hình dịch thuật quy mô ~106.32M tham số, nếu lượng tử hóa đồng loạt (Round-To-Nearest INT4) toàn bộ các lớp sẽ làm suy giảm chất lượng chọn từ Hán-Việt hiếm ở tầng đầu ra. Do đó, quy cách lượng tử hóa được phân tầng chính xác như sau:

| Thành phần mô hình | Số tham số | Chuẩn lượng tử hóa | Kích thước sau nén | Lý do kỹ thuật |
| :--- | :---: | :---: | :---: | :--- |
| **1. 6 Decoder Layers (Attention + SwiGLU)** | $66.45\text{ M}$ | **AWQ INT4 Block-64** (Asymmetric/Symmetric Group-64) | **~33.74 MB** | Chứa phần lớn phép nhân ma trận; AWQ bảo vệ 1% kênh kích hoạt quan trọng dựa trên 512 đoạn văn hiệu chuẩn đa thể loại. |
| **2. Tied Embedding & LM Head ($32.768 \times 1024$)** | $33.55\text{ M}$ | **INT4 Block-64** (Kèm FP16 Row/Group Scales) | **~16.92 MB** | Giữ tổng dung lượng toàn Backbone đúng chuẩn **~50.67 MB**, đồng thời bảo toàn độ phân giải vector nhúng cho 32.768 token. |
| **3. RMSNorm Weights (13 tầng Norm)** | $0.01\text{ M}$ | **FP16 Nguyên bản** | **~0.03 MB** | Không bao giờ lượng tử hóa tầng chuẩn hóa để tránh tràn số (numerical underflow/overflow). |
| **Tổng Backbone Dense (`llm.mnn.weight`)** | **$100.02\text{ M}$** | **Mixed INT4 Block-64 / FP16** | **~50.69 MB** | **Đạt chính xác mục tiêu ~50.7 MB trong Master Plan.** |
| **4. 3 MTP Speculative Heads ($d_{model}=1024$)** | $6.29\text{ M}$ | **INT8 Per-Channel** | **~6.30 MB** | Giữ chuẩn **INT8** cho 3 MTP Heads để phân phối xác suất Top-K của cây ứng viên không bị nhiễu, giữ nguyên $\tau \ge 2.65$. |
| **5. VPS-32k Binary Tokenizer (`tokenizer.mtok`)** | $32.768\text{ vocab}$ | **Trie Binary Format** | **~1.10 MB** | Nén toàn bộ 32.768 token (Hán + Âm tiết Việt + Từ ghép) dưới dạng cây tiền tố Double-Array Trie tốc độ tra cứu $O(1)$. |
| **TỔNG GÓI DELIVERABLE MNN (Giải nén)** | **$106.32\text{ M}$** | **MNN Speculative Package** | **~58.09 MB** | **Khi nén ZIP (`story-106m-spec-mnn.zip`) chỉ còn ~41.5 MB!** |

---

## 2. Tích Hợp Native Speculative Decoding Engine Của MNN C++

MNN C++ LLM Engine đã hỗ trợ sẵn kiến trúc giải mã phỏng đoán trong `transformers/llm/engine/src/speculative_decoding/`:
- **Cơ chế thực thi:**
  1. Nạp đồ thị chính `llm.mnn` (Backbone 100.02M INT4) và đồ thị phụ/nhánh `mtp_heads.mnn` (3 MTP Heads 6.29M INT8) dùng chung vùng nhớ `Embedding/LM_Head`.
  2. Trong mỗi bước giải mã, sau khi tầng Decoder thứ 6 xuất ra trạng thái ẩn $h_t^{(6)} \in \mathbb{R}^{1024}$, kernel C++ tính toán đồng thời token gốc $y_{t+1}$ và chạy 3 MTP Heads sinh ra cây ứng viên 12 nút.
  3. Ghép 12 nút ứng viên vào tensor đầu vào bước kế tiếp với `tree_attention_mask` (kích thước $12 \times (S + 12)$) và thực thi **1 lần gọi nhân ma trận duy nhất** trên ARM NEON (`sdot`/`udot` instructions) hoặc OpenCL GPU.
- **Tối ưu cấu hình `llm_config.json` cho Mobile Android:**
  ```json
  {
    "llm_model": "llm.mnn",
    "llm_weight": "llm.mnn.weight",
    "mtp_model": "mtp_heads.mnn",
    "tokenizer_file": "tokenizer.mtok",
    "backend_type": "cpu",
    "thread_num": 4,
    "precision": "low",
    "memory": "low",
    "speculative_type": "mtp_medusa",
    "draft_predict_length": 3,
    "tree_candidates": 12,
    "kvcache_quant": "int8",
    "max_new_tokens": 768,
    "reuse_kv": true
  }
  ```
  *(Lưu ý kỹ thuật: Trên các dòng chip Snapdragon/Dimensity hiện đại, thiết lập `thread_num = 4` bám vào 4 nhân Performance Cortex-A7xx/X-series kết hợp `precision = "low"` (FP16/INT8 kích hoạt) và `kvcache_quant = "int8"` cho tốc độ cao và ổn định hơn việc dùng 8 luồng hỗn hợp dính nhân tiết kiệm điện Cortex-A5xx).*

---

## 3. Đường Dẫn ONNX Runtime GenAI INT8 Fallback (Tương Thích 100%)

Để đảm bảo an toàn tuyệt đối trên mọi thiết bị hoặc khi người dùng chọn engine ONNX trong Legado, một gói **ONNX Runtime INT8** được xuất song song:
- **Kiến trúc xuất đồ thị kép (Dual-Subgraph ONNX):**
  1. `backbone_model_int8.onnx` (~96 MB) hoặc `backbone_model_int4.onnx` (~52 MB với toán tử `MatMulNBits` của ONNX Runtime 1.18+): Chứa 6 tầng Decoder + KV Cache `past_key_values` tĩnh/động.
  2. `mtp_draft_heads_int8.onnx` (~6.3 MB): Nhận trực tiếp `last_hidden_state` $[B, 1, 1024]$ và trả về 3 danh sách `top_k_ids` cho vị trí $t+2, t+3, t+4$.
- Tương thích trực tiếp với tầng `HachimiOnnxTranslator.kt` và `LocalAiEngineRepository.kt` hiện có trong dự án Legado Android mà không cần thay đổi kiến trúc JNI phức tạp.

---

## 4. Kiểm Định Sai Số Lượng Tử Hóa (Quantization Fidelity Gate)

Trước khi đóng gói phát hành sang Phase 05, mô hình sau lượng tử hóa bắt buộc phải vượt qua 3 cổng kiểm định tự động:
1. **Độ lệch Perplexity ($\Delta \text{PPL}$):** Mức tăng Perplexity của bản MNN INT4 Block-64 so với bản PyTorch FP16 gốc trên tập kiểm thử 9 thể loại phải **$\le 0.35$**.
2. **Độ tương đồng Token Top-1 (Top-1 Agreement Rate):** Tỷ lệ trùng khớp token đầu ra giữa bản INT4 và bản FP16 phải đạt **$\ge 94.5\%$**.
3. **Độ suy giảm điểm BLEU ($\Delta \text{BLEU}$):** Điểm SakreBLEU trên 500 đoạn văn kiểm thử không được giảm quá **$0.6$ điểm** so với mô hình FP16.

---

## 5. Tasks & Deliverables Phase 04

- [ ] **Task 4.1 (Hiệu chuẩn AWQ & Xuất MNN Speculative Package):** Viết script `tools/export_106m_speculative_mnn.py` thực hiện hiệu chuẩn AWQ trên 512 mẫu đa thể loại, xuất `llm.mnn`, `llm.mnn.weight` (~50.7 MB INT4 Block-64), `mtp_heads.mnn` (~6.3 MB INT8) và `llm_config.json`.
- [ ] **Task 4.2 (Xuất ONNX Runtime Fallback):** Viết script `tools/export_106m_onnx_genai.py` xuất đồ thị ONNX với toán tử `MatMulNBits` (INT4/INT8) kèm `genai_config.json` cho đường dẫn dự phòng.
- [ ] **Task 4.3 (Kiểm định độ chính xác sau lượng tử hóa):** Viết script `tools/verify_quantized_fidelity.py` đối chiếu trực tiếp logit và bản dịch giữa PyTorch FP16, MNN INT4 và ONNX INT8.
- [ ] **Task 4.4 (Đóng gói Deliverable & Manifest):** Nén gói phát hành chuẩn `data/models/story-106m-spec-mnn.zip` (~41.5 MB), tính toán mã băm `SHA-256` và tạo file `manifest.json` phục vụ tải xuống/cập nhật trong Legado.
