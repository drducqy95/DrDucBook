# Phase 02: Multi-Genre Corpus Mining, Continual Warmup & Dense Merged-Experts SFT

> **Mục tiêu:** Khai thác kho ngữ liệu đồ sộ từ 9 bộ tiểu thuyết đa thể loại (~120 MB văn bản) trong `tools/Test model/`, thực hiện **Giai đoạn 2A (Foundational Bilingual Warmup)** để hội tụ không gian biểu diễn của bộ từ vựng mới VPS-32k trên kiến trúc **$d_{model}=1024, L=6$ (100.02M tham số Backbone)**, sau đó huấn luyện **4 nhánh Specialized Experts (Giai đoạn 2B)** và hợp nhất bằng **TIES-Merging + Task Arithmetic** thành một mô hình Dense duy nhất 100.02M tham số.

---

## 1. Khai Thác & Tinh Lọc Kho Ngữ Liệu Đa Thể Loại (9 Bộ Tiểu Thuyết Chuẩn)

Toàn bộ kho ngữ liệu tại `tools/Test model/` đại diện cho 9 trường phái tiểu thuyết mạng có hệ thống thuật ngữ phức tạp nhất hiện nay:

| STT | Tên Tiểu Thuyết | Dung lượng | Nhóm Expert | Thể loại đặc thù | Trọng tâm ngữ nghĩa & Quy tắc dịch thuật bắt buộc |
| :---: | :--- | :---: | :---: | :--- | :--- |
| 1 | **Thái Nhất Đạo Quả** | 10.0 MB | **Expert 1** | Huyền môn / Tiên hiệp cổ điển | Thần đạo, Đạo quả cửu phẩm, Phương sĩ, Trấn phái; giữ âm Hán-Việt trang trọng (`Chí bảo`, `Đạo quả`, `Thần vị`). |
| 2 | **Vạn Yêu Chi Tổ** | 11.6 MB | **Expert 1** | Yêu tu / Hồng hoang | Huyết mạch yêu tộc, Thiên kiếp, Yêu đan, Chân linh; nhịp câu hào sảng, biền ngẫu cổ phong. |
| 3 | **Chủ Thần Đại Đạo** | 11.9 MB | **Expert 2** | Vô hạn lưu / Đa vũ trụ | Chủ Thần không gian, Lượng tử trí não, Luân hồi giả; dịch thoát ý hiện đại kết hợp thuật ngữ hệ thống chuẩn. |
| 4 | **Gen Đại Thời Đại** | 16.4 MB | **Expert 2** | Khoa huyễn / Thức tỉnh dị năng | Cơ sở gien, Điểm gien, Thức tỉnh cấp bậc, Chiến hạm; tuyệt đối không chèn từ tiếng Anh rác (`Level`, `Status`). |
| 5 | **Hành Trình Vu Sư** | 15.8 MB | **Expert 3** | Tây phương kỳ ảo / Ma pháp | Vu sư, Linh hồn tháp, Phép thuật nguyên tố, Ma dược; tên riêng phiên âm chuẩn Latin/Việt hóa tự nhiên. |
| 6 | **Ta Tế Bào Ngục Giam** | 14.5 MB | **Expert 3** | Kinh dị Cthulhu / Hắc ám | Ô nhiễm tinh thần, Dị biến sinh học, Ngục giam tế bào, Cổ thần; văn phong u ám, lạnh lẽo, giàu tính gợi hình. |
| 7 | **Địa Ngục Rạp Chiếu Phim** | 15.9 MB | **Expert 3** | Kinh dị tâm linh / Quy tắc | Rạp chiếu phim địa ngục, Lời nguyền, Đạo cụ trừ tà, Kịch bản tử vong; câu văn dồn dập, giữ nhịp hồi hộp. |
| 8 | **Theo Tử Thần Bắt Đầu...** | 13.8 MB | **Expert 4** | Đồng nhân Tổng mạn / Anime | Bảo tồn chuẩn xác thuật ngữ Romanji/Manga (`Bankai`, `Zanpakuto`, `Sharingan`, `Chakra`) kết hợp `Linh áp`, `Nhẫn thuật`. |
| 9 | **Địa Phủ Tái Nhập Nhân Gian** | 9.3 MB | **Expert 4** | Dân gian / Âm tào địa phủ | Diêm La, Âm binh mượn đường, Phong thủy, Quỷ sai, Câu hồn; khẩu ngữ linh hoạt kết hợp điển tích dân gian. |
| **Tổng** | **9 Bộ Tiểu Thuyết** | **~119.2 MB** | **4 Nhánh** | **Đa thể loại 100%** | **Trích xuất 60.000 mẫu huấn luyện đa cấp độ (Câu đơn + Cụm đoạn + Glossary)** |

---

## 2. Bộ Dữ Liệu Song Ngữ Đọc Được (Human-Readable Audit Dataset: 270 Chương)

> ⚠️ **YÊU CẦU NGHIÊM NGẶT:** Để ngăn chặn hoàn toàn rủi ro huấn luyện trên dữ liệu rác (Garbage In - Garbage Out), trước khi bắt đầu huấn luyện SFT, hệ thống bắt buộc phải xuất ra **1 bộ dataset có thể đọc được bằng mắt (Human-Readable)** để người dùng trực tiếp kiểm tra, thẩm định chất lượng dịch thuật và căn chỉnh song ngữ.

### 2.1. Chiến lược lấy mẫu rải rác (Stratified Sampling Strategy):
- **Quy mô:** Trích xuất đúng **30 chương mỗi truyện** từ 9 bộ tiểu thuyết $\rightarrow$ Tổng cộng **270 chương hoàn chỉnh**.
- **Quy tắc phân bổ rải rác toàn truyện:**
  Thay vì lấy 30 chương đầu liên tiếp (vốn chỉ phản ánh giai đoạn mở đầu đơn giản), 30 chương được chọn theo bước nhảy đều đặn $step = \frac{N_{total} - 1}{29}$ bám sát các cột mốc diễn biến của tác phẩm:
  - **Giai đoạn Mở đầu (0% – 8%):** 5 chương (vd: Chương 1, 15, 30, 60, 90) kiểm tra thiết lập thế giới quan, tên nhân vật chính, phong cách văn phong sơ khởi.
  - **Giai đoạn Tiền kỳ (10% – 28%):** 6 chương kiểm tra thuật ngữ cảnh giới, tu vi, dị năng, hệ thống pháp bảo / kỹ năng cơ bản.
  - **Giai đoạn Trung kỳ & Cao trào (30% – 68%):** 11 chương kiểm tra các đại cảnh chiến trường hỗn chiến, đối thoại đa phe phái, bảo toàn mạch đại từ nhân xưng (`hắn`, `nàng`, `lão tổ`, `y`) khi mạch truyện phân nhánh.
  - **Giai đoạn Hậu kỳ & Đại kết cục (70% – 100%):** 8 chương (bao gồm cả chương cận cuối và chương đại kết cục) kiểm tra độ sâu triết lý, ngữ cảnh thần đạo/khoa huyễn tối thượng và sự nhất quán xưng hô đến trang sách cuối cùng.

### 2.2. Quy cách hiển thị "Có thể đọc được & Hiệu chuẩn trực tiếp" (In-Browser Studio):
Bộ dữ liệu kiểm tra chất lượng được tổ chức tại thư mục `data/audit_dataset_readable/`:

1. **270 File Markdown Song Ngữ Đối Chiếu Kèm Thực Thể & Quan Hệ (`.md`):**
   - Cấu trúc: `data/audit_dataset_readable/{STT}_{Tên_Truyen}/chap_{index}_{title}.md`
   - Mỗi file chứa bảng metadata, khối **Thực Thể (NER)**, khối **Quan Hệ Nhân Vật (Relationships)** và nội dung song ngữ 1:1:
     ```markdown
     ## Thực Thể (NER) & Quan Hệ (Relationships)
     ### Danh Sách Thực Thể (NER)
     | Tên Hán | Loại Thực Thể | Tên Việt Chuẩn | Thuộc tính / Xưng hô / Ý nghĩa |
     | :--- | :--- | :--- | :--- |
     | 姜离 | PER | Khương Ly | Nam, nhân vật chính, 17 tuổi, xưng hô 'ta / hắn' |
     | 鼎湖派 | ORG | Đỉnh Hồ phái | Tông môn tiên đạo Huyền Môn |

     ### Quan Hệ Nhân Vật & Xã Hội (Relationships)
     | Thực thể A | Loại quan hệ | Thực thể B | Quy tắc đại từ & xưng hô |
     | :--- | :--- | :--- | :--- |
     | 姜离 (Khương Ly) | Đồng môn / Truy nã | 周明云 (Chu Minh Vân) | Xưng hô 'Chu sư huynh / các hạ', đối địch |

     ## Nội Dung Song Ngữ Đối Chiếu (Paragraph-by-Paragraph)
     ### Đoạn 01
     > **[ZH]** 赵奇感到很苦恼，真的很苦恼。
     >
     > **[VI]** Triệu Kỳ cảm thấy vô cùng phiền não, thực sự là phiền não thấu xương.
     ```
2. **In-Browser Calibration Studio & Editor (`data/audit_dataset_readable/index.html` - Server port 8765):**
   - Giao diện đọc và sửa trực tiếp từng đoạn văn song ngữ (Side-by-side Dual Column).
   - Tích hợp Studio quản lý Thực thể (NER) và Quan hệ (Relationships): Thêm, sửa, xóa trực tiếp trên Web.
   - Thao tác đoạn linh hoạt: Tách đoạn (Split), Gộp đoạn (Merge), Xóa đoạn, Thêm đoạn mới.
   - Lưu tự động trực tiếp vào file Markdown trên ổ đĩa bằng phím tắt `Ctrl + S` qua REST API backend `tools/serve_audit_dashboard.py`.
   - Tính toán real-time tỷ lệ chiều dài ký tự ($L_{vi}/L_{zh}$) để cảnh báo mất cân xứng ngay khi chỉnh sửa.

---

## 3. Quy trình xử lý dữ liệu tự động (`mine_multi_genre_parallel_data.py`):
1. **Căn chỉnh đoạn văn 1:1 (Paragraph Alignment):** Sử dụng thuật ngữ đối chiếu chiều dài ký tự, dấu câu đặc trưng (`“...”`, `「...」`, `!`, `?`) và điểm tương đồng nhúng ngữ nghĩa để ghép chính xác từng đoạn tiếng Trung với bản dịch tiếng Việt chuẩn, loại bỏ các đoạn lệch tỷ lệ độ dài quá ngưỡng $[0.65, 1.85]$.
2. **Cấu trúc hóa 3 tầng mẫu huấn luyện (Multi-Granularity Samples):**
   - **Tầng 1 – Cặp câu đơn & câu ghép ($25.000$ mẫu):** Giúp mô hình nắm chắc ngữ pháp dịch sát từng cấu trúc câu.
   - **Tầng 2 – Cụm 3–5 đoạn văn liên tiếp kèm Context ($25.000$ mẫu):** Giúp mô hình giữ mạch đại từ nhân xưng (`hắn`, `nàng`, `lão giả`, `y`) và bảo toàn tuyệt đối ký tự xuống dòng `\n` theo tỷ lệ 1:1.
   - **Tầng 3 – Mẫu gắn Bảng thuật ngữ động `<|glossary|>` ($10.000$ mẫu):** Trích xuất tự động các tên riêng/cảnh giới trong đoạn, đưa vào thẻ `<|glossary|>` để huấn luyện khả năng tuân thủ từ điển tên riêng lúc dịch thực tế.

---

## 4. Kiến Trúc Huấn Luyện 2 Giai Đoạn (Khắc Phục Lỗ Hổng Khởi Tạo Từ Đầu)

Do mô hình sử dụng **bộ từ vựng VPS-32k mới hoàn toàn** và cấu hình **$d_{model}=1024, L=6$ (100.02M tham số Backbone)** chưa từng có trọng số pretrained sẵn, việc gắn trực tiếp Adapters lên trọng số ngẫu nhiên là bất khả thi. Quy trình bắt buộc phải đi qua 2 giai đoạn chặt chẽ:

### Giai đoạn 2A: Foundational Bilingual Warmup & Shared SFT (Hội tụ nền tảng)
- **Khởi tạo thông minh (Cross-Lingual Embedding Initialization):**
  - Thay vì khởi tạo ngẫu nhiên (Gaussian noise) cho bảng Embedding $32.768 \times 1024$, thực hiện chiếu (SVD / Procrustes Projection) các vector nhúng từ mô hình giáo viên (`Qwen2.5-1.5B` hoặc `BGE-M3`) sang không gian $1024$ chiều cho toàn bộ 17.600 chữ Hán và 12.500 âm tiết/từ ghép tiếng Việt. Bước này rút ngắn **70% thời gian hội tụ**.
- **Huấn luyện Full-Parameter Shared Backbone (100.02M params):**
  - Huấn luyện toàn bộ mạng trên tổng hợp cả 9 bộ tiểu thuyết (3 Epochs, tổng ~180.000 steps với `effective_batch_size = 64`, `lr = 4e-4`, Cosine Schedule, `warmup_ratio = 0.05`, `bf16/fp16`).
  - Kết quả thu được: **Mô hình nền `Backbone-Base-100M` ($\theta_{base}$)** nắm vững quy tắc ánh xạ Hán-Việt cơ bản nhưng chưa chuyên sâu hóa sắc thái từng thể loại.

### Giai đoạn 2B: Huấn luyện 4 Specialized Experts & Hợp nhất TIES-Merging
Từ điểm xuất phát chung $\theta_{base}$ của Giai đoạn 2A, tránh hiện tượng **can thiệp tiêu cực (negative interference)** giữa văn phong cổ kính và văn phong hiện đại bằng cách phân tách thành 4 nhánh huấn luyện chuyên biệt:

1. **Cấu hình mỗi nhánh Expert ($k \in \{1, 2, 3, 4\}$):**
   - Áp dụng **High-Rank DoRA (Weight-Decomposed Low-Rank Adaptation)** với `rank r = 64, alpha = 128` trên toàn bộ các ma trận `q_proj, k_proj, v_proj, o_proj, gate_proj, up_proj, down_proj` (hoặc tinh chỉnh toàn phần với `lr = 8e-5` và regularization hướng về $\theta_{base}$).
   - Huấn luyện độc lập từng nhánh trên tập dữ liệu chuyên biệt của nhánh đó (15.000 mẫu/nhánh $\times 2$ Epochs) để thu được 4 bộ vector tác vụ (Task Vectors):
     $$\tau_k = \theta_k - \theta_{base}, \quad k \in \{1, 2, 3, 4\}$$

2. **Thuật toán hợp nhất TIES-Merging (Trim, Elect Sign & Disjoint Merge):**
   - **Bước 1 (Trim - Cắt tỉa nhiễu):** Với mỗi vector tác vụ $\tau_k$, chỉ giữ lại top $\rho = 25\%$ tham số có độ lớn tuyệt đối $|\tau_{k,i}|$ cao nhất, gán $0$ cho $75\%$ tham số biến thiên nhỏ còn lại để loại bỏ nhiễu gradient.
   - **Bước 2 (Elect Sign - Biểu quyết dấu thống nhất):** Tại mỗi vị trí tham số $i$, tính dấu tổng hợp theo tổng biên độ:
     $$\gamma_i = \text{sign}\left(\sum_{k=1}^{4} w_k \cdot \hat{\tau}_{k,i}\right)$$
   - **Bước 3 (Disjoint Merge - Trộn đồng hướng):** Chỉ lấy trung bình có trọng số các nhánh $\hat{\tau}_{k,i}$ có cùng dấu với $\gamma_i$:
     $$\theta_{merged, i} = \theta_{base, i} + \lambda \cdot \frac{\sum_{k \in \mathcal{A}_i} w_k \hat{\tau}_{k,i}}{|\mathcal{A}_i|}$$
     với bộ trọng số cân bằng đa thể loại $w = [0.28, 0.26, 0.24, 0.22]$ và hệ số khuếch đại $\lambda = 1.15$.
   - **Bước 4 (Post-Merge Annealing - Làm mượt hậu hợp nhất):** Chạy thêm $500$ bước tinh chỉnh nhẹ (`lr = 1e-5`) trên tập hỗn hợp chất lượng cao nhất (Golden Set 2.000 mẫu) để căn chỉnh hoàn hảo RMSNorm và LM Head trước khi chuyển sang Phase 03.

---

## 5. Tasks & Deliverables Phase 02

- [x] **Task 2.1A (Xây dựng Bộ Dataset Song Ngữ Đọc Được - 270 Chương Thẩm Định):**
  - Viết script `tools/build_readable_audit_dataset.py` lấy mẫu 30 chương rải rác toàn truyện từ 9 bộ tiểu thuyết ($9 \times 30 = 270$ chương).
  - Xuất 270 file Markdown song ngữ đoạn-nối-đoạn `[ZH]` $\leftrightarrow$ `[VI]` tại `data/audit_dataset_readable/{novel_name}/`.
  - Tạo trang dashboard trực quan `data/audit_dataset_readable/index.html` cho phép người dùng mở đọc, tra cứu và thẩm định chất lượng từng chương.
  - **Quality Approval Gate:** Sẵn sàng cho người dùng đọc kiểm tra và phê duyệt chất lượng bản dịch trước khi chuyển sang Task 2.2.
- [ ] **Task 2.1B (Khai thác dữ liệu song ngữ SFT 60.000 mẫu & Glossary):**
  - Viết script `tools/mine_multi_genre_parallel_data.py` trích xuất 60.000 mẫu huấn luyện 3 tầng (Câu đơn + Cụm đoạn + Glossary) từ 9 bộ tiểu thuyết, chia theo 4 miền Expert và xuất định dạng `.jsonl` kèm tập kiểm thử độc lập (500 đoạn/thể loại).
- [ ] **Task 2.2 (Khởi tạo nhúng & Huấn luyện Stage 2A):** Viết script `tools/init_and_train_stage2a_106m.py` thực hiện chiếu khởi tạo Embedding VPS-32k và huấn luyện `Backbone-Base-100M` trên GPU (Kaggle 2xT4 / L4).
- [ ] **Task 2.3 (Huấn luyện 4 Specialized Experts):** Huấn luyện 4 nhánh chuyên biệt (Cổ phong/Tiên hiệp, Vô hạn lưu/Khoa huyễn, Tây phương/Cthulhu, Đồng nhân/Dân gian) từ checkpoint Stage 2A.
- [ ] **Task 2.4 (Hợp nhất TIES-Merging & Post-Merge Annealing):** Viết script `tools/ties_merge_dense_106m.py` hợp nhất 4 nhánh thành mô hình Dense duy nhất **100.02M tham số** (`checkpoints/story_106m_backbone_merged.pt`) và thẩm định BLEU / COMET trên cả 4 miền dữ liệu.
