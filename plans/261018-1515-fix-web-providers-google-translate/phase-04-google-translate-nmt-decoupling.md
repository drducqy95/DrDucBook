# Phase 04: Tách Google Translate Khỏi AI Provider & Chuẩn Hóa Thành NMT Translation Engine

Status: ⬜ Pending
Dependencies: Phase 01

## Objective
Khắc phục lỗi kiến trúc phân loại nhầm Google Translate thành một AI LLM Provider, gỡ bỏ Google Translate khỏi danh mục AI Router, và thiết lập Google Translate (Web Pool 20 Keys) thành một Translation Engine chính thức, có giao diện quản lý pool và kiểm tra kết nối ngay trong "Cài đặt Dịch" (`TranslationConfigScreen`) cũng như trong Trình đọc truyện (Reader).

## Root Cause Analysis
1. **Phân loại sai kiến trúc**:
   - Google Translate là một **Bộ dịch máy NMT (Neural Machine Translation / Text-to-Text)**, không phải AI LLM tạo sinh (không có system instruction, không có chat history, không có reasoning CoT).
   - Trong P89, `google_translate_web` bị đưa nhầm vào làm một provider trong `AiProviderCatalog.kt` và hiển thị trên tab Web AI của `AiRouterScreen`.
   - Kết quả: Khi người dùng vào AI Router thì thấy thẻ Google Translate nhưng router không có `AiHandler` để xử lý hội thoại/chat; còn khi vào "Cài đặt Dịch" hoặc đọc truyện thì không tìm thấy nơi quản lý pool 20 keys của Google Translate.
2. **Thiếu liên kết giữa Cài đặt Dịch và Pool Quản lý**:
   - Trong `TranslationConfigScreen.kt`, khi người dùng chọn bộ dịch là "Google Translate" (`TranslationConstants.PROVIDER_GOOGLE = "google"`), không có thẻ giao diện nào để người dùng mở xem tình trạng 20 key (🟢 Active / 🟡 Cooldown) hoặc thêm key riêng. Toàn bộ tính năng pool bị giấu trong AI Router.

## Implementation Steps
1. **Dọn Dẹp AI Router (LLM)**:
   - Gỡ bỏ `google_translate_web` khỏi `AiProviderCatalog.kt` và khỏi danh sách provider trên `AiRouterScreen.kt`.
   - Giữ AI Router hoàn toàn thuần khiết cho các mô hình ngôn ngữ lớn (OpenAI, Claude, Gemini, DeepSeek, Qwen, Kimi, MiMo, Muse.AI, Local AI GGUF).
2. **Định Danh Translation Engine Cấp Hệ Thống**:
   - Chuẩn hóa `GoogleTranslateWebClient` là engine thực thi chính cho `TranslationConstants.PROVIDER_GOOGLE` (`"google"`).
   - Thống nhất định danh pool trong `AiAccountPoolManager` thành `AiAccountPoolManager.PROVIDER_GOOGLE_TRANSLATE_WEB = "google"` (hoặc map cả `"google"` và `"google_translate_web"` về cùng một pool 20 keys).
3. **Nâng Cấp Giao Diện "Cài Đặt Dịch" (TranslationConfigScreen)**:
   - Khi người dùng chọn Bộ dịch là **"Google Translate"**:
     - Hiển thị khối cấu hình chuyên biệt: **"Google Translate (Web Pool 20 Keys & Singleflight)"**.
     - Thẻ thông tin trạng thái: `"Đang dùng pool 20 Keys (Translate-PA + Multi-Node CDN + gtx fallback) với độ trễ < 300ms, tự động dịch xưng hô trung tính chuẩn QT."`
     - Nút **"🔑 Quản lý Pool Key (20 Keys & Token)"**: Mở trực tiếp `AccountMatrixSheet` ngay trong Cài đặt Dịch để người dùng theo dõi số key hoạt động, thêm key cá nhân, hoặc reset thời gian chờ (cooldown).
     - Nút **"⚡ Kiểm tra kết nối Google Translate"**: Gửi một chuỗi kiểm tra ngắn (ví dụ: "你好世界" -> "Xin chào thế giới"), đo đạc độ trễ mạng thực tế và hiển thị kết quả ngay trên màn hình.
4. **Tích Hợp Vào Trình Đọc Sách (Reader)**:
   - Đảm bảo khi chọn chế độ dịch `ReaderContentMode.GOOGLE`, `TranslateChapterUseCase` gọi `GoogleTranslateWebClient.translate()` với đầy đủ tính năng:
     - Xoay vòng 20 keys chống rate limit 429.
     - Singleflight request coalescing chống gọi trùng lặp đoạn văn.
     - Neutralize xưng hô trung tính chuẩn QT (`MlKitPronounNeutralizer`).

## Files to Create/Modify
- `app/src/main/java/io/legado/app/domain/model/AiProviderCatalog.kt` - Gỡ bỏ `google_translate_web` khỏi catalog AI
- `app/src/main/java/io/legado/app/ui/ai/router/AiRouterScreen.kt` - Gỡ bỏ thẻ Google Translate khỏi Web AI
- `app/src/main/java/io/legado/app/ui/config/translation/TranslationConfigScreen.kt` - Bổ sung khối cấu hình, Quản lý Pool và nút Test kết nối cho Google Translate
- `app/src/main/java/io/legado/app/data/repository/GoogleTranslateWebClient.kt` - Đồng bộ ID pool và cơ chế test kết nối
- `app/src/main/java/io/legado/app/data/repository/ai/AiAccountPoolManager.kt` - Hỗ trợ alias pool giữa `"google"` và `"google_translate_web"`

## Test Criteria
- [ ] Màn hình AI Router -> Web AI không còn xuất hiện thẻ Google Translate (AI Router chỉ dành cho LLM).
- [ ] Trong "Cài đặt Dịch", khi chọn Google Translate: Thấy xuất hiện thẻ cấu hình Google Translate kèm nút "Quản lý Pool (20 Keys)" và nút "Kiểm tra kết nối".
- [ ] Bấm "Quản lý Pool" từ Cài đặt Dịch: Mở Sheet hiển thị đầy đủ 20 key với trạng thái 🟢 Hoạt động.
- [ ] Bấm "Kiểm tra kết nối": Đo latency và hiển thị kết quả dịch mẫu chính xác.
- [ ] Trong Trình đọc sách, chuyển sang chế độ Google Translate: Chương truyện dịch ngay lập tức (<500ms), xưng hô trung tính tự nhiên không bị dịch thô.
