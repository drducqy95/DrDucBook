# Phase 04: Segment Merging Engine & Undo/Redo Integration

Status: ⬜ Pending
Dependencies: None

## Objective
Khôi phục và nâng cấp toàn diện tính năng **Gộp Segment (Segment Merging)** trên giao diện Studio 3 cột. Cho phép người dùng gộp một phân đoạn với phân đoạn liền kề phía dưới (`mergeWithNextSegment`), tự động nối nội dung cả 3 cột [Raw ZH], [Convert QT2025], [Dịch Chuẩn VI], đánh lại số thứ tự `# Đoạn`, hỗ trợ hoàn tác đầy đủ qua Undo/Redo stack (`Ctrl+Z`), và cập nhật thống kê ngay lập tức.

## Requirements

### Functional Requirements
1. **Thao Tác Gộp Phân Đoạn (Merge With Next Segment):**
   - Vị trí nút bấm: Thêm nút `🔽 Gộp Dưới` (hoặc icon nút bấm chuyên dụng) trên mỗi hàng phân đoạn ở cột Công Cụ (`.para-tools-box`) hoặc thanh công cụ đoạn.
   - Khi bấm vào nút gộp ở hàng `idx`:
     - Kiểm tra nếu `idx === paragraphs.length - 1` (đoạn cuối cùng): Hiển thị toast thông báo: *"Đoạn cuối cùng không có đoạn phía dưới để gộp."*
     - Nếu `idx < paragraphs.length - 1`: Thực hiện gộp `para[idx]` và `para[idx + 1]`:
       - `zh`: Ghép 2 đoạn Hán tự, phân tách bằng dấu xuống dòng `\n`.
       - `qt`: Ghép 2 đoạn Convert QT, phân tách bằng dấu xuống dòng `\n`.
       - `vi`: Ghép 2 đoạn dịch tiếng Việt, tự động chuẩn hóa khoảng trắng/dấu cách hoặc xuống dòng (nếu là câu thoại bắt đầu bằng `“`, `"`, `- `).
     - Xóa `para[idx + 1]` khỏi mảng `paragraphs`.
     - Tự động đánh lại toàn bộ số thứ tự `idx: 1, 2, 3...` cho các đoạn còn lại.
2. **Tích Hợp Hoàn Hảo Vào Undo / Redo Stack:**
   - Trước khi thực hiện gộp: Đẩy snapshot trạng thái đầy đủ hiện tại của `paragraphs` vào `undoStack`.
   - Xóa `redoStack`.
   - Cập nhật trạng thái nút `btnUndo` (kích hoạt).
   - Khi người dùng bấm `Ctrl+Z` hoặc nút `↩ Hoàn Tác`: Đoạn đã gộp lập tức được phân tách trở lại đúng vị trí và nội dung ban đầu!
3. **Hiệu Ứng Giao Diện & Trải Nghiệm Người Dùng (UX):**
   - Hàng được gộp có hiệu ứng đổi màu nền nhấp nháy nhẹ (flash highlight màu xanh ngọc nhạt `#ecfdf5` trong 0.8 giây) để người dùng nhận biết rõ ràng kết quả.
   - Cuộn nhẹ khung nhìn để giữ tiêu điểm vào đoạn vừa được gộp.
   - Cập nhật số lượng đoạn trên thanh tiêu đề chương (ví dụ: `Số đoạn: 89 -> 88`).
   - Đánh dấu trạng thái có thay đổi chưa lưu (`Unsaved Changes Indicator`).
4. **Phím Tắt Tiện Dụng:**
   - Hỗ trợ phím tắt khi đang focus vào ô dịch của đoạn: `Alt + Down` hoặc nút bấm trên thanh công cụ.

## Implementation Steps
1. [ ] Viết hàm `mergeWithNextSegment(pIndex)` trong JavaScript của Studio (`data/audit_dataset_readable/index.html`).
2. [ ] Bổ sung nút `🔽 Gộp` vào template render của từng hàng phân đoạn (`.para-tools-box`).
3. [ ] Cập nhật cơ chế ghép chuỗi thông minh (Dialogue quote detection: nếu đoạn dưới bắt đầu bằng dấu ngoặc kép hoặc gạch đầu dòng thoại thì ngắt dòng `\n`, nếu là văn xuôi thì nối dấu cách ` `).
4. [ ] Thêm animation CSS `.row-merged-highlight` để phản hồi thị giác trực quan.
5. [ ] Cập nhật unit test JavaScript/Python kiểm tra: sau khi gộp 2 đoạn, độ dài mảng giảm 1, nội dung nối đúng, undo khôi phục nguyên vẹn 100%.

## Files to Create/Modify
- `data/audit_dataset_readable/index.html` - Hàm `mergeWithNextSegment`, UI nút gộp, animation CSS.
- `tests/test_studio_segment_merge.py` (Mới) - Test case kiểm tra logic gộp đoạn và tính toàn vẹn của dữ liệu sau khi lưu.

## Test Criteria
- [ ] Bấm nút gộp đoạn $i$ với đoạn $i+1$: số đoạn giảm 1, nội dung cả 3 cột [ZH], [QT], [VI] được nối liền chuẩn xác.
- [ ] Bấm `Ctrl+Z` (Undo): khôi phục chính xác 2 đoạn độc lập như trước khi gộp.
- [ ] Bấm `💾 Lưu Trực Tiếp`: file Markdown lưu đúng số đoạn mới, không bị xáo trộn ID đoạn.

---
Next Phase: [Phase 05: Bookshelf UI & Split Workspace Navigation](file:///plans/261109-2035-bookshelf-ui-segment-merge-unified-ner-qt/phase-05-bookshelf-and-split-workspace.md)
