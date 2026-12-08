# Phase 01: Sửa Lỗi Lưu Token ChatGPT Web & Đồng Bộ Account Pool

Status: ⬜ Pending
Dependencies: None

## Objective
Khắc phục triệt để lỗi khi người dùng dán Access Token ChatGPT (hoặc các Web Provider khác) vào WebLoginSheet, bấm "Áp dụng & Lưu" nhưng hệ thống không lưu token, không cập nhật Room DB và UI vẫn hiển thị "thiếu credential".

## Root Cause Analysis
1. `AiRouterIntent.WebLoginComplete(cookieString, isAddingAccount)` chỉ truyền 2 tham số, thiếu `protocol` hoặc `providerProfileId`.
2. Trong `AiRouterViewModel.completeWebLogin`:
   - Hàm đọc `val currentEditor = (_uiState.value.editor as? AiRouterEditor.ProviderConfig)`.
   - Khi người dùng bấm "Đăng nhập Web" trực tiếp từ thẻ provider ngoài màn hình Web AI (không mở editor), `currentEditor` bằng `null`.
   - Biến `providerProfileId` rơi vào `?: return` tại dòng 357, làm hàm thoát đột ngột mà không ghi log, không lưu vào DB và không có phản hồi nào cho người dùng.
3. Trong `WebLoginSheet.kt`:
   - Khi bấm "Áp dụng & Lưu" ở Tab 1 với Direct JWT, callback `onLoginSuccess(directJwt, addingAsNewAccount)` được gọi nhưng không gọi `onDismissRequest()`, khiến người dùng nghĩ rằng nút bấm bị đơ.
4. Token chưa được đồng bộ vào `AiAccountPoolManager.upsertAccount(protocol, UpstreamAccount(...))`.

## Implementation Steps
1. **Cập nhật Intent & Callback**:
   - Mở rộng `AiRouterIntent.WebLoginComplete(cookieString: String, protocol: String, isAddingAccount: Boolean)`.
   - Trong `AiRouterScreen.kt`, truyền đúng `protocol` từ `webLoginTarget` vào intent.
2. **Xử lý lưu khi `editor == null` trong `AiRouterViewModel`**:
   - Nếu `currentEditor == null`, tìm kiếm `AiProviderProfile` tương ứng với `protocol` (hoặc khởi tạo tự động nếu chưa có bản ghi trong DB).
   - Lưu `AiCredentialDraft` vào Room database qua `routerGateway.saveCredential`.
   - Đồng thời thêm tài khoản trực tiếp vào `AiAccountPoolManager.upsertAccount(protocol, UpstreamAccount(providerId = protocol, credential = cookieString, label = label))`.
   - Emit effect `ShowMessage("Đã lưu tài khoản vào pool thành công")`.
3. **Cập nhật UI WebLoginSheet**:
   - Đảm bảo khi bấm "Áp dụng & Lưu" ở Tab 1: gọi `onDismissRequest()` để tự động đóng sheet sau khi lưu.
   - Thêm cờ loading nhẹ và thông báo phản hồi.
4. **Cập nhật trạng thái tức thời trên màn hình**:
   - State `credentials` và `providers` cập nhật ngay lập tức, chuyển trạng thái badge từ "thiếu credential" sang 🟢 "Sẵn sàng".

## Files to Create/Modify
- `app/src/main/java/io/legado/app/ui/ai/router/AiRouterContract.kt` - Bổ sung `protocol` vào `WebLoginComplete`
- `app/src/main/java/io/legado/app/ui/ai/router/AiRouterViewModel.kt` - Sửa logic `completeWebLogin` xử lý khi `editor == null`
- `app/src/main/java/io/legado/app/ui/ai/router/WebLoginSheet.kt` - Đóng sheet và phản hồi khi lưu
- `app/src/main/java/io/legado/app/ui/ai/router/AiRouterScreen.kt` - Truyền `protocol` vào `WebLoginComplete`

## Test Criteria
- [ ] Dán JWT Access Token vào Tab 1 của ChatGPT Web, bấm "Áp dụng & Lưu" -> Sheet tự động đóng, hiển thị Toast "Đã lưu tài khoản vào pool thành công".
- [ ] Thẻ ChatGPT Web lập tức đổi trạng thái sang 🟢 "Sẵn sàng" thay vì "thiếu credential".
- [ ] Mở "Quản lý Pool" của ChatGPT Web thấy tài khoản mới xuất hiện và sẵn sàng hoạt động.
- [ ] Gọi thử nghiệm test chat hoặc translation với ChatGPT Web thành công.
