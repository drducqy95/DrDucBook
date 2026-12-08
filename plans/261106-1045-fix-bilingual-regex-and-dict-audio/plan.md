# Plan: Khắc Phục Lỗi Nạp Sách Song Ngữ, Tra Từ Điển Trống & Âm Thanh Phát Âm Trên LDPlayer

Created: 2026-11-06T10:45:00+07:00
Status: ✅ Complete
Milestone: P182

## 1. Tổng Quan & Phân Tích Nguyên Nhân Từ Logcat LDPlayer

Dựa trên việc trích xuất và phân tích trực tiếp logcat runtime của tiến trình `com.drducbook.app.debug` (PID 3508) trên máy ảo **LDPlayer (Android 14, SM-S9280)**, hệ thống phát hiện 3 vấn đề gốc rễ:

1. **Lỗi Không Nạp Được Truyện Khi Đọc Chế Độ Song Ngữ (CRITICAL CRASH):**
   - **Logcat:** `java.util.regex.PatternSyntaxException: Look-behind pattern matches must have a bounded maximum length near index 27` tại `io.legado.app.help.book.BilingualContentHelper.<clinit>(BilingualContentHelper.kt:9)`.
   - **Nguyên nhân:** Regex `(?<=[。！？!?；;\\n]|\\.(?=\\s+))\\s*` chứa look-ahead lồng trong look-behind. Bộ máy ICU/Regex của Android ART cấm look-behind có độ dài không xác định, làm `BilingualContentHelper` văng `ExceptionInInitializerError` ngay khi khởi tạo class và mọi lần gọi tiếp theo đều gặp `NoClassDefFoundError`.
2. **Lỗi Phát Âm Từ Điển Không Hoạt Động:**
   - **Logcat/Hệ thống:** Lệnh `adb shell settings get secure tts_default_synth` trả về `null`. LDPlayer và nhiều thiết bị không có sẵn Google Text-to-Speech service.
   - **Nguyên nhân:** `DictAudioPronouncer` phụ thuộc 100% vào Android `TextToSpeech` service. Khi khởi tạo trả về `status = -1`, pronouncer im lặng và không có bất kỳ âm thanh nào.
3. **Lỗi Tra Từ Điển Không Có Nội Dung (Màn Hình Trắng):**
   - **Nguyên nhân:** Khi tra các cụm từ (từ ghép tiếng Việt hoặc cụm chữ Hán), `VDict` trả về 404 và `hanDetail` trả về `null`. `DictViewModel` khởi tạo trang online với `htmlContent = ""`, `quickLookup = null`, `isLoading = false`, `emptyReason = null`, khiến Compose `DictSheet` render một khoảng trắng rỗng không có nội dung và không có chỉ báo tải. Hơn nữa, `firstOnlineRule` bị null khi query tiếng Trung nhiều ký tự.

---

## 2. Tech Stack & Phạm Vi

- **Android Jetpack Compose & MVI/UDF:** `DictSheet.kt`, `DictViewModel.kt`, `DictContract.kt`
- **Text Processing & Regex:** `BilingualContentHelper.kt`, `TextChapter.kt`
- **Audio Engine:** `DictAudioPronouncer.kt`, `MediaPlayer` fallback stream
- **Dictionary Rules & Integration:** `dictRules.json`, `DictRule.kt`, `QuickTranslationGateway.kt`

---

## 3. Các Phases Thực Hiện

| Phase | Tên Phase | Trọng Tâm | Trạng Thái |
|-------|-----------|-----------|------------|
| 01 | [Fix Bilingual Regex Crash](phase-01-fix-bilingual-regex-crash.md) | Sửa Regex tách câu chuẩn Android ICU, loại bỏ look-behind không giới hạn | ✅ Complete |
| 02 | [Dual Audio Pronouncer](phase-02-dual-audio-pronouncer.md) | Thêm cơ chế Fallback Online Audio stream qua MediaPlayer khi thiếu TTS engine | ✅ Complete |
| 03 | [Dict Sheet Content & Fallback](phase-03-dict-sheet-content-and-fallback.md) | Khắc phục rỗng nội dung DictSheet, ưu tiên Quick Translator & gợi ý tra từ | ✅ Complete |
| 04 | [Verification & Live Test LDPlayer](phase-04-verification-ldplayer.md) | Unit tests, compile, build APK, cài lên LDPlayer và kiểm thử runtime | ✅ Complete |

---

## 4. Quick Commands

- Bắt đầu thực thi: `/code`
- Kiểm tra tiến độ: `/next`
- Lưu bộ nhớ: `/save-brain`
