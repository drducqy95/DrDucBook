# Phase 05: Muse.AI Multimodal Provider (Dịch thuật, Sinh ảnh & Giữ phiên 48h)

Status: ⬜ Pending
Dependencies: Phase 01

## Objective
Tích hợp toàn diện nền tảng đa phương thức **Muse.AI** (`AiProtocol.MUSE_AI`) vào Legado dựa trên phân tích từ `czg86389-hub/muse2api`, bao gồm:
1. Dịch thuật văn bản với tốc độ cực nhanh (first token 2-3s qua đường truyền tối ưu).
2. Sinh ảnh bìa truyện (`/v1/images/generations`) và minh họa nhân vật cho Story Wiki / Manga Translation.
3. Cơ chế tự động gia hạn Session 48h (`hatch_vml`, `hatch_sess`) và gọi API đánh thức máy ảo (`/api/hatch/vm/wake`).

## Requirements

### Functional
- [ ] Định nghĩa `AiProtocol.MUSE_AI = "muse_ai"`.
- [ ] Hỗ trợ 2 chế độ kết nối linh hoạt:
  - **Chế độ 1: Direct Web Mode** - Người dùng dán Cookie từ muse.ai (`hatch_vml`, `hatch_sess`). App tự động duy trì session và gọi wake-up VM ngầm.
  - **Chế độ 2: Remote muse2api Proxy Mode** - Người dùng kết nối tới instance muse2api tự host (Docker/VPS) qua `Base URL` + `Bearer API Key`.
- [ ] Xây dựng `MuseAiWebHandler : AiProtocolHandler`:
  - Thực thi Chat Completions / Dịch thuật qua SSE streaming tốc độ cao.
  - Hỗ trợ các model định tuyến: `muse-spark`, `gpt-4o`, `claude-sonnet-4`, `deepseek-chat`.
- [ ] Tích hợp sinh ảnh vào `OpenAiImageRepository`:
  - Cho phép người dùng bấm "Tạo bìa truyện bằng AI" hoặc "Vẽ chân dung nhân vật" trong Story Wiki sử dụng Muse.AI Image Generation API (`1:1`, `9:16`, `16:9`).
- [ ] Cơ chế Session Renewal & VM Keepalive (`MuseAiSessionManager`):
  - Chạy background coroutine định kỳ kiểm tra hạn của cookie:
    - Gọi `/api/session` để tự động làm mới `hatch_vml` (+48h) và `hatch_sess` (+30d).
    - Gọi `/api/hatch/vm/wake` giữ máy ảo Muse luôn ở trạng thái sẵn sàng, loại bỏ độ trễ khởi động lạnh.
- [ ] Tích hợp Multi-Account Pool:
  - Hỗ trợ nhập danh sách nhiều tài khoản Muse.AI, tự động switch tài khoản khi một tài khoản hết lượt sinh ảnh/dịch thuật.

## Files to Create/Modify
- `app/src/main/java/io/legado/app/domain/model/AiProtocol.kt` - Bổ sung `MUSE_AI`
- `app/src/main/java/io/legado/app/data/repository/ai/MuseAiWebHandler.kt` - Handler xử lý text & chat completions
- `app/src/main/java/io/legado/app/data/repository/ai/MuseAiSessionManager.kt` - Quản lý token, gia hạn 48h & VM keepalive
- `app/src/main/java/io/legado/app/data/repository/ai/OpenAiImageRepository.kt` - Đăng ký Muse.AI làm image generation provider
- `app/src/main/java/io/legado/app/data/repository/AiTextRepositoryImpl.kt` - Đăng ký `MuseAiWebHandler`

## Test Criteria
- [ ] Unit Test `MuseAiWebHandlerTest`: Test parse SSE stream cho text translation.
- [ ] Unit Test `MuseAiSessionManagerTest`: Test logic tính toán thời gian hết hạn của `hatch_vml` và gọi endpoint renewal.
- [ ] Kiểm thử tạo bìa truyện thành công từ prompt mô tả nhân vật.
