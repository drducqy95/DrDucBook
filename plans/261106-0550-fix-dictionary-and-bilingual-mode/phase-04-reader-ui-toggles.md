# Phase 04: Tích Hợp Nút Bật/Tắt Song Ngữ & Tra Từ Nhanh Trực Quan Trên Menu Reader

Status: ✅ Complete
Dependencies: Phase 01, Phase 02, Phase 03

## Objective
Đưa tính năng Đọc Song Ngữ và Tra Từ Điển ra vị trí trực quan, dễ thao tác ngay trên thanh điều khiển đọc sách (`ReadBookMenuBar.kt`) và thanh tác vụ bôi đen chữ (`TextActionSelectionMenu.kt`).

## Requirements

### Functional
1. Bổ sung nút chuyển đổi nhanh chế độ Song Ngữ (`bilingual`) trên thanh công cụ menu đọc sách:
   - Thêm nút "Song ngữ" vào danh sách công cụ đọc sách (`ReadBookMenuBar.kt`).
   - Trạng thái icon sáng khi `bilingualMode == true`, tối khi tắt.
   - Khi bấm: lập tức chuyển đổi trạng thái `bilingualMode`, hiển thị Toast thông báo ("Đã bật đọc song ngữ" / "Đã tắt đọc song ngữ"), và reload trang tức thì.
2. Đảm bảo nút "Tra từ" (`menu_dict`) và "Từ điển" (`menu_quick_dictionary`) luôn hiển thị ở nhóm ưu tiên đầu tiên khi người dùng bôi đen văn bản trong sách (không bị ẩn sau nút "Khác...").
3. Bổ sung nhãn tooltip hoặc gợi ý rõ ràng khi người dùng bật Song ngữ trên sách chưa có bản dịch (hướng dẫn chọn chế độ dịch Quick Translator hoặc AI trước).

## Implementation Steps
1. Mở `app/src/main/java/io/legado/app/ui/book/read/ReadBookMenuBar.kt`:
   - Thêm `infoMap["bilingual"]` hoặc nút thao tác Song ngữ vào thanh bottom toolbar.
   - Liên kết sự kiện click với `ReadBookIntent.ToggleBilingualMode`.
2. Kiểm tra `TextActionSelectionMenu.kt` và `ReadBookController.kt`:
   - Đảm bảo `R.id.menu_dict` và `R.id.menu_quick_dictionary` có `showState = 0` (luôn hiển thị ưu tiên hàng đầu).
3. Thêm tài nguyên chuỗi đa ngôn ngữ (Tiếng Việt và Tiếng Anh) nếu cần.

## Files to Modify
- `app/src/main/java/io/legado/app/ui/book/read/ReadBookMenuBar.kt`
- `app/src/main/java/io/legado/app/ui/book/read/ReadBookController.kt`
- `app/src/main/res/values/strings.xml`
- `app/src/main/res/values-vi/strings.xml`

## Test Criteria
- [ ] Mở menu đọc sách: Người dùng có thể bật/tắt chế độ Song ngữ chỉ bằng 1 chạm.
- [ ] Bôi đen chữ bất kỳ: Nút "Tra từ" và "Thêm từ điển" hiển thị ngay lập tức trên thanh tác vụ nổi.

---
Next Phase: [phase-05-verification-and-testing.md](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/plans/261106-0550-fix-dictionary-and-bilingual-mode/phase-05-verification-and-testing.md)
