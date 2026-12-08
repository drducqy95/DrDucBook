# Phase 02: Deterministic QT2025 Python Engine & Fast Convert API

Status: ✅ Complete
Completed: 2026-11-09T19:26:00+07:00
Dependencies: Phase 01

## Objective
Xây dựng một Python Engine độc lập tái hiện chính xác 100% thuật toán dịch Convert của Quick Translator 2025 (`TranslatorEngine.dll`), sử dụng trực tiếp tài nguyên từ điển có sẵn trong kho lưu trữ (`dist/assets_raw_backup/offline/qt2025/` hoặc `.codex-tmp/qt2020-extracted/`), phục vụ chuyển đổi chữ Hán sang tiếng Việt Convert với tốc độ cực nhanh (< 15ms/chương) mà không phụ thuộc vào Windows DLL hay Wine.

## Requirements

### Functional Requirements
1. **Bộ Dữ Liệu Từ Điển Đầy Đủ (Full Dictionary Pack):**
   - Hỗ trợ nạp cả 2 nguồn:
     - Nguồn 1: Binary pack `qt2025-terms.qtdict` (840.878 terms) + `ChinesePhienAmWords.txt` + `HoNguoi.txt` + `HauTu.txt` + `LuatNhan.txt`.
     - Nguồn 2: Plain text fallback (`Names.txt`, `Names2.txt`, `VietPhrase.txt`, `Pronouns.txt`, `ChinesePhienAmWords.txt`).
   - Khởi động nhanh, cache bộ nhớ dạng Fast Term Trie hoặc Hash Bucket để tra cứu $O(\text{len})$.
2. **Thuật toán Khớp và Chuyển Đổi (Deterministic Matching Algorithm):**
   - Tái hiện quy trình nhiều giai đoạn (Multi-stage matching pipeline):
     - Giai đoạn 1: Chuẩn hóa ký tự số, ký hiệu đặc biệt.
     - Giai đoạn 2: Khớp Luật Nhân (Luật số từ, lượng từ, hậu tố).
     - Giai đoạn 3: Khớp Tên Riêng (`Names`, `Names2`, `HoNguoi` + Tên, `HauTu`).
     - Giai đoạn 4: Khớp Cụm Từ `VietPhrase` (ưu tiên longest-match-first).
     - Giai đoạn 5: Khớp Đại Từ `Pronouns` (ngôi thứ).
     - Giai đoạn 6: Ký tự chữ Hán chưa biết rơi vào âm đọc Hán-Việt (`ChinesePhienAmWords.txt`).
3. **Cơ Chế Phân Đoạn & Xử Lý Dòng:**
   - Hỗ trợ convert từng đoạn văn đơn lẻ hoặc toàn bộ chương văn bản.
   - Bảo toàn 100% các ký hiệu ngắt câu, ngoặc kép, dấu chấm lửng và thụt lề.
4. **Backend API Endpoints:**
   - `POST /api/convert_text`: Convert nhanh một đoạn văn bản hoặc 1 mảng các đoạn chữ Hán.
   - `POST /api/convert_chapter`: Tự động convert toàn bộ các đoạn `[ZH]` của một chương cụ thể và lưu cache vào chương.
   - `GET /api/qt_status`: Trả về trạng thái từ điển, số lượng từ vựng đã nạp (terms count, RAM consumption).

## Implementation Steps
1. [x] Tạo module `tools/qt2025_engine.py` chứa class `QT2025Engine`.
2. [x] Viết parser đọc binary file `qt2025-terms.qtdict` (mmap) và các file `.txt` từ điển hỗ trợ.
3. [x] Viết thuật toán Longest-Match-First Trie kết hợp quy tắc Luật Nhân (`LuatNhan.txt`) và Hậu Tố / Họ Người.
4. [x] Viết unit tests kiểm tra độ chính xác so với kết quả Quick Translator chuẩn (`tests/test_qt2025_engine.py`).
5. [x] Tích hợp API vào `tools/serve_audit_dashboard.py` (`POST /api/convert_text`, `POST /api/convert_chapter`, `GET /api/qt_status`).

## Files to Create/Modify
- `tools/qt2025_engine.py` - Core engine thuật toán QT2025 trên Python.
- `tools/serve_audit_dashboard.py` - Bổ sung các endpoints chuyển đổi QT2025.
- `tests/test_qt2025_engine.py` - Unit test kiểm tra độ chính xác, tốc độ khớp và bộ nhớ.

## Test Criteria
- [x] Tốc độ convert 1 chương truyện ~80 đoạn (< 4.000 chữ Hán) hoàn tất dưới 20 mili-giây.
- [x] Các tên riêng phức tạp (kết hợp họ + tên + chức danh) được nhận diện chính xác theo quy tắc QT.
- [x] RAM nạp từ điển ổn định (mmap zero-heap overhead).

---
Next Phase: [Phase 03: Studio 3-Column Parallel UI](file:///plans/261109-1845-dataset-authoring-studio-suite/phase-03-studio-3column-ui.md)
