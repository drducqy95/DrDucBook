# Phase 03: Multi-Token Prediction (MTP) & Speculative Heads Training ($d_{model}=1024$)

> **Mục tiêu:** Tích hợp **3 nhánh Multi-Token Prediction (MTP / Medusa ResBlock Draft Heads)** với kích thước ẩn chuẩn **$d_{model}=1024$ (6.29M tham số)** trên đỉnh Backbone 100.02M đã được hợp nhất ở Phase 02, nâng tổng quy mô toàn mạng lên **~106.32M tham số**, tận dụng sức mạnh của VPS-32k Tokenizer để dự đoán trước **3 – 4 âm tiết/từ ghép tiếng Việt nguyên khối trong 1 bước duy nhất**.

---

## 1. Sự Kết Hợp Cộng Hưởng Giữa VPS-32k Tokenizer Và MTP Heads

### 1.1. Điểm nghẽn của Speculative Decoding trên Tokenizer đa ngôn ngữ thông thường:
Trong các mô hình dùng BPE byte-fallback (như Qwen hoặc Llama):
- Một từ tiếng Việt có dấu thường bị tách thành 2–3 mảnh subword/byte (ví dụ: `"nghiêng"` $\rightarrow$ `["ngh", "iê", "ng"]`).
- Khi 3 MTP Heads dự đoán trước 3 tokens, thực chất mô hình chỉ mới ghép xong **1 từ đơn lẻ**, khiến tốc độ sinh văn bản thực tế tính theo từ/giây không tăng đáng kể.

### 1.2. Đột phá tốc độ khi kết hợp VPS-32k Tokenizer + 3 MTP Heads:
Với bảng từ vựng **VPS-32k** (8.500 âm tiết nguyên khối + 4.000 từ ghép cao tần):
- Mỗi token được dự đoán bởi LM Head chính và 3 MTP Heads là **một âm tiết hoàn chỉnh hoặc cả một cụm từ ghép 2–3 chữ**:
  - **LM Head 0 (Backbone chính):** Sinh token ` ĠTriệu` (hoặc từ ghép ` Ġluân_hồi`)
  - **MTP Head 1 ($t+2$):** Dự đoán ` ĠKỳ`
  - **MTP Head 2 ($t+3$):** Dự đoán ` Ġcảm`
  - **MTP Head 3 ($t+4$):** Dự đoán ` Ġthấy`
- **Chỉ trong 1 bước Forward Pass duy nhất**, mô hình xuất ra trọn vẹn cụm **4–6 âm tiết có nghĩa: `"Triệu Kỳ cảm thấy"`**!
- Đặc biệt trong tiếng Việt, các từ ghép Hán-Việt và hư từ liên kết (`cảm thấy`, `không gian`, `bất khả tư nghị`, `hít sâu một hơi`, `nhíu mày nói`) có xác suất chuyển tiếp có điều kiện $P(y_{t+k} \mid y_{t+k-1})$ cực cao ($\ge 0.85$), giúp **tỷ lệ chấp nhận cây phỏng đoán (Tree Acceptance Rate)** vượt xa tiếng Anh.

---

## 2. Kiến Trúc Toán Học MTP Heads Ở Kích Thước $d_{model} = 1024$

### 2.1. Cấu trúc khối Gated-Residual MTP Head (Tối ưu cho $d_{model}=1024$):
Để dự đoán chính xác vị trí $t+k+1$ ($k \in \{1, 2, 3\}$) mà không làm phình dung lượng mô hình, mỗi MTP Head thứ $k$ được thiết kế dưới dạng một khối **Pre-Norm Residual Block có điều kiện chuỗi (Sequential Context-Aware ResBlock)**:

$$z_t^{(k)} = \text{RMSNorm}_k\left(h_t^{(L)} + \alpha_k \cdot E(y_{t+k-1})\right)$$
$$h_t^{(k)} = z_t^{(k)} + W_{k,2} \left(\text{SiLU}\left(W_{k,1} z_t^{(k)}\right)\right)$$
$$\text{logits}_{t+k+1} = W_{LM} \cdot h_t^{(k)}$$

Trong đó:
- $h_t^{(L)} \in \mathbb{R}^{1024}$: Vector trạng thái ẩn tại bước $t$ từ tầng thứ $L=6$ của Backbone.
- $E(y_{t+k-1}) \in \mathbb{R}^{1024}$: Vector nhúng của token vừa được chọn ở nhánh trước đó (tra cứu trực tiếp từ Tied Embedding Table mà không tốn thêm tham số), nhân với hệ số học được $\alpha_k \in \mathbb{R}$ (khởi tạo $\alpha_k = 0.2$) để truyền thông tin phụ thuộc giữa các từ liền kề.
- $W_{k,1}, W_{k,2} \in \mathbb{R}^{1024 \times 1024}$: Hai ma trận biến đổi tuyến tính của Head thứ $k$ (khởi tạo $W_{k,2} = \mathbf{0}$ theo chuẩn Zero-Init để ngay từ epoch đầu tiên $h_t^{(k)} = z_t^{(k)}$, giúp hội tụ tức thì).
- $W_{LM} \in \mathbb{R}^{32768 \times 1024}$: Dùng chung hoàn toàn ma trận chiếu **Tied LM Head** của Backbone (0 tham số phát sinh cho tầng phân loại 32.768 từ vựng).

### 2.2. Kiểm toán tham số và dung lượng của 3 MTP Heads ($d_{model}=1024$):
- **Tham số trên mỗi MTP Head:**
  $$2 \times (1024 \times 1024) \text{ [Ma trận } W_{k,1}, W_{k,2}\text{]} + 1024 \text{ [RMSNorm]} = 2.098.176 \text{ tham số} \approx \mathbf{2.10\text{M params}}$$
- **Tổng tham số cả 3 MTP Heads:**
  $$3 \times 2.098.176 = \mathbf{6.294.528 \text{ tham số}} \approx \mathbf{6.29\text{M params}}$$
- **Dung lượng lưu trữ:**
  - Ở định dạng **FP16:** $6.294.528 \times 2\text{ bytes} \approx \mathbf{12.59\text{ MB}}$.
  - Ở định dạng **INT8 (Chuẩn đóng gói Mobile Phase 04):** $6.294.528 \times 1\text{ byte} \approx \mathbf{6.30\text{ MB}}$ (đảm bảo giữ trọn vẹn độ chính xác phân phối xác suất top-k ứng viên).

---

## 3. Chiến Lược Huấn Luyện Liên Hợp & Tự Chưng Cất (Self-Distillation Loss)

1. **Đóng băng 100% Backbone 100.02M:** Giữ nguyên toàn bộ trọng số của Backbone đã hợp nhất ở Phase 02 ($\nabla_{\theta_{backbone}} \mathcal{L} = 0$) để bảo toàn tuyệt đối chất lượng dịch thuật của LM Head chính.
2. **Hàm mất mát kết hợp Ground-Truth & Self-Distillation:**
   Nếu chỉ huấn luyện MTP Heads trên nhãn cứng (hard label) của tập dữ liệu, các head sẽ khó khớp với phân phối xác suất thực tế của chính Backbone khi giải mã Greedy/Tree. Do đó, hàm mất mát của mỗi Head $k \in \{1, 2, 3\}$ kết hợp giữa **Cross-Entropy nhãn thực** và **KL-Divergence với phân phối của chính Backbone tại bước $t+k$**:
   $$\mathcal{L}_{MTP} = \sum_{k=1}^{3} \lambda_k \left[ (1 - \beta) \cdot \mathcal{L}_{CE}\left(p_t^{(k)}, y_{t+k+1}\right) + \beta \cdot T^2 \cdot D_{KL}\left(p_{t+k}^{(0)}(T) \,\parallel\, p_t^{(k)}(T)\right) \right]$$
   - Trọng số suy giảm theo khoảng cách tương lai: $\lambda_1 = 0.8, \lambda_2 = 0.6, \lambda_3 = 0.4$.
   - Hệ số pha trộn Self-Distillation: $\beta = 0.5$, nhiệt độ làm mềm $T = 2.0$.
3. **Cấu trúc Cây Xác Thực Tối Ưu (Sparse Candidate Tree Topology):**
   - Thay vì duyệt tổ hợp đầy đủ $k^3$ nhánh gây nặng bộ nhớ, thiết lập cây ứng viên tĩnh gọn nhẹ gồm **$M = 12$ nút (nodes)** trên mỗi bước xác thực:
     - Cấp 1 (Head 1): Lấy Top-3 ứng viên có xác suất cao nhất.
     - Cấp 2 (Head 2): Mở rộng Top-2 cho ứng viên số 1 của Cấp 1, và Top-1 cho ứng viên số 2, 3 (tổng 4 nút).
     - Cấp 3 (Head 3): Mở rộng Top-2 cho nhánh dẫn đầu và Top-1 cho 2 nhánh kế tiếp (tổng 4 nút).
   - Toàn bộ $12$ nút ứng viên được ghép nối vào cuối chuỗi hiện tại và đi qua Backbone **trong đúng 1 lần gọi nhân ma trận (1 Forward Pass)** nhờ ma trận mặt nạ chú ý hình cây (**2D Tree-Attention Mask**).

---

## 4. Chỉ Số Nghiệm Thu MTP Heads (Acceptance Metrics)

- **Tỷ lệ chấp nhận theo từng cấp ($\alpha_k$):**
  - Head 1 ($t+2$): $\alpha_1 \ge 82\%$
  - Head 2 ($t+3$): $\alpha_2 \ge 72\%$
  - Head 3 ($t+4$): $\alpha_3 \ge 62\%$
- **Hệ số tăng tốc bước giải mã trung bình (Mean Accepted Tokens per Step $\tau$):**
  $$\tau = 1 + \alpha_1 + \alpha_1 \alpha_2 + \alpha_1 \alpha_2 \alpha_3 \ge \mathbf{2.65 - 2.95 \text{ tokens / step}}$$
- **Bảo toàn chất lượng 100% (Lossless Decoding):** Với thuật toán Exact Tree Verification (so khớp trực tiếp với $\arg\max$ của Backbone chính tại từng nút trong cây), chuỗi văn bản đầu ra **giống hệt 100%** so với giải mã Autoregressive từng từ một, hoàn toàn không làm giảm điểm BLEU hay chất lượng văn phong.

---

## 5. Tasks & Deliverables Phase 03

- [ ] **Task 3.1 (Hiện thực hóa MTP Heads & Tree Attention):** Viết module `tools/modeling_mtp_106m.py` tích hợp 3 khối `GatedMedusaResBlock` ($d_{model}=1024$) và bộ dựng `build_sparse_tree_attention_mask(tree_indices)` cho cây 12 nút.
- [ ] **Task 3.2 (Huấn luyện Self-Distillation MTP Heads):** Viết script `tools/train_mtp_heads_106m.py` đóng băng Backbone 100.02M và huấn luyện 3 MTP Heads (6.29M params) trên 60.000 mẫu song ngữ trong 6 Epochs (`lr = 5e-4`, AdamW, thời gian chạy chỉ ~45 phút trên GPU T4/L4 do không cần tính backward qua 6 tầng Backbone).
- [ ] **Task 3.3 (Đo lường Acceptance Rate & Tối ưu cấu trúc cây):** Viết script `tools/eval_mtp_acceptance.py` chạy thực nghiệm trên 4 thể loại truyện, tìm cấu hình nhánh cây Sparse Tree cho hệ số $\tau / \text{FLOPs}$ cao nhất và xuất file cấu hình `medusa_tree_config.json`.
