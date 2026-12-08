# Phase 04: Phủ Toàn Diện 11 Tác Vụ AI (Task-Aware Adaptation & Session Isolation)

Status: ⬜ Pending
Dependencies: Phase 03

## Objective
Hoàn thiện thuật toán trong `DeepSeekWebHandler.kt` để đáp ứng hoàn hảo 11 tác vụ AI văn bản trong ứng dụng DrDucBook, đảm bảo:
1. Cách ly phiên hội thoại (`chat_session_id`) theo `routeSessionKey` để tránh ô nhiễm ngữ cảnh giữa các chương/nhiệm vụ.
2. Bóc tách phản hồi sạch: Tách biệt hoàn toàn phần suy nghĩ CoT (`<think>...</think>` hoặc `reasoning_content`) khỏi văn bản kết quả cho các tác vụ đòi hỏi định dạng nghiêm ngặt (như JSON cho Story Memory, Clean Selection hoặc văn bản dịch sạch).
3. Hỗ trợ song song Dual-Mode: Web Native Token (chat.deepseek.com + PoW) và Official API Key (`sk-...` qua api.deepseek.com).

## Detailed Task Coverage Matrix

| STT | Tác Vụ (`AiTaskType`) | Yêu Cầu Đặc Thù Của Tác Vụ | Giải Pháp Trong DeepSeekWebHandler |
|---|---|---|---|
| 1 | `CHAT` | Hội thoại liên tục (multi-turn), streaming cả reasoning và content | Giữ nguyên `chat_session_id` theo `conversationId`, phát sự kiện `Reasoning` và `Content` đồng thời |
| 2 | `TRANSLATE_CHAPTER` | Dịch lượng văn bản lớn, không được lọt thẻ `<think>` vào truyện dịch | Sử dụng phiên riêng cho từng chương hoặc session độc lập; lọc CoT triệt để qua `AiReasoningFilter`; fallback dùng reasoning nếu content rỗng |
| 3 | `SUMMARIZE_CHAPTER` | Tóm tắt cô đọng cốt truyện 1 chương | Single-shot generate/stream, trả về văn bản tóm tắt súc tích |
| 4 | `SUMMARIZE_BOOK` | Tóm tắt tổng thể toàn bộ tác phẩm | Single-shot generate với context mở rộng (tối đa 65.536 tokens của DeepSeek) |
| 5 | `EXPLAIN_SELECTION` | Giải thích từ ngữ, thành ngữ, văn hóa bôi đen trong sách | Nhận context xung quanh từ `messages`, phản hồi nhanh và chính xác |
| 6 | `CLEAN_SELECTION` | Khử rác, xóa quảng cáo, định dạng JSON `{"replacement":"..."}` | Trích xuất JSON thuần, loại bỏ suy nghĩ và markdown fence bên ngoài |
| 7 | `TEXT_FACTORY` | Chuyển đổi văn bản tùy chỉnh theo prompt độc giả | Nhận lệnh người dùng linh hoạt, stream văn bản hoàn thiện |
| 8 | `REWRITE_TEXT` | Viết lại đoạn văn theo văn phong yêu cầu | Bảo toàn cấu trúc đoạn, không chèn lời giải thích của AI |
| 9 | `AUTHORING_DIRECTOR` | Lập dàn ý tác phẩm, blueprint kịch bản, hồ sơ nhân vật | Single-shot generate phân cấp logic |
| 10 | `AUTHORING_WRITER` | Chấp bút viết nội dung chương văn học từ dàn ý | Stream văn bản sáng tác mạch lạc, giữ đúng ngôi xưng và văn phong |
| 11 | `EXTRACT_STORY_MEMORY` | Trích xuất thực thể, thế giới quan, quan hệ sang JSON schema | Bóc tách reasoning CoT, parse và trả về JSON hợp lệ cho Knowledge Graph |
| ❌ | `GENERATE_STORY_IMAGE` | Sinh hình ảnh minh họa | **LOẠI TRỪ** (DeepSeek là text LLM; router chuyển sang Image Provider chuyên dụng) |

## Implementation Steps
1. [ ] Sửa `DeepSeekWebHandler.kt`:
   - Phân loại `sessionKey`: Nếu `request.taskType == AiTaskType.CHAT`, dùng `request.routeSessionKey` (conversationId); nếu là tác vụ dịch/tóm tắt/bộ nhớ, dùng key theo book/chapter hoặc tạo session mới tinh (`stateless`).
   - Đảm bảo hàm `generate()` trích xuất nội dung sạch sau khi lọc CoT, đặc biệt cho các tác vụ xuất JSON (`EXTRACT_STORY_MEMORY`, `CLEAN_SELECTION`).
2. [ ] Kiểm tra tương thích với `AiRouterRepository.kt` để đảm bảo DeepSeek Web được cấp phép và khả dụng cho toàn bộ 11 tác vụ văn bản khi người dùng gán route.

## Files to Create/Modify
- `app/src/main/java/io/legado/app/data/repository/ai/DeepSeekWebHandler.kt`
- `app/src/main/java/io/legado/app/data/repository/AiRouterRepository.kt` (nếu cần tinh chỉnh capability check)

## Test Criteria
- [ ] Chạy unit test mô phỏng gọi `generate()` cho `EXTRACT_STORY_MEMORY` và `CLEAN_SELECTION`: Trả về JSON sạch, không bị vướng thẻ suy nghĩ.
- [ ] Chạy unit test mô phỏng `TRANSLATE_CHAPTER`: Nhận SSE stream mượt mà, phân tách rõ reasoning và text dịch.

---
Next Phase: [phase-05-testing-build-verification.md](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/plans/261019-1015-deepseek-web-complete-algorithm/phase-05-testing-build-verification.md)
