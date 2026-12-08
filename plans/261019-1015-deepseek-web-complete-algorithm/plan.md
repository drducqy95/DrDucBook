# Plan: Hoàn Thiện Thuật Toán DeepSeek Web Native Cho Mọi Tác Vụ AI (Trừ Tạo Ảnh)

Created: 2026-10-19T10:20:00+07:00
Status: 🟡 Planning Complete (Awaiting User Approval)
Milestone: P92

## Overview
Dựa trên yêu cầu của người dùng: **"hoàn thiện thuật toán để sử dụng được deepseek web cho mọi tác vụ ai, trừ tạo ảnh"** và phân tích thực tế từ ảnh chụp màn hình ứng dụng DrDucBook, kế hoạch này nâng cấp toàn diện `DeepSeekWebHandler` và hệ thống AI Router để DeepSeek Web trở thành một AI Provider hạng nhất, vận hành trơn tru cho toàn bộ 11 tác vụ văn bản/ngôn ngữ trong app:

### 1. Danh Mục Các Tác Vụ AI Hỗ Trợ:
1. `AiTaskType.CHAT`: Trò chuyện, Chatbot, Chat Bubble, Assistant (Multi-turn hội thoại, bóc tách reasoning CoT).
2. `AiTaskType.TRANSLATE_CHAPTER`: Dịch chương truyện (Streaming dịch thuật tốc độ cao, split-chunk failover).
3. `AiTaskType.SUMMARIZE_CHAPTER`: Tóm tắt chương truyện (Tạo tóm tắt cô đọng diễn biến cốt truyện).
4. `AiTaskType.SUMMARIZE_BOOK`: Tóm tắt toàn bộ tác phẩm (Tổng hợp mạch truyện dài).
5. `AiTaskType.EXPLAIN_SELECTION`: Giải nghĩa từ vựng, điển tích, thành ngữ khi bôi đen trong Reader.
6. `AiTaskType.CLEAN_SELECTION`: Làm sạch văn bản, khử rác, xóa quảng cáo, lọc lỗi OCR/mojibake.
7. `AiTaskType.TEXT_FACTORY`: Nhà máy xử lý văn bản theo câu lệnh tùy biến của độc giả.
8. `AiTaskType.REWRITE_TEXT`: Viết lại đoạn văn theo văn phong yêu cầu (tiên hiệp, kiếm hiệp, hiện đại).
9. `AiTaskType.AUTHORING_DIRECTOR`: Đạo diễn sáng tác (Phát triển kịch bản, đại cương, thiết lập tuyến nhân vật).
10. `AiTaskType.AUTHORING_WRITER`: Nhà văn chấp bút (Sáng tác chi tiết nội dung chương từ dàn ý).
11. `AiTaskType.EXTRACT_STORY_MEMORY`: Trích xuất thực thể, quan hệ, thế giới quan và niên biểu sang JSON (Story Memory).

*(Loại trừ: `AiTaskType.GENERATE_STORY_IMAGE` - tác vụ sinh ảnh dành cho model Image Gen như DALL-E/Imagen/SD/Flux).*

---

### 2. Các Trụ Cột Kỹ Thuật:
1. **Minh bạch hóa lỗi kỹ thuật (Unmask Technical Detail)**:
   - Sửa `AiProviderFailure.kt` để không nuốt lỗi upstream, hiển thị chính xác mã HTTP và nội dung phản hồi thực tế lên giao diện.
2. **Bộ giải Proof-of-Work (PoW) Native hiệu năng cao**:
   - Hiện thực `DeepSeekPowSolver` thuần Kotlin với thuật toán Keccak-256 / SHA3-256 đa luồng coroutines, giải bài toán `DeepSeekHashV1` dưới 100ms mà không cần engine WASM cồng kềnh.
   - Tự động lấy challenge từ `/api/v0/chat/create_pow_challenge` và đính kèm Base64 JSON qua header `x-ds-pow-response`.
3. **Quản Lý Phiên Thông Minh Theo Tác Vụ (Task-Aware Session Isolation)**:
   - Phân tách phiên: Tác vụ `CHAT` duy trì ngữ cảnh hội thoại theo `conversationId`.
   - Các tác vụ đơn lẻ (`TRANSLATE_CHAPTER`, `SUMMARIZE`, `CLEAN`, `EXTRACT_STORY_MEMORY`, `AUTHORING`): Sử dụng phiên độc lập theo `routeSessionKey` hoặc phiên mới tinh, ngăn chặn tình trạng tràn context window và nhiễm chéo nội dung giữa các chương truyện.
4. **Hỗ trợ Song Song Dual-Mode (Web Token & Official API Key `sk-...`)**:
   - Tự động nhận diện `sk-...` để gọi trực tiếp `api.deepseek.com/chat/completions` (OpenAI format, không cần PoW).
   - Tự động nhận diện Web Token để gọi `chat.deepseek.com/api/v0/chat/completion` (kèm PoW và quản lý session).
   - Tự động bóc tách reasoning CoT `<think>` cho cả DeepSeek V3 và DeepSeek R1 (`deepseek-reasoner`).

---

## Phases

| Phase | Name | Description | Status | Progress |
|---|---|---|---|---|
| **01** | **Minh Bạch Hóa Chi Tiết Lỗi Kỹ Thuật** | Gỡ bỏ bộ lọc che giấu lỗi trong `AiProviderFailure.kt`, chuẩn hóa hiển thị mã HTTP và chuỗi lỗi upstream lên UI | ⬜ Pending | 0% |
| **02** | **Xây Dựng Thuật Toán DeepSeek PoW Solver** | Hiện thực `DeepSeekPowSolver` (Keccak-256/SHA3 `salt_expireAt_nonce`), đa luồng coroutines, hiệu năng < 100ms | ⬜ Pending | 0% |
| **03** | **Tích Hợp PoW Header & Session Management** | Tự động lấy challenge, tính `x-ds-pow-response`, cache theo `expire_at`, tự động retry khi hết hạn | ⬜ Pending | 0% |
| **04** | **Phủ Toàn Diện 11 Tác Vụ AI (Task-Aware Adaptation)** | Tối ưu hóa prompt, bóc tách JSON/CoT và cách ly session theo `routeSessionKey` cho Chat, Dịch, Tóm tắt, Clean, Rewrite, Memory, Authoring | ⬜ Pending | 0% |
| **05** | **Unit Test, Biên Dịch APK Debug & Kiểm Thử Live** | Viết unit test xác minh solver & 11 tác vụ, build APK, cài lên emulator/Huawei, kiểm tra chatbot và dịch chương thực tế | ⬜ Pending | 0% |

---

## Quick Commands
- Bắt đầu Phase 1: `/code phase-01`
- Kiểm tra tiến độ: `/next`
- Lưu bộ nhớ Trinity: `/save-brain`
