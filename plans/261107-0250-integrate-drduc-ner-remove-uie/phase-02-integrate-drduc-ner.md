# Phase 02: Core DrDuc MiniRBT NER Onnx Engine Polish

Status: ✅ Completed
Dependencies: Phase 01

## Objective
Hoàn thiện và tối ưu hóa `DrDucNerOnnxEngine.kt` làm engine bóc tách thực thể sâu duy nhất:
1. Chuyển sang sử dụng `BertWordPieceTokenizer` từ Phase 01.
2. Tinh chỉnh ngưỡng xác suất thích ứng (adaptive thresholds):
   - $0.70$ đối với danh mục có tính nhạy cảm cao: `PERSON`, `FACTION`, `FOREIGN_NAME`.
   - $0.50$ đối với các danh mục thuật ngữ / tri thức: `REALM`, `SKILL`, `WEAPON_ARTIFACT`, `ITEM_RESOURCE`, `LOCATION`, `GENERAL_TERM`.
3. Bổ sung hỗ trợ nạp model linh hoạt:
   - Ưu tiên tìm `drduc_minirbt_ner_int8.onnx` hoặc `model_int8.onnx` (11.89 MB).
   - Tự động nhận diện cấu hình thread tối ưu dựa trên số lõi CPU của thiết bị (mặc định 2 threads).
4. Viết hàm kiểm tra tính sẵn sàng `isModelReady(dir: File): Boolean`.

## Implementation Steps
1. [x] **Step 1 - Tokenizer & Input Binding**:
   - Thay thế `UieMicroTokenizer` bằng `BertWordPieceTokenizer`.
   - Chuẩn hóa đầu vào tensor: `input_ids`, `token_type_ids`, `attention_mask`.
2. [x] **Step 2 - Category & BIO Decoding Refinement**:
   - Đảm bảo mapping 19 nhãn BIO chính xác 100% với schema `drduc_ner_schema.json`:
     `O`, `B-PER`, `I-PER`, `B-FAC`, `I-FAC`, `B-LOC`, `I-LOC`, `B-REALM`, `I-REALM`, `B-SKILL`, `I-SKILL`, `B-WEA`, `I-WEA`, `B-ITEM`, `I-ITEM`, `B-FOR`, `I-FOR`, `B-TERM`, `I-TERM`.
   - Xử lý gộp liên tục các nhãn BIO tránh đứt đoạn thực thể.
3. [x] **Step 3 - Performance & Threading Optimizations**:
   - Sử dụng `OrtSession.SessionOptions.OptLevel.ALL_OPT`.
   - Quản lý đóng mở session an toàn với `AutoCloseable`.
4. [x] **Step 4 - Unit Tests**:
   - Viết các test case xác thực `DrDucNerOnnxEngine` bóc tách đúng 9 loại thực thể qua tệp model và vocab thực tế.

## Files to Create/Modify
- `app/src/main/java/io/legado/app/model/nlp/DrDucNerOnnxEngine.kt` (Modify)
- `app/src/test/java/io/legado/app/model/nlp/DrDucNerEngineTest.kt` (Modify/Enhance)

## Test Criteria
- [x] Bóc tách chính xác các thực thể mẫu đa bối cảnh (Tần Minh, Ô kim chùy, Xích Hà thành, Roland, Hogwarts, Mangekyou Sharingan).
- [x] Thời gian suy luận $\le 30$ ms cho chunk 160 ký tự trên CPU di động.
