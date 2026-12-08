# Phase 04: Kimi AI (200k Context) & Xiaomi MiMo Web Providers

Status: ⬜ Pending
Dependencies: Phase 01

## Objective
Tích hợp Moonshot Kimi AI Web (`AiProtocol.KIMI_WEB`) tận dụng ngữ cảnh 200k tokens để nạp Story Memory/Wiki khổng lồ và Xiaomi MiMo Studio Web (`AiProtocol.MIMO_WEB`) mở rộng nguồn dịch miễn phí.

## Requirements

### Functional
- [ ] Định nghĩa `AiProtocol.KIMI_WEB = "kimi_web"` và `AiProtocol.MIMO_WEB = "mimo_web"`.
- [ ] Xây dựng `KimiWebHandler`:
  - Khai thác API Kimi với refresh token và nonce token.
  - Hỗ trợ chế độ Stateful (nhớ ngữ cảnh qua session ID) hoặc Stateless (dịch độc lập từng chương).
  - Tự động nạp toàn bộ danh mục nhân vật, thuật ngữ võ công, thế lực từ `StoryWiki` vào context 200k.
- [ ] Xây dựng `MimoWebHandler`:
  - Khai thác `/open-apis/bot/chat` của Xiaomi MiMo AI Studio qua bộ Cookie (`serviceToken`, `userId`, `xiaomichatbot_ph`).
  - Hỗ trợ luân phiên nhiều cookie để chia tải.
- [ ] Tích hợp Multi-Account Pool cho cả 2 provider.

## Files to Create/Modify
- `app/src/main/java/io/legado/app/domain/model/AiProtocol.kt` - Bổ sung protocol keys
- `app/src/main/java/io/legado/app/data/repository/ai/KimiWebHandler.kt` - Xử lý Kimi Web
- `app/src/main/java/io/legado/app/data/repository/ai/MimoWebHandler.kt` - Xử lý Xiaomi MiMo Web
- `app/src/main/java/io/legado/app/data/repository/AiTextRepositoryImpl.kt` - Đăng ký handlers

## Test Criteria
- [ ] Unit Test `KimiWebHandlerTest`: Test parse SSE stream từ Kimi.
- [ ] Unit Test `MimoWebHandlerTest`: Test gọi payload MiMo với cookie format.
