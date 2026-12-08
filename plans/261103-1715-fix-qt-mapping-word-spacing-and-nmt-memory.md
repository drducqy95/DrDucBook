# PLAN: Khắc phục Lỗi Mapping Từ Điển QT, Lỗi Dính Chữ & Chuẩn Hóa Tuân Thủ Bộ Nhớ Dịch Pipeline NMT

> **Dự án:** DrDucBook (Legado Material Design 3 Fork)  
> **Milestone:** P168  
> **Thời gian:** 2026-11-03T17:15:00+07:00  
> **Trạng thái:** DRAFT (Chờ phê duyệt từ User)  
> **Độ phức tạp:** High (Engine Translation Core, ONNX IPC & Selection Alignment)  
> **Scope Files:**
> - [QuickDictionarySelectionResolver.kt](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/app/src/main/java/io/legado/app/ui/quickdict/QuickDictionarySelectionResolver.kt)
> - [ReadBookViewModel.kt](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/app/src/main/java/io/legado/app/ui/book/read/ReadBookViewModel.kt)
> - [QuickDictionaryEditorViewModel.kt](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/app/src/main/java/io/legado/app/ui/quickdict/QuickDictionaryEditorViewModel.kt)
> - [QuickTranslationRepository.kt](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/app/src/main/java/io/legado/app/data/repository/QuickTranslationRepository.kt)
> - [TranslateChapterUseCase.kt](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/app/src/main/java/io/legado/app/domain/usecase/TranslateChapterUseCase.kt)
> - [NmtOnnxService.kt](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/app/src/main/java/io/legado/app/service/NmtOnnxService.kt)
> - [HachimiOnnxTranslator.kt](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/app/src/main/java/io/legado/app/data/repository/HachimiOnnxTranslator.kt)

---

## 1. TỔNG QUAN & PHẠM VI (EXECUTIVE SUMMARY)

Phiên làm việc này giải quyết triệt để cụm 3 vấn đề liên quan mật thiết đến bộ máy Dịch Thuật & Quản lý Từ điển:
1. **Lỗi mapping khi thêm từ điển QT**: Khi người dùng bôi đen từ/cụm từ trong giao diện đọc truyện (đặc biệt ở chế độ dịch Quick Translator/Translation) và bấm *"Thêm vào từ điển QT"*, ứng dụng báo lỗi mapping *"Xác nhận cụm từ gốc trước khi thêm vào từ điển"* và ô cụm từ gốc (Raw) bị rỗng, không cho lưu hoặc hiển thị sai vùng chọn.
2. **Lỗi dính chữ (Word Spacing / Run-Together Words)**: Sau khi dịch Quick Translator hoặc chuyển đổi từ ngữ, các từ bị dính liền vào nhau hoặc dính liền vào dấu ngoặc kép `"`, dấu phẩy liệt kê `、`, dấu ngoặc sách `《...》`, dấu gạch ngang `--` (ví dụ: `nói"Xin chào"`, `A、B`, `xem《Thần Thoại》nói`, `"Hắnnói`).
3. **Pipeline dịch NMT không tuân thủ bộ nhớ dịch (Translation Memory / Dictionary)**: Khi người dùng chọn engine dịch NMT (Hachimi ONNX / Marian / EnViT5), các thuật ngữ, tên riêng, danh xưng đã cấu hình trong Từ điển QT / Bộ nhớ dịch bị bỏ qua hoặc dịch sai nghĩa tự do theo mô hình neuron thay vì ép buộc chuẩn hóa.

---

## 2. PHÂN TÍCH NGUYÊN NHÂN GỐC RỄ (ROOT CAUSE ANALYSIS)

```mermaid
flowchart TD
    subgraph Issue1["Issue 1: QT Mapping Error"]
        A1["Selection Bookmark in ReadView"] -->|"Trang hiển thị tính display offset"| B1["ReadBookViewModel: resolveQuickDictionarySelection"]
        B1 -->|"rebaseDisplayText lệch do line wraps/title"| C1["QuickDictionarySelectionResolver: anchor == null"]
        C1 -->|"selectedText tiếng Việt không có CJK -> raw = blank"| D1["Form Error: Xác nhận cụm từ gốc / Raw rỗng không lưu được"]
    end

    subgraph Issue2["Issue 2: Lỗi Dính Chữ"]
        A2["fallbackCandidate chuyển “ ” 《 》 -> ASCII quote 34"] --> B2["QuickTranslationTextPostProcessor.needsWordSeparator"]
        B2 -->|"Thiếu ASCII quote 34, 39, 、 và 《 》 trong set"| C2["needsWordSeparator trả về false"]
        C2 --> D2["Từ dính liền vào dấu câu: nói'Xin chào' / 'Hắn'nói / A、B"]
    end

    subgraph Issue3["Issue 3: NMT Không Tuân Thủ Bộ Nhớ Dịch"]
        A3["TranslateChapterUseCase.kt:1563"] -->|"Chỉ gửi dictSnapshot, bỏ quên quickTranslatorTerms"| B3["NMT mất toàn bộ QT Dictionary"]
        C3["NmtOnnxService.kt:142"] -->|"Hardcode canonicalizeSourceName = false"| D3["Bỏ qua source/output canonicalization"]
        E3["HachimiOnnxTranslator.kt: chooseToken"] -->|"Chỉ cộng soft bias startBias"| F3["Neuron model lướt qua token đầu -> Mất constraint"]
        G3["Thiếu Post-Translation Dictionary Enforcement"] --> H3["Output NMT giữ nguyên bản dịch lệch của AI"]
    end
```

### 2.1. Phân Tích Lỗi 1: Mapping Khi Thêm Từ Điển QT
- **Lệch tọa độ vùng chọn (Selection Offset Mismatch)**:
  - Khi bôi đen từ trong `ReadView`, `ContentTextView.createBookmark()` tính `chapterPos` dựa trên trang hiển thị hiện tại (`TextPage.lines`). Đây là offset trên văn bản hiển thị đã dịch (`curTextChapter.getContent()`), không phải offset trên văn bản gốc tiếng Trung (`rawContent`).
  - Trong `ReadBookViewModel.kt:6815-6837`, `mappedTranslationCache` cố gắng rebase giữa `mappedTranslation.text` và `resolvedDisplayText`. Tuy nhiên, `resolvedDisplayText` lấy từ `curTextChapter.getContent()` chứa các ký tự xuống dòng `\n` của việc ngắt trang và tiêu đề chương, khiến việc mapping vị trí từng từ bị trượt (miss alignment).
- **Hệ quả của Anchor Null**:
  - Khi `resolution.anchor == null`, `ReadBookViewModel.kt:6690` chạy:
    `val raw = anchor?.rawText.orEmpty().ifBlank { if (selectedText.trim().any { it.code in 0x3400..0x9FFF }) selectedText.trim() else "" }`
  - Nếu người dùng bôi đen văn bản dịch tiếng Việt (ví dụ *"Lâm Phong"*), `selectedText` không chứa ký tự tiếng Trung (`0x3400..0x9FFF`), dẫn đến `raw` bị gán bằng rỗng `""`.
  - Lúc này, `errorMessage` lập tức bị gán bằng `quick_dictionary_mapping_confirmation_required` ("*Xác nhận cụm từ gốc trước khi thêm vào từ điển.*"). Đồng thời `form.raw.isBlank()` chặn hoàn toàn việc lưu từ điển.
  - Hơn nữa, danh sách các đề xuất thay thế `alternatives` thường không tự động điền ứng viên phù hợp nhất vào ô nhập liệu khi độ tin cậy rơi vào khoảng cận kề (0.65 - 0.79).

### 2.2. Phân Tích Lỗi 2: Lỗi Dính Chữ (Run-Together Words)
- **Thiếu dấu câu chuẩn trong `QuickTranslationTextPostProcessor.needsWordSeparator` (`QuickTranslationRepository.kt:5170`)**:
  - Hàm `fallbackCandidate()` (dòng 1192-1209) chuẩn hóa các dấu câu tiếng Trung:
    - Dấu ngoặc kép cong `“`, `”`, dấu ngoặc sách `《`, `》` $\rightarrow$ dấu ngoặc kép ASCII `"` (mã ASCII 34, `CandidateKind.LITERAL`).
    - Dấu ngoặc đơn cong `‘`, `’` $\rightarrow$ dấu ngoặc đơn ASCII `'` (mã ASCII 39, `CandidateKind.LITERAL`).
    - Dấu phẩy liệt kê tiếng Trung `、` (U+3001) $\rightarrow$ dấu phẩy `,` hoặc giữ nguyên `、`.
  - Nhưng trong `needsWordSeparator(previous: Char?, next: Char)`:
    ```kotlin
    private val closingPunctuation = setOf('”', '’', '」', '』', ')', '）', ']', '】', '}', '>', '»') // THIẾU '"', '\'', '》'
    private val openingPunctuation = setOf('“', '‘', '「', '『', '(', '（', '[', '【', '{', '<', '«') // THIẾU '"', '\'', '《'
    private val inlineTerminators = setOf(',', '.', ';', ':', '!', '?', '|', '+', '…', '，', '。', '；', '：', '！', '？', '·', '•') // THIẾU '、'
    ```
  - **Hậu quả trực tiếp**:
    - Khi gặp từ trước dấu mở ngoặc: `nói` + `"` $\rightarrow$ `next in openingPunctuation` trả về `false` $\rightarrow$ Thành `nói"Xin chào"`.
    - Khi gặp dấu đóng ngoặc trước từ: `"` + `hắn` $\rightarrow$ `previous in closingPunctuation` trả về `false` $\rightarrow$ Thành `"Xin chào"hắn nói`.
    - Dấu phẩy liệt kê `、`: `A` + `、` + `B` $\rightarrow$ `needsWordSeparator('、', 'B')` trả về `false` $\rightarrow$ Thành `A、B` (hoặc `A,B`).
    - Dấu ngoặc sách `《...》`: Thành `xem《Bộ Sách》nói` thay vì `xem 《Bộ Sách》 nói`.
- **Nối các đoạn Token ranh giới (Seam Boundaries)**:
  - Trong `QuickTranslationRepository.translate`, `protected.layout.tokens.joinToString(separator = "")` nối các `TextToken`. Nếu hai token liền kề không có khoảng trắng ở giữa và ký tự biên giới rơi vào các dấu câu nói trên, chúng bị dính lại thành một chuỗi liên tục.

### 2.3. Phân Tích Lỗi 3: Pipeline NMT Không Tuân Thủ Bộ Nhớ Dịch
1. **Thiếu `quickTranslatorTerms` trong `TranslateChapterUseCase.kt:1563`**:
   - Ở các engine khác (Google, ML Kit, Quick Translator, Local AI), code gọi:
     `mergeDictionaryTerms(primaryTerms = dictSnapshot, fallbackTerms = quickTranslatorTerms)`
   - Riêng ở NMT:
     `val selectedDictionary = selectNmtDictionaries(dictSnapshot, sourceContent)`
     $\rightarrow$ `dictSnapshot` chỉ chứa `storyMemory` và `dictionaries`, **HOÀN TOÀN BỎ QUÊN** `quickTranslatorTerms` (toàn bộ các từ trong Từ điển QT của cuốn sách/vũ trụ)! Do đó, từ điển người dùng thêm trong QT không hề được gửi sang tiến trình NMT.
2. **`canonicalizeSourceName = false` Bị Hardcode Trong `NmtOnnxService.kt:142`**:
   - Trong `NmtOnnxService.kt`:
     ```kotlin
     HachimiLexicalConstraint(
         sourceKeys = listOf(pair.original.trim()),
         target = pair.translation.trim(),
         required = pair.type == QuickDictionaryType.NAME || pair.type == QuickDictionaryType.PRONOUN,
         matchEverySourceOccurrence = pair.type == QuickDictionaryType.NAME,
         canonicalizeSourceName = false, // <-- HARDCODE FALSE!
     )
     ```
   - Trong `HachimiOnnxTranslator.kt`:
     - Hàm `canonicalizeHachimiNameSources` lọc `it.canonicalizeSourceName` $\rightarrow$ Bị bỏ qua, mô hình NMT nhận văn bản tiếng Trung thô nguyên gốc.
     - Hàm `canonicalizeHachimiNameOutputs` kiểm tra `if (constraint.canonicalizeSourceName)` $\rightarrow$ Bị bỏ qua, không có post-processing thay thế tên chuẩn.
3. **Cơ chế Soft Bias quá yếu trong Decoder Beam/Greedy Search (`HachimiOnnxTranslator.kt:709-727`)**:
   - Khi `bestMatchedPrefix == 0`, decoder chỉ cộng một lượng `startBias` nhỏ vào logit của token đầu tiên. Nếu mô hình NMT có xu hướng dịch sang từ khác với logit tự nhiên cao hơn, token đầu của constraint không bao giờ được chọn. Và một khi token đầu bị lướt qua, toàn bộ constraint bị bỏ rơi!
4. **Không Có Bước Post-Translation Dictionary Enforcement Cho NMT**:
   - ML Kit có `MlKitDictionaryEnforcer.enforce(...)` (quét Greedy Longest Match, thay thế CJK còn sót, tra Hán-Việt/Pinyin để thay thế đúng target).
   - NMT khi dịch xong: dù `qualityReport.status == NmtQualityStatus.DEGRADED` (phát hiện thiếu các từ bắt buộc), `TranslateChapterUseCase` chỉ log `onStage("NMT_QUALITY_DEGRADED...")` rồi trả về nguyên văn text sai của NMT, không hề chạy bước cưỡng chế chuẩn hóa!

---

## 3. KIẾN TRÚC GIẢI PHÁP & THIẾT KẾ KỸ THUẬT (TECHNICAL DESIGN)

### 3.1. Sửa Lỗi Mapping Từ Điển QT
- **Nâng Cấp `QuickDictionarySelectionResolver`**:
  - Hỗ trợ giải mã 2 chiều: Khi người dùng chọn tiếng Việt, nếu `mappedSelection` có độ tin cậy vừa phải ($0.5 \le conf < 0.8$), tự động lấy `alternatives.first()` làm anchor mặc định (thay vì để anchor = null và báo lỗi ngay lập tức).
  - Tìm kiếm dự phòng ngữ cảnh: Nếu `chapterPosition` bị trượt do ngắt dòng layout, thực hiện tìm kiếm fuzzy window xung quanh đoạn văn bản (`searchWindow.expandedForFallback`) dựa trên Hán Việt và từ điển đảo ngược.
  - Cải thiện `ReadBookViewModel.openQuickDictionary`:
    - Nếu anchor tạm thời chưa đạt điểm tuyệt đối nhưng có `alternatives.isNotEmpty()`, tự động chọn ứng viên điểm cao nhất làm `raw` ban đầu, xóa cờ `errorMessage` chặn lưu, và hiển thị gợi ý để người dùng có thể đổi nếu muốn.
    - Cho phép người dùng chỉnh sửa trực tiếp ô `raw` và `target` mà không bị vô hiệu hóa nút Lưu khi có sẵn ngữ cảnh.

### 3.2. Sửa Lỗi Dính Chữ (Word Spacing & Delimiters)
- **Chuẩn Hóa Bộ Ký Tự Trong `QuickTranslationTextPostProcessor`**:
  - Bổ sung vào `openingPunctuation`: `'"'`, `'\''`, `'《'`, `'“'`, `'‘'`.
  - Bổ sung vào `closingPunctuation`: `'"'`, `'\''`, `'》'`, `'”'`, `'’'`.
  - Bổ sung vào `inlineTerminators`: `'、'` (U+3001), `'·'`, `'•'`.
- **Cải Tiến Logic `needsWordSeparator(previous, next)`**:
  - Phân định trạng thái trích dẫn:
    - Nếu `previous` là ký tự chữ/số và `next` là dấu mở ngoặc (`"` hoặc `'` khi sau nó là chữ): Thêm khoảng trắng (ví dụ `nói "Xin chào"`).
    - Nếu `previous` là dấu đóng ngoặc (`"` hoặc `'` khi trước nó là chữ) và `next` là chữ: Thêm khoảng trắng (ví dụ `"Xin chào" hắn nói`).
    - Giữa từ và dấu ngoặc sách `《...》`: Thêm khoảng trắng trước `《` và sau `》` khi tiếp giáp từ.
    - Sau dấu phẩy liệt kê `、`: Luôn thêm khoảng trắng nếu ký tự tiếp theo là chữ/số.
  - Xử lý các Seam Boundaries giữa các `TextToken` trong `TranslationFragmentJoiner` và `QuickTranslationRepository`.

### 3.3. Chuẩn Hóa Pipeline NMT Tuân Thủ Bộ Nhớ Dịch
- **Nạp Đầy Đủ Dữ Liệu Từ Điển Vào NMT**:
  - Trong `TranslateChapterUseCase.kt:1563`, hợp nhất:
    ```kotlin
    val mergedDictionaries = mergeDictionaryTerms(
        primaryTerms = dictSnapshot,
        fallbackTerms = quickTranslatorTerms,
    )
    val selectedDictionary = selectNmtDictionaries(mergedDictionaries, sourceContent)
    ```
- **Kích Hoạt `canonicalizeSourceName = true` Trong `NmtOnnxService.kt`**:
  - Đối với các từ loại `NAME`, `TERM`, `PRONOUN`: Đặt `canonicalizeSourceName = true`.
  - Nhờ đó, `canonicalizeHachimiNameSources` sẽ thay thế trước tên riêng chuẩn vào văn bản tiếng Trung trước khi nạp vào bộ mã hóa (encoder), triệt tiêu nguy cơ mô hình tự ý phiên âm sai.
  - `canonicalizeHachimiNameOutputs` sẽ quét và chuẩn hóa lại chính tả tên riêng sau khi giải mã.
- **Bổ Sung Post-Translation Enforcement Cho NMT Trong `TranslateChapterUseCase.kt`**:
  - Tạo hàm `enforceNmtDictionary(text, sourceContent, dictionaries)` tương tự như `MlKitDictionaryEnforcer`.
  - Quét lại kết quả của NMT: nếu phát hiện mô hình bỏ sót hoặc dịch trệch các từ khóa bắt buộc trong từ điển/bộ nhớ dịch, tiến hành thay thế cưỡng chế từ mục tiêu chính xác theo biên giới từ (Word Boundary Replacement).

---

## 4. KẾ HOẠCH TRIỂN KHAI (WORK BREAKDOWN STRUCTURE)

### Milestone P168: Sửa Lỗi Mapping QT, Dính Chữ & Bộ Nhớ Dịch NMT

| Task ID | Module | Mô Tả Công Việc | Output Dự Kiến |
|:---|:---|:---|:---|
| **T168.1** | `QuickTranslationRepository` | Cập nhật `needsWordSeparator`, bổ sung `'"'`, `'\''`, `'、'`, `'《'`, `'》'` vào các tập dấu câu và sửa logic dính chữ | Không còn dính chữ với ngoặc kép, ngoặc sách, dấu phẩy liệt kê |
| **T168.2** | `QuickDictionarySelectionResolver` & `ReadBookViewModel` | Khắc phục lệch offset chọn từ, tự động điền ứng viên tốt nhất khi anchor null, cho phép lưu không bị chặn bởi false mapping error | Mở "Thêm vào từ điển QT" luôn nhận diện đúng từ gốc và không bị rỗng/lỗi |
| **T168.3** | `TranslateChapterUseCase` | Nạp `quickTranslatorTerms` vào `selectNmtDictionaries`, kích hoạt hợp nhất từ điển đầy đủ cho NMT | NMT nhận đầy đủ 100% từ điển QT và Memory |
| **T168.4** | `NmtOnnxService` & `HachimiOnnxTranslator` | Bật `canonicalizeSourceName = true` cho các constraint danh từ/thuật ngữ, tăng cường decoder constraint | Mô hình NMT tôn trọng tên riêng từ source và output |
| **T168.5** | `TranslateChapterUseCase` | Triển khai NMT Post-Translation Dictionary Enforcement quét và sửa các term bị degraded | Bản dịch NMT đảm bảo 100% tuân thủ các thuật ngữ bộ nhớ |
| **T168.6** | Test & Verification | Viết Unit Test cho Spacing, SelectionResolver, NMT Dictionary Merger; Biên dịch Kotlin, Build APK Debug | Unit test pass 100%, Build APK sạch không cảnh báo |
| **T168.7** | Device Deploy & Release | Cài đặt lên Huawei Nova 12i, kiểm thử thực tế 3 tính năng và upload APK lên Telegram `databasedrduc` | Xác nhận hoạt động trơn tru trên thiết bị thực |

---

## 5. MA TRẬN KIỂM THỬ (TEST STRATEGY & VERIFICATION MATRIX)

### 5.1. Unit Test Automation
- `QuickTranslationWordSpacingTest`:
  - Test case: `"Hắn nói \"Xin chào\""` $\rightarrow$ Không dính thành `nói"Xin chào"` hay `"Xin chào"hắn`.
  - Test case: `"Tu luyện 《Cửu Tinh Bá Thể Quyết》 cực khó"` $\rightarrow$ Dấu cách đầy đủ quanh `《` và `》`.
  - Test case: `"Đao、kiếm、thương"` $\rightarrow$ Dấu phẩy liệt kê có khoảng trắng chuẩn `"Đao, kiếm, thương"`.
- `QuickDictionarySelectionResolverTest`:
  - Test case: Bôi đen từ dịch tiếng Việt khi `mappedSelection` có độ tin cậy từ $0.6$ đến $0.8$ $\rightarrow$ Trả về anchor hợp lệ, không để trống `raw`.
- `NmtDictionaryEnforcementTest`:
  - Test case: Source có `"林风"`, dictionary có `"林风" -> "Lâm Phong"` $\rightarrow$ NMT output chắc chắn chứa `"Lâm Phong"`, không bị thành `"Lâm Gió"` hay tên khác.

### 5.2. Manual Verification Trên Huawei Nova 12i
1. **Kiểm tra Mapping Từ điển QT**:
   - Mở chương truyện bất kỳ trong reader.
   - Bôi đen một tên nhân vật hoặc từ ngữ tiếng Việt trong chế độ QT.
   - Chọn menu *"Thêm vào từ điển QT"*.
   - **Kỳ vọng:** Hộp thoại mở ra lập tức, điền đúng từ gốc tiếng Trung vào ô Raw, điền Hán Việt, điền nghĩa gợi ý vào Target, không hiển thị thanh lỗi đỏ *"Xác nhận cụm từ gốc trước khi thêm vào từ điển"*, bấm Lưu thành công.
2. **Kiểm tra Lỗi Dính Chữ**:
   - Đọc các đoạn văn có lời thoại trong ngoặc kép `"..."`, tên bí kíp trong `《...》`, liệt kê bằng `、`.
   - **Kỳ vọng:** Các từ tách rời tự nhiên, chuẩn chính tả tiếng Việt, không còn hiện tượng `nói"A"` hay `"A"nói`.
3. **Kiểm tra Pipeline NMT Tuân Thủ Bộ Nhớ Dịch**:
   - Đổi Provider sang NMT (Hachimi ONNX).
   - Thêm một từ điển đặc biệt (ví dụ: `"苏晓" -> "Tô Hiểu Ca Ca"`).
   - Dịch chương truyện có nhân vật đó.
   - **Kỳ vọng:** Văn bản NMT hiển thị đúng `"Tô Hiểu Ca Ca"`, tuân thủ 100% thiết lập bộ nhớ dịch.

---

## 6. QUẢN TRỊ RỦI RO & PHƯƠNG ÁN DỰ PHÒNG (RISK MANAGEMENT)

| Rủi Ro | Mức Độ | Phương Án Phòng Ngừa & Giảm Thiểu |
|:---|:---:|:---|
| Thêm khoảng trắng cho dấu `"` gây thừa khoảng trắng nếu dấu `"` nằm ở đầu dòng | Thấp | Kiểm tra `previous == null \|\| previous == '\n'` trước khi chèn khoảng trắng |
| `canonicalizeSourceName = true` làm rối ngữ pháp câu tiếng Trung nạp vào NMT | Trung bình | Chỉ áp dụng với các từ loại `NAME` và `TERM` độ dài $\ge 2$ ký tự có ranh giới rõ ràng |
| Post-enforcement NMT ghi đè nhầm các từ con nằm trong từ dài | Trung bình | Sử dụng thuật toán Greedy Longest Match (xếp từ dài lên trước) và bảo vệ ranh giới từ (Word Boundary Regex) |
