# Plan: Universal Dataset Authoring Studio & Long-Term Translation Suite (QT2025 Convert, Multi-Format Ingestion, Clean EPUB3)

Created: 2026-11-09T18:45:00+07:00
Status: ✅ Complete
Milestone ID: M193 / Task 192.2c
Version: 1.0.0

## Overview
Nâng cấp và hoàn thiện toàn diện công cụ Studio từ một công cụ rà soát đối soát tĩnh thành một **Hệ Thống Phần Mềm Tạo Dataset Dài Hạn (Long-Term Dataset Authoring Studio & Translation Suite)** hoàn chỉnh, chuyên nghiệp và có thể tái sử dụng lâu dài cho mọi tác phẩm và dự án:

1. **Hệ thống Dataset sạch, chuẩn (Clean & Standardized Dataset System):** 
   - Xuất dữ liệu đa chuẩn (ChatML JSONL, Alpaca JSONL, Direct SFT Pairs, Parquet/CSV).
   - Quy chuẩn tích hợp Bảng Thực Thể (NER) và Bảng Quan Hệ Xưng Hô (REL) vào Context Prompt của mẫu huấn luyện.
   - **Cam kết cô lập tuyệt đối:** Dataset huấn luyện chỉ trích xuất từ `[NER]` + `[REL]` + `[Raw ZH <-> Dịch VI chuẩn]`. Tuyệt đối không lẫn văn bản cột Convert.
   - Bộ lọc kiểm định chất lượng tự động (Quality Validator): lọc tỉ lệ độ dài, kiểm tra bảo toàn thực thể, phát hiện lệch đoạn và watermark.

2. **Cột Convert Tự Động & Thuật Toán/Từ Điển QT2025 (Deterministic Quick Translator 2025 Engine):**
   - Tái lập nguyên vẹn thuật toán và bộ dữ liệu QT2025 (`Names`, `Names2`, `VietPhrase`, `Pronouns`, `ChinesePhienAmWords`, `HoNguoi`, `HauTu`, `LuatNhan`).
   - Xây dựng Python QT2025 Engine tốc độ cực cao (< 15ms/chương) chạy trực tiếp trên backend/API.
   - Thêm cột **[Convert QT2025]** đứng giữa **[Raw ZH]** và **[Dịch Chuẩn VI]** trên giao diện Studio.

3. **Nạp Dữ Liệu Đa Định Dạng, Tách Chương & Phân Đoạn Segment Thông Minh (Multi-Format Ingestion, Chapter & Segment Splitter):**
   - Hỗ trợ nạp raw text từ 4 định dạng phổ biến nhất: `.txt`, `.epub` (unzip + XHTML sanitizer), `.html` / `.htm`, và `.md`.
   - **Bộ phân tách chương và phân chia Segment nội bộ:**
     - Tách cấp 1: Nhận diện tiêu đề chương bằng Regex (`第X章`, `Chapter X`, `Chương X`...).
     - Tách cấp 2 (Intra-chapter Segmentation): Phân chia văn bản nội bộ chương thành các đoạn/phân đoạn (segments) cân bằng và độc lập, chuẩn hóa ngắt câu, bảo toàn trọn vẹn lời thoại (`“”`, `「」`, `- `), gán ID `Đoạn 01`, `Đoạn 02`... để sẵn sàng tạo dataset song ngữ.
     - Cho phép xem trước danh sách chương và cấu trúc phân đoạn trước khi ghi vào hệ thống.
     - Tự động chạy thuật toán QT2025 sinh ngay cột `Convert` cho toàn bộ các segments vừa tạo!

4. **Bộ Biên Tập Bố Cục Sách & Xuất EPUB 3 Chuẩn Quốc Tế (Pre-Export Book Styler & Clean EPUB 3 Exporter):**
   - **Giao diện Biên Tập Trước Xuất Bản (Pre-Export Layout & Styler Modal):**
     - **Đính kèm ảnh:** Tải lên ảnh bìa (Cover Image), chèn ảnh minh họa giữa các chương (inline illustrations) kèm chú thích ảnh (`figcaption`).
     - **Chữ cách điệu đầu chương (Drop Caps):** Cung cấp các preset Drop Cap phong cách Tiên hiệp/Cổ phong, Cổ điển (Serif), Hiện đại, tùy biến số dòng drop (2-3 dòng), màu sắc và khung trang trí.
     - **Hiệu chỉnh bố cục & căn lề:** Tùy biến căn lề (Justify / Left), độ thụt đầu dòng (`text-indent: 1.5em ~ 2.0em`), khoảng cách dòng (`line-height`), khoảng cách giữa các đoạn (`margin-bottom`).
     - **Bộ Icon & Hoa văn phân cách đoạn (Section Dividers / Ornaments):** Thư viện họa tiết ngắt đoạn vector SVG / Unicode tinh tế (kiếm, hoa sen, đám mây cổ phong, bát quái, 3 hoa thị `* * *`...).
     - **Trình giả lập E-Reader tương tác (Live Book Preview Mockup):** Xem trước trực tiếp giao diện sách trên mô phỏng máy đọc sách (chế độ Giấy vàng Sepia, Đen Dark Mode, Trắng) trước khi tải file về.
   - **Đóng gói EPUB 3.0 W3C Compliant:** Bản dịch sạch 100%, gỡ sạch tag kỹ thuật, CSS typography chuẩn mực xuất bản.

---

## Tech Stack
- **Backend:** Python 3.12+, `http.server`, `urllib`, `re`, `zipfile`, `xml.etree.ElementTree` (Zero heavy framework overhead, standalone portable).
- **Frontend:** Vanilla HTML5, Modern CSS3 Flex/Grid, Native JavaScript ES6+ (No React/Vue build step needed, instant refresh, blazing fast).
- **QT2025 Engine:** Python Trie / Longest-Match-First Pattern Engine tái hiện chính xác `TranslatorEngine.dll` + nạp bộ dữ liệu 840k terms từ `dist/assets_raw_backup/offline/qt2025/`.
- **Ebook Builder:** EPUB 3.0 Compliant Engine (XHTML5, Navigation Document, Dublin Core Metadata, EPUB2 NCX fallback).

---

## Phases Breakdown

| Phase | Name | Description | Status | Progress |
| :---: | :--- | :--- | :---: | :---: |
| **01** | **Dataset Schema & Clean Exporter** | Xây dựng schema dataset chuẩn, ChatML/Alpaca JSONL exporter, bộ lọc validator, cô lập 100% cột convert | ✅ Complete | 100% |
| **02** | **QT2025 Python Engine & Convert API** | Tái hiện thuật toán QT2025, nạp 840k terms + LuatNhan + HauTu + HoNguoi, API `/api/convert_qt2025` | ✅ Complete | 100% |
| **03** | **Studio 3-Column Parallel UI** | Nâng cấp giao diện Studio thành 3 cột [Raw ZH] - [Convert QT2025] - [Dịch Chuẩn VI], sync scroll, quick copy | ✅ Complete | 100% |
| **04** | **Multi-Format Ingestion & Intra-Chapter Segmenter** | Nạp TXT, EPUB, HTML, MD; Tách chương + phân chia Segment nội bộ tạo dataset, modal upload & preview | ✅ Complete | 100% |
| **05** | **Pre-Export Book Styler & Clean EPUB 3 Exporter** | Biên tập bố cục, đính kèm ảnh/bìa, chữ cách điệu drop caps, icon phân cách, live preview mockup, đóng gói EPUB 3 | ✅ Complete | 100% |
| **06** | **Integration, Verification & Benchmarks** | Chạy thử nghiệm end-to-end: nạp file raw mới -> tách chương -> convert QT -> edit -> xuất dataset + EPUB 3 | ✅ Complete | 100% |

---

## Quick Commands
- Start Phase 1: `/code phase-01`
- Check progress: `/next`
- Save context: `/save-brain`
