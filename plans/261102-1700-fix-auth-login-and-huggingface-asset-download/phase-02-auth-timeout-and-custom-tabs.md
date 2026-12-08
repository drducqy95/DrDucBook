# Phase 02: Khắc Phục Lỗi Đăng Nhập Google (Timeout & Custom Tabs Fallback)

Status: ⬜ PENDING
Dependencies: None

## Objective
Ngăn chặn hiện tượng treo ứng dụng hoặc timeout kéo dài khi đăng nhập Google trên máy giả lập hoặc thiết bị thiếu Google Play Services, đồng thời cải thiện luồng fallback qua trình duyệt.

## Implementation Steps
1. [ ] Cập nhật `GoogleCredentialBridge.kt`:
   - Thêm `withTimeoutOrNull(3000L)` cho `credentialManager.getCredential(...)` để không bị block 15 giây khi `CredManSysService` bị treo trên giả lập.
   - Nâng cấp `openBrowserFallback`: sử dụng `androidx.browser.customtabs.CustomTabsIntent` (nếu có trình duyệt hỗ trợ) hoặc fallback `ACTION_VIEW` với flags an toàn.
2. [ ] Đảm bảo `AuthCallbackActivity` nhận callback `drducbook://auth/callback` và truyền token thành công vào `SupabaseClientProvider`.
3. [ ] Cải thiện câu thông báo lỗi `GoogleCredentialBridge.userMessage`: hướng dẫn người dùng chi tiết khi Google Play Services không phản hồi.

## Files to Modify
- `app/src/main/java/com/drducbook/app/auth/GoogleCredentialBridge.kt`
- `app/src/main/java/com/drducbook/app/auth/AuthCallbackActivity.kt`

## Test Criteria
- Khi chạy trên emulator không có tài khoản Google, nút "Đăng nhập bằng Google" phản hồi ngay sau tối đa 3 giây và mở trang đăng nhập Google mà không bị đơ giao diện.
