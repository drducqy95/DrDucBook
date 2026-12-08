# Phase 01: Dataset Schema, Clean Exporter & Automated Quality Validator

Status: ✅ Complete
Completed: 2026-11-09T19:16:00+07:00
Dependencies: None (builds on existing calibrated chapters and catalog)

## Objective
Xây dựng hệ thống dataset chuẩn hóa, sạch sẽ để phục vụ trực tiếp cho việc huấn luyện mô hình (LLM SFT / Speculative Decoding NMT / DPO), với quy chuẩn nghiêm ngặt:
- **Cách ly tuyệt đối cột Convert:** Dữ liệu huấn luyện CHỈ được lấy từ `[Raw ZH]` -> `[Dịch Chuẩn VI]` kết hợp với Context Prompt từ `[NER]` và `[REL]`. Không có bất kỳ dòng nào từ Convert bị rò rỉ vào dataset.
- Cung cấp các định dạng xuất khẩu tiêu chuẩn công nghiệp: ChatML JSONL, Alpaca JSONL, Parallel Pair JSONL.
- Tích hợp bộ kiểm định chất lượng tự động (Automated Quality Validator) loại trừ các lỗi lệch đoạn, tỉ lệ độ dài dị thường và lệch thực thể.

## Requirements

### Functional Requirements
1. **Quy chuẩn Schema Mẫu Huấn Luyện (Training Sample Schema):**
   - Mỗi mẫu huấn luyện bao gồm:
     - `system_prompt`: Quy chuẩn dịch truyện, hướng dẫn xưng hô theo ngữ cảnh.
     - `context`: Bảng NER (thực thể xuất hiện trong đoạn) + Quan hệ xưng hô (REL) có liên quan.
     - `input` (`prompt`): Bản gốc chữ Hán `[ZH]` (1 đoạn hoặc cụm 2-4 đoạn liền mạch).
     - `output` (`target`): Bản dịch chuẩn tiếng Việt `[VI]` tương ứng.
     - `metadata`: Novel ID, chapter index, paragraph range, genre style, character count.
2. **Định dạng xuất (Multi-Format Exporter):**
   - `ChatML JSONL` (`<|im_start|>system...<|im_start|>user...<|im_start|>assistant...`).
   - `Alpaca JSONL` (`instruction`, `input`, `output`).
   - `Direct Parallel TSV / JSONL` (`src_zh`, `tgt_vi`, `context`).
3. **Bộ lọc & Kiểm định chất lượng (Dataset Quality Filter & Validator):**
   - **Tỉ lệ độ dài ký tự:** $0.45 \le \text{word\_ratio} \le 2.2$. Các đoạn vượt ngưỡng bị đánh dấu cờ cảnh báo (flagged).
   - **Bảo toàn Thực Thể (NER Integrity):** Nếu đoạn ZH chứa thực thể chính xác, kiểm tra xem tên tiếng Việt quy chuẩn có xuất hiện trong VI hay không.
   - **Lọc rác & Watermark:** Loại bỏ triệt để các đoạn thông báo nguồn ("DTV-EBOOK", "Chương tiếp theo...", "Nguồn: ...").
   - **Zero-Pollution Check:** Kiểm tra kiểm toán tự động khẳng định không có bất kỳ xâu ký tự nào thuộc về bản dịch thô Convert lọt vào output.
4. **Endpoint API & Giao diện:**
   - Endpoint `/api/export_dataset?format=chatml&novel=all` để tải dataset trọn gói chỉ với 1 click.

## Implementation Steps
1. [x] Tạo file `tools/dataset_exporter.py` chứa class `CleanDatasetExporter` và `DatasetQualityValidator`.
2. [x] Viết hàm trích xuất ngữ cảnh NER và quan hệ REL phù hợp với từng đoạn văn (Context-aware entity extraction).
3. [x] Cài đặt các template ChatML, Alpaca và Parallel TSV.
4. [x] Viết test tự động kiểm tra tính sạch (zero pollution test) và độ cân xứng 1:1.
5. [x] Tích hợp API xuất dataset vào `tools/serve_audit_dashboard.py`.
6. [x] Bổ sung nút "📦 Xuất Dataset Huấn Luyện" trên giao diện web Studio.

## Files to Create/Modify
- `tools/dataset_exporter.py` - Core logic trích xuất, chuẩn hóa, lọc chất lượng và xuất dataset.
- `tools/serve_audit_dashboard.py` - Tích hợp endpoint `/api/export_dataset` và `/api/dataset_stats`.
- `data/audit_dataset_readable/index.html` - Thêm modal và nút bấm cấu hình xuất dataset.
- `tests/test_dataset_exporter.py` - Test case kiểm tra zero-pollution, schema hợp lệ và filter.

## Test Criteria
- [x] Xuất thử mẫu SFT không gặp bất kỳ lỗi Unicode hay schema lỗi nào.
- [x] Xác nhận 100% mẫu xuất ra không chứa bất kỳ từ ngữ độc quyền của bản convert.
- [x] Kiểm định tính cân xứng `[ZH] == [VI]` đạt 100%.

---
Next Phase: [Phase 02: QT2025 Python Engine & Convert API](file:///plans/261109-1845-dataset-authoring-studio-suite/phase-02-qt2025-convert-engine.md)
