# Phase 03: Novel-Wide NER & REL Unified Propagation

Status: ⬜ Pending
Dependencies: Phase 01, Phase 02

## Objective
Xây dựng động cơ tự động lan truyền và kế thừa dữ liệu thực thể (NER) và quan hệ xưng hô (REL) trên toàn bộ một tác phẩm. Khi mở một chương, hệ thống tự động quét văn bản nguyên tác tiếng Hán, nếu phát hiện thực thể đã biết trong kho tri thức của truyện thì tự động bổ sung vào chương; nếu cả hai nhân vật A và B cùng hiện diện trong chương thì mối quan hệ tương ứng sẽ được tự động trích xuất. Đồng thời mọi cập nhật thực thể ở chương bất kỳ sẽ tự động đồng bộ ngược lại vào kho tri thức chung của truyện.

## Requirements

### Functional Requirements
1. **Thuật Toán Tự Động Kế Thừa (Auto-Inheritance Scanner):**
   - Đầu vào: Danh sách đoạn văn Hán tự của chương hiện tại (`paragraphs[].zh`), và kho tri thức `novel_knowledge_base.json`.
   - Quét thực thể (NER):
     - Lấy tập hợp toàn bộ văn bản tiếng Hán của chương: `full_zh_text = " ".join([p.zh for p in paragraphs])`.
     - Với mỗi thực thể `ent` trong kho tri thức:
       - Kiểm tra nếu `ent.zh` xuất hiện trong `full_zh_text`:
         - Nếu `ent` chưa có trong danh sách NER của chương hiện tại -> Tự động thêm vào!
   - Quét quan hệ xưng hô (REL):
     - Với mỗi quan hệ `rel` trong kho tri thức:
       - Bóc tách tên tiếng Hán của nhân vật A (`zh_a`) và nhân vật B (`zh_b`).
       - Nếu CẢ HAI `zh_a` và `zh_b` cùng xuất hiện trong `full_zh_text`:
         - Nếu quan hệ này chưa có trong danh sách REL của chương -> Tự động trích xuất và bổ sung vào bảng quan hệ của chương!
2. **Đồng Bộ Hai Chiều (Bi-directional Synchronization):**
   - Chiều 1: Kho tri thức -> Chương (khi nạp chương hoặc khi bấm nút `🔄 Quét Kế Thừa Thực Thể`).
   - Chiều 2: Chương -> Kho tri thức: Khi người dùng thêm mới hoặc sửa thực thể/quan hệ trên giao diện Studio của bất kỳ chương nào và bấm `💾 Lưu Trực Tiếp`, hệ thống sẽ tự động cập nhật mục đó vào `novel_knowledge_base.json` của tác phẩm.
3. **Cung Cấp API Endpoints Mới Cho Tri Thức:**
   - `GET /api/novel/knowledge_base?novel=...`: Lấy toàn bộ thực thể & quan hệ của tác phẩm.
   - `POST /api/novel/knowledge_base`: Cập nhật trực tiếp kho tri thức của tác phẩm.
   - `POST /api/novel/propagate_chapter`: Nhận dữ liệu chương, thực hiện auto-inheritance và trả về chương đã được làm giàu thực thể.
   - `POST /api/novel/sync_all_chapters`: Quét đồng bộ toàn bộ các chương trong truyện (hữu ích sau khi nạp truyện mới hoặc sau khi thêm một loạt thực thể cốt lõi).

4. **Sàng Lọc Loại Trừ Chương Raw Đã Có & Sắp Xếp Tự Nhiên (Incremental Ingestion & Deduplication):**
   - Khi người dùng nạp thêm raw text (từ TXT/EPUB/HTML) vào một bộ truyện đã tồn tại:
     - Quét danh sách các chương hiện có trong thư mục tác phẩm (lấy số chương `chapter_num` và tiêu đề gốc Hán `raw_title`).
     - So sánh với danh sách chương mới bóc tách từ file nạp vào:
       - Nếu số chương hoặc tiêu đề chuẩn hóa đã tồn tại $\to$ **Bỏ qua (Skip), không ghi đè** để bảo vệ dữ liệu đã dịch và hiệu chuẩn.
       - Chỉ tạo file Markdown và chạy phân đoạn segment + Convert QT cho **các chương mới chưa có**.
     - **Sắp xếp tự nhiên (Natural Sort Order):** Đảm bảo thứ tự danh mục trong `audit_catalog.json` và danh sách file luôn theo đúng thứ tự toán học tự nhiên (1, 2, ..., 9, 10, 11, ... 100) thay vì sắp xếp chuỗi từ điển (1, 10, 2).
     - Báo cáo rõ ràng trong kết quả nạp: `Tổng số chương quét được`, `Số chương bỏ qua do đã có`, `Số chương mới được nạp thêm`.

## Implementation Steps
1. [ ] Xây dựng module `tools/novel_knowledge_base.py` chứa:
   - `scan_and_inherit_chapter(chapter_data, knowledge_base) -> chapter_data`: Kế thừa NER và REL.
   - `sync_chapter_to_knowledge_base(novel_slug, chapter_ner, chapter_rel)`: Đồng bộ ngược.
   - `scan_full_novel(novel_slug)`: Quét và tổng hợp tri thức toàn bộ tác phẩm.
2. [ ] Tích hợp vào `tools/serve_audit_dashboard.py`:
   - Trong `GET /api/chapter`: Tự động gọi `scan_and_inherit_chapter` để chương luôn có đầy đủ thực thể mới nhất.
   - Trong `POST /api/save_chapter`: Tự động gọi `sync_chapter_to_knowledge_base` để cập nhật kho tri thức chung.
   - Thêm các endpoints quản lý tri thức truyện.
3. [ ] Cập nhật giao diện thanh `QuickMetaBar` trong Studio: Hiển thị rõ thực thể kế thừa từ truyện (badge phân biệt màu sắc giữa thực thể tạo riêng của chương và thực thể kế thừa từ kho truyện).
4. [ ] Viết unit tests kiểm tra: thực thể xuất hiện ở chương sau được tự động nhận diện và nạp vào, quan hệ khi có cả 2 nhân vật được tự động trích xuất.

## Files to Create/Modify
- `tools/novel_knowledge_base.py` - Core logic quét kế thừa và đồng bộ.
- `tools/serve_audit_dashboard.py` - Tích hợp auto-inheritance vào API.
- `data/audit_dataset_readable/index.html` - Hiển thị badge thực thể và nút quản lý tri thức truyện.
- `tests/test_novel_wide_propagation.py` (Mới) - Test suite kiểm tra tính chính xác của thuật toán kế thừa.

## Test Criteria
- [ ] Chương 2 nhắc tới nhân vật đã khai báo ở Chương 1 thì Chương 2 tự động có nhân vật đó trong bảng NER.
- [ ] Chương có cả 2 nhân vật A và B tự động nhận được quan hệ xưng hô của A và B.
- [ ] Chương chỉ có 1 nhân vật (A hoặc B) sẽ KHÔNG bị gán nhầm quan hệ của A và B.

---
Next Phase: [Phase 04: Segment Merging Engine & Undo/Redo Integration](file:///plans/261109-2035-bookshelf-ui-segment-merge-unified-ner-qt/phase-04-segment-merging-engine.md)
