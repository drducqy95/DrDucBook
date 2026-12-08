# Plan Milestone P203: Phân Trang Lật Trang E-Reader Chuẩn, Xóa Đoạn Thừa, Chuẩn Hóa Tiêu Đề Chương & Bổ Sung Tên Chương Vào Dataset

## 1. Problem Statement & User Requests
1. "Cơ chế lật trang chưa đúng, đang là cuộn tiếp chứ không phải lật trang. Mô phỏng chính xác phân trang, lật trang để preview chính xác khi export."
2. "Cho phép xóa các đoạn thừa."
3. "Đoạn đầu chương chỉ ghi theo công thức Chương xxx: ..... Không ghi tên truyện"
4. "bổ sung cả tên chương vào dataset để mô hình học cách dịch"

## 2. Technical Architecture & Design
1. CSS Multi-Column Pagination for Authentic E-Reader Page Flip:
   - Container `.epub-paged-track` with `height: 100%; column-width: calc(100%); column-gap: 36px; column-fill: auto;`.
   - Smooth horizontal transform: `translateX(-(page - 1) * (pageWidth + columnGap))`.
   - No cut-off lines of text! Text breaks cleanly across columns.
   - Exact page counter `Trang K / N`.
2. Delete Redundant Paragraphs:
   - Toolbar button `[🗑️ Xóa Đoạn]` + per-paragraph hover button `✕`.
   - Smooth DOM removal and recalculation of total pages.
   - Synchronized deletion to markdown on disk on `saveEpubPreviewEdits()`.
3. Chapter Title Formula:
   - Format: `Chương xxx: [Tên chương]` (strictly without novel name prefix).
   - Applied in `epub3_publisher.py`, `serve_audit_dashboard.py`, and `index.html`.
4. Chapter Title in Training Dataset:
   - In `tools/dataset_exporter.py`: extract `zh_title` and `vi_title` from markdown header metadata.
   - Generate dedicated SFT/ChatML samples for translating chapter titles from Chinese raw to Vietnamese.

## 3. Tasks Breakdown
- T203.1: Clean Chapter Title formula `Chương xxx: ...` without novel name.
- T203.2: Authentic CSS Multi-Column Horizontal Pagination & Page Flip.
- T203.3: Visual paragraph deletion (`[🗑️ Xóa Đoạn]` & hover `✕`) with backend synchronization.
- T203.4: Include chapter titles in SFT / MTP dataset export pipeline.
- T203.5: Automated testing & live verification.
