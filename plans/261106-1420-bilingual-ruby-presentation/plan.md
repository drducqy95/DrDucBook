# Plan: Nâng Cấp Giao Diện Đọc Song Ngữ Đa Ngữ (Universal Bilingual Engine) Chuẩn Ruby Đoạn/Dòng/2 Cột & Cơ Chế Fallback An Toàn

Created: 2026-11-06T14:28:00+07:00
Updated: 2026-11-06T14:32:00+07:00
Status: 🟢 Completed (100%)
Milestone: P184

## 1. Phân Tích Mẫu HTML & Kiến Trúc Song Ngữ Đa Ngôn Ngữ (Universal Architecture)

### A. Định Hướng Kiến Trúc Mới: Không Khóa Cứng Hán - Việt
Theo chỉ đạo thiết kế, chế độ đọc song ngữ của ứng dụng được nâng cấp thành **Universal Bilingual Reading Engine**:
- **Khái niệm Cặp Ngôn Ngữ ($L_{src} \to L_{tgt}$):**
  - $L_{src}$ (Ngôn ngữ gốc): Tự động phát hiện từ nội dung sách (`book.getDetectedSourceLanguage()`), hỗ trợ tiếng Trung (`zh`), tiếng Anh (`en`), tiếng Nhật (`ja`), tiếng Hàn (`ko`), tiếng Pháp (`fr`), tiếng Nga (`ru`), tiếng Đức (`de`), v.v.
  - $L_{tgt}$ (Ngôn ngữ dịch): Lấy từ cấu hình dịch hiện hành của sách hoặc hệ thống (`TranslationConfig.llmTargetLanguage`, mặc định `vi`).
- **Nguyên tắc "Không Song Ngữ Giả":**
  - Chỉ khi $L_{src} \neq L_{tgt}$ và nội dung thực sự có sự khác biệt giữa nguyên tác và bản dịch thì mới dựng layout song ngữ.
  - Nếu nội dung sách vốn dĩ đã cùng ngôn ngữ với bản dịch (ví dụ sách vốn là tiếng Việt và người đọc chọn dịch tiếng Việt, hoặc sách tiếng Anh đọc không dịch), app lập tức hiển thị nguyên tác trực tiếp (`originalContent`), không tạo cặp song ngữ giả gây lặp chữ.

### B. Kế Thừa Tinh Hoa Từ Mẫu HTML `ch_ng_1_ph_ng_v_n_1_tr_nh_b_y_song_ng_ruby_text_d_n_u.html`:
File mẫu biểu diễn cách trình bày song ngữ hiện đại, được tổng quát hóa cho mọi ngôn ngữ:
- **Cấu trúc phân đoạn:** Bóc tách sâu tới cấp độ **cụm câu (`segments: [ { src: "...", tgt: "..." } ]`)** dựa trên hệ thống dấu ngắt nhịp toàn cầu.
- **5 Chế độ trình bày (Presentation Modes):**
  1. `RUBY_FLOW` (**Ruby Cụm / Dàn Đều**): Ngôn ngữ gốc đặt phía trên ngôn ngữ dịch, ngắt dòng linh hoạt theo cụm dấu câu.
  2. `RUBY_LINE` (**Ruby Từng Dòng**): Tách từng cặp cụm câu gốc - dịch ra thành các dòng biệt lập, cách dòng thoáng đãng.
  3. `PARALLEL_COLUMN` (**Đối Chiếu 2 Khối Song Song**): Phân định trực quan bằng nhãn động `【Nguyên tác ($L_{src}$)】` và `【Bản dịch ($L_{tgt}$)】`.
  4. `BLOCK_CARD` (**Đối Chiếu Khối Đoạn / Card**): Toàn bộ đoạn văn gốc đóng khung thẻ ở trên, theo sau là toàn bộ đoạn văn dịch ở dưới.
  5. `TARGET_ONLY` (**Thuần Bản Dịch**): Hiển thị duy nhất bản dịch ngôn ngữ đích với tốc độ chuyển đổi tức thời.
- **Quy chuẩn đối thoại (Dialogue):** Lời thoại có viền nhấn bên trái hoặc thẻ phân định riêng để độc giả dễ theo dõi diễn biến truyện.

### C. Cơ Chế Fallback Đa Tầng Theo Cặp Ngôn Ngữ:
- **Hiện trạng cần khắc phục:** Khi bật song ngữ mà chưa có bản dịch cache (hoặc đang tải, mất mạng), app trả về `originalContent`, khiến người dùng thấy toàn tiếng nước ngoài và tưởng lầm tính năng bị hỏng.
- **Giải pháp Fallback thông minh:**
  1. Kiểm tra cặp ngôn ngữ: Nếu $L_{src} == L_{tgt}$ (sách đã cùng ngôn ngữ dịch) -> Hiển thị trực tiếp `originalContent`.
  2. Nếu $L_{src} \neq L_{tgt}$ nhưng chưa có bản dịch từ Target Provider:
     - Với cặp `zh -> vi`: Tự động gọi **Default Local Fallback: Quick Translator** từ SQLite địa phương trong **~15ms** để có ngay bản dịch dựng song ngữ tức thì!
     - Với cặp `en -> vi` hoặc các cặp ngôn ngữ khác: Kiểm tra bộ dịch offline khả dụng (ML Kit offline/NMT offline nếu có model), hoặc khởi động tác vụ dịch nền (Google/AI/NMT).
  3. Safe Ultimate Fallback: Nếu không có bản dịch tức thời hoặc gặp ngoại lệ, fallback an toàn tuyệt đối về hiển thị `originalContent` (nguyên tác gốc), cam kết **Zero Blank Screen, Zero Crash, Zero Freeze**.

---

## 2. Danh Sách Các Phases Triển Khai (Milestone P184)

| Phase | Tên Phase & File Chi Tiết | Trọng Tâm Kỹ Thuật | Trạng Thái | Tiến Độ |
|---|---|---|---|---|
| **01** | [phase-01-segmentation-engine.md](phase-01-segmentation-engine.md) | Xây dựng Universal Tokenizer (`splitClauses`, `splitSentences`) hỗ trợ đa ngôn ngữ (CJK, Latin, Cyrillic, Greek), xử lý viết tắt tiếng Anh, số thực, dấu ngoặc kép quốc tế | 🟢 Done | 100% |
| **02** | [phase-02-ruby-html-formatter.md](phase-02-ruby-html-formatter.md) | Triển khai 5 phong cách trình bày song ngữ (`RUBY_FLOW`, `RUBY_LINE`, `PARALLEL_COLUMN`, `BLOCK_CARD`, `TARGET_ONLY`) chuẩn `<usehtml>` cho `TextChapterLayout` | 🟢 Done | 100% |
| **03** | [phase-03-fallback-mechanism.md](phase-03-fallback-mechanism.md) | Cơ chế Fallback đa tầng theo cặp ngôn ngữ ($L_{src} \to L_{tgt}$): kiểm tra ngôn ngữ động, Quick Translator 15ms cho zh->vi, safe fallback nguyên tác cho mọi ngôn ngữ | 🟢 Done | 100% |
| **04** | [phase-04-ui-controls-settings.md](phase-04-ui-controls-settings.md) | Nâng cấp `TranslationProgressSheet.kt` và Menu Reader cho phép chọn kiểu song ngữ, hiển thị cặp ngôn ngữ hiện tại, lưu `bilingualStyle` vào `BookConfig` | 🟢 Done | 100% |
| **05** | [phase-05-testing-verification.md](phase-05-testing-verification.md) | Ma trận unit test đa ngữ (zh->vi, en->vi, vi->vi passthrough), biên dịch APK debug, cài đặt và kiểm thử trực quan trên LDPlayer (Android 14) | 🟢 Done | 100% |

---

## 3. Bản Đồ Tác Động File (Impacted Files)

1. `app/src/main/java/io/legado/app/help/book/BilingualContentHelper.kt` (Universal segmentation, multi-language clause alignment, 5 styles formatter)
2. `app/src/main/java/io/legado/app/data/entities/Book.kt` (Bổ sung `bilingualStyle: String` vào `BookConfig`)
3. `app/src/main/java/io/legado/app/model/ReadBook.kt` (Dynamic language pair check, multi-tier fallback cascade)
4. `app/src/main/java/io/legado/app/ui/book/read/ReadBookContract.kt` (Bổ sung state và intent chọn bilingualStyle)
5. `app/src/main/java/io/legado/app/ui/book/read/ReadBookViewModel.kt` (Bổ sung intent handler cập nhật bilingualStyle)
6. `app/src/main/java/io/legado/app/ui/book/read/sheet/TranslationProgressSheet.kt` (Giao diện chọn 5 kiểu song ngữ)
7. `app/src/test/java/io/legado/app/help/book/BilingualRubyLayoutTest.kt` (Bộ test đa ngữ kiểm thử toàn diện)
