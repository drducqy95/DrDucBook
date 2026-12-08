# Decision: Bookshelf Workspace, Bidirectional REL, and NER-Prioritized Convert

> **Status:** APPROVED  
> **Date:** 2026-11-09T20:41:00+07:00  
> **Scope:** Universal Dataset Authoring Studio & Publishing Suite (Milestone P194)  
> **Tags:** `bookshelf-ui`, `split-workspace`, `bidirectional-rel`, `novel-knowledge-base`, `qt2025-ner-priority`, `segment-merge`

---

## 1. Context & Problem Statement
Phiên bản trước của Studio tập trung vào quy trình bóc tách chương, convert QT2025 độc lập, và đóng gói EPUB 3. Tuy nhiên, trong quá trình thẩm định và hiệu chuẩn thực tế dài hạn, người dùng gặp 5 điểm nghẽn nghiệp vụ lớn:
1. **Phân mảnh thực thể (NER/REL Fragmented per Chapter):** Mỗi file chương độc lập lưu giữ một bảng NER và REL riêng. Nhân vật chính "Khương Ly" hoặc môn phái "Đỉnh Hồ" ở chương 1 không tự động xuất hiện ở chương 2 hay chương 30, dẫn đến việc người dùng phải nhập lại hoặc thiếu hụt thực thể khi trích xuất dataset.
2. **Quan hệ xưng hô một chiều (Unidirectional Pronouns):** Bảng quan hệ trước đây gộp chung vào 1 cột văn bản mô tả. Trong tiếng Việt và tiếng Hán, cách A xưng/gọi B khác hoàn toàn với cách B xưng/gọi A (ví dụ: A là sư huynh xưng 'ta' gọi B là 'sư đệ', B là sư đệ xưng 'đệ' gọi A là 'sư huynh'). Nếu không tách 2 chiều $A \to B$ và $B \to A$, mô hình AI sẽ bị nhầm lẫn ngôi thứ khi sinh lời thoại.
3. **Cột Convert QT chưa tận dụng NER:** Thuật toán QT2025 tra cứu theo từ điển chung (840k terms). Các tên riêng độc đắc của truyện (tên nhân vật chính, pháp bảo, môn phái) bị dịch thành nghĩa từ điển thông thường hoặc phiên âm thô, làm người biên tập mất nhiều thời gian sửa lại.
4. **Thiếu công cụ gộp đoạn (Segment Merging):** Các phân đoạn thoại ngắn hoặc câu miêu tả đi liền câu thoại bị phân mảnh khi chia segment tự động. Người dùng cần tính năng gộp nhanh đoạn văn với đoạn phía dưới.
5. **Giao diện dạng danh sách cuộn dài cồng kềnh:** Danh sách 9 bộ truyện 270 chương hiển thị dạng accordions trải dài hàng chục ngàn pixel, khi bấm vào chương lại mở pop-up modal trùm toàn màn hình gây mất ngữ cảnh và khó duyệt chương liên tục.

---

## 2. Decision & Architecture Strategy

### 2.1. Bookshelf View & Split Workspace
- Chuyển đổi màn hình chính thành **Kệ Sách (Bookshelf Grid)** với Book Cards sang trọng mô phỏng sách thật (bìa SVG/ảnh, tiến độ, thể loại).
- Khi chọn 1 bộ truyện, chuyển thẳng vào **Split Workspace**:
  - **Cột trái (~280px):** Mục lục chương có tìm kiếm, trạng thái hoàn thành, chọn chương chuyển tức thì trong DOM mà không cần reload.
  - **Cột phải:** Bảng điều chỉnh Dataset Studio 3 cột đầy đủ tính năng.

### 2.2. Novel-Wide Unified Knowledge Base & Auto-Inheritance
- Mỗi thư mục tác phẩm sở hữu một file tri thức chung `novel_knowledge_base.json` lưu giữ toàn bộ NER và REL của tác phẩm đó.
- **Auto-Inheritance:** Khi nạp một chương, hệ thống tự động quét chuỗi Hán tự `[ZH]`. Nếu xuất hiện tên nhân vật/thực thể trong kho truyện, tự động tiêm vào bảng NER của chương. Nếu cả 2 nhân vật của một mối quan hệ cùng xuất hiện trong chương, mối quan hệ đó tự động được trích xuất vào bảng REL của chương.
- **Bi-directional Sync:** Sửa thực thể ở bất kỳ chương nào cũng đồng bộ cập nhật vào `novel_knowledge_base.json`.

### 2.3. Bidirectional Relationships ($A \to B$ & $B \to A$)
- Chuẩn hóa bảng REL thành 5 cột:
  `| Nhân Vật A | Nhân Vật B | Vai Vế / Bối Cảnh | Chiều A -> B (A xưng / gọi B) | Chiều B -> A (B xưng / gọi A) |`
- Tiêm vào dataset instruction theo 2 dòng rõ ràng để mô hình nắm vững ngôi thứ đối ứng.

### 2.4. NER-Prioritized QT Convert
- Khi chạy Convert QT2025, truyền bảng thực thể của truyện (`custom_ner: {zh: vi}`).
- Sử dụng thuật toán Longest-Match ưu tiên cao nhất: Khớp và thế thực thể trước, bảo vệ các thực thể này không bị từ điển chung của QT ghi đè.

### 2.5. Segment Merging with Undo
- Cung cấp nút `🔽 Gộp` trên từng hàng phân đoạn (mặc định gộp đoạn $i$ với đoạn $i+1$).
- Nối cả 3 cột `zh`, `qt`, `vi` (tự động xử lý dấu xuống dòng cho câu thoại), đánh lại số thứ tự, đẩy trạng thái cũ vào `undoStack` hỗ trợ `Ctrl+Z` hoàn tác 100%.

### 2.6. Incremental Raw Ingestion & Chapter Deduplication
- Khi nạp thêm raw text vào bộ truyện đã có, hệ thống đối chiếu số thứ tự và tiêu đề chương.
- Bỏ qua các chương đã tồn tại để bảo toàn bản dịch đã đối soát, chỉ nạp các chương mới.
- Tự động sắp xếp lại danh mục theo Natural Sort Order toán học ($1, 2, \dots, 9, 10, 11, \dots$).

### 2.7. 3-Tier Chapter Status Indicators in TOC
- Phân loại rõ 3 trạng thái của từng chương trên cột Mục Lục bên trái:
  1. `🟢 Đã checkin dataset`: Đã hoàn thiện dịch chuẩn 100%, NER/REL đầy đủ, đạt chuẩn SFT.
  2. `🟡 Đang thực hiện`: Đang đối soát, có bản dịch dở dang hoặc mới hiệu chỉnh một phần.
  3. `⚪ Chưa xây dựng`: Mới nạp raw hoặc mới có Convert QT2025, chưa có bản dịch tiếng Việt.
- Bổ sung thanh tab lọc nhanh trên mục lục: `Tất cả` | `Đã checkin` | `Đang làm` | `Chưa làm`.

---

## 3. Alternatives Considered
- *Phương án dùng Database SQLite/Room riêng cho web editor:* Bị loại bỏ vì làm mất tính di động (portable) của thư mục `data/audit_dataset_readable/` dạng tệp tĩnh và Git-versionable.
- *Phương án gộp segment hai chiều (gộp lên trên hoặc gộp xuống dưới):* Gây rối rắm giao diện. Quy chuẩn sách văn học luôn đọc từ trên xuống dưới, việc mặc định gộp với đoạn dưới (`merge with next`) là trực quan và tinh gọn nhất.

---

## 4. Consequences & Impact
- **Tích cực:** Tốc độ đối soát tăng gấp 3 lần; bản dịch QT2025 sạch và chuẩn tên riêng ngay từ đầu; dataset huấn luyện đạt độ chính xác ngôi thứ tôn ti tuyệt đối nhờ quan hệ 2 chiều.
- **Tương thích:** 100% tương thích ngược với 270 chương hiện có và không gây gián đoạn API server.
