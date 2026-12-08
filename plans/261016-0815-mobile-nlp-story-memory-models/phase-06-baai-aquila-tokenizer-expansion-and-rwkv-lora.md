# Phase 06: BAAI Tokenizer Expansion & RWKV LoRA Fine-Tuning

Status: ⬜ Pending
Dependencies: Phase 03

## Objective
Xây dựng pipeline huấn luyện chuyên sâu cho hai mô hình tạo sinh dịch thuật truyện Trung - Việt:
1. **BAAI `Aquila-135M`:** Giải quyết triệt để lỗi phân mảnh token tiếng Việt (từ 4.37 tokens/từ xuống 1.7 tokens/từ) bằng kỹ thuật mở rộng Tokenizer (Tokenizer Extension + Continual Pre-training + Zh-Vi SFT), tạo ra mô hình dịch thuật siêu nhỏ **~85MB ONNX** cho máy 2GB - 3GB RAM.
2. **RWKV-6-World-0.4B:** Huấn luyện thích ứng LoRA (Low-Rank Adaptation) trên 50.000 cặp câu tiểu thuyết để chuẩn hóa văn phong tiên hiệp / kiếm hiệp tiếng Việt mượt mà, giữ nguyên ưu thế bộ nhớ cố định $O(1)$ RAM (~240MB).

## Part A: BAAI Aquila-135M Tokenizer Expansion & Translation SFT

### 1. Phân tích Thực nghiệm & Nguyên nhân cốt lõi
- **Kết quả đo đạc thực tế:**
  - Tokenizer của Aquila-135M (49k vocab) được thiết kế cho tiếng Anh và tiếng Trung.
  - Với một câu mẫu tiếng Việt 19 từ: Aquila phân mảnh thành **83 tokens (4.37 tokens/từ)**, trong khi Qwen2.5 chỉ tốn **32 tokens** và RWKV tốn **44 tokens**.
  - Các chữ cái tiếng Việt có dấu (`ê`, `ư`, `ơ`, `ạ`...) bị bẻ vụn thành các byte UTF-8 rời rạc (`['Ti', 'ê', 'u', ' Vi', 'ê', 'm']`).
- **Hậu quả nếu chỉ SFT trực tiếp (Direct SFT không sửa Tokenizer):**
  - Giới hạn Context của Aquila là 2.048 tokens. Một đoạn văn tiếng Trung 450 chữ khi dịch sang tiếng Việt sẽ phình to thành $> 1.950$ tokens $\implies$ Tràn context window ngay lập tức.
  - Mô hình gặp hiện tượng mất chú ý tự hồi quy (Autoregressive Attention Degradation), lặp từ và rụng dấu tiếng Việt.

### 2. Quy trình 4 Bước Chuẩn hóa Mô hình Aquila-135M Dịch thuật

```mermaid
flowchart TD
    A["Aquila-135M Tokenizer (49k)"] -->|Huấn luyện SentencePiece +7k từ Việt| B["Extended Tokenizer (56k)"]
    B -->|Mean Byte Embedding Init| C["Embedding Matrix Mở rộng"]
    C -->|Continual Pre-training 3GB Text Việt| D["Aquila-135M-Vi Base"]
    D -->|SFT 250k cặp câu Truyện Trung-Việt| E["Aquila-135M-ZhVi-Translate"]
    E -->|Lượng hóa ONNX INT4| F["Model 85MB ONNX Mobile"]
```

#### Bước 1: Mở rộng Tokenizer (Tokenizer Extension)
- Huấn luyện SentencePiece BPE trên 500MB văn bản tiếng Việt sạch để trích xuất 7.000 subwords/từ tiếng Việt phổ biến nhất (ví dụ: `' người'`, `' không'`, `' chiến'`, `' đấu'`, `' thành'`, `' cảnh'`, `' đạo'`...).
- Hợp nhất 7.000 tokens này vào `tokenizer.json` của Aquila $\to$ Từ điển mở rộng từ 49.152 lên **56.152 tokens**.

#### Bước 2: Khởi tạo Embedding & Huấn luyện Tiền huấn luyện tiếp nối (Continual Pre-training)
- Khởi tạo vector embedding cho 7.000 tokens mới bằng giá trị trung bình cộng (Mean pooling) của các byte token tương ứng.
- Đóng băng (Freeze) toàn bộ các tầng Transformer, chỉ cập nhật ma trận Embedding và LM Head trong 5.000 steps đầu tiên trên 3GB dữ liệu tiếng Việt.
- Mở khóa (Unfreeze) toàn bộ mô hình và tiếp tục train 1 epoch với Learning Rate nhỏ ($5 \times 10^{-5}$).
- **Kết quả:** Tỷ lệ phân mảnh tiếng Việt giảm từ **4.37 tokens/từ xuống ~1.7 tokens/từ** (tiết kiệm không gian context gấp $2.5\times$).

#### Bước 3: SFT Dịch thuật Song ngữ (Zh-Vi Parallel SFT)
- Tập dữ liệu: 250.000 cặp câu dịch chất lượng cao của tiểu thuyết tiên hiệp / kiếm hiệp.
- Định dạng huấn luyện (ChatML):
  ```
  <|im_start|>system
  Bạn là dịch giả tiểu thuyết Trung - Việt cao cấp. Hãy dịch đoạn văn sau sang tiếng Việt mượt mà, đúng văn phong tiên hiệp.<|im_end|>
  <|im_start|>user
  萧炎深吸了一口气，压制住内心的震撼。<|im_end|>
  <|im_start|>assistant
  Tiêu Viêm hít sâu một hơi, đè nén sự chấn động trong lòng xuống.<|im_end|>
  ```
- Cấu hình: Batch size 32, Learning Rate $2 \times 10^{-5}$, Cosine Annealing, 3 epochs.
- Thời gian huấn luyện: ~24 - 36 giờ trên 1 GPU RTX 3090 / 4090 (24GB VRAM).

#### Bước 4: Lượng hóa & Xuất sang ONNX INT4
- Chuyển đổi mô hình PyTorch sang ONNX format.
- Lượng hóa INT4 bằng `onnxruntime-genai` hoặc `onnxruntime.quantization`.
- Kích thước xuất xưởng: **~85MB ONNX**, chạy mượt trên các thiết bị chỉ có 2GB - 3GB RAM.

---

## Part B: RWKV-6-World LoRA Fine-Tuning (Xianxia Translation Polish)

### 1. Phân tích Nhu cầu Huấn luyện của RWKV
- **Trạng thái Zero-shot:** Mô hình `RWKV-6-World-0.4B` đã học sẵn tiếng Việt (từ điển 65k vocab, 2.31 tokens/từ) và có thể dịch hiểu được đại ý mà không cần train lại.
- **Tại sao cần LoRA SFT:** Bản dịch Zero-shot mang tính chất từ-đối-từ (literal translation), đôi khi còn cứng nhắc hoặc dịch sai các thuật ngữ Hán Việt đặc trưng (ví dụ: "Đấu Khí" bị dịch thành "khí đấu tranh"). LoRA SFT giúp model thấm nhuần văn phong tiên hiệp Việt Nam mượt mà, tự nhiên.

### 2. Cấu hình Huấn luyện LoRA
- **Tập dữ liệu:** 50.000 cặp câu tiểu thuyết được trau chuốt kỹ lưỡng.
- **Mục tiêu áp dụng LoRA:** Áp dụng trên các ma trận trọng số tuyến tính của Time-Mix:
  - $W_{receptance}, W_{key}, W_{value}, W_{gate}$
  - Rank $r = 16$, $\alpha = 32$, Dropout = $0.05$.
- **Tài nguyên phần cứng:** Huấn luyện trên **1x GPU RTX 3060 (12GB VRAM)** trong **~2.5 giờ**.
- **Merge & Export:**
  - Hợp nhất trọng số LoRA ngược lại vào base checkpoint: $W_{new} = W_{base} + \frac{\alpha}{r} (B \times A)$.
  - Xuất ra ONNX INT4 (~240MB).

## Requirements

### Tooling & Scripts
- [ ] Xây dựng script mở rộng từ điển: `tools/training/aquila/01_expand_tokenizer.py`.
- [ ] Xây dựng script Continual Pre-training: `tools/training/aquila/02_continual_pretrain.py`.
- [ ] Xây dựng script Zh-Vi SFT: `tools/training/aquila/03_sft_translation.py`.
- [ ] Xây dựng script huấn luyện RWKV LoRA: `tools/training/rwkv/train_rwkv_lora.py`.
- [ ] Xây dựng script merge và xuất ONNX: `tools/training/rwkv/merge_and_export_onnx.py`.

### Quality Benchmarks
- [ ] BLEU score trên tập test 2.000 câu tiểu thuyết đạt $\ge 34.0$.
- [ ] COMET score đạt $\ge 0.82$.
- [ ] Tỷ lệ bảo toàn danh từ riêng (Entity preservation) đạt $\ge 98\%$.

## Implementation Steps
1. [ ] Cài đặt các công cụ trích xuất dữ liệu song ngữ từ các đầu sách đã dịch chuẩn.
2. [ ] Tạo script kiểm thử tokenizer mở rộng đo lường độ dài chuỗi token.
3. [ ] Viết toàn bộ file mã nguồn Python huấn luyện trong `tools/training/`.
4. [ ] Cập nhật tài liệu hướng dẫn huấn luyện chi tiết.

## Files to Create/Modify
- `tools/training/aquila/expand_tokenizer.py`
- `tools/training/aquila/train_aquila_zh_vi.py`
- `tools/training/rwkv/train_rwkv_lora.py`
- `tools/training/rwkv/export_onnx.py`
- `tools/training/README.md`
