# Phase 02: Qwen Web Provider (Thông Nghĩa Thiên Vấn)

Status: ⬜ Pending
Dependencies: Phase 01

## Objective
Tích hợp trực tiếp giao diện Web của Thông Nghĩa Thiên Vấn (Alibaba Qwen) vào Legado (`AiProtocol.QWEN_WEB`) làm Provider dịch thuật tiên hiệp, kiếm hiệp, huyền huyễn chất lượng cao nhất.

## Requirements

### Functional
- [ ] Định nghĩa `AiProtocol.QWEN_WEB = "qwen_web"`.
- [ ] Xây dựng `QwenWebHandler : AiProtocolHandler`:
  - Đọc Cookie và `x-xsrf-token` từ cấu hình Provider.
  - Hỗ trợ gọi API `completions` của Tongyi (`tongyi.aliyun.com/chat`).
- [ ] Bộ chuyển đổi Cumulative Stream sang Delta SSE Stream:
  - Qwen Web trả về văn bản tích lũy từ đầu câu đến thời điểm hiện tại.
  - Handler tính toán chuỗi delta mới sinh và phát ra `AiStreamEvent.Content(delta)`.
- [ ] Hỗ trợ các model:
  - `qwen-max` (Chất lượng cao nhất, dịch văn phong cổ trang mượt mà)
  - `qwen-plus` (Cân bằng tốc độ & chất lượng)
  - `qwen-turbo` (Tốc độ phản hồi cực nhanh)
- [ ] Tích hợp Multi-Account Pool từ Phase 01 để xoay vòng tài khoản Tongyi khi gặp rate limit.

## Files to Create/Modify
- `app/src/main/java/io/legado/app/domain/model/AiProtocol.kt` - Bổ sung `QWEN_WEB`
- `app/src/main/java/io/legado/app/data/repository/ai/QwenWebHandler.kt` - Xử lý API Tongyi Qianwen Web
- `app/src/main/java/io/legado/app/data/repository/AiTextRepositoryImpl.kt` - Đăng ký `QwenWebHandler` vào `AiProviderRegistry`

## Test Criteria
- [ ] Unit Test `QwenWebHandlerTest`: Test parse cumulative response và bóc tách delta stream chính xác.
- [ ] Kiểm thử gửi đoạn văn bản tiếng Trung và nhận bản dịch tiếng Việt trơn tru.
