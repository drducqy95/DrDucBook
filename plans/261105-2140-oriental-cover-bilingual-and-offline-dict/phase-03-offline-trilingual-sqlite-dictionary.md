# Phase 03: Tích Hợp Bộ 3 Từ Điển (Trung - Việt, Anh - Việt - Anh, Wikipedia) & SQLite Offline

## 1. Mục Tiêu
- Tích hợp trọn vẹn bộ 3 dữ liệu từ điển đã có sẵn tại `tools/Dict/`:
  1. **`star_trungviet.dictd.zip`** (161,194 mục từ): Từ điển Trung - Việt toàn diện.
  2. **`SPDict-Anh-Viet-Anh.dictd.zip`** (513,876 mục từ): Từ điển Anh - Việt và Việt - Anh đa năng (kèm phiên âm IPA, từ loại, ví dụ, thành ngữ).
  3. **`Wikipedia.dictd.zip`** (218,181 bài viết): Bách khoa toàn thư Wikipedia tiếng Việt với định dạng HTML phong phú.
- Xây dựng engine đọc trực tiếp định dạng Dictd (`.dict` + `.index`) kết hợp SQLite Index / Binary Search:
  - Tốc độ tra cứu cực nhanh (< 1ms).
  - Tiêu tốn cực ít RAM (Zero-memory footprint thông qua `RandomAccessFile` / `FileChannel` seek trực tiếp).
  - Hỗ trợ cả nạp từ storage cục bộ (`/sdcard/DrDucBook/dict/` hoặc `Android/data/com.drducbook.app.debug/files/dict/`) và dữ liệu nhúng sẵn.

---

## 2. Phân Tích Cấu Trúc Dữ Liệu 3 Bộ Từ Điển

### 2.1. `star_trungviet` (161,194 mục từ)
- File index: `star_trungviet.index` (3,068,688 bytes, đã sort theo thứ tự từ khóa).
- File dữ liệu: `star_trungviet.dict` (23,417,361 bytes plain text UTF-8).
- Cấu trúc bản ghi:
  ```
  Word: 汉学 | Offset: 13857306 | Len: 31
  Definition:
  - {Sinology} , khoa Hán học
  ```
- Tích hợp với Hán tự đơn:
  - Khi tra chữ Hán đơn (ví dụ: `一`): Kết hợp dữ liệu từ `star_trungviet` với bảng thông tin thuộc tính chữ Hán (Hán tự, Âm Hán Việt, tổng nét, bộ thủ, lục thư, nét bút, Thương Hiệt, Unicode, độ thông dụng, âm đọc Quan thoại / Nôm / Nhật / Hàn / Quảng Đông, thơ Đường trích dẫn, các từ điển Thiều Chửu, Trần Văn Chánh, Nguyễn Quốc Hùng).
  - Khi tra từ ghép (ví dụ: `汉堡`, `求援`): Hiển thị trực tiếp giải nghĩa phong phú từ `star_trungviet`.

### 2.2. `SPDict-Anh-Viet-Anh` (513,876 mục từ)
- File index: `SPDict-Anh-Viet-Anh.index` (13,336,939 bytes, đã sort).
- File dữ liệu: `SPDict-Anh-Viet-Anh.dict` (49,807,524 bytes plain text UTF-8).
- Cấu trúc bản ghi Anh - Việt:
  ```
  Word: my
  Definition:
  /mai/ * tính từ sở hữu - của tôi * thán từ - oh, my! ôi chao ôi!, úi, chà chà!
  ```
  ```
  Word: book
  Definition:
  /buk/ * danh từ - sách =old book+ sách cũ =to writer a book+ viết một cuốn sách
  !to be someone's bad books - không được ai ưa
  ```
- Parser bóc tách chuyên dụng:
  - Phiên âm IPA: Regex `^/([^/]+)/` -> trích xuất đưa lên Header kèm nút loa phát âm 🔊.
  - Từ loại: Regex `\* ([^-=!\n]+)` -> hiển thị badge từ loại (tính từ, danh từ, thán từ...).
  - Ví dụ: Regex `=([^+=]+)\+([^=\n]+)` -> khối câu ví dụ song ngữ.
  - Cụm từ/thành ngữ: Regex `!([^-]+)-([^\n]+)` -> danh sách Phrases & Idioms.

### 2.3. `Wikipedia` (218,181 bài viết)
- File index: `Wikipedia.index` (5,792,241 bytes, đã sort).
- File dữ liệu: `Wikipedia.dict` (390,730,024 bytes plain text HTML UTF-8).
- Cấu trúc bài viết: HTML đầy đủ với thẻ tiêu đề `<h2>`, danh sách `<ul><li>`, bảng `<table>`, chỉ số trên `<sup>`.
- Ứng dụng: Tra cứu bách khoa toàn thư tức thì cho bất kỳ khái niệm, nhân vật lịch sử, địa danh, khoa học xuất hiện trong truyện.

---

## 3. Kiến Trúc Dictd Engine & SQLite Indexing

```
                     [ Người Dùng Tra Từ ]
                               │
               ┌───────────────┴───────────────┐
               ▼                               ▼
       [ Chữ Hán / CJK ]              [ Latin / Tiếng Việt ]
               │                               │
       ┌───────┴───────┐               ┌───────┴───────┐
       ▼               ▼               ▼               ▼
[ Hán Tự Chi Tiết ] [star_trungviet] [ SPDict ]  [ Wikipedia ]
 (Bộ thủ, nét, thơ) (161k từ ghép)   (513k từ)    (218k bài)
       │               │               │               │
       └───────┬───────┴───────────────┴───────┬───────┘
               ▼                               ▼
        [ DictdReader ]                 [ Audio / TTS ]
    Binary Search trực tiếp          Phát âm mẫu theo locale
    Seek & Read < 1ms, 0 RAM         (zh-CN, en-US, vi-VN)
               │                               │
               └───────────────┬───────────────┘
                               ▼
                       [ DictSheet M3 ]
```

### 3.1. Thuật Toán Binary Search Trực Tiếp Trên File `.index`
Vì các file `.index` chuẩn Dictd đã được sắp xếp theo thứ tự từ điển:
- Mở file `.index` bằng `RandomAccessFile(indexFile, "r")`.
- Thực hiện tìm kiếm nhị phân theo offset byte:
  - Nhảy vào điểm giữa `mid = (low + high) / 2`.
  - Dò lùi lại đến đầu dòng gần nhất (ký tự `\n`).
  - Đọc từ khóa và so sánh với từ cần tra (`compareToIgnoreCase`).
  - Thu hẹp khoảng tìm kiếm `low` hoặc `high`.
- Số bước tìm kiếm: $\approx \log_2(500,000) \approx 19$ bước đọc.
- Thời gian thực thi: **< 1.5ms**, không cần load 500k từ vào RAM!

### 3.2. Quản Lý Nguồn Dữ Liệu & Thư Mục Từ Điển
- Định vị thư mục từ điển:
  `val dictDir = File(appCtx.getExternalFilesDir("dict") ?: File(appCtx.filesDir, "dict"))`
- Tự động nạp:
  - Khi khởi động, app quét `dictDir` tìm các file `.dictd.zip` hoặc cặp `.dict` + `.index`.
  - Tự động giải nén hoặc gắn kết để sẵn sàng tra cứu.
  - Hỗ trợ công cụ import 1-chạm: Người dùng có thể sao chép trực tiếp 3 file từ `tools/Dict` vào máy hoặc app tự động import khi có sẵn.
