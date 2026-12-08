# Phase 03: Bổ Sung Form Đăng Nhập Email / Password Supabase Trực Tiếp

Status: ⬜ PENDING
Dependencies: Phase 02

## Objective
Cung cấp phương thức đăng nhập độc lập qua Email & Mật khẩu Supabase trên `AccountScreen.kt`, giúp người dùng đăng nhập ngay mà không phụ thuộc vào Google Play Services.

## Implementation Steps
1. [ ] Kiểm tra `AccountScreen.kt`:
   - Bổ sung Form nhập Email và Mật khẩu trực tiếp với các nút "Đăng nhập", "Đăng ký dùng thử", "Quên mật khẩu".
   - Bổ sung chỉ báo trạng thái kết nối Supabase (Online/Configured).
2. [ ] Kết nối các Intent có sẵn trong `AccountViewModel`:
   - `AccountIntent.SignInEmail(email, password)`
   - `AccountIntent.SignUpEmail(email, password)`
   - `AccountIntent.SendPasswordReset(email)`
3. [ ] Cung cấp thông báo lỗi chi tiết khi email hoặc mật khẩu không hợp lệ.

## Files to Modify
- `app/src/main/java/io/legado/app/ui/account/AccountScreen.kt`

## Test Criteria
- Người dùng có thể đăng nhập / đăng ký tài khoản qua Email trực tiếp trên app.
