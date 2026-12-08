# Phase 07: Tái cấu trúc AI Router UI (3 Hệ thống), UI/UX Management & Kiểm thử LDPlayer

Status: ⬜ Pending
Dependencies: Phase 01 to Phase 06

## Objective
Tái cấu trúc và dọn dẹp toàn diện giao diện `AiRouterScreen`, chia thành 3 hệ thống rõ rệt: **Hệ thống Web AI**, **Hệ thống OAuth** (chỉ hiện Codex, Antigravity), và **Hệ thống API Key** (chỉ hiện 5 nhà cung cấp chính: Command Code, OpenRouter, NVIDIA, Gemini API, DeepSeek; các nhà cung cấp còn lại cùng Custom Provider được đưa vào danh sách thu gọn); đồng thời tích hợp CoT Reasoning Viewer và thực hiện kiểm thử tự động toàn diện trên LDPlayer.

## Requirements

### Functional

#### 1. Dọn dẹp & Tái cấu trúc AI Router thành 3 Hệ thống Rõ rệt
- [ ] 🌐 **Hệ thống Web (Web AI Providers):**
  - Danh sách Provider Web:
    1. `ChatGPT Web` (OpenAI - Hỗ trợ Multi-Account Pool & Auto-failover)
    2. `Gemini Web` (Google - Cookie `__Secure-1PSID` / `snlm0e`)
    3. `Qwen Web` (Thông Nghĩa Thiên Vấn - `tongyi.aliyun.com`)
    4. `DeepSeek Web` (DeepSeek V3 / R1 - `chat.deepseek.com`)
    5. `Kimi AI Web` (Moonshot - `kimi.moonshot.cn` - 200k context)
    6. `Xiaomi MiMo Web` (Xiaomi MiMo Studio - `mimo.xiaomi.com`)
    7. `Muse.AI Web` (Muse.AI - Dịch nhanh 2-3s & Sinh ảnh bìa truyện)
  - Mỗi Provider hiển thị: Trạng thái Pool (Active, Cooling Down, Expired), nút đăng nhập WebView, và nút "Quản lý Pool".

- [ ] 🔐 **Hệ thống OAuth (Chính quy):**
  - **CHỈ HIỂN THỊ 2 PROVIDER CHÍNH:**
    1. **Codex** (`codex` - ChatGPT / OpenAI Codex Subscription)
    2. **Antigravity** (`antigravity` - Google Antigravity Gateway)
  - Toàn bộ các provider OAuth thử nghiệm hoặc không chính thức (xAI, Kimi/Qwen giả lập, cline, clinepass, iflow...) được lọc bỏ hoàn toàn khỏi danh sách hiển thị chính.

- [ ] 🔑 **Hệ thống API Key:**
  - **CHỈ HIỂN THỊ 5 PROVIDER CHÍNH:**
    1. **Command Code** (AI SDK v5 NDJSON, DeepSeek V4 Pro, Claude 3.7 Sonnet)
    2. **OpenRouter** (Aggregator đa model lớn nhất thế giới)
    3. **NVIDIA** (NVIDIA NIM API, tốc độ siêu tốc, miễn phí token)
    4. **Gemini API** (Google AI Studio, free quota hào phóng)
    5. **DeepSeek API** (DeepSeek chính thức: deepseek-chat, deepseek-reasoner)
  - **DANH SÁCH THU GỌN (Collapsible / Expandable Section):**
    - Đặt ở cuối danh sách API Key với tiêu đề: *"Nhà cung cấp khác & Tùy chỉnh (Xem thêm...)"*.
    - Mặc định là **Thu gọn (Collapsed)** để giữ giao diện tối giản, thanh lịch.
    - Khi bấm mở rộng:
      * Hiển thị các provider phụ: Groq, Anthropic, Mistral, OpenCode Free, MMF, Token Plan SGP...
      * Nút **"+ Thêm Custom Provider"** (Người dùng tự nhập Base URL, API Key, Chat Path, Model ID theo chuẩn OpenAI Compatible).

#### 2. UI/UX Management & CoT Viewer
- [ ] Giao diện Quản lý Đa tài khoản (Account Matrix Sheet):
  - Hiển thị danh sách các tài khoản/session đã thêm cho từng Provider Web.
  - Trạng thái trực quan: 🟢 Active, 🟡 Cooldown, 🔴 Expired.
  - Hỗ trợ dán hàng loạt (Bulk Paste) Cookie / Token.
- [ ] Khung xem Suy luận Dịch thuật (Translation Reasoning BottomSheet):
  - Khi dùng model reasoning (DeepSeek-R1, Qwen-Thinking), cho phép người đọc bấm biểu tượng 💡 để xem mô hình đã phân tích ngữ nghĩa, xưng hô như thế nào.

#### 3. Kiểm thử Tích hợp Toàn diện (End-to-End)
- [ ] Chạy `gradlew test` cho toàn bộ unit test mới.
- [ ] Biên dịch `:app:assembleAppDebug`.
- [ ] Cài đặt APK lên giả lập LDPlayer (`emulator-5554`).
- [ ] Kiểm thử live luồng dịch truyện:
  - Dịch 1 chương qua Google Translate Web Key Pool (<300ms).
  - Dịch 1 chương qua Qwen Web và Muse.AI Web.
  - Ngắt mạng kiểm tra tự động fallback sang NMT Offline ONNX.

## Files to Create/Modify
- `app/src/main/java/io/legado/app/ui/ai/router/AiRouterScreen.kt` - Tái cấu trúc layout 3 hệ thống & Collapsible section
- `app/src/main/java/io/legado/app/ui/ai/router/AiRouterDashboardMapper.kt` - Lọc OAuth (chỉ Codex, Antigravity) và phân loại API Key (5 chính + phụ/custom)
- `app/src/main/java/io/legado/app/ui/ai/router/sheet/AccountMatrixSheet.kt` - Giao diện quản lý Account Pool
- `app/src/main/java/io/legado/app/ui/book/read/sheet/TranslationReasoningSheet.kt` - Giao diện hiển thị CoT
- `app/src/main/java/io/legado/app/ui/config/translation/TranslationConfigScreen.kt` - Cấu hình Provider mới

## Test Criteria
- [ ] Giao diện AI Router chia rõ ràng 3 hệ thống Web, OAuth, API Key.
- [ ] OAuth chỉ hiện đúng Codex và Antigravity; API Key chỉ hiện 5 chính, danh sách phụ/custom thu gọn mặc định.
- [ ] Toàn bộ Unit Test và APK chạy hoàn hảo trên LDPlayer.

