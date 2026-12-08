# Phase 02: Khắc Phục Lỗi 403 Muse.AI & Chuẩn Hóa Cơ Chế Proxy Base URL

Status: ⬜ Pending
Dependencies: Phase 01

## Objective
Khắc phục lỗi HTTP 403 Forbidden khi sử dụng Muse.AI Web Provider, hỗ trợ người dùng nhập Base URL máy chủ proxy `muse2api` riêng (hoặc reverse proxy), và cung cấp hướng dẫn rõ ràng khi người dùng chưa cấu hình proxy.

## Root Cause Analysis
1. `https://muse.ai/v1/chat/completions` không tồn tại công khai trên trang chủ `https://muse.ai`. Trang web chính của Muse.AI được bảo vệ nghiêm ngặt bởi Cloudflare WAF và Turnstile.
2. Mã nguồn mở `czg86389-hub/muse2api` là một proxy server trung gian (chạy qua Docker/Node.js trên PC/Server riêng) để đóng vai trò cầu nối chuyển đổi API OpenAI `/v1/chat/completions` vào phiên làm việc tự động hóa của Muse.
3. Trong `MuseAiWebHandler.kt`, khi `baseUrl` để trống, ứng dụng mặc định gửi HTTP POST trực tiếp tới `https://muse.ai/v1/chat/completions`. Khi OkHttp từ điện thoại Android gọi tới, Cloudflare chặn lại và trả về HTTP 403 Forbidden.

## Implementation Steps
1. **Kiểm Tra & Cảnh Báo Cấu Hình Base URL**:
   - Trong `MuseAiWebHandler.kt`: Nếu `baseUrl` để trống hoặc bằng `https://muse.ai`:
     - Ném ra ngoại lệ có thông điệp hướng dẫn cụ thể: `"Muse.AI yêu cầu cấu hình Base URL trỏ tới máy chủ proxy muse2api (ví dụ: http://ip:18610 hoặc proxy domain của bạn) để vượt Cloudflare. Vui lòng bấm Cấu hình để nhập Base URL."`
   - Bắt mã lỗi HTTP 403 trong `MuseAiWebHandler.kt`: Trả về thông báo lỗi rõ ràng thay vì để hệ thống quăng raw exception khó hiểu.
2. **Nâng Cấp Giao Diện Cấu Hình Muse.AI trong AiRouterScreen**:
   - Cho phép người dùng chỉnh sửa `Base URL` của Muse.AI với placeholder trực quan: `http://192.168.1.x:18610`.
   - Bổ sung ghi chú hướng dẫn: `"Chạy docker run -d -p 18610:18610 czg86389/muse2api trên máy chủ hoặc dán URL reverse proxy cá nhân."`
3. **Hỗ trợ Direct Cookie / Hatch Session**:
   - Nếu người dùng nhập cookie có `hatch_vml` và `hatch_sess`, tự động gắn headers cần thiết (`Origin`, `Referer`, `User-Agent`) và hỗ trợ wake VM endpoint đúng chuẩn nếu có proxy trung gian.

## Files to Create/Modify
- `app/src/main/java/io/legado/app/data/repository/ai/MuseAiWebHandler.kt` - Bắt lỗi 403, kiểm tra Base URL và hướng dẫn người dùng
- `app/src/main/java/io/legado/app/domain/model/AiProviderCatalog.kt` - Cập nhật mô tả catalog của Muse.AI
- `app/src/main/java/io/legado/app/ui/ai/router/AiRouterScreen.kt` - Cung cấp ô nhập Base URL và ghi chú hướng dẫn cho Muse.AI

## Test Criteria
- [ ] Khi Base URL trống hoặc trỏ tới `https://muse.ai`: Kiểm tra thử kết nối hiển thị thông báo hướng dẫn cấu hình proxy rõ ràng, không bị crash hoặc văng lỗi 403 thô ráp.
- [ ] Khi cấu hình Base URL hợp lệ (ví dụ proxy local hoặc remote): Gọi `generate`/`stream` thành công và nhận về phản hồi mượt mà.
