# Phase 02: Nâng Cấp Dual Audio Engine Cho Tính Năng Phát Âm Tra Từ Điển

Status: ✅ Complete
Dependencies: Phase 01

## Objective
Khắc phục triệt để lỗi không có âm thanh khi bấm nút Loa phát âm trên LDPlayer và các thiết bị không có Native TTS Engine (hoặc `tts_default_synth == null`), bằng cơ chế Dual Engine: Native TTS + Online Audio Stream Fallback.

## Requirements

### Functional
1. Nâng cấp `DictAudioPronouncer.kt`:
   - Kiểm tra trạng thái khả dụng của `TextToSpeech`:
     - Nếu `TextToSpeech` khởi tạo thành công và ngôn ngữ được hỗ trợ (`isLanguageAvailable >= LANG_AVAILABLE`), ưu tiên phát âm bằng TextToSpeech cục bộ.
     - Nếu `TextToSpeech` khởi tạo thất bại (`status == TextToSpeech.ERROR` như trên LDPlayer) hoặc không hỗ trợ ngôn ngữ: tự động chuyển sang Online Audio Stream Fallback.
2. Xây dựng bộ phát Online Audio Pronunciation:
   - Sử dụng `android.media.MediaPlayer` để phát audio mẫu.
   - Endpoint phát âm tự động dựa trên ngôn ngữ phát hiện:
     - **Tiếng Trung (zh):** Baidu TTS (`https://fanyi.baidu.com/gettts?lan=zh&text={{word}}&spd=5&source=web`) hoặc Google Translate TTS (`https://translate.google.com/translate_tts?ie=UTF-8&tl=zh&client=tw-ob&q={{word}}`).
     - **Tiếng Việt (vi):** Google Translate TTS (`https://translate.google.com/translate_tts?ie=UTF-8&tl=vi&client=tw-ob&q={{word}}`).
     - **Tiếng Anh (en):** Google Translate TTS (`https://translate.google.com/translate_tts?ie=UTF-8&tl=en&client=tw-ob&q={{word}}`) hoặc Dict.cn.
3. Quản lý vòng đời `MediaPlayer` an toàn:
   - Tự động dừng âm thanh cũ khi phát âm từ mới.
   - Giải phóng tài nguyên khi đóng DictSheet hoặc kết thúc ứng dụng.

## Implementation Steps
1. Mở `app/src/main/java/io/legado/app/help/dict/DictAudioPronouncer.kt`:
   - Bổ sung `playOnlineAudio(word: String, locale: Locale)`.
   - Kết nối fallback trong callback `ensureTts` và `speakInternal`.
2. Kiểm tra `DictViewModel.onIntent(DictIntent.Pronounce)`.

## Files to Modify
- `app/src/main/java/io/legado/app/help/dict/DictAudioPronouncer.kt`

## Test Criteria
- [ ] Bấm nút Loa trên LDPlayer (máy không có native TTS): Phát ra âm thanh đọc từ rõ ràng, không bị câm nín.
- [ ] Phát âm đúng tiếng Trung (cho chữ Hán), tiếng Việt và tiếng Anh.
