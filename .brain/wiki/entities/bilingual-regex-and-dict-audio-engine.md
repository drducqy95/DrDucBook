# Entity: Bilingual Regex & Dual Audio Engine (LDPlayer Android 14)

- **Domain:** Reader UI / Content Rendering / Audio Pronunciation / Dictionary
- **Component:** `io.legado.app.help.book.BilingualContentHelper`, `io.legado.app.help.dict.DictAudioPronouncer`, `io.legado.app.ui.dict.DictViewModel`
- **Responsibilities:**
  - `BilingualContentHelper`: Ghép nối văn bản gốc và bản dịch thành HTML song ngữ liên dòng tương thích thẻ `<usehtml>` mà không vi phạm quy tắc cú pháp regex của Android ICU.
  - `DictAudioPronouncer`: Điều phối phát âm từ vựng tra cứu với cơ chế tự phát hiện ngôn ngữ và fallback thông minh giữa native TextToSpeech và online stream MediaPlayer.
  - `DictViewModel`: Cung cấp dữ liệu từ điển đa nguồn, ưu tiên kết quả dịch offline tức thì và nạp lazy các nguồn từ điển trực tuyến kèm spinner.
