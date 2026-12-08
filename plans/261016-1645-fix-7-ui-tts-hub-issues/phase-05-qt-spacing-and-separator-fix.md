# PHASE 05 — KHẮC PHỤC TRIỆT ĐỂ LỖI DÍNH CHỮ TRONG DỊCH QT (QUICK TRANSLATION)

> **Mục tiêu:**
> 1. Phân tích và sửa chữa toàn diện hàm `needsWordSeparator(previous: Char?, next: Char)` trong `QuickTranslationRepository.kt`.
> 2. Mở rộng tập ký tự kết thúc câu (`inlineTerminators`), tập dấu ngoặc đóng/mở (`quoteMarks`, `brackets`), dấu gạch ngang thoại (`dashes`), dấu ba chấm (`ellipsis`), và dấu ngã (`tildes`).
> 3. Đảm bảo 100% các từ sau dấu câu, trước dấu mở ngoặc, sau dấu đóng ngoặc, sau gạch đầu dòng thoại đều được phân tách bằng khoảng trắng hợp lệ theo quy chuẩn ngữ pháp tiếng Việt.
> 4. Xử lý các chuỗi `LITERAL` và các candidate ghép không bị dính chữ vào từ tiếp theo.

---

## 1. PHÂN TÍCH NGUYÊN NHÂN GỐC RỄ (RCA)

### A. Giới hạn của `inlineTerminators` hiện tại
- Trong `QuickTranslationRepository.kt:4980`:
  ```kotlin
  val inlineTerminators = charArrayOf(',', '.', ';', ':', '!', '?')
  ```
- **Hạn chế nghiêm trọng:**
  - Tiếng Trung và tiểu thuyết mạng sử dụng rất nhiều dấu câu đặc thù:
    - Ngoặc kép đóng: `”`, `"`, `’`, `'`, `»`, `」`, `』`
    - Ngoặc đơn/vuông/nhọn đóng: `)`, `]`, `}`, `）`, `】`, `》`
    - Dấu gạch ngang thoại: `—`, `–`, `-`, `——`
    - Dấu ba chấm: `…`, `...`, `……`
    - Dấu sóng/ngã kéo dài giọng thoại: `~`, `～`
  - Khi một từ hoặc câu kết thúc bằng `”` hay `…` hay `-`:
    - Ví dụ: `“Đi thôi!” hắn nói` $\to$ trong bộ nhớ QT, token trước kết thúc bằng `”` hoặc `!`, nhưng token tiếp theo là `hắn`.
    - Khi `previous = '”'`, hàm kiểm tra `previous in inlineTerminators` $\implies$ **FALSE**!
    - Kết quả: Từ `hắn` bị dính liền vào dấu ngoặc kép: `“Đi thôi!”hắn nói`.
    - Tương tự với gạch đầu dòng: `- Ta hiểu rồi` $\to$ `previous = '-'` không phải `inlineTerminators` $\implies$ `-Ta hiểu rồi`.

### B. Thiếu kiểm tra khoảng trắng TRƯỚC dấu mở ngoặc
- Trong câu thoại: `hắn nói: "Ngươi là ai?"` hoặc `hắn nói "Ngươi là ai?"`:
  - Token trước là `nói` (`previous = 'i'`).
  - Token sau bắt đầu bằng dấu mở ngoặc `"` hoặc `“` (`next = '“'`).
  - Hàm kiểm tra:
    ```kotlin
    val nextIsWord = next.isLetterOrDigit() // <-- '“' KHÔNG PHẢI LetterOrDigit! Trả về false!
    ```
  - Vì `nextIsWord == false`, hàm trả về `false` $\implies$ Không chèn khoảng trắng $\implies$ Kết quả bị dính: `hắn nóí"Ngươi là ai?"`!

### C. Dính chữ ở các candidate `CandidateKind.LITERAL`
- Khi chèn các đoạn văn bản giữ nguyên (Literal Run) như số hiệu, ký hiệu đặc biệt, tên tiếng Anh, hoặc dấu câu nguyên bản từ `appendLiteralRun`:
  - Nếu literal kết thúc bằng chữ cái và candidate tiếp theo bắt đầu bằng chữ cái, hoặc literal bắt đầu bằng chữ cái sau một từ trước đó, logic kết nối bị ngắt quãng do buffer không cập nhật `lastChar` chính xác.

---

## 2. KẾ HOẠCH TRIỂN KHAI CHI TIẾT

### Bước 1: Mở rộng bộ phân loại dấu câu trong `QuickTranslationRepository.kt`

```kotlin
private val INLINE_TERMINATORS = charArrayOf(
    ',', '.', ';', ':', '!', '?',
    '，', '。', '；', '：', '！', '？', // Full-width punctuation
    '…'
)

private val CLOSING_PUNCTUATION = charArrayOf(
    '"', '\'', '”', '’', '»', '」', '』',
    ')', ']', '}', '）', '】', '》',
    '…', '~', '～'
)

private val OPENING_PUNCTUATION = charArrayOf(
    '"', '\'', '“', '‘', '«', '「', '『',
    '(', '[', '{', '（', '【', '《'
)

private val DIALOGUE_DASHES = charArrayOf(
    '-', '—', '–'
)
```

### Bước 2: Nâng cấp hàm `needsWordSeparator`

Viết lại hàm `needsWordSeparator(previous: Char?, next: Char)` để xử lý đầy đủ các trường hợp:

1. **Sau dấu kết thúc câu hoặc dấu ngắt câu (`INLINE_TERMINATORS`):**
   - Nếu `previous in INLINE_TERMINATORS`:
     - Nếu `next` là chữ cái, số, hoặc dấu mở ngoặc (`next.isLetterOrDigit() || next in OPENING_PUNCTUATION`): **PHẢI có dấu cách** (`return true`).
     - Ngoại lệ: Không chèn cách nếu `previous == '.'` và `next.isDigit()` (số thập phân như `3.14`).

2. **Sau dấu đóng ngoặc (`CLOSING_PUNCTUATION`):**
   - Nếu `previous in CLOSING_PUNCTUATION`:
     - Nếu `next` là chữ cái hoặc số (`next.isLetterOrDigit()`): **PHẢI có dấu cách** (`return true`). Ví dụ: `"Được rồi!" hắn đáp` $\to$ chèn cách giữa `!` hoặc `"` và `hắn`.
     - Nếu `next` là dấu mở ngoặc mới: **PHẢI có dấu cách**.

3. **Trước dấu mở ngoặc (`OPENING_PUNCTUATION`):**
   - Nếu `next in OPENING_PUNCTUATION`:
     - Nếu `previous` là chữ cái, số, hoặc dấu câu kết thúc (`previous.isLetterOrDigit() || previous in INLINE_TERMINATORS`): **PHẢI có dấu cách** (`return true`).
     - Ví dụ: `nói "Ta không đi"` $\to$ chèn cách trước `"`.

4. **Sau dấu gạch ngang đầu dòng thoại (`DIALOGUE_DASHES`):**
   - Nếu `previous in DIALOGUE_DASHES`:
     - Nếu `next.isLetterOrDigit()`: **PHẢI có dấu cách** (`return true`).
     - Ví dụ: `- Ta hiểu rồi` thay vì `-Ta hiểu rồi`.

5. **Giữa hai từ thông thường:**
   - Nếu `previous.isLetterOrDigit()` và `next.isLetterOrDigit()`: **PHẢI có dấu cách** (`return true`).

### Bước 3: Đảm bảo đồng bộ trong `appendCandidate` và `appendLiteralRun`

- Kiểm tra vị trí gọi `needsWordSeparator` trong vòng lặp render bản dịch.
- Đảm bảo `renderedText.lastOrNull()` luôn được truyền vào làm `previous`.
- Xử lý việc loại bỏ các khoảng trắng thừa kép (`"  "` $\to$ `" "`) trước khi kết thúc đoạn văn.

---

## 3. VERIFICATION CHECKLIST

- [ ] Câu thoại `"Đi thôi!" hắn nói` có khoảng trắng chuẩn giữa `"` và `hắn`.
- [ ] Câu thoại mở `hắn nói: "Ta hiểu"` có khoảng trắng chuẩn trước `"`.
- [ ] Gạch đầu dòng thoại `- Ta hiểu rồi` có khoảng trắng sau `-`.
- [ ] Số thập phân `3.14` không bị tách thành `3. 14`.
- [ ] Dấu ba chấm `Chờ một chút… hắn dừng lại` có khoảng trắng sau `…`.
- [ ] Không xuất hiện lỗi dính chữ ở bất kỳ đoạn văn bản QT nào khi tắt mạng hoặc dịch offline.
