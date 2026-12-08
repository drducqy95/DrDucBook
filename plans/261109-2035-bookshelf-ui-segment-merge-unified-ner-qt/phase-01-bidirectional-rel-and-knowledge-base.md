# Phase 01: Bidirectional REL Schema & Novel Knowledge Base Storage

Status: ⬜ Pending
Dependencies: None

## Objective
Xây dựng mô hình dữ liệu quan hệ xưng hô đủ 2 chiều ($A \to B$ và $B \to A$) và cấu trúc lưu trữ kho tri thức chung của từng tác phẩm (`novel_knowledge_base.json`). Đảm bảo bộ phân tích (parser) và bộ ghi (serializer) Markdown tương thích ngược hoàn hảo với 270 chương hiện có.

## Requirements

### Functional Requirements
1. **Schema Quan Hệ Xưng Hô 2 Chiều (Bidirectional Relationships):**
   - Mỗi thực thể quan hệ gồm:
     - `entity_a`: Tên nhân vật A (kèm chữ Hán nếu có, ví dụ `姜离 (Khương Ly)`).
     - `entity_b`: Tên nhân vật B (kèm chữ Hán nếu có, ví dụ `周明云 (Chu Minh Vân)`).
     - `role`: Mối quan hệ tổng quát (ví dụ `Đồng môn sư huynh đệ / Phản đồ`).
     - `a_to_b`: Chiều xưng hô A gọi/xưng với B (ví dụ `Khương Ly xưng 'ta / tại hạ', gọi Chu Minh Vân là 'Chu sư huynh / các hạ'`).
     - `b_to_a`: Chiều xưng hô B gọi/xưng với A (ví dụ `Chu Minh Vân xưng 'tiểu nhân / ta', gọi Khương Ly là 'Khương sư đệ'`).
     - `context`: Ghi chú sắc thái/ngữ cảnh (ví dụ `Lạnh lùng, đối đầu, sau hoảng sợ`).
2. **Định Dạng Bảng Markdown Chương Mới (5 cột):**
   ```markdown
   ### 2. Quan Hệ Xưng Hô & Ngôi Thứ (REL)
   | Nhân Vật A | Nhân Vật B | Vai Vế / Bối Cảnh | Chiều A -> B (A xưng / gọi B) | Chiều B -> A (B xưng / gọi A) |
   | :--- | :--- | :--- | :--- | :--- |
   | **姜离 (Khương Ly)** | **周明云 (Chu Minh Vân)** | Đồng môn / Truy bắt phản đồ | Xưng 'ta / tại hạ', gọi 'Chu sư huynh / các hạ' | Xưng 'tiểu nhân / ta', gọi 'Khương sư đệ' |
   ```
3. **Bộ Phân Tích Tương Thích Ngược (Backward-Compatible Parser):**
   - Hỗ trợ đọc cả định dạng 4 cột cũ (`Cặp Quan Hệ | Ngôi Thứ (Gốc) | Quy Chuẩn Dịch | Ngữ Cảnh Xưng Hô`) và định dạng 5 cột mới.
   - Nếu gặp bảng 4 cột cũ: Tự động tách `Quy Chuẩn Dịch` hoặc `Ngữ Cảnh Xưng Hô` để điền hợp lệ vào `a_to_b` và `b_to_a`.
4. **Tập Tin Lưu Trữ Kho Tri Thức Toàn Truyện (`novel_knowledge_base.json`):**
   - Đặt tại: `data/audit_dataset_readable/{novel_slug}/novel_knowledge_base.json`.
   - Cấu trúc:
     ```json
     {
       "novel_id": "01_thai_nhat_dao_qua",
       "title": "Thái Nhất Đạo Quả",
       "genre": "Huyền Môn / Tiên Hiệp Cổ Điển",
       "updated_at": "2026-11-09T20:30:00Z",
       "ner": [
         {"zh": "姜离", "vi": "Khương Ly", "category": "PER", "desc": "Nam, nhân vật chính, 17 tuổi..."},
         {"zh": "鼎湖派", "vi": "Đỉnh Hồ phái", "category": "ORG", "desc": "Tông môn tiên đạo lớn..."}
       ],
       "relationships": [
         {
           "entity_a": "姜离 (Khương Ly)",
           "entity_b": "周明云 (Chu Minh Vân)",
           "role": "Đồng môn sư huynh đệ / Truy bắt phản đồ",
           "a_to_b": "Khương Ly xưng 'ta / tại hạ', gọi Chu Minh Vân là 'Chu sư huynh / các hạ'",
           "b_to_a": "Chu Minh Vân xưng 'tiểu nhân / ta', gọi Khương Ly là 'Khương sư đệ'",
           "context": "Lạnh lùng, đối đầu"
         }
       ]
     }
     ```
5. **Cập Nhật Bộ Tiêm Ngữ Cảnh Dataset Exporter:**
   - Trong `tools/dataset_exporter.py`: Khi format context cho prompt SFT/ChatML, biểu diễn cả 2 chiều:
     ```
     [Quan hệ xưng hô]:
     - Khương Ly -> Chu Minh Vân: Xưng 'ta / tại hạ', gọi 'Chu sư huynh / các hạ'
     - Chu Minh Vân -> Khương Ly: Xưng 'tiểu nhân / ta', gọi 'Khương sư đệ'
     ```

## Implementation Steps
1. [ ] Cập nhật hàm `parse_markdown_chapter()` và `format_chapter_markdown()` trong `tools/dataset_exporter.py` và `tools/serve_audit_dashboard.py` hỗ trợ bảng REL 5 cột 2 chiều và tương thích 4 cột cũ.
2. [ ] Xây dựng class `NovelKnowledgeBaseManager` trong `tools/novel_knowledge_base.py` để quản lý đọc, ghi, cập nhật `novel_knowledge_base.json`.
3. [ ] Viết script migrate tự động: quét toàn bộ 270 chương hiện có, tổng hợp NER và REL ban đầu vào `novel_knowledge_base.json` cho 9 bộ truyện.
4. [ ] Cập nhật `CleanDatasetExporter.format_context_string()` để format quan hệ 2 chiều rõ nét.
5. [ ] Viết unit tests kiểm tra tính chính xác của schema và tính tương thích ngược.

## Files to Create/Modify
- `tools/novel_knowledge_base.py` (Mới) - Quản lý kho tri thức chung của từng bộ truyện.
- `tools/dataset_exporter.py` - Cập nhật parser, serializer và context injector.
- `tools/serve_audit_dashboard.py` - Cập nhật parser và serializer.
- `tests/test_novel_knowledge_base.py` (Mới) - Test case kiểm định schema và migration.

## Test Criteria
- [ ] Parser đọc được cả bảng 4 cột cũ và bảng 5 cột mới không mất mát dữ liệu.
- [ ] Cấu trúc 2 chiều $A \to B$ và $B \to A$ được xuất chuẩn mực trong các mẫu ChatML JSONL.
- [ ] File `novel_knowledge_base.json` được tạo thành công cho các tác phẩm với JSON hợp lệ.

---
Next Phase: [Phase 02: NER-Prioritized QT2025 Conversion Engine](file:///plans/261109-2035-bookshelf-ui-segment-merge-unified-ner-qt/phase-02-ner-prioritized-qt-engine.md)
