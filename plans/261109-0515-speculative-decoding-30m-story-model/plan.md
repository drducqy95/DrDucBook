# Master Plan: Scalable Speculative Decoding NMT Model (Story-106M Speculative)

> **Dự án:** Xây dựng mô hình dịch thuật Trung-Việt đa thể loại thế hệ mới phục vụ trực tiếp Legado Android  
> **Kiến trúc cốt lõi:** Dense Merged-Experts Decoder-only + 3 MTP Medusa ResBlock Draft Heads + Speculative Tree Decoding  
> **Kích thước ẩn tối ưu:** $d_{model} = 1024, L = 6$ layers (~106.32M tham số, Backbone INT4 Block-64 ~50.7 MB, 3 MTP Heads INT8 ~6.3 MB)  
> **Không gian từ vựng:** VPS-32k ($2^{15} = 32.768$ tokens) bao phủ 100% tiếng Hán (8.105 Giản thể + 9.495 Phồn thể) + Đầy đủ Âm vị học tiếng Việt (8.500 âm tiết NFC + 4.000 từ ghép cao tần)  
> **Mục tiêu hiệu năng:** Tốc độ dịch 1 chương (2.500–3.100 chữ Hán) chỉ trong **11 – 14 giây**, Time-to-First-Screen **~1.2s**, Đỉnh RAM **< 260 MB**  
> **Milestone ID:** `P192` | **Status:** 🟡 Sẵn sàng phê duyệt & kích hoạt thực thi

---

## 1. Phân Tích & Luận Chứng Kỹ Thuật ($d_{model} = 1024$ vs $1536$)

Trong kiến trúc Transformer, $d_{model}$ bắt buộc phải chia hết cho $head\_dim$ (chuẩn di động $head\_dim = 64$):
- **1024:** $1024 / 64 = 16$ attention heads (Cân đối hoàn hảo giữa thông lượng tính toán và độ rộng biểu diễn ngữ nghĩa).
- **1536:** $1536 / 64 = 24$ attention heads (Mức biểu diễn cấp lớn, nhưng tăng độ trễ đọc bộ nhớ bus mobile).
- *(Lưu ý: Kích thước 1526 không chia hết cho 64 ($1526 / 64 = 23.84375$), gây lệch tensor shape khi chiếu QKV, do đó chuẩn kỹ thuật là **1536**).*

### Bảng đối chiếu 3 cấu hình kích thước ẩn:

| Chỉ số kỹ thuật | Cấu hình A: $d_{model}=512$ ($L=8$) | Cấu hình B (Khuyên Dùng): $d_{model}=1024$ ($L=6$) | Cấu hình C: $d_{model}=1536$ ($L=6$) |
| :--- | :---: | :---: | :---: |
| **Số tầng (Layers)** | 8 layers | **6 layers** | 6 layers |
| **Kích thước ẩn ($d_{model}$)** | 512 | **1024** | 1536 |
| **Kích thước trung gian ($d_{ff}$ - SwiGLU)** | 1408 | **2752** ($43 \times 64$) | 4096 |
| **Attention Heads (GQA)** | 8 Query, 2 KV | **16 Query, 4 KV (GQA 4:1)** | 24 Query, 6 KV |
| **Tied Embedding Table** | 16.78 M | **33.55 M** ($32.768 \times 1024$) | 50.33 M |
| **Backbone Dense Parameters** | 35.80 M | **100.02 M** ($100.021.248$) | ~200.5 M |
| **3 MTP ResBlock Heads** | 5.08 M | **6.29 M** ($6.294.528$) | ~12.7 M |
| **TỔNG THAM SỐ TOÀN MẠNG** | **~40.9 M** | **~106.32 M** ($106.315.776$) | **~213.2 M** |
| **Dung lượng Backbone INT4 Block-64** | ~18.2 MB | **~50.67 MB** (Khớp mốc ~50.7 MB) | ~101.6 MB |
| **Dung lượng 3 MTP Heads INT8** | ~5.1 MB | **~6.30 MB** | ~12.7 MB |
| **Tổng gói giải nén MNN / Nén ZIP** | ~24.5 MB / ~18 MB | **~58.09 MB / ~41.5 MB** | ~116 MB / ~85 MB |
| **KV Cache FP16 (Chuỗi 1024)** | 4.19 MB | **6.29 MB** (INT8: **3.15 MB**) | 9.44 MB |
| **Đỉnh RAM tiêu thụ trên Android** | < 160 MB | **< 260 MB** (An toàn trên RAM 3GB-4GB) | < 450 MB |
| **Độ trễ đọc bus RAM (LPDDR4X/5)** | ~0.5 ms / step | **~1.1 – 1.4 ms / step** | ~2.5 ms / step |
| **Tốc độ Autoregressive gốc** | 80 – 100 tokens/s | **60 – 75 tokens/s** | 35 – 45 tokens/s |
| **Tốc độ với Speculative Decoding ($\tau \ge 2.65$)** | 180 – 240 tokens/s | **150 – 185 tokens/s** | 85 – 115 tokens/s |
| **Thời gian dịch 1 chương (2.500 chữ Hán)** | **10 – 13 giây** | **11 – 14 giây** (**Đạt trọn vẹn mục tiêu!**) | **18 – 22 giây** |
| **Độ sâu biểu đạt văn học & ngữ nghĩa** | Khá | **Rất sâu sắc, mượt mà, văn phong cổ phong** | Xuất sắc |

> **Kết luận:** **$d_{model} = 1024$ ($L=6$, ~106.32M tham số)** là **"Điểm Cân Bằng Vàng"**. Dung lượng Backbone sau nén INT4 chỉ **~50.7 MB**, RAM chỉ **< 260 MB**, đáp ứng chính xác yêu cầu thời gian dịch 1 chương trong **11 – 14 giây** (kèm hiển thị dòng đầu chỉ **~1.2s**).

---

## 2. Toàn Cảnh Lộ Trình 5 Giai Đoạn (Detailed 5-Phase Roadmap)

### Phase 01: VPS-32k Tokenizer & $d_{model}=1024$ Architecture Setup
- **Tài liệu chi tiết:** [`phase-01-architecture-and-vocabulary.md`](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/plans/261109-0515-speculative-decoding-30m-story-model/phase-01-architecture-and-vocabulary.md)
- **Nội dung:** Xây dựng bộ VPS-32k Tokenizer ($2^{15} = 32.768$ tokens):
  - 17.600 chữ Hán (8.105 Giản thể + 9.495 Phồn thể).
  - 8.500 âm tiết tiếng Việt nguyên khối chuẩn NFC.
  - 4.000 từ ghép tiểu thuyết cao tần (`chủ thần không gian`, `tu vi cảnh giới`...).
  - 2.604 Latin, Romanji, số, dấu câu, byte fallback.
  - Thiết lập module mạng PyTorch `TinyStory106MForCausalLM` ($d_{model}=1024, L=6, GQA 16:4$, Tied Embeddings, $100.02\text{M}$ backbone).

### Phase 02: Multi-Genre Corpus Mining, Continual Warmup & Dense Merged-Experts SFT
- **Tài liệu chi tiết:** [`phase-02-dense-merged-experts-sft.md`](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/plans/261109-0515-speculative-decoding-30m-story-model/phase-02-dense-merged-experts-sft.md)
- **Nội dung:** Khai thác 9 bộ tiểu thuyết đa thể loại (~120 MB) trong `tools/Test model/`:
  - **Task 2.1A (Quality Audit Blocker):** Tạo bộ dataset song ngữ đọc được gồm **270 chương (30 chương/truyện rải rác toàn bộ tác phẩm)** lưu tại `data/audit_dataset_readable/` (Markdown đối chiếu + Web Dashboard `index.html`) để người dùng trực tiếp đọc kiểm tra chất lượng trước khi nạp vào huấn luyện.
  - **Task 2.1B:** Trích xuất 60.000 mẫu huấn luyện 3 tầng (Câu đơn, Cụm đoạn có Context, Đoạn kèm Glossary).
  - Stage 2A: Foundational Warmup với SVD/Procrustes Embedding Initialization từ mô hình giáo viên.
  - Stage 2B: Huấn luyện 4 nhánh Specialized Experts độc lập (Tiên hiệp/Cổ phong, Vô hạn lưu/Khoa huyễn, Tây phương/Cthulhu, Đồng nhân/Dân gian).
  - Hợp nhất TIES-Merging ($\rho=25\%, \lambda=1.15$) + Post-Merge Annealing thành mô hình Dense duy nhất $100.02\text{M}$ tham số.

### Phase 03: Multi-Token Prediction (MTP) & Speculative Heads Training
- **Tài liệu chi tiết:** [`phase-03-multi-token-prediction-and-speculative-heads.md`](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/plans/261109-0515-speculative-decoding-30m-story-model/phase-03-multi-token-prediction-and-speculative-heads.md)
- **Nội dung:** Gắn 3 khối Gated-Residual MTP Heads ($d_{model}=1024$, $6.29\text{M}$ tham số) trên đỉnh Backbone:
  - Đóng băng Backbone 100.02M, huấn luyện 3 MTP Heads bằng hàm mất mát Self-Distillation KL-Divergence kết hợp Cross-Entropy.
  - Cấu trúc cây ứng viên Sparse Tree 12 nút (Tree-Attention Mask).
  - Nghiệm thu tỷ lệ chấp nhận $\alpha_1 \ge 82\%, \alpha_2 \ge 72\%, \alpha_3 \ge 62\%$, hệ số tăng tốc $\tau \ge 2.65 - 2.95$ tokens/step.

### Phase 04: Dual-Format Mobile Export & Speculative Tree Runtime (MNN INT4 / ONNX INT8)
- **Tài liệu chi tiết:** [`phase-04-mnn-onnx-mobile-runtime-and-tree-verification.md`](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/plans/261109-0515-speculative-decoding-30m-story-model/phase-04-mnn-onnx-mobile-runtime-and-tree-verification.md)
- **Nội dung:** Lượng tử hóa hỗn hợp AWQ:
  - Backbone INT4 Block-64 (~50.69 MB) + RMSNorm FP16 (~0.03 MB).
  - 3 MTP Heads INT8 (~6.30 MB).
  - Tokenizer Trie Binary (`tokenizer.mtok` ~1.10 MB).
  - Cấu hình MNN Native Tree Verification `llm_config.json` (4 Performance Cores NEON/OpenCL).
  - Xuất ONNX Runtime GenAI INT8 fallback. Đóng gói ZIP deliverable `story-106m-spec-mnn.zip` (~41.5 MB).

### Phase 05: Real Chapter Multi-Genre Benchmark (11-14s Goal) & Legado Replacement
- **Tài liệu chi tiết:** [`phase-05-real-chapter-benchmark-and-legado-replacement.md`](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/plans/261109-0515-speculative-decoding-30m-story-model/phase-05-real-chapter-benchmark-and-legado-replacement.md)
- **Nội dung:**
  - Benchmark thực tế trên 3 chương tiểu thuyết: *Chủ Thần Đại Đạo* (47 đoạn, 2.572 chữ), *Thái Nhất Đạo Quả* (42 đoạn, 2.800 chữ), *Theo Tử Thần Bắt Đầu* (50 đoạn, 3.100 chữ).
  - Đo lường và xác nhận tốc độ **11 – 14s / chương**, RAM **< 260 MB**, BLEU $\ge 42.0$.
  - Triển khai thuật toán Sliding Micro-Batch (300-420 chữ/batch, 8-10 calls/chương) và Streaming First-Screen Rendering (~1.2s hiển thị kết quả ban đầu).
  - Cập nhật `ExternalAssetCatalog.kt` (`llm_story_106m_spec_v1`), `LocalAiModelCatalog.kt` (`story106mSpecV1`), và `LocalAiTranslationRepository.kt` trong mã nguồn Legado Android.
  - Biên dịch kiểm tra sạch lỗi `.\gradlew.bat :app:compileAppDebugKotlin`.

---

## 3. Ma Trận Nghiệm Thu Chất Lượng & Hiệu Năng (Quality & Performance Gate)

| Tiêu chuẩn kiểm định | Chỉ số mục tiêu | Phương pháp đo lường |
| :--- | :---: | :--- |
| **Độ phủ chữ Hán (Giản + Phồn)** | **$100.00\%$** (0 token `<unk>`) | Quét kiểm tra trên 9 bộ tiểu thuyết (~120 MB text) |
| **Tỷ lệ nén tiếng Việt** | **$\le 1.06$ tokens / từ đơn** | VPS-32k Tokenizer NFC |
| **Dung lượng file nén ZIP** | **$\le 45\text{ MB}$** (~41.5 MB) | `story-106m-spec-mnn.zip` |
| **Đỉnh RAM tiêu thụ trên Android** | **$< 260\text{ MB}$** | MNN Native Engine + INT8 KV Cache |
| **Độ trễ xuất màn hình đầu tiên** | **$\le 1.5\text{ giây}$** (~1.2s) | Micro-Batch Streaming First-Screen |
| **Thời gian dịch trọn vẹn 1 chương** | **$11 – 14\text{ giây}$** | Chương 1 *Chủ Thần Đại Đạo* (47 đoạn) |
| **Tỷ lệ giữ nguyên bố cục đoạn** | **$100\%$ ($47/47$ đoạn)** | Sliding Micro-Batch `<|para|>` strict enforcement |
| **Tỷ lệ rò rỉ chữ Hán** | **$< 0.05\%$** | Target Vocabulary Masking sau `<|tgt_vi|>` |
| **Biên dịch Android Kotlin** | **BUILD SUCCESSFUL** | `.\gradlew.bat :app:compileAppDebugKotlin` |
