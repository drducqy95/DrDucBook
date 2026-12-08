# Plan: Tối Ưu Hóa Asset TTS VieNeu Nano & Hệ Thống Từ Điển Phiên Âm Động JSON/TXT/MD (Milestone P132)

Created: 2026-10-26T11:25:00+07:00
Updated: 2026-10-26T11:55:00+07:00
Status: 🟡 Planned (Waiting for Approval)
Milestone: P132

---

## 1. Yêu cầu Điều chỉnh Từ Người Dùng (User Directives)

1. **Asset nạp sẵn với TTS:**
   - Chỉ nạp sẵn duy nhất **VieNeu TTS v3 Nano** trong asset APK.
   - **Valtec** và các model khác (Piper, ZeroTTS, VieNeu GGUF) đưa vào **danh sách hỗ trợ khi tải về (Downloadable Catalog)**, không nạp sẵn trong APK làm phình dung lượng.
   - Kiểm tra danh mục voice: Đảm bảo danh mục voice hiển thị sạch sẽ, chỉ gồm các giọng khả dụng của VieNeu Nano (9 preset + giọng clone). Loại bỏ triệt để các phần thừa, code mock và model thừa.
2. **Hệ thống chuyển đổi từ viết tắt & phiên âm tên riêng:**
   - Tận dụng hệ thống chuyển đổi từ viết tắt sẵn có của Legado (`TtsWordProcessor` & `TtsWordReplace`) để phiên âm tên riêng nước ngoài (Anh, Nhật, v.v.) và từ viết tắt sang tiếng Việt chuẩn ngữ âm có dấu.
   - Qua đó, mọi model TTS (VieNeu Nano, Valtec, Piper, System TTS) đều đọc trơn tru, tự nhiên, không bị giật cục hay sụp thời lượng (duration collapse).
   - **Hỗ trợ nhập Dictionary dưới dạng `JSON`, `TXT`, `MD` theo form chuẩn.**
   - **TUYỆT ĐỐI KHÔNG HARDCODE TRONG CODE KOTLIN!** Xóa bỏ các rule tĩnh hardcode, toàn bộ quy tắc đều nạp động từ file/database.
3. **Sửa dứt điểm các lỗi mất chữ tiếng Việt trong `VieNeuPhonemizer.kt`:**
   - Bỏ dấu `'-'` trong `anh`/`ach`.
   - Sửa điều kiện chặn `rest.length > 2` cho các âm tiết mở có âm đệm (`oa`, `oe`, `uê`, `uy`).
   - Sửa từ `"gì"` $\to$ `zˈi`.
   - Sửa `"thuở"` $\to$ `twˈəː4`.
   - Chặn rò rỉ nguyên âm vào `finalCons` và chuẩn hóa ký hiệu `%`, `/`.

---

## 2. Thiết Kế Kiến Trúc & Luồng Dữ Liệu (Architecture & Data Flow)

```mermaid
flowchart TD
    subgraph UI_AND_DATA["1. Hệ Thống Từ Điển Phiên Âm & Viết Tắt Động (Dynamic Dict)"]
        A["File từ điển ngoài: .json / .txt / .md"] -->|"Import qua TtsWordReplaceScreen"| B["TtsDictionaryParser"]
        B -->|"Parse linh hoạt"| C[("Room DB: tts_word_replaces")]
        D["assets/tts/default_tts_rules.json"] -->|"Seed mặc định lần đầu"| C
        C -->|"TtsWordReplaceRepository"| E["TtsWordProcessor.setRules()"]
    end

    subgraph TEXT_PREPROCESS["2. Tiền Xử Lý Văn Bản (Text Preprocessing)"]
        F["Văn bản tiểu thuyết gốc (Hokage, Tận Thế...)"] --> E
        E -->|"Match & Replace bằng TtsWordProcessor"| G["Văn bản đã phiên âm tiếng Việt:
        - Uchiha Jin -> U chi ha Zin
        - USA -> U Ét A
        - Zombie -> Zôm bi
        - Madison -> Ma đi xơn"]
        E -.->|"Bảo toàn Highlight"| H["SpeechTextMapping (không lệch highlight)"]
    end

    subgraph TTS_SYNTHESIS["3. Tổng Hợp Âm Thanh (TTS Synthesis Engine)"]
        G --> I["VieNeuPhonemizer.phonemize()"]
        I -->|"Sửa lỗi tiếng Việt:
        - Xóa '-' trong anh/ach
        - Sửa oa/oe/uê/uy mở
        - Sửa 'gì' -> zˈi
        - Sửa 'thuở' -> twˈəː"| J["IPA Phoneme Stream chuẩn VieNeu"]
        J --> K["VieNeuNanoOnnxEngine (Flow Matching 48M)"]
        K --> L["Audio 24kHz mượt mà, không nuốt chữ"]
    end

    subgraph ASSET_MANAGEMENT["4. Quản Lý Asset Tinh Gọn"]
        M["Bundled Assets: Duy nhất VieNeu v3 Nano (48M)"]
        N["Downloadable Catalog: Valtec, Piper, ZeroTTS (Tải on-demand)"]
    end
```

---

## 3. Quy Chuẩn Form Nhập Từ Điển (TXT & MD Form Specification)

### 3.1. Định dạng TXT (`.txt`)
Hỗ trợ định dạng cặp từ đơn giản, trực quan cho người dùng:
```text
# ========================================================
# TỪ ĐIỂN PHIÊN ÂM TIẾNG VIỆT CHO TTS
# ========================================================

[Tên riêng Anime & Manga]
Uchiha = U chi ha
Jin = Zin
Konoha = Cô nô ha
Hokage = Hô ca gê
Sasuke = Xa xư kê
Kakashi = Ca ca si
Itachi = Y ta chi
Jiraiya = Di rai da

[Tên riêng phương Tây]
Madison = Ma đi xơn
Zombie = Zôm bi
William = Uy li am
Eugene = Y u gin
Ennis = En nít

[Từ viết tắt quốc tế]
USA = U Ét A
FBI = Ép Bi Ai
CIA = Xi Ai Ay
NATO = Na tô
DNA = Đê En A
AI = Ây Ai
COVID = Cô vít
```

*Quy tắc phân tích cú pháp:*
- Dòng bắt đầu bằng `[` và kết thúc bằng `]`: Đặt tên nhóm (`group`).
- Dòng bắt đầu bằng `#` hoặc `//`: Bỏ qua (comment).
- Dòng chứa `=`, `=>`, `->`, `:`: Bóc tách thành `pattern` và `replacement`. Tự động tạo rule với `isRegex = true`, bao bọc ranh giới từ `\b...\b`.

### 3.2. Định dạng Markdown Table (`.md`)
Hỗ trợ bảng Markdown thông dụng:
```markdown
# Từ điển truyện Hokage

| Từ gốc | Phiên âm đọc | Nhóm |
| Uchiha | U chi ha | Anime |
| Jin | Zin | Anime |
| Konoha | Cô nô ha | Anime |
| USA | U Ét A | Viết tắt |
| Zombie | Zôm bi | Ngoại ngữ |
```

### 3.3. Định dạng JSON (`.json`)
Hỗ trợ cả 2 dạng:
1. Danh sách đối tượng chuẩn `TtsWordReplace[]`:
   `[{"pattern": "\\bUchiha\\b", "replacement": "U chi ha", "group": "Anime", "isRegex": true, "isEnabled": true}]`
2. Đối tượng Key-Value nhanh:
   `{"Uchiha": "U chi ha", "Jin": "Zin", "USA": "U Ét A"}`

---

## 4. Kế Hoạch Triển Khai 6 Phase (Execution Phases)

| Phase | Tên Phase | Nội dung Trọng tâm | Files Tác động |
|---|---|---|---|
| **01** | **Core Vietnamese Phonetics Hardening** | - Xóa bỏ dấu `'-'` trong `anh`/`ach` (`"e-"` $\to$ `"ɛ"`).<br>- Khắc phục lỗi `rest.length > 2` cho âm tiết mở có âm đệm (`oa`, `oe`, `uê`, `uy`).<br>- Sửa lỗi nhận diện từ `"gì"`/`"gi"` thành `zˈi`.<br>- Bổ sung vần `"uơ"` (`thuở` $\to$ `twˈəː4`).<br>- Chặn rò rỉ nguyên âm vào `finalCons`.<br>- Mở rộng tự động `%` $\to$ `phần trăm`, `/` $\to$ `phần`, dấu hai chấm sau số chương. | `VieNeuPhonemizer.kt` |
| **02** | **TTS Bundled Assets Pruning & Downloadable Catalog** | - Giữ lại duy nhất `VieNeu TTS v3 Nano` làm bundled asset.<br>- Gỡ bỏ `ensureBundledDebugModel()` (Valtec) trong `LocalTtsModelRegistry.kt`.<br>- Thêm `Valtec Vietnamese TTS` vào danh sách `downloadableModels` trong `TtsModelManagerViewModel.kt`.<br>- Dọn dẹp các thư mục mock/dummy và kiểm tra danh mục voice (đảm bảo chỉ hiện 9 giọng VieNeu Nano + giọng clone). | `LocalTtsModelRegistry.kt`<br>`TtsModelManagerViewModel.kt` |
| **03** | **Universal Pronunciation & Acronym Dict Engine** | - Xóa bỏ `builtInPronunciationRules` hardcode (`Jiraiya → Di rai da`) trong `TtsWordProcessor.kt`.<br>- Xây dựng parser đa định dạng `TtsDictionaryParser` hỗ trợ JSON (array/map), TXT (form `key = value` và `[Group]`), MD (bảng markdown).<br>- Cập nhật `TtsWordReplaceViewModel.kt` & `TtsWordReplaceScreen.kt` hỗ trợ import `.json`, `.txt`, `.md`.<br>- Bổ sung file mẫu `default_tts_rules.json` đầy đủ các từ viết tắt và tên riêng phổ biến. | `TtsDictionaryParser.kt`<br>`TtsWordProcessor.kt`<br>`TtsWordReplaceViewModel.kt`<br>`TtsWordReplaceScreen.kt`<br>`default_tts_rules.json` |
| **04** | **Comprehensive Unit Tests** | - `VieNeuPhonemizerTest`: Kiểm thử các từ tiếng Việt hiểm (`gì`, `khỏe`, `thủy`, `huế`, `chiến tranh`, `sách`).<br>- `TtsDictionaryParserTest`: Kiểm thử bóc tách JSON, TXT, MD và chuyển đổi thành `TtsWordReplace`.<br>- `TtsWordProcessorTest`: Kiểm thử thay thế từ và bảo toàn `SpeechTextMapping`. | `app/src/test/...` |
| **05** | **LDPlayer Verification on Real Novels** | - Cài đặt APK debug lên `emulator-5554`.<br>- Kiểm tra danh mục voice: Chỉ có VieNeu Nano, Valtec nằm ở danh mục tải về.<br>- Nhập thử từ điển file `.txt` hoặc `.md` chứa từ `Uchiha`, `Jin`, `USA`.<br>- Chạy đọc thực tế *Hokage (Uchiha Jin)* và *Tận Thế Tại Usa*, kiểm tra logcat phát âm liền mạch, chụp ảnh màn hình nghiệm thu (`tts_reading_p132.png`). | LDPlayer `emulator-5554` |
| **06** | **Release APK, Rclone Upload & Telegram Dispatch** | - Biên dịch file APK hoàn chỉnh `DrDucBook_v1.0_P132_Debug_arm64.apk`.<br>- Upload lên Google Drive qua Rclone lấy link tải trực tiếp 1-click.<br>- Dispatch Release Card và ảnh screenshot vào nhóm Telegram `databasedrduc`, topic `MyApps` (Topic ID 4).<br>- Cập nhật `project_progress.json` thành `DONE` (100%). | `tools/upload_p132_debug.py`<br>`project_progress.json` |

---

## 5. Tiêu Chuẩn Nghiệm Thu (Acceptance Criteria)

1. **Asset & Danh mục Voice:**
   - APK chỉ nạp sẵn `VieNeu TTS v3 Nano` (24kHz Flow-Matching 48M).
   - Valtec và các model khác nằm trong danh sách hỗ trợ khi tải về.
   - Danh mục voice sạch sẽ, đúng 9 giọng preset + các giọng đã clone, không có voice thừa hay model rác.
2. **Từ điển Phiên âm & Viết tắt Động:**
   - Hoàn toàn KHÔNG hardcode quy tắc phiên âm trong file Kotlin.
   - Hỗ trợ nhập file `.json`, `.txt`, `.md` mượt mà thông qua giao diện `TtsWordReplaceScreen`.
   - Các từ ngoại ngữ (`Uchiha`, `Jin`, `Madison`, `Zombie`) và từ viết tắt (`USA`, `FBI`, `CIA`) được phiên âm tiếng Việt chuẩn, đọc trơn tru trên mọi model TTS.
3. **Phát âm tiếng Việt VieNeu:**
   - Không còn bất kỳ dấu `'-'` nào trong `anh`/`ach`.
   - `khỏe`, `hoa`, `huế`, `thuê`, `thủy`, `duy trì`, `gì`, `thuở` phát âm chính xác, không rơi rụng nguyên âm.
4. **Kiểm nghiệm & Đóng gói:**
   - 100% unit tests pass.
   - Chạy thực tế trên LDPlayer mượt mà, logcat thời lượng chuẩn.
   - Upload Google Drive và gửi thông báo Telegram MyApps thành công.
