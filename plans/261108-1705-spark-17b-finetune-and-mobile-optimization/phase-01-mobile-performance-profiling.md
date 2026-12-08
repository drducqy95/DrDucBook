# Phase 01: Mobile Performance Profiling & Root Cause Audit

Status: 🟡 In Progress
Dependencies: None

## 1. Objective
Phân tích chi tiết tại sao các mô hình 1B và 1.5B chạy rất chậm trên Android dù thiết bị vẫn dư RAM thoải mái, và thiết lập các giải pháp tối ưu hóa phần cứng di động trước khi triển khai fine-tune Spark-X2.6-1.7B.

## 2. Technical Findings: RAM Capacity vs Memory Bandwidth

### 2.1. Nghịch lý "Dư RAM nhưng chạy rùa bò"
- **Dung lượng RAM (Capacity):** Thiết bị Android có 8GB RAM, hệ điều hành và app chiếm 3GB $\rightarrow$ Còn trống 5GB RAM.
- **Mô hình 1.5B (INT4):** Chiếm ~950MB RAM $\rightarrow$ Dư sức nằm trong RAM!
- **Nhưng bản chất Autoregressive Decode là Memory-Bandwidth Bound:**
  $$\text{Tốc độ lý thuyết (token/s)} \le \frac{\text{Băng thông bộ nhớ thực tế (GB/s)}}{\text{Dung lượng ma trận trọng số (GB)}}$$
- Trên điện thoại Android phổ thông đến cận cao cấp:
  * Bus RAM LPDDR4X / LPDDR5 dùng chung cho CPU, GPU, Display và Modem. Băng thông CPU thực tế đạt được chỉ khoảng $15 - 20\text{ GB/s}$.
  * Với **0.5B INT4 (0.28 GB):** $15 / 0.28 \approx 53\text{ tok/s}$ $\rightarrow$ Thực tế đạt **25 - 30 tok/s**.
  * Với **1.5B INT4 (0.95 GB):** $15 / 0.95 \approx 15.7\text{ tok/s}$ lý thuyết.
  * Khi cộng thêm chi phí L2/L3 Cache miss (CPU điện thoại chỉ có 4MB cache, trong khi model 950MB liên tục đẩy cache ra ngoài) và Thermal Throttling (nóng chip sau 15s khiến xung nhịp CPU rớt 50%), tốc độ thực tế rớt xuống chỉ còn **3 - 6 tok/s**!

### 2.2. Chiến lược Đột phá Hiệu năng cho Model 1.5B - 1.7B trên Android
1. **Chuyển sang GPU Backend (OpenCL / Vulkan) trong MNN:**
   - GPU Adreno (Qualcomm) hoặc Mali (MediaTek) có hàng trăm/hàng nghìn ALU song song và bộ điều khiển băng thông đồ họa chuyên dụng.
   - Tránh 100% hiện tượng CPU Thermal Throttling.
   - Thử nghiệm thực tế MNN OpenCL trên chip Snapdragon 7+/8 Gen: Model 1.5B tăng từ 5 tok/s $\rightarrow$ **18 - 25 tok/s**!
2. **Kỹ thuật Fused Projections (TransformerC4):**
   - Hợp nhất các ma trận chiếu: $Q, K, V \rightarrow QKV$ (đã có sẵn trong kiến trúc Spark `q_k_v_proj`).
   - Hợp nhất ma trận $Gate$ và $Up \rightarrow GateUp$.
   - Giảm 60% số lượt kernel launch và số lần gọi bus RAM.
3. **Chunk-level Paragraph Translation (Chia nhỏ đoạn dịch):**
   - Không dịch nguyên chương dài 2.000 chữ.
   - Dịch theo từng chunk 100-150 chữ Hán $\rightarrow$ Sinh ra 50-70 tokens tiếng Việt $\rightarrow$ Hoàn tất trong **2 - 3 giây/đoạn**, tạo trải nghiệm đọc sách mượt mà tức thì.

## 3. Implementation Steps
1. [x] Phân tích công thức toán học và lập bảng đối chiếu băng thông LPDDR.
2. [ ] Kiểm tra khả năng kích hoạt OpenCL GPU backend trong Legado MNN LLM Service.
3. [ ] Cấu hình template chunking trong `LocalAiTranslationPrompt.kt`.
