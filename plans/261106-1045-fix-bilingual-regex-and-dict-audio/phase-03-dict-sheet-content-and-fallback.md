# Phase 03: Khắc Phục Lỗi Tra Từ Điển Trống & Tối Ưu Hiển Thị Nội Dung

Status: ✅ Complete
Dependencies: Phase 01, Phase 02

## Objective
Khắc phục tình trạng mở `DictSheet` nhưng không có nội dung (màn hình trắng), đảm bảo luôn hiển thị kết quả dịch / Hán Việt / từ điển với định dạng rõ ràng, chỉ báo tải và cơ chế fallback thân thiện.

## Requirements

### Functional
1. Sắp xếp và ưu tiên tab thông minh trong `DictViewModel.kt`:
   - Tab **Quick Translator** (Nghĩa dịch + Âm đọc Hán Việt + Thuật ngữ bộ truyện) luôn có sẵn dữ liệu nội bộ (100% offline không phụ thuộc mạng).
   - Với chữ Hán:
     - 1 ký tự: Hiển thị tab `Hán Việt` (bộ thủ, nét, âm đọc, giải nghĩa).
     - Nhiều ký tự: Ưu tiên tab `Quick Translator` ngay đầu tiên để người đọc lập tức thấy nghĩa dịch và âm Hán Việt.
   - Khi chuyển sang bất kỳ tab online nào:
     - Đặt ngay `isLoading = true` để hiển thị spinner thay vì để trống rỗng.
     - Tự động kích hoạt tìm kiếm nếu tab đó chưa có nội dung.
2. Tối ưu bộ quy tắc `dictRules.json`:
   - Bổ sung quy tắc tra cứu Wiktionary Tiếng Việt và Thiều Chửu ổn định, xử lý trường hợp từ không có trong cơ sở dữ liệu.
3. Cải thiện `DictSheet.kt`:
   - Nếu một trang đang tải: hiển thị `AppCircularProgressIndicator()`.
   - Nếu không tìm thấy kết quả: hiển thị thông báo kèm nút "Tra cứu trên Trình duyệt" (`ReadBookIntent.OpenBrowser`).

## Implementation Steps
1. Sửa `app/src/main/java/io/legado/app/ui/dict/DictViewModel.kt`:
   - Đảm bảo `selectedIndex` chọn đúng tab có nội dung ngay khi mở.
   - Kích hoạt tìm kiếm cho tab đầu tiên nếu tab đó là online rule.
2. Sửa `app/src/main/java/io/legado/app/ui/dict/DictSheet.kt`:
   - Hiển thị spinner khi trang đang ở trạng thái chờ nạp.

## Files to Modify
- `app/src/main/java/io/legado/app/ui/dict/DictViewModel.kt`
- `app/src/main/java/io/legado/app/ui/dict/DictSheet.kt`
- `app/src/main/assets/defaultData/dictRules.json`

## Test Criteria
- [ ] Bôi đen từ bất kỳ (tiếng Trung hoặc tiếng Việt) và bấm "Tra từ": Bảng tra từ hiện lên ngay lập tức với nghĩa dịch và âm Hán Việt, không bao giờ bị trắng trơn.
- [ ] Chuyển giữa các tab từ điển: Hiển thị chỉ báo xoay tải mượt mà.
