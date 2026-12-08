# Phase 05: Tận Dụng API Sinh Ảnh Miễn Phí (FLUX.1-schnell) & Đóng Gói EPUB 3 Chuẩn

Status: ✅ DONE
Dependencies: Phase 04

## 1. Mục Tiêu (Objective)
1. Tận dụng mô hình tạo ảnh miễn phí hàng đầu trên Hugging Face Serverless Inference (`black-forest-labs/FLUX.1-schnell`) để tạo ảnh bìa sách 2:3 và chân dung nhân vật 1:1 theo chuẩn kỹ thuật `story-wiki-art-director`.
2. Xây dựng bộ đóng gói EPUB 3 thuần Python (`tools/epub_builder.py`) để xuất bản toàn bộ dữ liệu dịch sạch thành file `.epub` chất lượng cao, tích hợp bìa và trang Nhân Vật Chí.

---

## 2. Thiết Kế Kỹ Thuật

### 2.1. Sinh Ảnh Bìa & Nhân Vật Qua Hugging Face FLUX.1-schnell
- **Điểm cuối API:** `https://api-inference.huggingface.co/models/black-forest-labs/FLUX.1-schnell`
  - Input: Prompt nghệ thuật tiếng Anh chất lượng cao.
  - Tốc độ: 1-4 bước khuếch tán, phản hồi sau ~2-4 giây.
  - Output: Dữ liệu ảnh nhị phân (PNG / JPEG).
- **Quy Chuẩn Bìa Sách (Book Cover):**
  - Tỉ lệ dọc vàng **2:3** (độ phân giải chuẩn 1024x1536 hoặc 768x1152).
  - Tự động sinh prompt theo thể loại truyện (Tiên hiệp, Huyền huyễn, Khoa huyễn, Đô thị...).
  - Chỉ đạo nghệ thuật không chữ rác (Clean Art Generation): Ảnh thuần túy không watermark, sau đó canvas server overlay tên truyện đã dịch và tên tác giả trang nhã.
  - Lưu vào `data/covers/{novel_id}_cover.png`.
- **Quy Chuẩn Chân Dung Nhân Vật (Character Portraits):**
  - Tỉ lệ vuông **1:1** (`1024x1024`).
  - Lấy thông tin từ thực thể `PER` trong `novel_knowledge_base.json` (giới tính, cảnh giới, trang phục, khí chất).
  - Lưu vào `data/character_portraits/{novel_id}/{entity_raw}.png`.

### 2.2. Bộ Đóng Gói EPUB 3 Thuần Python (`tools/epub_builder.py`)
- **Không phụ thuộc thư viện bên ngoài nặng:** Sử dụng thư viện `zipfile` tích hợp sẵn trong Python.
- **Cấu trúc gói chuẩn EPUB 3:**
  - `mimetype`: `application/epub+zip` không nén tại byte 0.
  - `META-INF/container.xml`.
  - `OEBPS/content.opf`: Khai báo metadata (tên sách tiếng Việt, tác giả, ngôn ngữ `vi`, UUID), manifest toàn bộ tệp, và spine đọc.
  - `OEBPS/nav.xhtml` & `OEBPS/toc.ncx`: Mục lục 2 chuẩn (EPUB 3 NAV và EPUB 2 NCX) đảm bảo tương thích 100% mọi thiết bị (Legado, Kindle, Kobo, Apple Books).
  - `OEBPS/cover.xhtml`: Trang bìa toàn màn hình nhúng ảnh bìa vừa sinh.
  - `OEBPS/Text/dramatis_personae.xhtml`: Trang **"Nhân Vật Chí"** mở đầu sách, hiển thị lưới chân dung nhân vật và hồ sơ vai trò.
  - `OEBPS/Text/chapter_XXX.xhtml`: Toàn bộ 30 chương dịch sạch với typography tinh tế (canh lề, thụt đầu dòng, cỡ chữ dễ đọc).
  - `OEBPS/Styles/style.css`: Bộ CSS được chuẩn hóa tương thích Dark mode và Light mode của Legado.

### 2.3. Endpoints Backend & Tải Về
- `POST /api/ai/generate_cover`: Sinh bìa mới bằng FLUX.1.
- `POST /api/ai/generate_character_art`: Sinh chân dung nhân vật bằng FLUX.1.
- `POST /api/export_epub`: Đóng gói và xuất file `.epub`.
- `GET /api/download_epub/{novel_id}`: Tải file `.epub` trực tiếp về máy.
