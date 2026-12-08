# Phase 06: Local AI Translation Pipeline Deep Evaluation & Benchmark Report

Status: ⬜ Pending  
Dependencies: Không (có thể chạy song song)  

---

## 1. Mục Tiêu (Objective)
Kiểm tra, phân tích và đánh giá toàn diện pipeline dịch bằng **Local AI** trong ứng dụng với các model vừa được tích hợp và bổ sung:
1. `hy-mt2-1.8b-stq-stride16` (Hy-MT2 1.8B STQ Stride 16 GGUF 1.25bit)
2. `hy-mt2-1.8b-v2` (Hy-MT2 1.8B v2 GGUF 1.25bit)
3. `hy-mt2-1.8b-v2-stq42` (Hy-MT2 1.8B v2 STQ42 GGUF 1.25bit)
4. `RWKV-7 G1d Translate 0.4B Q8_0` (GGUF)
5. `Qwen2.5-0.5B-Instruct` (ONNX INT4/INT8)

---

## 2. Tiêu Chí Đánh Giá Chi Tiết

| Tiêu Chí | Phương Pháp & Chỉ Số Đo Lường |
|---|---|
| **1. Resource & RAM Footprint** | - Kích thước file model trên đĩa.<br>- RAM RSS khi khởi tạo engine.<br>- RAM KV cache (so sánh fp16 vs q8_0 KV cache).<br>- Độ an toàn khi chạy trên máy 4GB/6GB/8GB RAM. |
| **2. Tốc Độ Dịch (Throughput & Latency)** | - Tokens/second (t/s) trong quá trình giải mã.<br>- First Token Latency (TTFT - thời gian từ lúc bấm dịch đến khi có chữ đầu tiên).<br>- Đo trên cả CPU giả lập LDPlayer (x86_64) và ARM64 thiết bị thật. |
| **3. Chất Lượng Dịch Tiếng Việt** | - Độ trôi chảy ngữ pháp tiếng Việt.<br>- Không sót chữ Hán (zero CJK residue).<br>- Xử lý thành ngữ, khẩu ngữ Trung - Việt.<br>- Không lặp từ / không bị lặp câu (hallucination / loop). |
| **4. Khóa Từ Điển & Tên Riêng (Anchoring)** | - Khả năng tuân thủ danh sách `DictPair` (tên nhân vật, công pháp, thế lực).<br>- Tỷ lệ dịch đúng tên riêng theo từ điển người dùng thiết lập. |
| **5. Khả Năng Xử Lý Văn Bản Dài (Context Window)** | - Dịch thử trọn vẹn 1 chương sách dài 2,000 - 3,500 chữ Hán.<br>- Khả năng tự động chunking và ghép nối mạch lạc giữa các đoạn. |

---

## 3. Kế Hoạch Thực Hiện & Báo Cáo
1. **Thiết lập Benchmark Suite**:
   - Viết test suite `LocalAiPipelineBenchmarkTest.kt` chạy test trên các bộ dữ liệu tiêu chuẩn (tiên hiệp, kiếm hiệp, đô thị, huyền huyễn).
2. **Kiểm tra Live Thực Tế trên LDPlayer (`emulator-5554`)**:
   - Mở truyện thực tế (ví dụ: *Bắt Đầu Thành Dã Thần* hoặc *Tru Tiên*).
   - Chạy dịch 1 chương hoàn chỉnh bằng từng model Local AI.
   - Ghi lại logcat runtime: thời gian nạp model, tốc độ token/s, mức tiêu thụ RAM.
3. **Lập Báo Cáo Đối Sánh (Benchmark Report Artifact)**:
   - Tạo artifact: `local_ai_pipeline_benchmark_report.md`.
   - Lập bảng đối sánh trực quan, biểu đồ so sánh RAM vs Tốc độ.
   - Đưa ra khuyến nghị model phù hợp nhất cho từng cấu hình phần cứng.

---

## 4. Test Criteria & Output Artifact
- [ ] Test suite `LocalAiPipelineBenchmarkTest` pass 100%.
- [ ] Không có hiện tượng crash native library (`liblegado_local_ai.so`).
- [ ] Báo cáo chi tiết `local_ai_pipeline_benchmark_report.md` được ghi nhận vào hệ thống bộ nhớ.
