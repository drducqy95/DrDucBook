# Phase 01: Sửa Triệt Để Regex Tách Câu Song Ngữ Tương Thích Android ICU

Status: ✅ Complete
Dependencies: None

## Objective
Sửa lỗi `PatternSyntaxException: Look-behind pattern matches must have a bounded maximum length` khiến `BilingualContentHelper.<clinit>` bị `ExceptionInInitializerError` và gây sập khi đọc truyện ở chế độ song ngữ.

## Requirements

### Functional
1. Viết lại logic tách câu trong `BilingualContentHelper.kt`:
   - Không sử dụng look-ahead lồng trong look-behind `(?<=[...]|\.(?=\s+))` vì không được hỗ trợ bởi ICU Regex trên Android ART.
   - Sử dụng thuật toán tokenizer an toàn:
     - Tách đoạn văn thành các câu dựa trên các dấu kết thúc câu chuẩn CJK (`。`, `！`, `？`, `；`) và Latin (`!`, `?`, `;`, newline).
     - Với dấu chấm (`.`): tách câu an toàn khi ký tự kế tiếp là khoảng trắng hoặc dấu ngoặc kép / xuống dòng.
2. Đảm bảo giữ nguyên các thẻ `<usehtml>` và `</usehtml>` cùng định dạng câu gốc phía trên câu dịch.
3. Bổ sung Unit Test xác thực chạy được trên cả JVM và Android Regex compiler mà không bị ném ngoại lệ cú pháp.

## Implementation Steps
1. Sửa `app/src/main/java/io/legado/app/help/book/BilingualContentHelper.kt`:
   - Thay thế `SENTENCE_SPLIT_REGEX` bằng hàm tách câu `splitSentences(paragraph: String): List<String>`.
2. Sửa `app/src/test/java/io/legado/app/help/dict/OrientalCoverAndDictTest.kt`:
   - Thêm test case kiểm tra tách câu với tiếng Trung (CJK), tiếng Việt, tiếng Anh và dấu chấm Latinh.

## Files to Modify
- `app/src/main/java/io/legado/app/help/book/BilingualContentHelper.kt`
- `app/src/test/java/io/legado/app/help/dict/OrientalCoverAndDictTest.kt`

## Test Criteria
- [ ] Khởi tạo `BilingualContentHelper` không còn ném `PatternSyntaxException`.
- [ ] Chạy unit test tách câu đạt 100% pass.
