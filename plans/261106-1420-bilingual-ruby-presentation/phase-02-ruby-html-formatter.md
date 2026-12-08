# Phase 02: Engine Định Dạng HTML Song Ngữ Đa Kiểu Dáng (Multi-Style Ruby HTML Formatter)

Status: 🟢 Completed (100%)
Target File: `app/src/main/java/io/legado/app/help/book/BilingualContentHelper.kt`

## 1. Mục Tiêu Kỹ Thuật
- Triển khai 5 phong cách trình bày song ngữ cho bất kỳ cặp ngôn ngữ ($L_{src} \to L_{tgt}$):
  - Tiếng Anh -> Tiếng Việt
  - Tiếng Trung -> Tiếng Việt
  - Tiếng Nhật -> Tiếng Việt
  - Tiếng Hàn -> Tiếng Việt
  - Tiếng Pháp/Nga -> Tiếng Việt (hoặc ngược lại)
- Đảm bảo thẻ `<usehtml>` tương thích tuyệt đối với `DropCapHtmlSupport.kt` và `TextChapterLayout.kt`.

## 2. Đặc Tả 5 Phong Cách Trình Bày Đa Ngôn Ngữ

### 1. `RUBY_FLOW` (Ruby Cụm / Dàn Đều - Mặc định)
- Dòng trên: Cụm từ ngôn ngữ gốc $L_{src}$ (cỡ chữ `<small>`, màu dịu nhẹ `#78909c`).
- Dòng dưới: Cụm từ ngôn ngữ dịch $L_{tgt}$ (cỡ chữ chuẩn theo reader config).
- Ngắt dòng tự nhiên theo luồng đoạn văn.
- Ví dụ với Tiếng Anh -> Tiếng Việt:
```html
<font color="#78909c"><small>Looking at the message sent by his mother,</small></font><br/>
Nhìn tin nhắn mẹ gửi đến trên màn hình,<br/>
<font color="#78909c"><small>Harry quietly put away his phone,</small></font><br/>
Harry lặng lẽ cất điện thoại,<br/>
```
- Ví dụ với Tiếng Trung -> Tiếng Việt:
```html
<font color="#78909c"><small>看著屏幕上母親發來的消息，</small></font><br/>
Nhìn tin nhắn mẹ gửi đến trên màn hình,<br/>
```

### 2. `RUBY_LINE` (Ruby Từng Dòng)
- Mỗi cặp cụm câu gốc - dịch được tách thành một dòng độc lập với khoảng cách đệm trên dưới rõ rệt:
```html
<p style="margin-bottom: 8px;">
  <font color="#78909c"><small>Looking at the message sent by his mother,</small></font><br/>
  <b>Nhìn tin nhắn mẹ gửi đến trên màn hình,</b>
</p>
```

### 3. `PARALLEL_COLUMN` (Đối Chiếu 2 Khối Song Song)
- Trình bày đối chiếu với tiêu đề nhận diện động:
```html
<p>
  <font color="#78909c"><i>【Nguyên tác】Looking at the message sent by his mother, Harry quietly put away his phone...</i></font><br/>
  【Bản dịch】Nhìn tin nhắn mẹ gửi đến trên màn hình, Harry lặng lẽ cất điện thoại...
</p>
```

### 4. `BLOCK_CARD` (Đối Chiếu Khối Đoạn / Card)
- Toàn bộ đoạn văn gốc đóng khung ở trên, toàn bộ đoạn văn dịch ở dưới:
```html
<p style="margin-bottom: 12px;">
  <font color="#78909c"><small>Looking at the message sent by his mother, Harry quietly put away his phone, took a deep breath, and waited.</small></font><br/><br/>
  Nhìn tin nhắn mẹ gửi đến trên màn hình, Harry lặng lẽ cất điện thoại, hít sâu một hơi, và chờ đợi.
</p>
```

### 5. `TARGET_ONLY` (Thuần Bản Dịch)
- Chỉ hiển thị bản dịch ngôn ngữ đích ($L_{tgt}$), cho phép độc giả chuyển đổi tức thì giữa chế độ đọc song ngữ và chế độ đọc dịch truyền thống.
