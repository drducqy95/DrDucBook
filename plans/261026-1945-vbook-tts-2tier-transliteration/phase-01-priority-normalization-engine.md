# Phase 01: Tầng 1 - Priority Transliteration & Normalization Engine

Status: ⬜ Pending  
Dependencies: None (Độc lập, khởi đầu Milestone P133)

---

## 1. Objective

Triển khai hoàn chỉnh **Tầng 1 (Tầng Ưu Tiên Phiên Âm & Chuẩn Hóa Siêu Tốc)** trong `TtsWordProcessor.kt`:
- Đạt tốc độ xử lý tức thì như Vbook (**~0.05ms / câu**) thông qua cấu trúc 2 Sub-stages liên hoàn (Pre-compiled Contextual Matcher + $O(1)$ Hash Map Lexicon).
- Xử lý mượt mà và chính xác 100% các từ khó có ngữ cảnh: `80 km/h` $\to$ `80 ki lô mét trên giờ`, `50kg` $\to$ `50 ki lô gam`, `TP.HCM`, ngắt nhịp em-dash đôi `——` $\to$ `, `, lọc sạch rác URL.
- Nạp kho 17.719 từ Vbook (`non-vietnamese-words.csv`) kết hợp `default_tts_rules.json` và bổ sung nhóm từ vựng tiểu thuyết/game (`FLAG` $\to$ `ph lác`, `Wenjin` $\to$ `oen din`, `Goblin` $\to$ `góp lin`, `BOSS` $\to$ `bót`, `Lynn` $\to$ `lin`).
- Tích hợp **Vietnamese Collision Filter**: Bảo vệ các từ thuần Việt (`chen`, `song`, `long`, `son`, `sam`, `muon`, `tien`...) không bị Vbook làm biến dạng sai nghĩa (chấm dứt lỗi "chen vào" thành "trần vào").
- Hỗ trợ **Multi-Format Dynamic Dict Importer (JSON, CSV, TXT, Markdown Table)** đạt chuẩn Zero Hardcode.
- Duy trì tính toàn vẹn của `SpeechTextMapping` để highlight từ/câu trên giao diện đọc sách không bao giờ bị lệch.

---

## 2. Requirements

### Functional
- [ ] Giải nén và đặt `non-vietnamese-words.csv` (17.719 từ) vào `app/src/main/assets/tts/non-vietnamese-words.csv`.
- [ ] Bổ sung nhóm quy tắc mới `"Thuật ngữ tiểu thuyết & Game"` và quy tắc ngắt nhịp em-dash `[—–]{2,}|-{3,}` $\to$ `, ` vào `default_tts_rules.json`.
- [ ] Nâng cấp `TtsWordProcessor.kt`:
  - Khởi tạo bất đồng bộ `transliterationDict: ConcurrentHashMap<String, String>` trên Dispatchers.IO khi ứng dụng khởi động.
  - Xây dựng mảng tĩnh pre-compiled Pattern cho Sub-stage 1A (~15 regex: đơn vị đo ghép, viết tắt VN, URL, em-dash).
  - Triển khai Sub-stage 1B quét token `\b\w+\b` tra cứu $O(1)$ và thay thế chuỗi, tự động loại bỏ dấu gạch nối (`công-tê-nơ` $\to$ `công tê nơ`).
  - Tích hợp `VietnameseCollisionFilter`: Danh sách từ thuần Việt được bảo vệ tuyệt đối.
- [ ] Xây dựng hàm `importDictionary(content: String, format: DictFormat)` hỗ trợ 4 định dạng: JSON, CSV, TXT, Markdown Table.

### Non-Functional (Performance & Robustness)
- [ ] Tốc độ thực thi: Toàn bộ Tầng 1 phải xử lý xong một đoạn văn trong thời gian $< 0.1$ms.
- [ ] Bộ nhớ: Tra cứu RAM $O(1)$ tiêu thụ không quá 5MB RAM cho 18.000+ từ vựng.
- [ ] Độ tin cậy: Thread-safe 100%, bảo toàn vị trí highlight `SpeechTextMapping`.

---

## 3. Implementation Steps

1. **Step 1: Quản lý Assets Dữ Liệu**
   - Trích xuất `non-vietnamese-words.csv` từ `tools/Vbook/vbook-settings-ai-tts/ai-tts/data.zip` sang `app/src/main/assets/tts/non-vietnamese-words.csv`.
   - Cập nhật `app/src/main/assets/tts/default_tts_rules.json` bổ sung các quy tắc tiểu thuyết: `FLAG`, `Wenjin`, `Goblin`, `Valenia`, `Hal`, `BOSS`, `BUFF`, `BUG`, `DROP`, `SOLO` và quy tắc em-dash `[—–]{2,}|-{3,}` $\to$ `, `.

2. **Step 2: Kiến Trúc Sub-stages Trong `TtsWordProcessor.kt`**
   - Định nghĩa `ContextualRule(val pattern: Pattern, val replacement: String)`.
   - Biên dịch tĩnh 15 rules ngữ cảnh tại Companion Object.
   - Xây dựng `vietnameseProtectedWords: Set<String>` lọc các từ thuần Việt.
   - Nạp `non-vietnamese-words.csv` vào `transliterationDict` với thứ tự ưu tiên: Custom Rules > Novel Rules > Default JSON Rules > Vbook CSV.

3. **Step 3: Bộ Nạp Từ Điển Đa Định Dạng (Zero Hardcode)**
   - Triển khai enum `DictFormat { JSON, CSV, TXT, MARKDOWN }`.
   - Parser Markdown Table nhận diện cột `| Từ gốc | Phiên âm |`.
   - Parser TXT nhận diện `key=val` hoặc `key => val`.
   - Parser CSV nhận diện `original,transliteration`.
   - Parser JSON nạp `List<TtsWordReplace>`.

4. **Step 4: Hoàn Thiện `SpeechTextMapping`**
   - Đồng bộ hóa các đoạn chuỗi thay thế trong Tầng 1 với con trỏ ký tự hiển thị trên màn hình Reader.

---

## 4. Files to Create/Modify

- `app/src/main/assets/tts/non-vietnamese-words.csv` - Kho từ điển 17.719 từ Vbook (Create)
- `app/src/main/assets/tts/default_tts_rules.json` - Bổ sung thuật ngữ novel & em-dash (Modify)
- `app/src/main/java/io/legado/app/help/text/TtsWordProcessor.kt` - Kiến trúc 2 Sub-stages, collision filter, multi-format importer (Modify)
- `app/src/test/java/io/legado/app/help/text/TtsWordProcessorTest.kt` - Unit tests hiệu năng và độ chính xác (Create/Modify)

---

## 5. Test Criteria

- [ ] Benchmark: Thời gian xử lý Tầng 1 đạt $< 0.1$ms / đoạn văn.
- [ ] Độ chính xác ngữ cảnh: `80 km/h` $\to$ `80 ki lô mét trên giờ`, `TP.HCM` $\to$ `Thành phố Hồ Chí Minh`.
- [ ] Độ chính xác novel: `FLAG` $\to$ `ph lác`, `Lynn` $\to$ `lin`, `Wenjin` $\to$ `oen din`, `Goblin` $\to$ `góp lin`.
- [ ] Bảo vệ thuần Việt: *"chen vào"* không bị đổi thành *"trần vào"*, *"song song"* không bị đổi thành *"xông xông"*.
- [ ] Multi-format import: Test import thành công cả 4 định dạng JSON, CSV, TXT, Markdown Table.

---
Next Phase: `phase-02-core-tts-phonetics-engine.md`
