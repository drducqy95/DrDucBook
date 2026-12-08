# Phase 06: Integration Verification, Zero-Pollution & Conformance Tests

Status: ⬜ Pending
Dependencies: Phase 01, Phase 02, Phase 03, Phase 04, Phase 05

## Objective
Xây dựng và thực thi bộ kiểm thử tự động toàn diện (Comprehensive Automated Verification Suite) bao phủ cả 5 tính năng nâng cấp:
1. Tính năng gộp phân đoạn (Segment Merging & Undo).
2. Schema và cơ chế xuất xưng hô 2 chiều ($A \to B$ và $B \to A$).
3. Cơ chế tự động quét kế thừa NER & REL trên toàn bộ tác phẩm.
4. Động cơ QT2025 ưu tiên thay thế thực thể NER khi convert.
5. Kiểm định tính toàn vẹn và cam kết 100% Zero-Pollution của tập dataset xuất ra.

## Requirements

### Test Suites to Execute

1. **Segment Merging & Integrity Test (`tests/test_segment_merge_logic.py`):**
   - Giả lập tải dữ liệu chương 5 đoạn.
   - Gọi logic gộp đoạn 2 với đoạn 3.
   - Xác nhận: số đoạn giảm từ 5 xuống 4. Nội dung đoạn 2 chứa nội dung nối của cả đoạn 2 và đoạn 3.
   - Thử nghiệm Undo: phục hồi đúng 5 đoạn ban đầu.
   - Kiểm tra lưu và parse lại file Markdown: đảm bảo tính toàn vẹn cú pháp `# Đoạn`.

2. **Bidirectional Relationship & Schema Test (`tests/test_bidirectional_rel.py`):**
   - Kiểm tra parser đọc đúng bảng 5 cột có `Chiều A -> B` và `Chiều B -> A`.
   - Kiểm tra parser tương thích ngược với bảng 4 cột cũ.
   - Kiểm tra bộ tiêm ngữ cảnh `CleanDatasetExporter` xuất chuẩn cả 2 chiều trong prompt ChatML/Alpaca.

3. **Novel Knowledge Base & Auto-Inheritance Test (`tests/test_novel_knowledge_base.py`):**
   - Tạo kho tri thức mẫu chứa các thực thể và quan hệ xưng hô.
   - Giả lập một chương mới có chứa các chữ Hán của thực thể.
   - Kiểm tra hàm `scan_and_inherit_chapter`: xác nhận thực thể được tự động nhận diện và bổ sung vào chương.
   - Xác nhận quan hệ xưng hô được trích xuất khi cả 2 nhân vật A và B cùng hiện diện.
   - Xác nhận quan hệ KHÔNG bị trích xuất nếu chỉ có 1 nhân vật xuất hiện.

4. **NER-Prioritized QT Convert Test (`tests/test_qt2025_ner_priority.py`):**
   - Chạy convert một đoạn văn tiếng Hán có chứa tên riêng và môn phái trong bảng NER.
   - So sánh giữa convert thông thường và convert có truyền `custom_ner`.
   - Xác nhận từ khóa NER luôn được thế bằng đúng giá trị chỉ định.

5. **Full Regression Suite Run:**
   - Chạy lại toàn bộ 34 tests hiện có + các tests mới viết để đảm bảo không có bất kỳ regression nào.

## Implementation Steps
1. [ ] Viết các kịch bản kiểm thử tự động tương ứng.
2. [ ] Chạy kiểm thử tự động qua `python -m unittest`.
3. [ ] Đo lường benchmark thời gian phản hồi của các chức năng mới.
4. [ ] Cập nhật tiến độ `project_progress.json` lên 100% khi hoàn thành.

## Files to Create/Modify
- `tests/test_segment_merge_logic.py` - Test logic gộp đoạn và undo.
- `tests/test_bidirectional_rel.py` - Test quan hệ 2 chiều.
- `tests/test_novel_knowledge_base.py` - Test kho tri thức và kế thừa tự động.
- `tests/test_qt2025_ner_priority.py` - Test ưu tiên NER khi convert.

## Test Criteria
- [ ] 100% tất cả các bài test mới và cũ đều PASS sạch sẽ.
- [ ] Không có lỗi suy giảm hiệu năng trên máy chủ và giao diện người dùng.

---
Plan Complete! Ready for user review and approval.
