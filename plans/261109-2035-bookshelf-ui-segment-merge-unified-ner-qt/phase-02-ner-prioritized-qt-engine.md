# Phase 02: NER-Prioritized QT2025 Conversion Engine

Status: ⬜ Pending
Dependencies: Phase 01

## Objective
Nâng cấp `QT2025Engine` ([`tools/qt2025_engine.py`](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/tools/qt2025_engine.py)) với cơ chế thay thế ưu tiên cao nhất cho thực thể NER (`custom_ner_dict`). Khi chạy Convert văn bản, chương, hoặc toàn bộ tác phẩm, các tên riêng, địa danh, môn phái, chức vị trong bảng NER sẽ được ưu tiên dịch sang từ tiếng Việt chuẩn trước khi thuật toán từ điển QT2025 can thiệp, triệt tiêu tình trạng dịch sai hoặc dịch từ ghép thô kệch.

## Requirements

### Functional Requirements
1. **Thuật Toán Khớp Ưu Tiên Cao Nhất (Longest-Match NER Pre-Substitution):**
   - Tiếp nhận từ điển thực thể động: `custom_ner: Dict[str, str]` (ví dụ `{"姜离": "Khương Ly", "鼎湖派": "Đỉnh Hồ phái", "大周姬氏": "Cơ thị nhà Đại Chu", "道果": "Đạo Quả"}`).
   - Sắp xếp các cụm từ tiếng Hán theo độ dài giảm dần (Longest Match First) để tránh tình trạng từ ngắn ghi đè từ dài (ví dụ `姜离` không bị cắt vụn thành `姜` + `离`).
   - Thay thế trực tiếp hoặc gán token bảo vệ (Protected Token Placeholder, ví dụ `\x01NER_0\x02`), sau đó cho phần còn lại chạy qua động cơ QT2025 mmap 840k terms, rồi khôi phục lại các token đã thay thế.
   - Hoặc tích hợp cây tiền tố (Prefix Trie) tra cứu thực thể song song trong vòng lặp chính của tokenizer QT2025: nếu phát hiện prefix khớp với `custom_ner`, ưu tiên lấy nghĩa từ NER và nhảy qua độ dài ký tự đó.
2. **Hỗ Trợ Toàn Diện Các Chế Độ Convert:**
   - `convert_text(text, custom_ner=None) -> str`: Convert từng đoạn văn.
   - `convert_chapter(paragraphs, custom_ner=None) -> List[Dict]`: Convert toàn bộ các đoạn trong chương.
   - `batch_convert_novel(novel_slug) -> Dict`: Chạy lại convert cho toàn bộ các chương trong một bộ truyện sử dụng kho thực thể `novel_knowledge_base.json` của bộ truyện đó.
3. **Cập Nhật API Server (`tools/serve_audit_dashboard.py`):**
   - `POST /api/convert_text`: Nhận thêm tham số `novel` hoặc `custom_ner`.
   - `POST /api/convert_chapter`: Tự động nạp `novel_knowledge_base.json` của tác phẩm đó và áp dụng `custom_ner` vào quá trình convert.
   - `POST /api/novel/batch_convert`: Kích hoạt chạy convert hàng loạt cho toàn bộ tác phẩm.

## Implementation Steps
1. [ ] Nâng cấp class `QT2025Engine` trong `tools/qt2025_engine.py`:
   - Thêm phương thức `build_ner_trie(custom_ner)` hoặc regex-tokenized replacement.
   - Cập nhật `convert_text()` để hỗ trợ tham số `custom_ner`.
2. [ ] Thêm phương thức `batch_convert_chapter_markdown(md_file_path, custom_ner)` để cập nhật trực tiếp cột `[QT]` trong file Markdown.
3. [ ] Cập nhật endpoint `/api/convert_chapter` và `/api/convert_text` trong `tools/serve_audit_dashboard.py` tự động đọc NER của truyện để tiêm vào Convert.
4. [ ] Viết unit tests kiểm tra: thực thể trong NER luôn được thay thế chuẩn xác 100%, không bị ảnh hưởng bởi từ điển QT thông thường.

## Files to Create/Modify
- `tools/qt2025_engine.py` - Cập nhật engine thuật toán ưu tiên NER.
- `tools/serve_audit_dashboard.py` - Cập nhật các endpoint API convert.
- `tests/test_qt2025_ner_priority.py` (Mới) - Test suite kiểm tra độ ưu tiên của NER khi convert.

## Test Criteria
- [ ] Từ khóa có trong NER (ví dụ `姜离`) được convert thành đúng nghĩa chỉ định (`Khương Ly`) ngay cả khi từ điển QT chứa nghĩa khác.
- [ ] Không làm suy giảm hiệu năng convert (tốc độ vẫn đạt < 1.0 ms / đoạn văn).
- [ ] Toàn bộ các ký tự không thuộc NER vẫn được phân tích ngữ pháp và dịch theo quy chuẩn QT2025 mmap bình thường.

---
Next Phase: [Phase 03: Novel-Wide NER & REL Unified Propagation](file:///plans/261109-2035-bookshelf-ui-segment-merge-unified-ner-qt/phase-03-novel-wide-ner-propagation.md)
