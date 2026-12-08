# Phase 01: VPS-32k Tokenizer & $d_{model}=1024$ Architecture Setup

> **Mục tiêu:** Xây dựng bộ **VPS-32k Tokenizer** ($2^{15} = 32.768$ tokens) chuẩn hóa bao phủ 100% tiếng Hán (8.105 Giản thể + 9.495 Phồn thể) + Đầy đủ không gian Âm vị học Tiếng Việt (8.500 âm tiết nguyên khối + 4.000 từ ghép cao tần) và thiết lập topology mạng Decoder-only **$d_{model} = 1024, L=6$ layers (~106.32M tham số, dung lượng Backbone INT4 ~50.7 MB)**.

---

## 1. Chi Tiết Topology Mạng $d_{model} = 1024$ ($L=6$ Layers)

### 1.1. Cấu hình siêu tham số (Hyperparameters) chuẩn hóa:
- **Kiến trúc cơ sở:** Pre-Norm Decoder-only Transformer với Prefix-LM Attention cho tác vụ dịch thuật.
- **Kích thước ẩn ($d_{model}$):** $1024$ (Tăng gấp đôi không gian biểu diễn ngữ nghĩa so với cấu hình $512$, chia hết hoàn hảo cho $head\_dim = 64$).
- **Số lớp Decoder ($L$):** $6$ layers.
- **Kích thước trung gian ($d_{ff}$ - SwiGLU):** $2752$ ($\approx \frac{8}{3} \times 1024$, làm tròn thành $43 \times 64$ để tối ưu hóa căn chỉnh bộ nhớ SIMD/NEON 64-byte).
- **Cơ chế Attention (Grouped-Query Attention - GQA):**
  - Số Query Heads ($n_q$): $16$ heads ($head\_dim = 64$).
  - Số Key/Value Heads ($n_{kv}$): $4$ heads ($head\_dim = 64$).
  - Tỷ lệ GQA $4:1$ giúp giảm **75% dung lượng KV Cache** và băng thông đọc bộ nhớ trong pha sinh từ (Decoding), đồng thời giữ nguyên năng lực trích xuất ngữ nghĩa đa chiều của 16 Query heads.
- **Tied Word Embeddings:** Ma trận chiếu đầu ra LM Head ($W_{LM}$) dùng chung hoàn toàn trọng số với Embedding Table ($E \in \mathbb{R}^{32768 \times 1024}$), tiết kiệm ngay $33.55\text{M}$ tham số.
- **Positional Encoding & Normalization:**
  - **RoPE (Rotary Position Embedding):** $\theta = 10000.0$, chiều dài ngữ cảnh tối đa `max_position_embeddings = 2048`.
  - **RMSNorm:** $\epsilon = 1\times 10^{-6}$, không sử dụng bias tuyến tính (`bias = False` ở toàn bộ các lớp `q_proj, k_proj, v_proj, o_proj, gate_proj, up_proj, down_proj`).
- **3 MTP Speculative Draft Heads:** Đặt trên đỉnh trạng thái ẩn $h_t^{(6)}$ của tầng Decoder cuối cùng, dự đoán song song các vị trí $t+2, t+3, t+4$.

### 1.2. Bảng kiểm toán chi tiết tham số (Exact Parameter Audit):

| Thành phần mạng | Công thức tính toán chính xác | Số tham số (Chính xác) | Quy đổi (Triệu) |
| :--- | :--- | :---: | :---: |
| **1. Tied Embedding Table & LM Head** | $32.768 \times 1024$ | $33.554.432$ | **33.55 M** |
| **2. 6 Layers Self-Attention (GQA 16:4)** | $6 \times [1024 \times (16 + 4 + 4 + 16) \times 64]$ | $15.728.640$ | **15.73 M** |
| **3. 6 Layers SwiGLU Feed-Forward** | $6 \times [3 \times 1024 \times 2752]$ | $50.724.864$ | **50.72 M** |
| **4. 6 Layers RMSNorms + Final Norm** | $(6 \times 2 \times 1024) + 1024$ | $13.312$ | **0.01 M** |
| **Tổng Tham Số Backbone Dense** | $(1) + (2) + (3) + (4)$ | **$100.021.248$** | **100.02 M** |
| **5. 3 MTP Speculative ResBlock Heads** | $3 \times [2 \times (1024 \times 1024) + 1024 \text{ (RMSNorm)}]$ | $6.294.528$ | **6.29 M** |
| **TỔNG THAM SỐ TOÀN MẠNG (BACKBONE + MTP)** | **Backbone + 3 MTP Heads** | **$106.315.776$** | **~106.32 M** |

### 1.3. Phân bổ bộ nhớ & Hiệu năng phần cứng di động:
- **Dung lượng Backbone INT4 Block-64:**
  - Phần trọng số 4-bit: $100.02\text{M} \times 0.5\text{ byte} \approx 47.69\text{ MB}$.
  - Phần hệ số tỷ lệ (FP16 Scales cho mỗi block 64 trọng số): $\frac{100.02\text{M}}{64} \times 2\text{ bytes} \approx 2.98\text{ MB}$.
  - **Tổng Backbone INT4:** **~50.67 MB** (khớp chính xác mốc ~50.7 MB).
- **Dung lượng 3 MTP Heads INT8:** $6.29\text{M} \times 1\text{ byte} + \text{Scales} \approx \textbf{6.30 MB}$.
- **Dung lượng KV Cache (tại chuỗi dài $S = 1024$ tokens, FP16):**
  $$\text{KV Cache} = 2 \times L \times n_{kv} \times d_h \times S \times 2\text{ bytes} = 2 \times 6 \times 4 \times 64 \times 1024 \times 2 = \mathbf{6.29\text{ MB}}$$
  *(Nếu bật KV Cache INT8 trong MNN, dung lượng giảm xuống chỉ còn **3.15 MB**).*
- **Đỉnh RAM hoạt động (Working RAM trên Android):** **< 260 MB** (gồm ~57 MB trọng số mmap + ~6.3 MB KV Cache + ~85 MB vùng đệm kích hoạt thực thi OpenCL/NEON + overhead runtime).
- **Độ trễ băng thông bộ nhớ (Memory Bandwidth Latency):** Trên chuẩn RAM LPDDR4X/LPDDR5 phổ thông (băng thông thực tế 25–45 GB/s), việc đọc ~50.7 MB trọng số chỉ mất **~1.1 – 1.5 ms / bước giải mã**.

---

## 2. Quy Cách Thiết Kế Bảng Từ Vựng VPS-32k ($2^{15} = 32.768$ Tokens)

Bộ từ vựng **VPS-32k (Vietnamese Phonological Syllable & CJK Unified 32k)** loại bỏ hoàn toàn nhược điểm chia cắt âm tiết của BPE đa ngôn ngữ thông thường:

### 2.1. Phân bổ chi tiết 32.768 Token IDs:

| Dải Token ID | Nhóm Từ Vựng | Số Lượng | Quy tắc xây dựng & Ý nghĩa kỹ thuật |
| :--- | :--- | :---: | :--- |
| **`0 – 63`** | **Special & Control Tokens** | $64$ | `<|pad|>`, `<|bos|>`, `<|eos|>`, `<|src_zh|>`, `<|tgt_vi|>`, `<|glossary|>`, `<|ctx|>`, `<|sep|>`, `<|para|>`, `\n`, cùng 54 token dự phòng định dạng. |
| **`64 – 17.663`** | **Chữ Hán Nguyên Khối (Giản + Phồn)** | $17.600$ | **8.105 chữ Giản thể** (Bảng chữ Hán quy phạm thông dụng cấp 1, 2, 3 của Quốc vụ viện TQ) + **9.495 chữ Phồn thể & chữ Hán cổ đặc thù** (Big5, HKSCS, điển tịch tu tiên/hồng hoang như `炁`, `箓`, `鼎`, `魇`). Đảm bảo **1 chữ Hán = đúng 1 Token**. |
| **`17.664 – 26.163`** | **Âm Tiết Tiếng Việt Nguyên Khối** | $8.500$ | Bao phủ 100% âm tiết tiếng Việt hợp lệ theo chuẩn Unicode dựng sẵn **NFC** (cả dạng viết thường có dấu cách tiền tố ` Ġnghiêng`, viết hoa chữ cái đầu ` ĠTrương`, và đứng đầu câu không dấu cách). Đảm bảo **1 âm tiết tiếng Việt = đúng 1 Token**. |
| **`26.164 – 30.163`** | **Từ Ghép Tiểu Thuyết Cao Tần** | $4.000$ | Nén các từ ghép Hán-Việt & cụm từ tiểu thuyết 2–4 âm tiết xuất hiện tần suất cao nhất trong 9 bộ truyện (` Ġtu_vi`, ` Ġcảnh_giới`, ` Ġkhông_gian`, ` Ġchủ_thần`, ` Ġlinh_hồn`, ` Ġhuyết_mạch`, ` Ġthiên_kiếp`, ` Ġpháp_bảo`...) thành **1 token duy nhất**. |
| **`30.164 – 32.767`** | **Latin, Romanji, Số, Dấu Câu & Byte Fallback** | $2.604$ | 256 byte fallback (`<0x00>` – `<0xFF>`) đảm bảo không bao giờ sinh `<unk>`, các chữ số `0-999`, dấu câu Trung/Việt (`“`, `”`, `「`, `」`, `—`, `…`) và các gốc từ Romanji/English thông dụng trong truyện Đồng nhân (`Bankai`, `Sharingan`, `Zanpakuto`, `Chakra`, `Level`, `Skill`). |
| **TỔNG CỘNG** | **Toàn bộ Không gian Từ vựng VPS-32k** | **$32.768$** | **Chia hết cho $64$ và $512$, tối ưu tuyệt đối cho nhân ma trận GPU/NPU.** |

### 2.2. Quy tắc chuẩn hóa tiền xử lý (Pre-tokenization Rules):
1. **Unicode Normalization:** Bắt buộc ép chuẩn **NFC (Canonical Decomposition, followed by Canonical Composition)** trước khi tách từ để tránh tách rời dấu thanh tiếng Việt.
2. **CJK Character Isolation:** Mọi ký tự thuộc dải Unicode CJK Unified Ideographs (`U+4E00` – `U+9FFF`, `U+3400` – `U+4DBF`) được tách độc lập từng chữ để ánh xạ 1:1 vào dải ID `64 – 17.663`.
3. **Greedy Compound Matching cho Tiếng Việt:** Khi mã hóa văn bản đích tiếng Việt trong quá trình huấn luyện, ưu tiên khớp từ ghép dài nhất trong nhóm $4.000$ từ ghép cao tần trước, nếu không khớp mới lùi về âm tiết đơn trong nhóm $8.500$ âm tiết. Nhờ đó tỷ lệ nén đạt **$0.82 - 1.06$ tokens / âm tiết tiếng Việt** (thậm chí ngắn hơn số từ đơn thực tế).

---

## 3. Cấu Hình Định Dạng Prompt Dịch Thuật Chuẩn (Prefix-LM Format)

Để mô hình $106.32\text{M}$ không lãng phí dung lượng học các câu lệnh hội thoại rườm rà, định dạng đầu vào/đầu ra được cố định tinh gọn như sau:

```text
<|bos|><|glossary|>主神=Chủ Thần;轮回者=Luân Hồi Giả<|ctx|>Ánh sáng trắng dịu nhẹ bao phủ lấy toàn bộ quảng trường.<|src_zh|>赵奇睁开双眼，发现自己正站在一个巨大的光球下方。<|tgt_vi|>Triệu Kỳ mở bừng hai mắt, phát hiện bản thân đang đứng ngay bên dưới một quả cầu ánh sáng khổng lồ.<|eos|>
```

- Trong pha suy luận, Attention Mask cho phép toàn bộ phần `<|bos|>...<|tgt_vi|>` chú ý hai chiều hoặc nhân quả liền mạch (Prefill), và chỉ tính hàm mất mát Cross-Entropy trên các token nằm sau `<|tgt_vi|>`.

---

## 4. Tasks & Deliverables Phase 01

- [ ] **Task 1.1 (Xây dựng VPS-32k Tokenizer):** Viết script `tools/build_vps_32k_tokenizer.py` tổng hợp danh mục 17.600 chữ Hán (Giản/Phồn), sinh tự động bảng âm vị học tiếng Việt chuẩn NFC + quét tần suất N-gram trên 9 bộ tiểu thuyết để trích xuất 4.000 từ ghép cao tần; xuất ra `tokenizer.json` (HuggingFace format) và `tokenizer.mtok` (MNN binary format).
- [ ] **Task 1.2 (Kiểm định độ phủ & tỷ lệ nén):** Viết script `tools/verify_vps_32k_coverage.py` chạy kiểm thử trên 9 bộ tiểu thuyết (~120 MB):
  - Xác nhận tỷ lệ `<unk>` bằng **$0.00\%$**.
  - Xác nhận tỷ lệ nén tiếng Trung đạt đúng **$1.00$ token/chữ Hán** và tiếng Việt đạt **$\le 1.06$ tokens/từ đơn** (hoặc $\approx 0.88$ tokens/âm tiết khi tính gộp từ ghép).
- [ ] **Task 1.3 (Hiện thực hóa kiến trúc mạng 106.32M):** Viết module `tools/modeling_tiny_story_106m.py` định nghĩa lớp `TinyStory106MConfig` và `TinyStory106MForCausalLM` ($d_{model}=1024, L=6, d_{ff}=2752, n_q=16, n_{kv}=4, \text{vocab}=32768$) với Tied Word Embeddings, RoPE và SDPA/FlashAttention-2.
- [ ] **Task 1.4 (Unit Test & Kiểm toán Tensor):** Chạy script kiểm tra forward/backward pass giả lập, xác nhận tổng tham số Backbone đúng **$100.021.248$** (và **$106.315.776$** khi bật 3 MTP Heads), kiểm tra xuất thử nghiệm dummy ONNX/TorchScript không phát sinh toán tử động gây lỗi trên mobile.
