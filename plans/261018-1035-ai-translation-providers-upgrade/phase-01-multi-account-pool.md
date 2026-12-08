# Phase 01: Multi-Account Pool & Resilient Account Switching

Status: ⬜ Pending
Dependencies: None (Core Infrastructure)

## Objective
Xây dựng hạ tầng quản trị đa tài khoản (Account Pool) và cơ chế chịu lỗi tự động chuyển tài khoản (Account Switch) khi gặp mã lỗi 429 (Rate Limit) hoặc 401 (Cookie/Token expired) trên mọi Provider Web (Gemini Web, ChatGPT Web, Qwen Web, DeepSeek Web, Muse.AI, v.v.).

## Requirements

### Functional
- [ ] Thiết kế data model `UpstreamAccount` và `AccountPool`:
  - Trạng thái: `ACTIVE`, `COOLING_DOWN`, `EXPIRED`, `DISABLED`.
  - Thuộc tính: `id`, `credentials` (Cookie, Token, Secret), `failureCount`, `cooldownUntilMillis`, `totalRequests`, `lastUsedMillis`.
- [ ] Chiến lược phân phối request (`AccountSelectionStrategy`):
  - `StickyBook`: Cùng 1 cuốn sách ưu tiên dùng 1 tài khoản để duy trì phong cách văn phong và cache hội thoại.
  - `RoundRobin`: Chia đều tải giữa các tài khoản còn hiệu lực.
  - `LeastUsed`: Chọn tài khoản ít request nhất.
- [ ] Cơ chế `AccountSwitch`:
  - Khi handler nhận lỗi 429 hoặc token invalid, đánh dấu tài khoản vào trạng thái `COOLING_DOWN` (thời gian hồi chiêu lũy tiến 1m, 5m, 15m).
  - Tự động lấy tài khoản kế tiếp khả thi trong pool và tái thực thi request tức thì.
- [ ] In-Memory Singleflight Coalescing:
  - Khi nhiều luồng cùng yêu cầu dịch một đoạn văn bản giống nhau (hoặc cùng paragraph offset), chỉ phát 1 request lên upstream, các luồng khác cùng chờ nhận kết quả.

### Non-Functional
- Thread-safe tuyệt đối với Coroutine Mutex.
- Không làm tăng độ trễ bình thường quá 5ms.

## Files to Create/Modify
- `app/src/main/java/io/legado/app/domain/model/AiAccountPool.kt` - Domain model cho Account Pool & Account Switch
- `app/src/main/java/io/legado/app/data/repository/ai/AiAccountPoolManager.kt` - Quản lý trạng thái, chọn tài khoản & xoay vòng
- `app/src/main/java/io/legado/app/data/repository/ai/AiSingleflightCoalescer.kt` - Coalescing request trùng lặp
- `app/src/main/java/io/legado/app/data/repository/ai/ChatGptWebSessionManager.kt` - Nâng cấp hỗ trợ Multi-Account Pool & auto-failover
- `app/src/main/java/io/legado/app/data/repository/ai/ChatGptWebHandler.kt` - Kết nối Account Pool Manager xử lý 429/401 switch

## Test Criteria
- [ ] Unit Test `AiAccountPoolTest`: Mô phỏng 3 tài khoản, khi tài khoản 1 gặp 429, tự động switch sang tài khoản 2 thành công.
- [ ] Unit Test `AiSingleflightTest`: 5 coroutine cùng request 1 text chỉ gọi downstream 1 lần.
- [ ] Test ChatGPT Web failover: Giả lập 429 tự động lấy token tài khoản tiếp theo trong pool.

