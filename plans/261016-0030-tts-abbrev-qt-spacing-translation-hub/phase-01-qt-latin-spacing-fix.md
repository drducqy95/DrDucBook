# Phase 01: Sửa Triệt Để Lỗi Tách Rời Ký Tự Latin / Tiếng Anh Trong QuickTranslator

Status: ✅ Complete  
Dependencies: None  
Completed At: 2026-10-16T01:32:00  

---

## 1. Mục Tiêu & Bối Cảnh Lỗi

Trong quá trình dịch Quick Translation (QT) từ tiếng Trung sang tiếng Việt:
- Khi gặp các từ tiếng Anh hoặc chuỗi Latin xen lẫn (ví dụ: `Scour`, `ify`, `iPhone`, `API`, `g—ify`):
- Hệ thống hiện tại đang **xé nhỏ từng ký tự và chèn dấu cách vào giữa**, biến thành:
  * `Scour` $\rightarrow$ `S c o u r`
  * `ify` $\rightarrow$ `i f y`
  * `Scour—g—ify` $\rightarrow$ `S c o u r — g — i f y`
- **Nguyên nhân gốc rễ trong `QuickTranslationRepository.kt`:**
  1. Thuật toán Maximum Matching (`fmmCandidateAt`) tra cứu trong từ điển Vietphrase/Names không tìm thấy từ tiếng Anh `Scour`.
  2. Hệ thống rơi vào nhánh `fallbackCandidate(source, offset, isPure)`.
  3. Tại `fallbackCandidate`, hàm hiện tại chỉ đọc **đúng 1 codepoint đơn lẻ** (`Character.charCount(codePoint)`):
     ```kotlin
     Candidate(offset, offset + charCount, original = charStr, ...)
     ```
  4. Trong vòng lặp ghép từ của `translateQuickly`, hàm `needsWordSeparator(previous, next)` kiểm tra hai ký tự liên tiếp: vì cả `'S'` và `'c'` đều thỏa mãn `isLetterOrDigit()`, thuật toán coi đây là hai "từ" riêng biệt và tự động chèn một khoảng trắng ` ' ' ` vào giữa!

---

## 2. Giải Pháp Kỹ Thuật Chi Tiết

### 2.1. Bổ Sung Cơ Chế Gom Cụm Ký Tự Latin (`isLatinOrAsciiRun`)
Trong `QuickTranslationRepository.kt`:
1. Viết helper function nhận diện ký tự thuộc từ Latin/ASCII:
   ```kotlin
   private fun isLatinWordChar(codePoint: Int): Boolean {
       val char = codePoint.toChar()
       return (char in 'a'..'z') || (char in 'A'..'Z') || (char in '0'..'9') ||
              char == '-' || char == '_' || char == '\''
   }
   ```
2. Trong hàm `fallbackCandidate`:
   - Nếu codepoint tại `offset` là ký tự Latin/số:
   - Dùng vòng lặp quét tiếp về phía trước để gom toàn bộ chuỗi ký tự Latin liên tục (run-length):
   ```kotlin
   var end = offset + Character.charCount(codePoint)
   while (end < source.length) {
       val nextCp = Character.codePointAt(source, end)
       if (!isLatinWordChar(nextCp)) break
       end += Character.charCount(nextCp)
   }
   val latinWord = source.substring(offset, end)
   return Candidate(
       start = offset,
       end = end,
       original = latinWord,
       translation = latinWord,
       sourceType = QuickTranslationType.PLAIN,
   )
   ```
3. Đảm bảo xử lý đúng ranh giới:
   - Ký tự gạch ngang/gạch nối (`-`, `—`, `_`): Nếu nối giữa hai từ Latin (`Scour-ify`), gom lại thành 1 token hoặc giữ nguyên không chèn khoảng trắng sai vị trí.
   - Trường hợp chữ cái hình học / ngữ cảnh: `S型` $\rightarrow$ `S hình` (tách đúng giữa chữ `S` và chữ Hán `型` nhưng không chèn khoảng trắng thừa).

---

## 3. Danh Sách Files Cần Sửa Đổi & Tạo Mới

- `app/src/main/java/io/legado/app/data/repository/QuickTranslationRepository.kt` (Sửa đổi `fallbackCandidate` & `needsWordSeparator`)
- `app/src/test/java/io/legado/app/data/repository/QuickTranslationLatinSpacingTest.kt` (Tạo mới unit test)

---

## 4. Kịch Bản Kiểm Thử (Unit Test Matrix)

Viết test suite toàn diện trong `QuickTranslationLatinSpacingTest.kt`:
- [ ] **Test Case 1 (Từ đơn tiếng Anh):** Input chứa `"Scour"` $\rightarrow$ Output phải giữ nguyên `"Scour"`, tuyệt đối không thành `"S c o u r"`.
- [ ] **Test Case 2 (Hậu tố / từ phái sinh):** Input chứa `"ify"` $\rightarrow$ Output phải là `"ify"`.
- [ ] **Test Case 3 (Từ ghép / Gạch nối):** Input chứa `"Scour—g—ify"` $\rightarrow$ Output giữ nguyên cấu trúc gạch nối, không biến thành các ký tự rời rạc.
- [ ] **Test Case 4 (Thuật ngữ kỹ thuật & số):** Input chứa `"API 2.0 và UI/UX"` $\rightarrow$ Output dịch tự nhiên: `"API 2.0 và UI/UX"`.
- [ ] **Test Case 5 (Chữ cái tiếng Anh đi kèm Hán tự):** Input chứa `"S型身材"` $\rightarrow$ Output: `"S dáng người hình"` hoặc `"Dáng người hình chữ S"`, chữ `S` không bị chèn khoảng trắng vô lý.
- [ ] **Test Case 6 (Tên riêng tiếng Anh viết hoa):** Input chứa `"GOOGLE CHROME"` $\rightarrow$ Output: `"GOOGLE CHROME"`.

---

## 5. Tiêu Chí Nghiệm Thu
- [ ] 100% test cases trong `QuickTranslationLatinSpacingTest` chạy xanh (Passed).
- [ ] Không làm ảnh hưởng đến các từ điển Vietphrase, Phụ từ và Name quy tắc cũ.
