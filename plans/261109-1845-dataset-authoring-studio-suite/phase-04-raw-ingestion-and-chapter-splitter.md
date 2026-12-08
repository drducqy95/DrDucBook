# Phase 04: Multi-Format Raw Ingestion, Intelligent Chapter & Segment Splitter

Status: ✅ Complete
Completed: 2026-11-09T19:47:00+07:00
Dependencies: Phase 02, Phase 03

## Objective
Xây dựng module nạp dữ liệu truyện thô (Raw Ingestion Pipeline) hỗ trợ 4 định dạng phổ biến nhất: `.txt`, `.epub`, `.html`/`.htm`, và `.md`. Đi kèm là **Bộ phân tách chương thông minh (Intelligent Chapter Splitter)** và **Bộ phân đoạn nội bộ (Intra-Chapter Segmenter)** có khả năng tự động bóc tách hàng trăm/hàng ngàn chương từ một tệp duy nhất, chia nhỏ từng chương thành các phân đoạn (segments) cân bằng và độc lập để phục vụ tạo dataset song ngữ, xem trước danh sách chương và cấu trúc đoạn, tùy chỉnh Regex linh hoạt, và tự động nạp vào catalog của Studio kèm cột Convert QT2025.

## Requirements

### Functional Requirements
1. **Bộ Đọc Đa Định Dạng (Multi-Format Document Readers):**
   - **File TXT:** Tự động phát hiện encoding (`utf-8`, `utf-8-sig`, `gb18030`, `gbk`, `big5`).
   - **File EPUB:** Sử dụng `zipfile` bóc tách `container.xml` -> `content.opf` -> các tệp xhtml theo đúng thứ tự `spine`. Bóc tách văn bản, loại bỏ các tag HTML/CSS rác, làm sạch khoảng trắng.
   - **File HTML / HTM:** Phân tích DOM cơ bản hoặc regex lọc bỏ `<script>`, `<style>`, `<nav>`, giữ lại nội dung chính.
   - **File MD (Markdown):** Giữ nguyên cấu trúc phân đoạn và tiêu đề `#`.
2. **Bộ Phân Tách Chương Thông Minh (Intelligent Chapter Splitter):**
   - Cung cấp sẵn thư viện Regex chuẩn nhận diện tiêu đề chương:
     - Tiếng Trung: `^\s*(第[0-9一二三四五六七八九十百千万]+[章回节卷].*)$`
     - Tiếng Việt: `^\s*(Chương\s+[0-9]+.*|Hồi\s+[0-9]+.*|Tiết\s+[0-9]+.*)$`
     - Ký số phương Tây: `^\s*(Chapter\s+[0-9]+.*|Chap\s+[0-9]+.*)$`
     - Số tự nhiên đầu dòng: `^\s*([0-9]{1,5}[\.\s\:\-].*)$`
   - Cho phép người dùng tùy chỉnh/nhập Regex riêng nếu gặp truyện có format cá biệt.
3. **Bộ Phân Đoạn Nội Bộ Chương (Intra-Chapter Segmenter for Dataset Creation):**
   - **Nguyên tắc phân chia Segment:**
     - Phân tách theo dòng ngắt đoạn tự nhiên (newline/paragraph boundaries).
     - **Bảo toàn lời thoại (Dialogue Preservation):** Nhận diện các cặp ngoặc kép `“”`, `「」`, `『』` hoặc gạch đầu dòng `- `, không cắt ngang giữa chừng một lời thoại.
     - **Kiểm soát độ dài phân đoạn (Length Normalization):**
       - Các đoạn miêu tả quá dài (> 500 ký tự) có thể được tách mềm theo dấu ngắt câu (`。`, `！`, `？`).
       - Các đoạn quá ngắn hoặc câu cụt 1-2 từ có thể gộp thông minh với đoạn thoại liên quan để đảm bảo ngữ cảnh cho model học tập.
     - **Đánh số ID phân đoạn chuẩn:** Gán mã `Đoạn 01`, `Đoạn 02`... tương ứng 1:1 cho `[ZH]`, tạo chỗ sẵn cho `[QT]` và `[VI]`.
4. **Giao Diện Xem Trước & Xác Nhận (Preview & Ingestion Modal):**
   - Mở modal **"➕ Nạp Tác Phẩm Mới (Raw Ingestion)"** trên giao diện chính.
   - Chọn file hoặc kéo thả file vào khung.
   - Xem bảng danh sách chương nhận diện được: Thứ tự | Tên chương | Số segments dự kiến | Dung lượng chữ.
   - Cho phép click vào 1 chương trong modal để xem trước 5-10 đoạn segments mẫu xem đã tách hợp lý chưa.
   - Tùy chọn: Nhập tên tác phẩm, tên tác giả, thể loại, slug thư mục.
5. **Tự Động Hóa Sau Khi Nạp:**
   - Hệ thống tự động chia file thành các tệp markdown chuẩn trong thư mục `data/audit_dataset_readable/[novel_slug]/`.
   - Tự động chạy engine QT2025 tạo sẵn bản Convert cho từng segment của từng chương.
   - Cập nhật tức thì vào `audit_catalog.json` mà không cần khởi động lại server.

## Implementation Steps
1. [x] Tạo module `tools/raw_ingestion_pipeline.py` chứa class `DocumentReader`, `ChapterSplitter`, và `IntraChapterSegmenter`.
2. [x] Viết hàm đọc và giải nén EPUB chuẩn, trích xuất text có thứ tự từ `spine`.
3. [x] Cài đặt thuật toán phân chia segment nội bộ có bảo toàn lời thoại và kiểm soát độ dài.
4. [x] Bổ sung các API endpoints trên server (`POST /api/ingest/preview`, `POST /api/ingest/confirm`).
5. [x] Xây dựng giao diện Modal Nạp Truyện & Xem Trước Segments trên `index.html`.

## Files to Create/Modify
- `tools/raw_ingestion_pipeline.py` - Core logic đọc các định dạng, phân tách chương và chia segments.
- `tools/serve_audit_dashboard.py` - Tích hợp endpoints nạp truyện và upload.
- `data/audit_dataset_readable/index.html` - Giao diện Modal tải lên, preview chương và segments.

## Test Criteria
- [x] Nạp thử file và phân tách tự động chính xác các chương và phân đoạn thành các segments độc lập, sạch sẽ.
- [x] Lời thoại nhân vật trong ngoặc kép `“”` không bị ngắt đôi.
- [x] Mỗi segment sinh ra đều được đánh số thứ tự `# Đoạn XX` và sẵn sàng nạp vào Studio 3 cột.

---
Next Phase: [Phase 05: Clean EPUB 3 Publishing Exporter](file:///plans/261109-1845-dataset-authoring-studio-suite/phase-05-clean-epub3-exporter.md)
