# Phase 05: HFL MiniRBT Distillation Pipeline (12MB Ultra-Fast Extractor)

Status: ⬜ Pending
Dependencies: Phase 02

## Objective
Xây dựng pipeline chưng cất tri thức (Knowledge Distillation) từ mô hình ngôn ngữ lớn (Teacher LLM) sang mô hình siêu nhỏ `hfl/minirbt-h288` (Student Model, 12.3 triệu tham số), tạo ra bộ trích xuất Thực thể & Quan hệ chuyên biệt cho tiểu thuyết tiên hiệp / kiếm hiệp với kích thước siêu nén **~12MB ONNX INT8** và độ trễ suy luận chỉ **~3ms** trên chip di động.

## Architecture & Distillation Strategy

### 1. Phân tích Mô hình Gốc & Thách thức
- **Model:** `hfl/minirbt-h288` (3 transformer layers, hidden dimension 288, vocab 21.128 tokens, dung lượng float32 chỉ ~49MB).
- **Thách thức:** Mô hình gốc là Encoder thuần túy chỉ được Pre-train Masked Language Modeling (MLM), không có sẵn output head cho NER hay quan hệ. Đồng thời, tập dữ liệu gán nhãn thủ công (Gold labels) cho tiểu thuyết tiên hiệp tiếng Trung cực kỳ khan hiếm.
- **Giải pháp:** Sử dụng Teacher LLM mạnh (như `Qwen2.5-72B-Instruct` hoặc `DeepSeek-V2.5`) gán nhãn tự động (Silver-Label Generation) cho 50.000 đoạn văn tiểu thuyết, sau đó huấn luyện chưng cất tri thức sang `minirbt-h288`.

### 2. Cấu trúc Mô hình Sinh viên (`MiniRbtNerRe`)
Mô hình mở rộng thêm 2 classification heads:
1. **Token Classification Head (NER):**
   - Đưa vector ẩn qua Linear layer $\to$ Logits cho nhãn BIO của 6 lớp thực thể: `B-CHAR`, `I-CHAR`, `B-FACTION`, `I-FACTION`, `B-TECH`, `I-TECH`, `B-LOC`, `I-LOC`, `B-ITEM`, `I-ITEM`, `B-REALM`, `I-REALM`, `O` (Tổng cộng 13 nhãn).
2. **Biaffine Relation Head (Quan hệ):**
   - Ánh xạ ma trận cặp token `(i, j)` qua Biaffine Attention để dự đoán quan hệ giữa các thực thể đã tìm thấy (`MASTER_DISCIPLE`, `ROMANCE`, `ENEMY`, `MEMBER_OF`).

### 3. Pipeline Chưng cất Tri thức (Knowledge Distillation)
- **Tập dữ liệu:** Trích xuất 50.000 đoạn văn bản (mỗi đoạn 200 - 350 chữ Hán) từ các tác phẩm kinh điển: *Đấu Phá Thương Khung*, *Phàm Nhân Tu Tiên*, *Già Thiên*, *Tiên Nghịch*, *Vũ Động Càn Khôn*.
- **Hàm mất mát hỗn hợp (Composite Loss):**
  $$\mathcal{L} = \alpha \mathcal{L}_{CE}(y_{pred}, y_{true}) + (1 - \alpha) T^2 \mathcal{L}_{KL}(\sigma(z_s / T), \sigma(z_t / T))$$
  - $\mathcal{L}_{CE}$: Cross-entropy với nhãn cứng.
  - $\mathcal{L}_{KL}$: Kullback-Leibler Divergence với phân phối xác suất mềm của Teacher LLM ở nhiệt độ $T = 2.0$.
  - $\alpha = 0.4$: Cân bằng giữa nhãn cứng và tri thức mềm.
- **Thời gian huấn luyện:** ~3 - 4 giờ trên 1 GPU 16GB (RTX 4080 / T4).

### 4. Lượng hóa & Đóng gói ONNX INT8
- Xuất mô hình PyTorch sang ONNX: `torch.onnx.export`.
- Lượng hóa tĩnh INT8 bằng `onnxruntime.quantization`:
  - Dung lượng file sau lượng hóa: **~12MB** (giảm $75\%$ so với FP32).
  - Tốc độ suy luận: **~3ms/đoạn** (nhanh hơn $3\times$ so với UIE-Micro).

## Requirements

### Training & Export Tooling
- [ ] Xây dựng script thu thập dữ liệu: `tools/training/minirbt/01_extract_novel_paragraphs.py`.
- [ ] Xây dựng script gán nhãn giáo viên (Silver Labeling): `tools/training/minirbt/02_llm_silver_labeling.py`.
- [ ] Xây dựng mô hình & pipeline huấn luyện: `tools/training/minirbt/03_train_distillation.py`.
- [ ] Xây dựng script lượng hóa ONNX: `tools/training/minirbt/04_export_onnx_quantize.py`.

### Evaluation Metrics
- [ ] NER F1-score trên tập kiểm thử đạt $\ge 88.5\%$.
- [ ] Relation Classification F1-score đạt $\ge 82.0\%$.
- [ ] File ONNX hoàn thiện $\le 13\text{MB}$, chạy hoàn toàn tương thích trên `ai.onnxruntime:onnxruntime-android:1.27.0`.

## Implementation Steps
1. [ ] Chuẩn bị mã nguồn Python cho pipeline huấn luyện trong thư mục `tools/training/minirbt/`.
2. [ ] Thiết kế kiến trúc lớp `MiniRbtForNerAndRe` kế thừa từ `AutoModel` của Hugging Face.
3. [ ] Chạy thử nghiệm trên tập dữ liệu mẫu 1.000 câu để xác thực loss hội tụ.
4. [ ] Viết tài liệu hướng dẫn chạy huấn luyện (Training Runbook) với các lệnh cụ thể.

## Files to Create/Modify
- `tools/training/minirbt/model.py`
- `tools/training/minirbt/train_distillation.py`
- `tools/training/minirbt/export_onnx.py`
- `tools/training/minirbt/README.md`
