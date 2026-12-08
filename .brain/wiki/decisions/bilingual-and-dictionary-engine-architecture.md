# Quyết Định Kiến Trúc: Đóng Thẻ usehtml, Bổ Sung Online DictRule Tiếng Việt & Quick Dict Mapping

- Type: Decision
- Status: Approved
- Date: 2026-11-06
- Context: Milestone P181

## Bối Cảnh
Tính năng Song ngữ và Tra từ điển trong trình đọc sách không hoạt động:
1. `BilingualContentHelper` tạo chuỗi `<usehtml>` nhưng không đóng thẻ `</usehtml>`, khiến regex nhận diện thất bại và `TextChapterLayout` cắt cụt văn bản tại `<` cuối cùng, gây mất nội dung chương sách.
2. `DictSheet` chỉ có 2 quy tắc từ điển trực tuyến tiếng Trung cổ điển (Baidu Hanyu, Dict.cn) và không có file từ điển offline, dẫn tới tra từ tiếng Việt trả về trống rỗng.
3. `ReadBookViewModel.openQuickDictionary` xóa trắng `raw` nếu từ chọn không chứa ký tự Hán.

## Quyết Định
1. **Bắt buộc đóng thẻ `</usehtml>`**: `BilingualContentHelper` luôn append `</usehtml>` và làm sạch thẻ HTML thừa trước khi ghép cặp câu liên dòng.
2. **Bổ sung Default Online DictRules**: Cung cấp sẵn các quy tắc tra từ điển Tiếng Việt (Soha Tra Từ, VDict) và Hán Việt (Hvdic Thiều Chửu) vào `defaultData/dictRules.json`, tự động nạp vào database khi khởi tạo.
3. **Phân loại ngôn ngữ thông minh trong `DictViewModel`**: Tự động chọn tab ưu tiên (Tiếng Việt vs Hán Việt vs Trung Quốc) dựa trên mã ký tự Unicode.
4. **Bảo toàn từ được bôi đen**: `ReadBookViewModel` giữ nguyên `selectedText.trim()` làm fallback cho `raw` thay vì xóa trắng khi gặp từ Latinh/tiếng Việt.
5. **Nút gạt trực quan trên menu Reader**: Thêm nút Song ngữ vào thanh menu dưới đáy của trình đọc để người dùng bật/tắt tức thì.
