# Phase 03: KRun & Kaggle Infrastructure Setup (Free-Tier Optimized)

Status: ⬜ Pending
Dependencies: Phase 02

---

## 1. Objective
Thiết lập toàn bộ hạ tầng điều phối từ xa thông qua công cụ dòng lệnh **KRun** ([`nhminh107/KRun-PyProjectOnKaggle`](https://github.com/nhminh107/KRun-PyProjectOnKaggle)). Tạo cấu trúc module Python chuyên biệt tại local, cấu hình xác thực Kaggle API và tối ưu hóa tài nguyên phần cứng gói miễn phí (Free Tier: 2x Tesla T4 16GB / 30h GPU/tuần) để phục vụ huấn luyện và xuất file MNN hoàn toàn tự động.

---

## 2. Ràng Buộc & Chiến Lược Tối Ưu Gói Kaggle Free

### 2.1. Ràng Buộc của Kaggle Free Tier
- **Hạn ngạch thời gian:** 30 giờ GPU/tuần (Reset vào thứ 7 hàng tuần).
- **Phần cứng có sẵn:** 2x NVIDIA Tesla T4 (mỗi card 16GB VRAM) hoặc 1x NVIDIA Tesla P100 (16GB VRAM).
- **Giới hạn phiên chạy:** Tối đa 12 tiếng liên tục cho mỗi Kernel chạy ngầm (Background Job).
- **Bộ nhớ đĩa tạm:** `/kaggle/working` khoảng 20GB.
- **Kích thước file upload qua API:** Bị giới hạn và chậm nếu project source code quá nặng.

### 2.2. Chiến Lược Tối Ưu Hóa Tuyệt Đối (Free-Tier Optimization)
1. **Phân tách Triệt để Code vs Data (Decoupled Storage):**
   - Source code local chỉ chứa kịch bản Python (`src/`), cấu hình (`configs/`), và tệp phụ thuộc (`requirements.txt`) $\to$ Dung lượng gói code gửi qua KRun chỉ **< 150 KB**, đẩy lên Kaggle trong 1 - 2 giây.
   - Toàn bộ dữ liệu 40.000 mẫu được mount sẵn từ **Kaggle Datasets** vào `/kaggle/input/legado-story-sft-40k/` (Zero upload time trong quá trình train).
2. **Khai thác Tối đa GPU Tesla T4 (Distributed Data Parallel - DDP hoặc Single T4):**
   - Với model 0.5B (492M params), 1 card T4 (16GB) chỉ dùng hết ~5GB VRAM khi train LoRA với Batch Size = 8, Seq Len = 1024, fp16/bf16.
   - Có thể chạy 2 tiến trình song song (PyTorch DDP trên 2x T4) để cắt đôi thời gian huấn luyện.
3. **Tiết kiệm Hạn ngạch (GPU Hour Saving):**
   - 1 epoch huấn luyện 40.000 mẫu trên T4 chỉ mất ~20 - 25 phút.
   - Huấn luyện 3 epochs $\approx$ **60 - 75 phút GPU** ($\le 4\%$ tổng hạn ngạch 30 giờ/tuần của người dùng!).
4. **Tự động Hóa Quy trình Khép Kín (One-Click Pipeline):**
   - `krun run` gửi job $\to$ Kaggle train LoRA $\to$ Tự động Merge LoRA vào Base $\to$ Tự động Quantize MNN INT4 $\to$ KRun stream logs về terminal $\to$ Tự động download file `.zip` MNN về máy local khi xong. Không cần mở trình duyệt!

---

## 3. Cấu Trúc Dự Án Python Local (`tools/finetune_qwen_kaggle/`)

```
tools/finetune_qwen_kaggle/
├── .krunignore                  # Bỏ qua logs, cache, checkpoints thừa
├── requirements.txt             # Danh sách dependencies cho môi trường Kaggle
├── pyproject.toml               # Metadata dự án
├── configs/
│   └── qwen_05b_lora_story.yaml # Tham số siêu việt (Hyperparameters)
└── src/
    ├── __init__.py
    ├── dataset.py               # Nạp và tokenize dataset từ /kaggle/input/
    ├── train.py                 # Kịch bản SFT LoRA với HuggingFace / TRL
    ├── export_mnn.py            # Merge LoRA và convert sang MNN INT4
    └── run_pipeline.py          # Entrypoint điều phối tuần tự train -> export
```

---

## 4. Implementation Steps

1. **Cài đặt KRun CLI & Kaggle API Credentials:**
   - Cài đặt KRun: `pip install git+https://github.com/nhminh107/KRun-PyProjectOnKaggle.git` (hoặc `pip install krun`).
   - Kiểm tra và đảm bảo file `~/.kaggle/kaggle.json` (chứa `{"username":"...", "key":"..."}`) đã được kích hoạt.
2. **Khởi tạo Project Structure & .krunignore:**
   - Tạo thư mục `tools/finetune_qwen_kaggle/`.
   - Cấu hình `.krunignore` để loại trừ `__pycache__`, `.git`, `.venv`, `outputs/` cục bộ.
3. **Cấu hình `requirements.txt` cho Kaggle Kernel:**
   ```text
   transformers>=4.45.0
   peft>=0.13.0
   trl>=0.11.0
   accelerate>=0.34.0
   bitsandbytes>=0.44.0
   mnn>=2.9.0
   mnn-llm
   datasets
   safetensors
   ```
4. **Kiểm tra Dry-Run với KRun CLI:**
   - Chạy lệnh kiểm thử dry-run xem dung lượng gói đóng gói:
     ```bash
     krun run src/run_pipeline.py --project tools/finetune_qwen_kaggle --dry-run
     ```
   - Đảm bảo gói đóng gói < 1 MB và không bị sót file rác.

---

## 5. Files to Create/Modify
- `tools/finetune_qwen_kaggle/requirements.txt`
- `tools/finetune_qwen_kaggle/.krunignore`
- `tools/finetune_qwen_kaggle/configs/qwen_05b_lora_story.yaml`
- `tools/finetune_qwen_kaggle/src/__init__.py`

---

## 6. Test Criteria
- [ ] KRun CLI được cài đặt thành công và nhận diện được Kaggle API token.
- [ ] Lệnh dry-run đóng gói code thành công với kích thước siêu nhỏ.
- [ ] Môi trường Kaggle test job khởi động thành công với cờ `--gpu T4 --internet`.
