# Phase 03: DeepSeek Web Provider (DeepSeek V3 & Reasoner R1)

Status: ⬜ Pending
Dependencies: Phase 01

## Objective
Tích hợp DeepSeek Web (`chat.deepseek.com`) vào Legado (`AiProtocol.DEEPSEEK_WEB`), hỗ trợ model `deepseek-chat` (V3) và `deepseek-reasoner` (R1), đồng thời thiết lập bộ lọc CoT tách chuỗi suy luận `<think>` khỏi bản dịch truyện.

## Requirements

### Functional
- [ ] Định nghĩa `AiProtocol.DEEPSEEK_WEB = "deepseek_web"`.
- [ ] Xây dựng `DeepSeekWebHandler : AiProtocolHandler`:
  - Hỗ trợ Bearer Token & User Token lấy từ giao diện web DeepSeek.
  - Hỗ trợ gọi endpoint `chat/completions` (trực tiếp hoặc qua proxy local).
- [ ] Bộ lọc CoT (Chain of Thought / Reasoning Content Filter):
  - Khi dùng `deepseek-reasoner` (R1), bóc tách phần `reasoning_content` (hoặc các khối thẻ `<think>...</think>`).
  - Đưa bản dịch sạch sẽ vào `AiStreamEvent.Content`, không để lọt độc thoại nội tâm của AI vào văn bản chương sách hoặc âm thanh đọc TTS.
  - Lưu trữ `reasoning_content` vào metadata (nếu người dùng muốn bấm xem lý giải dịch thuật).
- [ ] Tích hợp Multi-Account Pool với chế độ phục hồi tự động khi token hết hạn hoặc gặp lỗi quota.

## Files to Create/Modify
- `app/src/main/java/io/legado/app/domain/model/AiProtocol.kt` - Bổ sung `DEEPSEEK_WEB`
- `app/src/main/java/io/legado/app/data/repository/ai/DeepSeekWebHandler.kt` - Triển khai handler DeepSeek
- `app/src/main/java/io/legado/app/data/repository/ai/AiReasoningFilter.kt` - Tiện ích lọc và bóc tách reasoning `<think>`
- `app/src/main/java/io/legado/app/data/repository/AiTextRepositoryImpl.kt` - Đăng ký handler

## Test Criteria
- [ ] Unit Test `AiReasoningFilterTest`: Kiểm tra lọc triệt để các thẻ `<think>...`, markdown reasoning.
- [ ] Unit Test `DeepSeekWebHandlerTest`: Test parse stream SSE từ DeepSeek.
