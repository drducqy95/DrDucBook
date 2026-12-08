# Plan: Nâng cấp Toàn diện AI & NMT Translation Providers (Học tập từ 7 Dự án 2API)

Created: 2026-10-18T10:35:00+07:00
Updated: 2026-10-18T10:55:00+07:00
Status: 🟡 In Progress
Milestone ID: P89
Branch / Workspace: `legado-with-MD3-main`

---

## 1. Overview & Mục tiêu Chiến lược

Dự án nâng cấp toàn diện năng lực dịch thuật truyện và sách nói của Legado bằng cách tiếp thu kiến trúc, cơ chế chịu lỗi và bóc tách web API từ 7 dự án mã nguồn mở hàng đầu:
1. `czg86389-hub/muse2api`: Muse.AI đa phương thức (dịch nhanh 2-3s, sinh ảnh bìa, auto-renew 48h, VM keepalive).
2. `lza6/googletranslate-2api`: Google Translate Web Key Pool (`x-goog-api-key`), singleflight cache, độ trễ <300ms (phân định rõ rệt với NMT Offline ONNX).
3. `lza6/Qwen-2api`: Thông Nghĩa Thiên Vấn Web (Qwen 2.5/Max), vua dịch tiên hiệp/kiếm hiệp Trung-Việt, chuyển đổi cumulative stream -> delta SSE.
4. `lza6/kimi-ai-2api`: Moonshot Kimi AI Web với ngữ cảnh siêu dài 200k tokens, nạp trọn bộ Story Wiki/Dossier.
5. `rong6/mimo-2api`: Xiaomi MiMo Studio Web, cookie load balancing.
6. `Alastor418/deepseek-2api-gui`: DeepSeek V3/R1 Web, bóc tách suy luận CoT (`reasoning_content`) loại bỏ `<think>`.
7. `biubiubiu125/chatgpt-2api`: Nâng cấp ChatGPT Web với quản trị vòng đời tài khoản (Account Lifecycle), Auto-Switching khi gặp 429/401.

---

## 2. Phân tích 3 Trọng tâm Cốt lõi (Core Inquiries)

### 2.1. Google Translate Web Key Pool vs NMT Offline Hiện tại
- **NMT Provider hiện tại (`NmtTranslationRepository.kt`):**
  - Sử dụng mô hình Neural Machine Translation **Offline (ONNX)** chạy qua Android Background Service `NmtOnnxService` (Messenger IPC).
  - Ưu điểm: Hoạt động 100% không cần Internet, bảo mật tuyệt đối.
  - Nhược điểm: Tốn CPU/RAM thiết bị, sinh nhiệt/tốn pin khi dịch hàng loạt chương dài, tốc độ phụ thuộc chip SoC.
- **Google Translate hiện tại (`TranslateChapterUseCase.kt:translateWithGoogle`):**
  - Gọi endpoint công cộng cũ `https://translate.googleapis.com/translate_a/single?client=gtx`.
  - Nhược điểm: Dễ bị Google rate-limit (HTTP 429), chặn IP khi tải nhiều trang cùng lúc; không có pool key, không có singleflight coalescing.
- **Giá trị Nâng cấp của Google Translate Web Key Pool (`lza6/googletranslate-2api`):**
  - Gọi chính quy endpoint Cloud Translation Web (`translate.googleapis.com/v1/translate` với `x-goog-api-key`).
  - **Multi-Key Pool Rotation:** Xoay vòng hàng chục key web thu thập tự động/nhập sẵn, phân tải đều, triệt tiêu lỗi 429/IP ban.
  - **Singleflight Coalescing:** Chống lãng phí request khi nhiều luồng/đoạn yêu cầu dịch cùng một nội dung (tiêu đề, tên chương lặp lại).
  - **🎯 Dịch Xưng hô Trung tính giống Quick Translator (QT):**
    * Áp dụng `MlKitPronounNeutralizer` & `VietnameseTranslationPostProcessor` cho kết quả dịch của Google:
      - Ngôi 3 nam/nữ trần thuật: `anh ấy / cô ấy` $\to$ **`hắn / nàng`** (Tiên hiệp/Cổ trang) hoặc **`anh / cô`** (Đô thị).
      - Số nhiều: `các anh ấy / các cô ấy` $\to$ **`bọn họ`**.
      - Loại bỏ rò rỉ ngôi 2/1 trần thuật: *"Bạn có thể thấy / Trước mắt bạn"* $\to$ *"Có thể thấy / Trước mắt hắn"*.
      - Bảo vệ tuyệt đối câu thoại trực tiếp trong ngoặc kép `“...”` không bị méo mó lời thoại nhân vật.
      - Chạy Sentinel Tokens (`AiTranslationProtectionProtocol`) giữ 100% tên riêng, pháp bảo, tông môn chuẩn Hán-Việt.
  - **Ultra-low Latency (<300ms) & Zero Device Load:** Không tốn tài nguyên máy như ONNX.
  - **Sự kết hợp hoàn hảo:** Khi có mạng $\rightarrow$ Dùng Google Translate Web Key Pool (nhanh, nhẹ, xưng hô trung tính chuẩn QT); Khi mất mạng $\rightarrow$ Tự động fallback sang NMT Offline ONNX.

### 2.2. Nâng cấp ChatGPT Web & Bổ sung Hệ sinh thái Web AI
- **Nâng cấp ChatGPT Web:**
  - Tích hợp `AiAccountPool` (Multi-Account Pool) theo mẫu `chatgpt-2api`.
  - Bổ sung Account Lifecycle: `ACTIVE`, `COOLING_DOWN` (khi gặp 429), `EXPIRED` (khi gặp 401).
  - Tự động chuyển đổi tài khoản (Auto-failover switch) không làm gián đoạn việc đọc sách.
  - Tự động làm mới session (Auto-refresh token) và hỗ trợ Sentinel Proof Tokens tự sinh ngầm.
- **Bổ sung các Web AI mới:**
  1. **Qwen Web** (`qwen_web`): Tongyi Qianwen Web, dịch kiếm hiệp/tiên hiệp đỉnh cao, converter cumulative $\to$ delta SSE.
  2. **DeepSeek Web** (`deepseek_web`): DeepSeek V3/R1 Web, bộ lọc bóc tách CoT reasoning `<think>` riêng biệt cho TTS/Reader.
  3. **Kimi AI Web** (`kimi_web`): Moonshot Kimi Web, context 200k tokens nạp Story Wiki.
  4. **Xiaomi MiMo Web** (`mimo_web`): MiMo Studio Web, multi-cookie balancing.
  5. **Muse.AI Web** (`muse_ai`): WebSocket/Noise tunnel dịch 2-3s, sinh ảnh bìa truyện (`/v1/images/generations`), auto-renew 48h, VM keepalive.
  6. **Gemini Web** (`gemini_web`): Chuẩn hóa vào hạ tầng Web AI chung.

### 2.3. Tái cấu trúc & Dọn dẹp AI Router (3 Hệ thống rõ rệt)
Sắp xếp lại giao diện và cấu trúc router thành 3 hệ thống chuẩn mực:
1. 🌐 **HỆ THỐNG WEB (Web AI Providers):**
   - ChatGPT Web, Gemini Web, Qwen Web, DeepSeek Web, Kimi Web, Xiaomi MiMo Web, Muse.AI Web.
   - Quản lý Pool tài khoản, xem cooldown, đăng nhập WebView nhanh.
2. 🔐 **HỆ THỐNG OAUTH (Chính quy):**
   - **CHỈ HIỂN THỊ 2 PROVIDER CHÍNH:**
     1. **Codex** (`codex` - ChatGPT / OpenAI Codex Subscription)
     2. **Antigravity** (`antigravity` - Google Antigravity Gateway)
   - Ẩn toàn bộ các provider OAuth rác/thử nghiệm (xAI, Kimi/Qwen oauth giả lập, cline, clinepass, iflow...).
3. 🔑 **HỆ THỐNG API KEY:**
   - **CHỈ HIỂN THỊ 5 PROVIDER CHÍNH:**
     1. **Command Code** (AI SDK v5 NDJSON)
     2. **OpenRouter** (Aggregator hàng đầu)
     3. **NVIDIA** (NVIDIA NIM API, tốc độ siêu tốc)
     4. **Gemini API** (Google AI Studio)
     5. **DeepSeek API** (DeepSeek chính thức)
   - **DANH SÁCH THU GỌN (Collapsible Section):**
     - Tiêu đề: *"Nhà cung cấp khác & Tùy chỉnh (Xem thêm...)"*.
     - Mặc định là **Thu gọn (Collapsed)**.
     - Khi bấm mở rộng: Chứa các provider phụ (Groq, Anthropic, Mistral, OpenCode Free, MMF, Token Plan SGP...) và nút **"+ Thêm Custom Provider"** (OpenAI compatible URL + Key).

---

## 3. Danh sách các Phases Triển khai

| Phase | Tên Phase | Mô tả trọng tâm | Trạng thái | Tiến độ |
|:---|:---|:---|:---:|:---:|
| **01** | `phase-01-multi-account-pool.md` | Hạ tầng Multi-Account Pool & Resilient Account Switching Core (Chống 429/401, singleflight coalescing) | ⬜ Pending | 0% |
| **02** | `phase-02-qwen-web-provider.md` | Qwen Web Provider (Thông Nghĩa Thiên Vấn - Dịch truyện tiên hiệp/kiếm hiệp) | ⬜ Pending | 0% |
| **03** | `phase-03-deepseek-web-provider.md` | DeepSeek Web Provider (DeepSeek V3/R1 & Bộ lọc CoT `<think>`) | ⬜ Pending | 0% |
| **04** | `phase-04-kimi-mimo-web-providers.md` | Kimi AI (200k context) & Xiaomi MiMo Web Providers | ⬜ Pending | 0% |
| **05** | `phase-05-muse-ai-provider.md` | Muse.AI Multimodal Provider (Dịch nhanh, Sinh ảnh bìa, Giữ phiên 48h & VM keepalive) | ⬜ Pending | 0% |
| **06** | `phase-06-google-translate-web-pool.md` | Google Translate Web Key Pool + Singleflight (Khác biệt NMT Offline, Cloud Web Key Pool <300ms) | ⬜ Pending | 0% |
| **07** | `phase-07-ui-integration-testing.md` | Tái cấu trúc AI Router UI (Chia rõ Web, OAuth [chỉ Codex, Antigravity], API Key [5 chính + thu gọn + custom]) & Test LDPlayer | ⬜ Pending | 0% |

---

## 4. Quick Commands
- Bắt đầu triển khai Phase 1: `/code phase-01`
- Kiểm tra tiến độ: `/next`
- Lưu context dài hạn: `/save-brain`

