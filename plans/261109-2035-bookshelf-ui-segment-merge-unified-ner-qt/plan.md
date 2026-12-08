# Plan: Studio Bookshelf UX, Segment Merging, Novel-Wide Unified NER/REL & NER-Prioritized QT Convert

Created: 2026-11-09T20:35:00+07:00
Status: 🟢 Completed
Milestone ID: M194 / Task 193.7
Version: 1.0.0

## Overview
Nâng cấp và tinh chỉnh trải nghiệm người dùng cùng hệ thống dữ liệu thông minh cho Universal Dataset Authoring Studio & Publishing Suite theo 5 yêu cầu trọng tâm:

1. **Khôi phục tính năng gộp segment (Segment Merging):** Cung cấp nút `🔽 Gộp` trên từng đoạn văn (mặc định gộp với đoạn ngay phía dưới nó), gộp liền mạch cả 3 cột [ZH], [QT], [VI], tự động đánh lại số thứ tự, lưu trữ đầy đủ trong Undo/Redo stack (`Ctrl+Z`).
2. **Giao diện Kho Sách (Bookshelf View) & Split Workspace 2 cột:**
   - Màn hình chính chuyển đổi thành Kệ Sách (Bookshelf Grid) sang trọng với các Book Cards hiển thị bìa sách nghệ thuật (gradient/spine 3D), thông tin tác giả, thể loại, số chương và thanh tiến độ.
   - Khi bấm vào một tác phẩm, chuyển sang giao diện Split Workspace: Cột trái (Mục lục chương thu gọn ~320px) + Cột phải (Bảng điều chỉnh Dataset Studio 3 cột đầy đủ chức năng), giúp chuyển chương tức thì mà không cần đóng mở modal.
   - **Đánh dấu hiển thị trạng thái 3 mức trên mục lục:**
     - 🟢 **Đã checkin dataset** (Đã đối soát hoàn chỉnh, đạt chuẩn SFT / sẵn sàng huấn luyện).
     - 🟡 **Đang thực hiện** (Đang dịch dở dang hoặc đã hiệu chỉnh một phần).
     - ⚪ **Chưa xây dựng** (Mới nạp raw hoặc mới chạy Convert QT2025, chưa có bản dịch chuẩn).
     - Bộ lọc tab nhanh trên đầu mục lục: `Tất cả` | `Đã checkin` | `Đang làm` | `Chưa làm`.
3. **Thống nhất dữ liệu NER & Relationship trong toàn bộ tác phẩm (Novel-Wide Knowledge Base):**
   - Thiết lập kho tri thức chung `novel_knowledge_base.json` cho từng bộ truyện.
   - Cơ chế tự động kế thừa (Auto-Inheritance): Khi mở hoặc phân tích một chương, hệ thống tự động quét văn bản tiếng Hán (`[ZH]`), nếu thực thể trong kho tri thức xuất hiện thì tự động bổ sung vào NER của chương; nếu cả 2 thực thể A và B của một mối quan hệ cùng xuất hiện trong chương thì relationship đó cũng tự động được trích xuất vào chương.
   - Mọi thực thể/quan hệ mới tạo ở bất kỳ chương nào đều tự động đồng bộ ngược lại vào kho tri thức chung của truyện.
4. **Quan hệ xưng hô đủ 2 chiều A>B và B>A (Bidirectional Relationships):**
   - Chuẩn hóa cấu trúc quan hệ nhân vật: ghi nhận tường minh cách A xưng hô/gọi B ($A \to B$) và cách B xưng hô/gọi A ($B \to A$), kèm vai vế và sắc thái ngữ cảnh.
   - Cập nhật định dạng bảng Markdown, UI Modal gán quan hệ 2 chiều, và bộ tiêm ngữ cảnh (Context Conditioning) cho tập huấn luyện AI.
5. **Dịch QT sử dụng NER để thế khi chạy xuất Convert (NER-Prioritized QT Convert):**
   - Nâng cấp `QT2025Engine` với cơ chế ưu tiên thay thế thực thể cao nhất (Custom NER Pre-Substitution / Trie Match): Các tên riêng, môn phái, địa danh, đạo quả trong bảng NER của truyện sẽ được thế thẳng sang bản dịch chuẩn tiếng Việt trước khi chạy thuật toán Convert từ điển QT2025, giúp cột `[Convert QT]` chuẩn xác và bám sát thế giới quan truyện.
6. **Sàng lọc loại trừ chương raw đã có & Sắp xếp tự nhiên (Incremental Ingestion & Deduplication):**
   - Khi nạp thêm file truyện vào bộ truyện đã có: Tự động phát hiện các chương đã tồn tại theo số chương / tiêu đề chuẩn hóa để bỏ qua (skip), chỉ nạp và phân đoạn các chương raw mới chưa có.
   - Tự động sắp xếp lại toàn bộ danh mục chương theo thứ tự tự nhiên (`Natural Sort Order`: Chương 1, 2, ..., 9, 10, 11...).

---

## Tech Stack
- **Backend:** Python 3.12+, `http.server`, `urllib`, `re`, `json`, `mmap`.
- **Frontend:** HTML5, Modern CSS3 Flexbox & CSS Grid, Vanilla JavaScript ES6+ (Zero external UI library, high-speed DOM rendering).
- **Data Persistence:** UTF-8 Markdown (`data/audit_dataset_readable/{novel}/*.md`), JSON Knowledge Base (`novel_knowledge_base.json`), Catalog (`audit_catalog.json`).

---

## Phases Breakdown

| Phase | Name | Description | Status | Progress |
| :---: | :--- | :--- | :---: | :---: |
| **01** | **Bidirectional REL Schema & Novel Knowledge Base Storage** | Chuẩn hóa schema 2 chiều $A \to B$, $B \to A$, lưu trữ `novel_knowledge_base.json`, tương thích ngược parser Markdown | 🟢 Done | 100% |
| **02** | **NER-Prioritized QT2025 Conversion Engine** | Tích hợp bảng thế NER ưu tiên cao nhất vào `tools/qt2025_engine.py`, cập nhật API convert chương và convert văn bản | 🟢 Done | 100% |
| **03** | **Novel-Wide NER/REL Propagation & Incremental Ingestion** | Tự động kế thừa NER/REL vào chương, đồng bộ 2 chiều, lọc loại trừ chương raw đã có & sắp xếp tự nhiên | 🟢 Done | 100% |
| **04** | **Segment Merging Engine & Undo/Redo Integration** | Chức năng gộp đoạn với đoạn dưới (`mergeWithNextSegment`), cập nhật giao diện 3 cột, đồng bộ phím tắt và Undo stack | 🟢 Done | 100% |
| **05** | **Bookshelf UI & Split Workspace Navigation** | Chuyển đổi màn hình chính thành Kệ Sách (Bookshelf), Split Workspace 2 cột (TOC 3 trạng thái bên trái, Studio bên phải) | 🟢 Done | 100% |
| **06** | **Integration Verification, Zero-Pollution & Conformance Tests** | Bộ test tự động toàn diện: gộp đoạn, xưng hô 2 chiều, kế thừa NER/REL, convert ưu tiên NER, test giao diện | 🟢 Done | 100% |

---

## Quick Commands
- Start Phase 1: `/code phase-01`
- Check progress: `/next`
- Save context: `/save-brain`
