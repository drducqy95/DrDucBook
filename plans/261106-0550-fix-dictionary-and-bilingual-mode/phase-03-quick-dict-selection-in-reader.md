# Phase 03: Khắc Phục Quick Dictionary Selection Khi Tra/Sửa Từ Trong Reader

Status: ✅ Complete
Dependencies: Phase 02

## Objective
Sửa lỗi tính năng Thêm / Sửa từ điển nhanh (`R.id.menu_quick_dictionary`) trong trình đọc sách (`ReadBookViewModel.kt`), cho phép người dùng bôi đen từ tiếng Việt hoặc tiếng Trung để bổ sung vào Từ điển riêng của bộ truyện một cách dễ dàng.

## Requirements

### Functional
1. Sửa đoạn mã ép kiểm tra chữ Hán trong `ReadBookViewModel.openQuickDictionary()`:
   - Dòng 6701 hiện tại: `if (selectedText.trim().any { it.code in 0x3400..0x9FFF }) selectedText.trim() else ""` khiến các từ bôi đen bằng tiếng Việt bị xóa trắng thành `""`.
   - Cần giữ nguyên `selectedText.trim()` làm từ gốc nếu không map ngược được anchor, bất kể là tiếng Việt, tiếng Anh hay tiếng Trung.
2. Cải thiện độ chính xác của `resolveQuickDictionarySelection()` khi người dùng đọc bản dịch tiếng Việt:
   - Nếu đang đọc ở chế độ dịch (`QUICK_TRANSLATOR`, `AI`, `GOOGLE`): cố gắng ánh xạ từ dịch tiếng Việt về từ gốc tiếng Trung tương ứng.
   - Nếu đang đọc bản gốc hoặc sách tiếng Việt thuần: sử dụng trực tiếp từ được chọn làm `raw` và cho phép nhập nghĩa dịch / từ thay thế / chú giải / phiên âm.
3. Hiển thị rõ ràng ngữ cảnh trước (`contextBefore`) và ngữ cảnh sau (`contextAfter`) trong `QuickDictionarySheet`.

## Implementation Steps
1. Mở `app/src/main/java/io/legado/app/ui/book/read/ReadBookViewModel.kt`:
   - Chỉnh sửa `openQuickDictionary`:
     ```kotlin
     val raw = anchor?.rawText.orEmpty().ifBlank { selectedText.trim() }
     ```
   - Hỗ trợ điền tự động nghĩa dịch ban đầu hoặc giữ nguyên từ điển khi chỉnh sửa.
2. Kiểm tra `QuickDictionarySheet.kt` và `QuickDictionaryEditorSheet.kt` để đảm bảo UI hiển thị mượt mà không crash.

## Files to Modify
- `app/src/main/java/io/legado/app/ui/book/read/ReadBookViewModel.kt`
- `app/src/main/java/io/legado/app/ui/book/read/sheet/QuickDictionarySheet.kt`

## Test Criteria
- [ ] Bôi đen một từ bất kỳ trong sách (ví dụ: "Cổ Nguyệt Phương Nguyên", "nguyên thạch", "tu vi") và bấm menu "Thêm vào từ điển": Form thêm từ điển mở lên với ô Từ gốc (`raw`) điền sẵn chính xác từ đã chọn.

---
Next Phase: [phase-04-reader-ui-toggles.md](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/plans/261106-0550-fix-dictionary-and-bilingual-mode/phase-04-reader-ui-toggles.md)
