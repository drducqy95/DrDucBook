# Plan: Khắc Phục Lỗi Tải Kho (HF HTTP 401) & Lỗi Đăng Nhập Tài Khoản (Milestone P159)

Created: 2026-11-02T17:05:00+07:00
Status: 🟡 In Progress / Planning

---

## 1. Bối Cảnh & Phân Tích Hiện Trạng Log Hệ Thống

### 1.1. Lỗi Tải Kho (Hugging Face Dynamic Asset Delivery)
- **Logcat thực tế**:
  ```log
  HuggingFaceAssetDownloader: Starting download for dict_qt2025 from https://huggingface.co/datasets/Drduc/Legadofork/resolve/main/dict/qt2025_pack.zip
  java.io.IOException: HTTP 401 khi tải gói dict_qt2025
  HuggingFaceAssetViewModel: Tải gói dict_qt2025 thất bại
  ```
- **Nguyên nhân cốt lõi**:
  1. Repository `Drduc/Legadofork` trên Hugging Face đang ở chế độ **`"private": true`**.
  2. Bất kỳ request tải tệp nào không có header `Authorization: Bearer <TOKEN>` đều bị Hugging Face Moon Server trả về **HTTP 401 Unauthorized**.
  3. Trong app, `AppConfig.hfDatasetToken` mặc định rỗng (`""`), dẫn đến `HuggingFaceAssetDownloader.kt` không đính kèm Bearer token.
  4. Máy phát triển có sẵn token `HF_TOKEN: hf_dop...` (đã test thử qua Python trả về ngay `HTTP 200 OK` dung lượng 17.9 MB), nhưng token này chưa được truyền vào `BuildConfig` hoặc tự động nạp vào app.

### 1.2. Lỗi Đăng Nhập (Google Sign-In / Supabase Auth)
- **Logcat thực tế**:
  ```log
  CredManSysService: starting executeGetCredential with callingPackage: com.drducbook.app.debug
  RemoteCredentialService: Remote provider response timed out for: ComponentInfo{com.google.android.gms...GoogleIdService}
  Auth.Api.Credentials: [GetGoogleIdOperation] Operation failed... Timed out
  ```
- **Nguyên nhân cốt lõi**:
  1. Đăng nhập Google dùng `CredentialManager` của Android. Trên môi trường máy giả lập (LDPlayer/MuMu/Android Emulator) hoặc máy chưa đăng nhập Google Account, `GoogleIdService` bị treo hoặc timeout sau 10–15 giây.
  2. Fallback sang trình duyệt (`GoogleCredentialBridge.openBrowserFallback`) hiện chỉ bắn `Intent(ACTION_VIEW)` chung chung, dễ bị chặn hoặc không kích hoạt lại ứng dụng qua custom scheme `drducbook://auth/callback` nếu trình duyệt mặc định trên máy giả lập không hỗ trợ.
  3. Chứng chỉ debug keystore có mã SHA-1 (`45:EF:05:67:37:FC:3C:F6:94:BB:AF:53:A1:87:5C:5D:EB:0D:E2:3E`) cần được đảm bảo đã ánh xạ đúng với Google Cloud OAuth Client ID (`<GOOGLE_AUTH_CLIENT_ID>`).
  4. Người dùng chưa có tùy chọn đăng nhập linh hoạt (Email / Mật khẩu / OTP Supabase trực tiếp) ngay trên giao diện khi Google Sign-In bị lỗi môi trường.

---

## 2. Giải Pháp Toàn Diện

```mermaid
flowchart TD
    subgraph S1["1. Sửa Lỗi Tải Kho (Asset Delivery)"]
        S1_1["Đổi visibility repo Drduc/Legadofork sang Public<br/>HOẶC tự động nhúng HF_TOKEN vào BuildConfig"]
        S1_2["AppConfig.hfDatasetToken nạp fallback từ BuildConfig.HF_DATASET_TOKEN"]
        S1_3["Bổ sung hướng dẫn & UI cảnh báo rõ ràng khi gặp HTTP 401"]
    end

    subgraph S2["2. Sửa Lỗi Đăng Nhập (Auth & Google Sign-In)"]
        S2_1["Bổ sung Chrome Custom Tabs cho OAuth Fallback"]
        S2_2["Rút ngắn timeout CredentialManager (3s) để fallback ngay"]
        S2_3["Tích hợp Form Đăng nhập Email/Mật khẩu tiện lợi trên AccountScreen"]
        S2_4["Cập nhật & kiểm tra SHA-1 Google Cloud OAuth Client"]
    end
```

---

## 3. Lộ Trình Phân Kỳ Triển Khai (Phases)

| Phase | Tên Giai Đoạn | Mục Tiêu & Công Việc Chính | Trạng Thái |
| :--- | :--- | :--- | :---: |
| **P159-01** | **Khắc Phục Lỗi Tải Kho (HF Token & HTTP 401)** | - Bổ sung `HF_DATASET_TOKEN` vào `build.gradle.kts` từ `local.properties` hoặc môi trường.<br/>- Cho phép `AppConfig.hfDatasetToken` tự động nạp fallback token.<br/>- Đổi quyền dataset repo `Drduc/Legadofork` sang Public hoặc cấu hình Bearer Auth thông minh. | ⬜ PENDING |
| **P159-02** | **Tối Ưu Hóa Trình Tải On-Demand & Báo Lỗi UI** | - Thêm cơ chế tự động thử lại với Fallback Token nếu nhận mã HTTP 401.<br/>- Hiển thị thông báo thân thiện: nếu thiếu token thì hướng dẫn người dùng nhập nhanh hoặc mở dialog cấu hình. | ⬜ PENDING |
| **P159-03** | **Khắc Phục Lỗi Đăng Nhập Google (Timeout & Custom Tabs Fallback)** | - Thêm timeout bảo vệ (3000ms) cho `CredentialManager.getCredential`.<br/>- Sử dụng Chrome Custom Tabs thay vì `ACTION_VIEW` trôi nổi để tự động hứng deep link callback `drducbook://auth/callback`.<br/>- Xử lý mượt mà khi chạy trên máy giả lập không có Google Play Services. | ⬜ PENDING |
| **P159-04** | **Bổ Sung Giao Diện Đăng Nhập Email / Mật Khẩu Supabase Trực Tiếp** | - Thêm tabs chuyển đổi trực quan: "Google" và "Email & Mật khẩu" trên `AccountScreen.kt`.<br/>- Cho phép người dùng đăng ký / đăng nhập ngay tài khoản Supabase kể cả khi Google Play Services bị lỗi. | ⬜ PENDING |
| **P159-05** | **Unit Tests, Build & Xác Minh Trực Tiếp Trên Emulator** | - Viết unit test cho cơ chế Auth Fallback và HF Token Resolver.<br/>- Build APK Debug và test trực tiếp thao tác Tải gói `dict_qt2025` và Đăng nhập trên `emulator-5554`. | ⬜ PENDING |

---

## 4. Test Criteria & Nghiệm Thu

1. **Tải Kho Thành Công**:
   - Mở màn hình "Gói dữ liệu ngoại tuyến (Hugging Face Hub)".
   - Bấm tải `dict_qt2025` -> Tải thành công 100%, không còn mã lỗi HTTP 401.
2. **Đăng Nhập Thành Công**:
   - Bấm "Đăng nhập bằng Google" -> Nếu thiết bị giả lập không có Google Id, tự động chuyển Chrome Custom Tabs mở trang Google OAuth và callback về app.
   - Nhập Email / Mật khẩu -> Đăng nhập thành công và lưu phiên làm việc an toàn với Supabase.
3. **Biên Dịch & Kiểm Thử**:
   - `compileAppDebugKotlin` và Unit Test đều đạt 100% BUILD SUCCESSFUL.
