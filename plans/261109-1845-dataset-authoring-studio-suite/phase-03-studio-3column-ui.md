# Phase 03: Studio 3-Column Parallel Calibration & Editing UI

Status: ✅ Complete
Completed: 2026-11-09T19:38:00+07:00
Dependencies: Phase 02

## Objective
Nâng cấp giao diện Studio (`data/audit_dataset_readable/index.html`) từ cấu trúc 2 cột thành bố cục **3 cột song song (3-Column Tripartite Layout)**:
1. **Cột 1: Raw [ZH]** (Văn bản gốc tiếng Trung có phiên âm Ruby tuỳ chọn)
2. **Cột 2: Convert [QT2025]** (Văn bản convert tự động từ Quick Translator 2025, chỉ đọc và đối chiếu)
3. **Cột 3: Dịch Chuẩn [VI]** (Văn bản dịch trau chuốt, cho phép gõ phím chỉnh sửa trực tiếp)

Đồng thời tích hợp các tiện ích biên tập chuyên sâu: copy nhanh từ Convert sang Dịch, cuộn đồng bộ 3 cột, và bảo toàn 100% tính năng Thay thế hàng loạt, Hoàn tác, Thẻ thực thể.

## Requirements

### Functional Requirements
1. **Bố cục 3 cột tương tác (3-Column Responsive Grid):**
   - Header hiển thị: `# Đoạn` | `Nguyên Tác [ZH]` | `Convert QT2025` | `Bản Dịch Chuẩn [VI]` | `Thao Tác`.
   - Cột Convert:
     - Nền màu xám nhẹ sang trọng (`#f1f5f9`), font chữ rõ nét, chống mỏi mắt.
     - Cho phép chọn text, click 1 nút sao chép nhanh sang cột Dịch (`📋 Chép sang Dịch`) khi câu convert đã đủ nghĩa.
     - Đánh dấu từ khóa khó hoặc tên riêng khác biệt.
   - Cột Dịch Chuẩn:
     - Textarea tự co giãn hoặc div contenteditable, hỗ trợ gõ tiếng Việt mượt mà.
     - Tự động lưu tạm thời vào Undo stack mỗi khi rời ô (blur) hoặc sau mỗi cụm gõ.
2. **Đồng Bộ Cuộn & Trực Quan Hóa (Synchronized Alignment):**
   - Các dòng đoạn văn của cả 3 cột được căn thẳng hàng theo chiều dọc (flex/grid row alignment).
   - Khi hover vào một đoạn, cả 3 ô (Raw, Convert, Dịch) đều được highlight nhẹ cùng lúc để mắt người dùng dễ dàng đối chiếu.
3. **Tương thích toàn diện với các tính năng đã có:**
   - Phiên âm Ruby Text: Vẫn hiển thị trên đầu chữ Hán ở Cột 1 khi bật.
   - Thay thế từ hàng loạt (`Ctrl+H`): Tác động chính xác vào Cột 3 (Dịch chuẩn), tuyệt đối không sửa vào Cột 1 hay Cột 2.
   - Hoàn tác (`Ctrl+Z`, `Ctrl+Y`): Khôi phục chính xác các sửa đổi ở Cột 3 và các thẻ NER/REL.
   - Thẻ Thực Thể Nhanh: Cho phép click vào từ ở bất kỳ cột nào (Raw, Convert hoặc Dịch) để mở modal gán thực thể.
4. **Nút "Chạy Lại Convert" (Regenerate Convert):**
   - Nút công cụ trên topbar cho phép chạy lại convert toàn bộ chương bằng QT2025 chỉ trong một thao tác nếu người dùng cập nhật thêm từ điển mới.

## Implementation Steps
1. [x] Cập nhật CSS bố cục grid trong `data/audit_dataset_readable/index.html` (75px 1fr 1fr 1.15fr 85px).
2. [x] Sửa hàm JavaScript `renderParagraphs()` để render thêm cột Convert QT2025.
3. [x] Bổ sung nút "📋 Chép" và "➡️ Dịch" trên thanh công cụ từng hàng đoạn văn (`copyQtToVi(idx)`).
4. [x] Bổ sung nút `⚡ Chạy Convert (QT)` trên topbar và tích hợp API `regenerateChapterConvert()`.
5. [x] Cập nhật parser markdown trong `tools/serve_audit_dashboard.py` đọc/ghi block `> **[QT]** ...` bảo toàn dữ liệu.

## Files to Create/Modify
- `data/audit_dataset_readable/index.html` - Tái cấu trúc giao diện 3 cột, style, tiện ích tương tác.
- `tools/serve_audit_dashboard.py` - Cập nhật parser đọc/ghi thêm block Convert `[QT]` và API chạy lại convert.

## Test Criteria
- [x] Mở một chương 100 đoạn: cả 3 cột hiển thị đầy đủ, ngay ngắn, không bị xô lệch layout.
- [x] Nút "Chép Convert" hoạt động tức thì và đẩy một snapshot vào Undo Stack.
- [x] Bấm "Lưu Trực Tiếp" lưu đầy đủ nội dung mà không mất dữ liệu của bất kỳ cột nào.

---
Next Phase: [Phase 04: Raw Ingestion & Chapter Splitter](file:///plans/261109-1845-dataset-authoring-studio-suite/phase-04-raw-ingestion-and-chapter-splitter.md)
