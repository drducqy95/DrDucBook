# Phase 03: Cơ Chế Fallback Song Ngữ Đa Tầng Theo Cặp Ngôn Ngữ (Language-Pair Aware Fallback Cascade)

Status: 🟢 Completed (100%)
Target Files:
- `app/src/main/java/io/legado/app/model/ReadBook.kt`
- `app/src/main/java/io/legado/app/help/book/BilingualContentHelper.kt`

## 1. Vấn Đề Cần Giải Quyết
Khi người dùng bật chế độ song ngữ (`book.getBilingualMode() == true`):
1. **Sách đã cùng ngôn ngữ dịch ($L_{src} == L_{tgt}$):**
   - Ví dụ: Cuốn sách vốn là tiếng Việt và cấu hình dịch là tiếng Việt, hoặc sách tiếng Anh và người dùng đọc tiếng Anh.
   - *Yêu cầu:* Nhận biết sự tương đồng ngôn ngữ và hiển thị trực tiếp nội dung gốc (`originalContent`), không tạo các khối song ngữ lặp từ vô nghĩa.
2. **Sách khác ngôn ngữ ($L_{src} \neq L_{tgt}$) nhưng chưa có bản dịch cache:**
   - Người dùng vừa mở chương mới, hoặc nhà cung cấp dịch (AI/Google/NMT) chưa hoàn thành bản dịch hoặc mất kết nối mạng.
   - *Hiện trạng:* Trả về `originalContent`, khiến người đọc thấy 100% tiếng nước ngoài và tưởng chế độ song ngữ bị lỗi.
   - *Yêu cầu:* Kích hoạt bộ dịch fallback địa phương phù hợp với cặp ngôn ngữ hoặc đảm bảo an toàn tuyệt đối.

## 2. Quy Trình Fallback Đa Tầng Phổ Quát (Universal Cascade)

```mermaid
flowchart TD
    Start["Người dùng đọc chương (Bilingual Mode = ON)"] --> DetectPair["Xác định Cặp Ngôn Ngữ: L_src -> L_tgt"]
    DetectPair --> CheckSame{"L_src == L_tgt? (Cùng ngôn ngữ)"}
    
    CheckSame -- Đúng (Sách đã cùng ngôn ngữ dịch) --> DirectRaw["Hiển thị trực tiếp nguyên tác (Không tạo song ngữ giả)"]
    CheckSame -- Khác nhau --> CheckCache{"Đã có bản dịch cache từ Target Provider?"}
    
    CheckCache -- Đã có --> BuildBilingual["Dựng Layout Song Ngữ (Ruby Flow/Line/Card/2 Cột)"]
    CheckCache -- Chưa có --> CheckFallbackProvider{"Kiểm tra Fallback Engine phù hợp"}
    
    CheckFallbackProvider -- zh -> vi --> FallbackQT["Gọi Quick Translator Offline (~15ms từ SQLite)"]
    CheckFallbackProvider -- en/ja/ko -> vi --> FallbackOffline["Gọi Offline Translation (ML Kit / NMT nếu có)"]
    
    FallbackQT --> CheckResult{"Dịch Fallback thành công?"}
    FallbackOffline --> CheckResult
    
    CheckResult -- Có bản dịch --> BuildBilingual
    CheckResult -- Không có / Lỗi --> SafeRaw["Safe Ultimate Fallback: Hiển thị nguyên tác gốc (Zero Blank / Crash)"]
```

## 3. Triển Khai Kỹ Thuật Trong `ReadBook.kt`

1. **Nhận diện ngôn ngữ động:**
   ```kotlin
   val srcLang = book.getDetectedSourceLanguage() ?: detectSourceLanguage(originalContent)
   val tgtLang = book.getTargetLanguage() ?: TranslationConfig.llmTargetLanguage
   ```
   - Nhận diện ký tự:
     - Ký tự Han `\u4e00`..`\u9fa5` -> `zh`
     - Hiragana/Katakana `\u3040`..`\u30ff` -> `ja`
     - Hangul `\uac00`..`\ud7af` -> `ko`
     - Cyrillic `\u0400`..`\u04ff` -> `ru`
     - Dấu tiếng Việt đặc trưng -> `vi`
     - Còn lại mặc định ký tự Latin -> `en`
2. **Bộ dịch Fallback tức thời:**
   - Nếu $L_{src} == \text{"zh"}$ và $L_{tgt} == \text{"vi"}$: Sử dụng `resolveQuickTranslationFallback()` qua `quickTranslationGateway` kết hợp SQLite B-Tree dictionary, hoàn tất chỉ trong **~15ms** không cần internet.
   - Nếu $L_{src} \neq \text{"zh"}$ (ví dụ tiếng Anh `en -> vi`): Kiểm tra bộ dịch offline ML Kit / NMT; nếu chưa tải model offline, khởi chạy tiến trình dịch nền và hiển thị nguyên tác an toàn kèm thông báo nhẹ.
3. **Safe Ultimate Fallback:**
   - Tuyệt đối không sinh mã rỗng `<usehtml></usehtml>`.
   - Nếu gặp bất kỳ ngoại lệ nào, trả về `originalContent` để đảm bảo trải nghiệm đọc không bao giờ bị gián đoạn.
