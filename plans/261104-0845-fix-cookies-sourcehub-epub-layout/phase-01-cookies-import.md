# Phase 01: Nạp Cookies JSON từ Trình Duyệt Ngoài Cho ChatGPT, Gemini, DeepSeek Web

## 1. Phân Tích Nguyên Nhân Gốc (Root Cause)
1. **Thiếu Lối Dẫn (No File Picker Entry Point):**
   - Trong `WebLoginSheet.kt` (tab "Dán Cookie / Token"), người dùng chỉ có duy nhất nút "Dán từ Clipboard".
   - Không có nút chọn tệp `cookies.json` được xuất từ trình duyệt ngoài qua các extension (như Cookie-Editor, EditThisCookie).
   - Trên điện thoại, việc mở file JSON lớn rồi bôi đen copy vào clipboard rất dễ bị cắt cụt (truncate) hoặc dính ký tự xuống dòng rác.
2. **Logic Kích Hoạt ChatGPT Bị Chặn Bởi Cloudflare:**
   - Khi dán JSON cookie, `WebLoginSheet.kt` thực hiện điều hướng WebView tới `https://chatgpt.com/api/auth/session` (dòng 1071).
   - WebView trên Android ngay lập tức bị Cloudflare Turnstile / Bot Detection chặn đứng (403 Forbidden hoặc Cloudflare challenge loop), khiến việc xác thực thất bại dù cookie hoàn toàn hợp lệ.
3. **DeepSeek Web Token Bị URL-Encoded:**
   - Trình duyệt và extension xuất cookie `userToken` của DeepSeek dưới dạng chuỗi URL-encoded JSON: `%7B%22value%22%3A%22...%22%7D`.
   - `CookieJsonParser.kt` và hàm `unwrapTokenString` không chạy `URLDecoder.decode()`, dẫn tới token bị sai lệch và server DeepSeek từ chối xác thực.
4. **Gemini Web Session Thiếu Trích Xuất Clean Cookie:**
   - Chuỗi `manualCookieText` bị truyền nguyên văn chuỗi JSON vào `onLoginSuccess(text)` mà không chuẩn hóa thành HTTP Cookie header (`__Secure-1PSID=...; __Secure-1PSIDTS=...`), dẫn đến lỗi kết nối API Gemini Web.

---

## 2. Kế Hoạch Triển Khai Chi Tiết

### Bước 1: Thêm Nút "Chọn Tệp Cookies JSON" Trong `WebLoginSheet.kt`
- Sử dụng Android Jetpack Compose Activity Result:
  ```kotlin
  val jsonFilePickerLauncher = rememberLauncherForActivityResult(
      contract = ActivityResultContracts.GetContent()
  ) { uri ->
      if (uri != null) {
          context.contentResolver.openInputStream(uri)?.use { stream ->
              val text = stream.bufferedReader().use { it.readText() }
              manualCookieText = text
              // Tự động phân tích và hiển thị preview thông tin token phát hiện được
          }
      }
  }
  ```
- Thêm giao diện nút "Chọn tệp JSON" bên cạnh nút "Dán từ Clipboard" với icon `Icons.Default.FileOpen`.

### Bước 2: Nâng Cấp `CookieJsonParser.kt`
- Hỗ trợ giải mã URL-encoded JSON tokens:
  ```kotlin
  fun unwrapTokenString(raw: String): String {
      val decoded = runCatching { URLDecoder.decode(raw, "UTF-8") }.getOrDefault(raw)
      // Nếu là JSON {"value":"..."} thì bóc tách field value
      ...
  }
  ```
- Hoàn thiện trích xuất cho cả 3 nền tảng:
  - **ChatGPT:** Tìm `accessToken` (JWT), `__Secure-next-auth.session-token`.
  - **Gemini:** Tìm `__Secure-1PSID`, `__Secure-1PSIDTS`, `SAPISID`.
  - **DeepSeek:** Tìm `userToken`, `ds_user_token`.

### Bước 3: Hoàn Thiện Logic Xác Thực Tại `WebLoginSheet.kt`
- Đối với **ChatGPT**: Nếu chuỗi nạp vào đã chứa sẵn `accessToken` hoặc parse được `accessToken` từ JSON cookie, lập tức gọi `completeWebLogin(token, manualCookie = ...)` mà KHÔNG ép WebView tải trang `/api/auth/session` (bypass triệt để Cloudflare trên WebView).
- Đối với **Gemini**: Chuẩn hóa cookie string dạng `key=value; ...`, kiểm tra tính hợp lệ và cập nhật session.
- Đối với **DeepSeek**: Bóc tách token sạch và kích hoạt provider ngay lập tức.
