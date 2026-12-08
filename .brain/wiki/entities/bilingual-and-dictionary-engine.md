# Bilingual and Dictionary Engine (Tra Từ & Song Ngữ)

- Type: Entity
- Domain: Reading Experience & Translation Engine
- Tags: #bilingual, #dictionary, #quickdict, #readbook, #p181

## Tổng Quan
Hệ thống kết hợp giữa tính năng Đọc Song Ngữ Liên Dòng (`BilingualContentHelper`) và Tra Từ Điển Trực Tuyến / Cục Bộ (`DictSheet`, `DictdManager`, `QuickDictionarySheet`) trong trình đọc sách Legado Material 3.

## Các Thành Phần Chính
1. **`BilingualContentHelper`**:
   - Chịu trách nhiệm bóc tách từng đoạn và từng câu giữa bản gốc (Original) và bản dịch (Translated).
   - Ghép thành cấu trúc HTML liên dòng: câu gốc chữ nhỏ màu ghi trên đầu, câu dịch chữ tiêu chuẩn ở dưới, bọc trong `<usehtml>...</usehtml>`.
2. **`DictSheet` & `DictViewModel`**:
   - Hiển thị popup tra từ khi người dùng bôi đen chữ trong sách và chọn "Tra từ".
   - Tự động nhận diện ngôn ngữ để hiển thị các tab phù hợp: Từ điển Tiếng Việt, Hán Việt, Anh-Việt, Giải nghĩa chữ Hán, Quick Translator.
3. **`QuickDictionarySheet` & `ReadBookViewModel`**:
   - Cho phép người dùng chỉnh sửa hoặc thêm thuật ngữ mới trực tiếp vào từ điển riêng của bộ sách.
   - Ánh xạ ngược giữa từ ngữ tiếng Việt hiển thị trên màn hình với từ gốc tiếng Trung trong chương truyện.
4. **`ReadBookMenuBar`**:
   - Thanh điều khiển cung cấp nút bật/tắt nhanh chế độ đọc Song ngữ.
