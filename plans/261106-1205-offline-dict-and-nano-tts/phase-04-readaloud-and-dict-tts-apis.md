# Phase 04: Tích Hợp API TTS (Baidu, Google) Cho Sách Nói & Tra Từ

Status: ⬜ Pending
Dependencies: None

## 1. Objective

Tích hợp 2 API phát âm chất lượng cao: **Baidu TTS API** (chuyên sâu tiếng Trung phổ thông) và **Google Translate TTS API** (đa ngôn ngữ Trung, Anh, Việt) vào 2 khu vực quan trọng của ứng dụng:
1. **Sách Nói (`ReadAloudService` / `HttpTTS`):** Đăng ký làm các engine đọc truyện trực tuyến mặc định trong app để người dùng có thể nghe đọc chương truyện tiếng Trung hoặc tiếng Anh mượt mà, tự nhiên mà không cần cài đặt model offline.
2. **Phát Âm Từ Điển ([`DictAudioPronouncer.kt`](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/app/src/main/java/io/legado/app/help/dict/DictAudioPronouncer.kt)):** Hoàn thiện chuỗi Fallback thông minh, phát âm ngay lập tức trên mọi thiết bị và máy ảo không có Google TTS Service.

## 2. Requirements

### Functional
- [ ] **Bổ sung Default HttpTTS Engines trong [`DefaultData.kt`](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/app/src/main/java/io/legado/app/constant/DefaultData.kt):**
  - **Baidu TTS (Đọc Sách Tiếng Trung):**
    - `name`: "Baidu TTS Tiếng Trung"
    - `url`: `https://tts.baidu.com/text2audio?tex={{encodeURIComponent(speakText)}}&cuid=baike&lan=ZH&ctp=1&pdt=301&vol=9&spd={{Math.min(9, Math.max(1, Math.round(speakSpeed / 10) + 3))}}`
    - Header: `User-Agent: Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36`
  - **Google Translate TTS (Đa Ngôn Ngữ):**
    - `name`: "Google Translate TTS (Trung / Anh / Việt)"
    - `url`: `https://translate.google.com/translate_tts?ie=UTF-8&tl={{(speakLang != null && speakLang.length > 0) ? speakLang : (speakText.match(/[\u4e00-\u9fa5]/) ? 'zh-CN' : (speakText.match(/^[a-zA-Z\s,.'"-]+$/) ? 'en' : 'vi'))}}&client=tw-ob&q={{encodeURIComponent(speakText)}}`
- [ ] **Nâng cấp [`DictAudioPronouncer.kt`](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/app/src/main/java/io/legado/app/help/dict/DictAudioPronouncer.kt):**
  - Multi-tier Fallback Engine:
    - Tier 1: Local Nano Model (nếu có model ngôn ngữ cài đặt)
    - Tier 2: Android System TTS (nếu có voice khả dụng)
    - Tier 3: Baidu TTS API (ưu tiên số 1 khi từ là tiếng Trung `zh`)
    - Tier 4: Google Translate TTS API (cho tiếng Anh `en`, tiếng Việt `vi`, hoặc fallback)
  - Thêm cơ chế Disk/Memory Cache cho các file audio phát âm từ ngắn (tránh request mạng lặp lại).
  - Tự động chuyển đổi giữa các nguồn nếu một nguồn gặp sự cố mạng (HTTP 429/500 fallback).

## 3. Implementation Steps

1. [ ] Cập nhật `DefaultData.kt` và `httpTTS.json` thêm 2 engine Baidu TTS & Google Translate TTS.
2. [ ] Cập nhật `DictAudioPronouncer.kt` với thuật toán chuyển mạch thông minh:
   - Nhận diện ký tự `zh` -> gọi `playBaiduTts()` trước, nếu lỗi fallback `playGoogleTts()`.
   - Nhận diện ký tự `en` -> gọi `playGoogleTts("en")`.
   - Ký tự `vi` -> gọi `playGoogleTts("vi")`.
3. [ ] Tích hợp xử lý streaming qua `MediaPlayer` với `AudioAttributes.USAGE_MEDIA`.

## 4. Files to Modify/Create
- [`app/src/main/java/io/legado/app/constant/DefaultData.kt`](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/app/src/main/java/io/legado/app/constant/DefaultData.kt)
- [`app/src/main/assets/defaultData/httpTTS.json`](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/app/src/main/assets/defaultData/httpTTS.json)
- [`app/src/main/java/io/legado/app/help/dict/DictAudioPronouncer.kt`](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/app/src/main/java/io/legado/app/help/dict/DictAudioPronouncer.kt)

---
Next Phase: [Phase 05: Verification & Live LDPlayer Testing](phase-05-verification-and-ldplayer-testing.md)
