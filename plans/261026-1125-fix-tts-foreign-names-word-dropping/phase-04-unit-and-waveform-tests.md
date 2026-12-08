# Phase 04: Comprehensive Unit & Waveform Tests

Status: 🟡 Planned
Owner: VieNeu TTS Audio Specialist & QA
Dependencies: Phase 01, Phase 02, Phase 03

## 1. Mục tiêu
Xây dựng bộ kiểm thử tự động toàn diện kiểm tra:
1. Độ chính xác phiên âm tiếng Việt của `VieNeuPhonemizer.kt` sau khi sửa lỗi.
2. Khả năng phân tích cú pháp của `TtsDictionaryParser` với cả 3 định dạng: JSON (array & map), TXT (`key = value`), MD (bảng markdown).
3. Khả năng thay thế từ và bảo toàn highlight của `TtsWordProcessor` trên các câu truyện thực tế chứa tên riêng và viết tắt.

## 2. Test Cases Chi tiết

### 2.1. Test phát âm tiếng Việt (`VieNeuPhonemizerTest.kt`)
- `gì` -> chứa `zˈi2`, KHÔNG chứa `ɣ` (ghì).
- `khỏe` -> chứa `xwˈɛ4`, KHÔNG có ký tự `e` rác sau thanh điệu.
- `thủy` -> chứa `twˈi4`, KHÔNG bị đọc thành `tˈu4j` (thủi).
- `hoa`, `hòa`, `hóa` -> chứa `hwˈaː`, KHÔNG chứa phụ âm cuối giả `a` sau thanh điệu.
- `huế`, `thuê` -> chứa `hwˈeɜ`, `twˈe`, KHÔNG bị rụng nguyên âm thành `hú`, `thu`.
- `thuở` -> chứa `twˈəː4`, KHÔNG bị đọc thành `thủ`.
- `chiến tranh`, `cuốn sách`, `chiếc bánh`, `thành`, `mạnh` -> KHÔNG CHỨA bất kỳ ký tự `'-'` nào!

### 2.2. Test bộ nạp từ điển `TtsDictionaryParserTest.kt`
- Test `parseJson`:
  + Danh sách `TtsWordReplace[]` đầy đủ -> Tạo đúng `id=0`, `pattern`, `replacement`.
  + Key-Value map `{"Uchiha": "U chi ha", "USA": "U Ét A"}` -> Tạo đúng rule `\bUchiha\b`.
- Test `parseTxt`:
  + File TXT có tiêu đề `[Anime]`, comments `#`, và `Uchiha = U chi ha`, `Jin => Zin`, `USA -> U Ét A`.
  + Verify đúng số lượng rule, đúng group, đúng regex boundary.
- Test `parseMarkdownTable`:
  + Bảng Markdown `| Uchiha | U chi ha | Anime |`.
  + Verify bỏ qua header, separator `---`, trích xuất đúng cột.

### 2.3. Test thay thế từ & Highlight (`TtsWordProcessorTest.kt`)
- Câu văn: `"Đội Cảnh Vệ Uchiha đội và USA."`
  + Kết quả thay thế: `"Đội Cảnh Vệ U chi ha đội và U Ét A."`
  + `SpeechTextMapping`: Tra ngược vị trí từng ký tự trong `"U chi ha"` về đúng vị trí gốc của `"Uchiha"`.

## 3. Tiêu chí Hoàn thành
- Lệnh chạy: `.\gradlew.bat :app:testAppDebugUnitTest --tests "io.legado.app.model.tts.*" --tests "io.legado.app.help.text.*"`
- 100% test cases PASSED.
