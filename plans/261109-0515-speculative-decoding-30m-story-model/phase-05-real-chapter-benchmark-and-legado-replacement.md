# Phase 05: Real Chapter Multi-Genre Benchmark (11-14s Goal) & Legado Replacement

> **Mục tiêu:** Kiểm chứng tốc độ dịch thực tế **11 – 14 giây / 1 chương (~2.500 – 3.100 chữ Hán)** trên 3 thể loại truyện tiêu biểu với mô hình **Story-106M Speculative ($d_{model}=1024, L=6$, ~50.7 MB Backbone INT4 + ~6.3 MB MTP Heads INT8)**, xác thực đỉnh RAM **< 260 MB** và thay thế hoàn toàn MarianMT (Hachimi 74M) / Spark 1.7B trong ứng dụng Legado Android.

---

## 1. Benchmark Thực Tế Trên 3 Chương Tiểu Thuyết Đa Thể Loại

Để đảm bảo tính khách quan, bài kiểm thử hiệu năng và chất lượng dịch thuật được thực hiện trên 3 chương truyện hoàn chỉnh đại diện cho các trường phái khó nhất:

| Thể loại kiểm thử | Tác phẩm đại diện | Quy mô chương | Tiêu chí nghiệm thu chất lượng dịch thuật | Mục tiêu tốc độ ($d_{model}=1024$) |
| :--- | :--- | :---: | :--- | :---: |
| **1. Vô Hạn Lưu / Khoa Huyễn** | *Chủ Thần Đại Đạo* (Chương 1) | 47 đoạn (~2.572 chữ Hán) | Bảo toàn bố cục 47/47 đoạn 1:1, dịch mượt từ hiện đại + thuật ngữ hệ thống (`Chủ Thần không gian`, `Luân hồi giả`), BLEU $\ge 42.0$. | **11.0 – 13.5 giây** |
| **2. Tiên Hiệp / Huyền Môn** | *Thái Nhất Đạo Quả* (Chương 1) | 42 đoạn (~2.800 chữ Hán) | Dịch đúng 100% chữ Hán cổ/hiếm (`Chí bảo`, `Đạo quả`, `Thần vị`), giữ văn phong cổ kính trang trọng, không sót chữ Hán. | **11.5 – 14.0 giây** |
| **3. Đồng Nhân Manga / Anime** | *Theo Tử Thần Bắt Đầu...* (Chương 1) | 50 đoạn (~3.100 chữ Hán) | Giữ nguyên chuẩn xác thuật ngữ Romanji (`Bankai`, `Zanpakuto`, `Sharingan`) kết hợp Hán-Việt (`Linh áp`, `Trảm Hồn Đao`). | **12.5 – 14.8 giây** |

### Bộ chỉ số nghiệm thu kỹ thuật bắt buộc (Acceptance Gate):
- **Thời gian nạp mô hình (Cold Start Load Time):** $\le 0.65\text{ giây}$ (nhờ cơ chế `mmap` trực tiếp file trọng số ~57 MB từ bộ nhớ flash).
- **Đỉnh RAM tiêu thụ (Peak RSS Memory):** **$\le 260\text{ MB}$** (giảm hơn **81%** so với mức ~1.400 MB của Spark 1.7B, an toàn tuyệt đối trên mọi máy Android từ 3GB–4GB RAM).
- **Tốc độ sinh token thực tế (Effective Decoding Throughput):** **150 – 185 tokens/giây** (tương đương **210 – 260 ký tự tiếng Việt/giây** nhờ mỗi token VPS-32k mang trọn vẹn 1 âm tiết hoặc 1 từ ghép).
- **Tỷ lệ rò rỉ chữ Hán hoặc tiếng Anh rác (CJK/English Leakage Rate):** **$< 0.05\%$** (kết hợp bộ lọc Logit Bias chặn dải ID chữ Hán `64 – 17.663` trong pha sinh văn bản tiếng Việt).

---

## 2. Cơ Chế Dịch Cửa Sổ Trượt & Bảo Toàn Ngữ Cảnh Chương Truyện

Khi dịch một chương gồm 42–50 đoạn văn trên thiết bị di động, nếu ghép toàn bộ chương vào 1 lần gọi (4.000+ tokens) sẽ làm tăng độ trễ bậc hai của Attention, còn nếu dịch rời rạc từng đoạn sẽ làm đứt mạch đại từ nhân xưng (`hắn`, `nàng`, `y`, `ngươi`). Do đó, `LocalAiTranslationRepository.kt` triển khai thuật toán **Sliding Micro-Batch Translation**:

1. **Gom cụm thông minh (Dynamic Paragraph Batching):**
   - Gom các đoạn văn ngắn liên tiếp thành từng **Micro-Batch có tổng độ dài 300 – 420 chữ Hán** (thường gồm 4 – 6 đoạn văn), phân tách bằng thẻ `<|para|>`.
   - Tổng số lần gọi suy luận cho cả chương 47 đoạn giảm từ 47 lần xuống chỉ còn **8 – 10 Micro-Batches**, triệt tiêu hoàn toàn chi phí khởi tạo luồng JNI lặp đi lặp lại.
2. **Neo ngữ cảnh trượt (2-Sentence Context Carry-over):**
   - Lấy 2 câu tiếng Việt cuối cùng của Micro-Batch $i-1$ đưa vào trường `<|ctx|>` của Micro-Batch $i$ để cố định xưng hô và giọng văn xuyên suốt chương.
3. **Ràng buộc logit bảo toàn số đoạn (Strict Paragraph Count Enforcement):**
   - Trong quá trình giải mã Micro-Batch có $P$ đoạn nguồn, bộ giải mã theo dõi số lượng thẻ `<|para|>` đã sinh ra và ép kết thúc `<|eos|>` ngay khi hoàn tất đoạn thứ $P$, đảm bảo **100% số dòng/đoạn bản dịch khớp 1:1 với bản gốc** để hiển thị song ngữ hoặc thay thế trực tiếp trên giao diện đọc truyện Legado.
4. **Chặn rò rỉ chữ Hán tại tầng Sampler (Target Vocabulary Masking):**
   - Trong pha sinh văn bản sau thẻ `<|tgt_vi|>`, đặt $\text{logit}[id] = -\infty$ cho toàn bộ dải Token ID chữ Hán (`64 – 17.663`), đảm bảo mô hình **không bao giờ để sót chữ Hán chưa dịch** trong văn bản xuất ra.

---

## 3. Thay Thế Hoàn Toàn MarianMT / Hachimi Trong Legado Android

Đồng bộ hóa toàn bộ mã định danh và thông số theo chuẩn **Story-106M Speculative ($d_{model}=1024$)** trong mã nguồn Kotlin của dự án Legado:

### 3.1. Cập nhật `ExternalAssetCatalog.kt`:
- Đường dẫn: `app/src/main/java/io/legado/app/domain/model/ExternalAssetCatalog.kt`
- Đăng ký định danh tài nguyên mới thay thế cho tài nguyên cũ:
  - `llmStory106mSpecAssetId = "llm_story_106m_spec_v1"`
  - Tên gói tải về: `story-106m-spec-mnn.zip` (~41.5 MB nén ZIP / ~58.1 MB giải nén).
  - Khai báo đầy đủ danh sách file bắt buộc khi xác thực giải nén: `llm.mnn`, `llm.mnn.weight`, `mtp_heads.mnn`, `tokenizer.mtok`, `llm_config.json`, `medusa_tree_config.json`.

### 3.2. Cập nhật `LocalAiModelCatalog.kt`:
- Đường dẫn: `app/src/main/java/io/legado/app/domain/model/LocalAiModelCatalog.kt`
- Đăng ký cấu hình model chuẩn `story106mSpecV1`:
  - **ID:** `"story_106m_spec_v1"`
  - **Tên hiển thị:** `"Story-106M Speculative NMT (Siêu tốc 11-14s/Chương)"`
  - **Engine chính:** `LocalAiEngine.MNN` (hỗ trợ Speculative Tree Decoding + OpenCL/NEON, kèm fallback `LocalAiEngine.ONNX`)
  - **Context Length:** `2048`
  - **Dung lượng hiển thị:** `58.1 MB` (Nén tải về `41.5 MB`)
  - **RAM khuyến nghị:** `< 260 MB`
  - **Tags:** `["vietnamese", "story", "speculative", "vps-32k", "d1024", "106m", "default-offline"]`

### 3.3. Định tuyến ưu tiên trong `LocalAiTranslationRepository.kt`:
- Đường dẫn: `app/src/main/java/io/legado/app/data/repository/LocalAiTranslationRepository.kt`
- Thiết lập `story106mSpecV1` làm **bộ dịch offline mặc định (Default High-Speed Offline Translator)**, thay thế hoàn toàn MarianMT (Hachimi 74M) và hạ bậc Spark 1.7B xuống tùy chọn phụ cho thiết bị cấu hình cao.
- Bổ sung bộ tiền xử lý **Micro-Batch Sliding Context** và **Dynamic Glossary Cache** ngay trong pipeline dịch chương.
- Hỗ trợ cơ chế **Streaming Paragraph Rendering**: Ngay khi Micro-Batch đầu tiên (4–6 đoạn đầu chương, mất **~1.2 giây**) dịch xong, đẩy ngay kết quả lên màn hình đọc truyện của người dùng trong khi các đoạn bên dưới tiếp tục được dịch ngầm. Nhờ đó, **độ trễ cảm nhận của người dùng (Time-to-First-Screen) chỉ còn ~1.2 giây!**

---

## 4. Tasks & Deliverables Phase 05

- [ ] **Task 5.1 (Benchmark 3 chương truyện thực tế):** Viết script `tools/benchmark_106m_multi_genre.py` đo lường chi tiết thời gian Prefill, tốc độ Decode (tokens/s, chars/s), hệ số chấp nhận cây $\tau$, đỉnh RAM tiêu thụ và điểm chất lượng BLEU/COMET trên 3 chương truyện đại diện.
- [ ] **Task 5.2 (Cập nhật Catalog tài nguyên & Model trong Legado):** Cập nhật `ExternalAssetCatalog.kt` và `LocalAiModelCatalog.kt` với định danh `llm_story_106m_spec_v1` và `story106mSpecV1` (đồng bộ thông số 106.32M / 58.1 MB / RAM < 260 MB).
- [ ] **Task 5.3 (Nâng cấp Pipeline Dịch trong Repository):** Cập nhật `LocalAiTranslationRepository.kt` tích hợp thuật toán Micro-Batch Sliding Context, Target Vocabulary Masking và Streaming First-Screen Rendering.
- [ ] **Task 5.4 (Kiểm tra biên dịch & Cập nhật tiến độ dự án):** Chạy lệnh `.\gradlew.bat :app:compileAppDebugKotlin` cùng bộ Unit Test dịch thuật để xác nhận 100% build sạch lỗi, sau đó cập nhật trạng thái hoàn tất vào `project_progress.json`.
