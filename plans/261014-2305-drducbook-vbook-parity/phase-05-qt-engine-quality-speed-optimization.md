# Phase 05: Khôi Phục Thuật Toán QT Gốc Chuẩn Truyền Thống & Tối Ưu Tốc Độ Xuất Output Cho DrDucBook

- **Mã phase:** `PHASE-05`
- **Trạng thái:** ⬜ Pending
- **Độ ưu tiên:** Rất cao (Hiệu năng & Đúng Quy chuẩn QT Gốc)
- **Mục tiêu:**
  1. **Khôi phục hoàn toàn Thuật toán QuickTranslator Gốc (Pure QT Algorithm):** Sử dụng cơ chế Khớp từ dài nhất trước (Greedy Longest Match First) từ trái sang phải.
  2. **Loại bỏ triệt để các module ngoại lai:**
     - ❌ **KHÔNG dùng Jieba:** Xóa bỏ `JiebaQtTokenizer` / `JiebaSegmenter`.
     - ❌ **KHÔNG dùng Viterbi Beam Search:** Bỏ `beamWidth` và thuật toán tìm đường đi đa phân nhánh.
     - ❌ **XÓA BỎ Chế độ xưng hô (Pronoun Mode):** Xóa `QuickTranslationPronounMode`, `MlKitPronounNeutralizer`, giữ nguyên văn phong mộc mạc của QT gốc.
     - ❌ **XÓA BỎ CSV/TSV, CHỈ DÙNG FILE TXT GỐC:** Nạp, đọc và xuất từ điển hoàn toàn bằng các file `.txt` chuẩn QuickTranslator (`VietPhrase.txt`, `Names.txt`, `Phu.txt`, `ChinesePhonetic.txt`, `HanViet.txt`).
  3. **Tối ưu Tốc độ & Tiêu đề chương:** Bóc tách số chương Hán tự (từ regex vBook), chuyển đổi Phồn-Giản và song song hóa Coroutines Chunking trên đa nhân CPU.

---

## 1. NGUYÊN TẮC THUẬT TOÁN QUICKTRANSLATOR GỐC (PURE QT)

### 1.1. Thứ tự Ưu tiên Tra cứu Từ điển (Dictionary Precedence)
Theo đúng thiết kế kinh điển của tác giả quyennt (QuickTranslator C#):
1. **Tier 1 (Ưu tiên số 1):** `Names.txt` (Tên riêng của truyện hiện tại và tên riêng toàn cục).
2. **Tier 2 (Ưu tiên số 2):** `VietPhrase.txt` (Cụm từ tiếng Việt ghép nghĩa).
3. **Tier 3 (Ưu tiên số 3):** `Phu.txt` (Từ điển phụ) / `ChinesePhonetic.txt` (Phiên âm).
4. **Tier 4 (Fallback cuối cùng):** `HanViet.txt` (Phiên âm Hán Việt từng ký tự đơn khi không khớp từ ghép).

### 1.2. Thuật toán Khớp Từ Dài Nhất (Greedy Longest Matching First)
- Con trỏ `i` duyệt chuỗi từ đầu đến cuối (`Left-to-Right`):
  - Tại vị trí `i`, tìm từ có độ dài `L` lớn nhất xuất hiện trong `Names` $\rightarrow$ `VietPhrase` $\rightarrow$ `Phu`.
  - Nếu tìm thấy: Lấy nghĩa đầu tiên (nghĩa trước dấu `/`), gán vào kết quả, con trỏ nhảy lên `i + L`.
  - Nếu không tìm thấy: Lấy âm Hán-Việt 1 ký tự tại `i` từ `HanViet.txt`, con trỏ nhảy lên `i + 1`.
- **Tuyệt đối không dùng Jieba cắt từ trước:** Việc dùng Jieba thống kê CJK làm ngắt sai các cụm từ ghép dài đã có sẵn trong `VietPhrase.txt`.
- **Tuyệt đối không dùng Beam Search:** Thuật toán tham lam độ dài tối đa là chuẩn xác và phản ánh trung thực nhất dữ liệu trong từ điển người dùng đã tinh chỉnh.

### 1.3. Chuẩn Hóa File Dữ Liệu: Chỉ Dùng TXT Gốc (No CSV/TSV)
Toàn bộ hệ thống quản lý từ điển của DrDucBook chỉ chấp nhận và làm việc với file `.txt` gốc:
- Định dạng mỗi dòng: `Từ_Trung=Từ_Việt` hoặc `Từ_Trung=Nghĩa_1/Nghĩa_2/Nghĩa_3`.
- Bỏ tất cả các file cấu hình `.csv`, `.tsv` phức tạp.
- Nhập/Xuất trực tiếp file `VietPhrase.txt` và `Names.txt` tương thích 100% với phần mềm QuickTranslator trên PC và app đọc convert truyền thống.

---

## 2. CÁC NÂNG CẤP BỔ TRỢ HỮU ÍCH (KHÔNG ẢNH HƯỞNG THUẬT TOÁN GỐC)

### 2.1. Bóc tách & Chuẩn hóa Tiêu đề Chương (`ChineseChapterHeadingParser.kt`)
Kế thừa biểu thức chính quy mạnh mẽ từ `t9d.r` của vBook để tự động xử lý số chương Hán tự:
```kotlin
object ChineseChapterHeadingParser {
    private val CHAPTER_TITLE_REGEX = Regex(
        """^(第?[\s\u3000]*([零〇一二两兩三四五六七八九十百千壹貳貮贰參叄参叁肆伍陸陆柒捌玖拾佰仟萬万億亿廿念卅卌圩圓圆進进枯樺桦皕]+|\d+)[\s\u3000]*([章卷集节節幕回折部篇]?))([,.:，。：．、\s\u3000]*)(.*)$"""
    )

    fun parseAndFormat(heading: String, translateBody: (String) -> String): String? {
        val match = CHAPTER_TITLE_REGEX.find(heading.trim()) ?: return null
        val rawNum = match.groupValues[2]
        val unit = match.groupValues[3].ifEmpty { "章" }
        val body = match.groupValues[5]
        
        val arabic = ChineseNumberConverter.toArabic(rawNum)
        val unitVi = when (unit) {
            "卷" -> "Quyển"
            "集" -> "Tập"
            "节", "節" -> "Tiết"
            "幕" -> "Màn"
            "回" -> "Hồi"
            "部" -> "Bộ"
            "篇" -> "Thiên"
            else -> "Chương"
        }
        val translatedBody = if (body.isNotBlank()) ": " + translateBody(body) else ""
        return if (arabic != null) "$unitVi $arabic$translatedBody" else "$unitVi $rawNum$translatedBody"
    }
}
```

### 2.2. Bảng Tra Phồn thể $\rightarrow$ Giản thể Siêu Tốc $O(1)$ (`ChineseTraditionalConverter.kt`)
- Chuyển đổi các ký tự Hán tự phồn thể từ nguồn truyện Đài Loan/Hồng Kông sang giản thể trước khi tra Trie `VietPhrase.txt`, đảm bảo độ bao phủ từ vựng cao nhất.

### 2.3. Tăng Tốc Xuất Output Bằng Parallel Coroutines Chunking
- Chia danh sách các đoạn văn bản trong chương thành các batch độc lập và dịch song song trên `Dispatchers.Default`:
- Rút ngắn thời gian dịch một chương 5.000 từ từ **800ms** xuống dưới **150ms** (tăng tốc gấp 5 lần) mà vẫn bảo toàn 100% thuật toán tra từ của QT gốc.

---

## 3. DANH SÁCH CÁC TỆP SỬA ĐỔI / DỌN DẸP CODEBASE

1. **`app/src/main/java/io/legado/app/data/repository/QuickTranslationRepository.kt`:**
   - ✂️ **Xóa hoàn toàn:** `jiebaTokenizer`, `JiebaQtTokenizer`, `com.huaban.analysis.jieba.*`.
   - ✂️ **Xóa hoàn toàn:** Tham số `beamWidth`, logic Viterbi Beam Search, struct planning.
   - ✂️ **Xóa hoàn toàn:** `QuickTranslationPronounMode`, `MlKitPronounNeutralizer`, `tokenPost(..., pronounMode)`.
   - 🔄 **Khôi phục:** Thuật toán Left-to-Right Greedy Longest Match thuần túy qua cây Trie.
   - ⚡ **Thêm:** Xử lý song song `async(Dispatchers.Default)` theo batch đoạn văn.
   - 🏷️ **Thêm:** Tích hợp `ChineseChapterHeadingParser`.
2. **`app/src/main/java/io/legado/app/data/repository/QuickDictionaryPackStore.kt`:**
   - Đảm bảo nhập xuất và lưu trữ chỉ sử dụng file `.txt` gốc (`VietPhrase.txt`, `Names.txt`), loại bỏ logic parse CSV.
3. **`app/src/main/java/io/legado/app/domain/model/ChineseChapterHeadingParser.kt`** (Tạo mới):
   - Logic bóc tách số chương Hán tự và chuyển sang số Ả Rập chuẩn.
4. **`app/src/main/java/io/legado/app/domain/model/ChineseTraditionalConverter.kt`** (Tạo mới):
   - Bảng mapping Phồn thể sang Giản thể $O(1)$.
5. **`app/src/test/java/io/legado/app/data/repository/PureQuickTranslationTest.kt`** (Tạo mới):
   - Unit test kiểm tra độ chính xác của thuật toán QT gốc: thứ tự ưu tiên `Names` > `VietPhrase` > `Phu` > `HanViet`.

---

## 4. TIÊU CHÍ NGHIỆM THU (PASS CRITERIA)

- [ ] **PASS-01:** Codebase không còn bất kỳ dòng code hoặc import nào liên quan đến `Jieba`, `beamWidth` hay `PronounMode`.
- [ ] **PASS-02:** Bản dịch xuất ra trung thực 100% với các file từ điển `.txt` gốc của QuickTranslator, không bị thay đổi đại từ xưng hô theo ngữ cảnh.
- [ ] **PASS-03:** Các file từ điển nhập vào và xuất ra đều là file `.txt` chuẩn (`VietPhrase.txt`, `Names.txt`).
- [ ] **PASS-04:** Tiêu đề chương phức tạp (`第一百二十四章`, `第壹佰貳拾章`) được tự động chuẩn hóa sang định dạng tiếng Việt đẹp mắt (`Chương 124: ...`).
- [ ] **PASS-05:** Tốc độ dịch cả chương 5.000 từ trên thiết bị di động đạt dưới **150ms** nhờ cơ chế Coroutines Chunking song song.
