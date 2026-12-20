# Phase 04: Hoàn Thiện Tính Năng Reader, Theme SAF, Replace Help, Cronet & Web Pairing UX

- **Trạng thái:** ⬜ Pending
- **Phụ thuộc:** Không (có thể chạy độc lập sau Phase 01–03)

## 1. Mục Tiêu (Objective)
Dứt điểm toàn bộ các tính năng giao diện và hạ tầng mạng còn bỏ dở (`TODO` / half-wired) đã phát hiện qua kiểm toán mã nguồn: xuất/nhập ảnh nền chủ đề qua `content://` SAF URI, lưới chọn nhanh hình nền giấy đọc sách từ `assets/bg/`, hộp thoại trợ giúp cú pháp Quy tắc thay thế (`ReplaceRuleScreen`), đồng bộ hóa an toàn `CronetCoroutineInterceptor.waitForDone`, và thông báo thời gian khóa `429 Retry-After` thân thiện trên giao diện Web từ xa (`modules/web/`).

## 2. Yêu Cầu Kỹ Thuật (Requirements)

### Functional
- [ ] **`ThemeImportExport.kt:171`:** Khi xuất chủ đề (Theme Export) mà ảnh nền ngày/đêm được lưu dưới dạng `content://` URI, đọc byte stream qua `appCtx.contentResolver.openInputStream(Uri.parse(path))` (có giới hạn kích thước an toàn ≤ 15 MB tránh OOM) và mã hóa Base64 đầy đủ thay vì trả về `null`.
- [ ] **`BgTextConfigSheet.kt:188`:** Hiển thị dải/lưới chọn nhanh hình nền dựng sẵn từ `assets/bg/` (nạp danh sách tên tệp bất đồng bộ trên `Dispatchers.IO` qua `produceState`, hiển thị thumbnail mượt qua Coil `file:///android_asset/bg/<name>`, chạm để áp dụng ngay cho chế độ Ngày/Đêm đang chỉnh).
- [ ] **`ReplaceRuleScreen.kt:371`:** Bấm mục **Trợ giúp (Help)** mở `AppModalBottomSheet` / `AppAlertDialog` hướng dẫn trực quan bằng tiếng Việt về cú pháp Quy tắc thay thế (Literal vs Regex, nhóm bắt `$1`, `$2`, tiền tố `@js:`, quy tắc phạm vi theo tên sách / URL nguồn, và thứ tự ưu tiên).
- [ ] **`CronetCoroutineInterceptor.kt:85`:** Thay `TODO("Not yet implemented")` trong `waitForDone(urlRequest)` bằng cơ chế chờ đồng bộ có timeout (`CompletableDeferred` / `CountDownLatch` gắn với `readTimeoutMillis`, tự gọi `urlRequest.cancel()` khi hết giờ hoặc bị interrupt) để không bao giờ ném `NotImplementedError` lúc runtime.
- [ ] **Web Frontend (`modules/web/src/App.vue` & `api/`):** Hiển thị thông báo tiếng Việt rõ ràng kèm đồng hồ đếm ngược số giây còn lại từ header `Retry-After` khi nhập sai mã Pairing quá 5 lần (`HTTP 429`), và tự mở lại khung Pairing khi WebSocket debug/search bị từ chối phiên (`1008` / `401`).

### Non-Functional
- [ ] Không thực hiện bất kỳ thao tác đọc `AssetManager.list("bg")` hay `contentResolver.openInputStream` nào trên Main Thread.
- [ ] Nếu `modules/web/src/` thay đổi, build lại bundle tĩnh vào `app/src/main/assets/web/vue/` (qua `pnpm build` nếu môi trường có `pnpm`, hoặc cập nhật đồng bộ và xác nhận asset).

## 3. Các Bước Triển Khai (Implementation Steps)
1. [ ] Sửa `app/src/main/java/io/legado/app/help/config/ThemeImportExport.kt` (dòng 167–180):
   - Tách hàm `readThemeAssetBytes(context: Context, path: String, maxBytes: Int = 15 * 1024 * 1024): ByteArray?` hỗ trợ cả `content://`, `file://`, `assets/` và đường dẫn tệp thường.
2. [ ] Hoàn thiện lưới chọn ảnh nền asset trong `app/src/main/java/io/legado/app/ui/book/read/sheet/BgTextConfigSheet.kt` (dòng 188):
   - Dùng `produceState<ImmutableList<String>>(persistentListOf())` chạy trên `Dispatchers.IO` để liệt kê `context.assets.list("bg")`.
   - Khi danh sách không rỗng, render `LazyRow` các thẻ thumbnail bo góc có viền nổi bật cho ảnh đang chọn, bấm vào gửi `ReadBookIntent.UpdateConfig(ConfigUpdate.BgAsset(assetName))` (hoặc intent cập nhật ảnh nền tương ứng có sẵn trong `ReadBookViewModel`).
3. [ ] Hoàn thiện hộp thoại Trợ giúp trong `app/src/main/java/io/legado/app/ui/replace/ReplaceRuleScreen.kt` (dòng 371):
   - Bổ sung state `showHelpSheet` và composable `ReplaceRuleHelpSheet` trình bày súc tích cú pháp + ví dụ mẫu có nút sao chép nhanh; đồng thời xóa comment dead-TODO tại `ThemeConfigScreen.kt:404`.
4. [ ] Sửa `app/src/main/java/io/legado/app/lib/cronet/CronetCoroutineInterceptor.kt`:
   - Triển khai `CountDownLatch(1)` / kết quả nguyên tử trong `AbsCallBack` hoặc `CronetCoroutineInterceptor` để `waitForDone` chờ hoàn tất an toàn với timeout, đồng thời đảm bảo `onSuccess` / `onError` giải phóng latch trong mọi nhánh.
5. [ ] Nâng cấp xử lý lỗi `429 Retry-After` và mất phiên WebSocket trong `modules/web/src/App.vue` & `modules/web/src/api/`:
   - Đọc header `retry-after` từ phản hồi `429` khi gọi exchange pairing code để hiển thị `"Nhập sai quá số lần cho phép. Vui lòng thử lại sau X giây."`.
6. [ ] Biên dịch cập nhật `modules/web` → `app/src/main/assets/web/vue` (kiểm tra `pnpm` trên máy và đồng bộ bundle).
7. [ ] Viết unit tests cho `ThemeImportExport` (`content://` + giới hạn dung lượng) và `CronetCoroutineInterceptor` timeout/cancellation.
8. [ ] Kiểm tra biên dịch `:app:compileAppDebugKotlin` 0 lỗi.

## 4. Danh Sách Tệp Tạo Mới / Chỉnh Sửa (Files to Create/Modify)
- `app/src/main/java/io/legado/app/help/config/ThemeImportExport.kt` — Hỗ trợ xuất ảnh nền `content://` URI an toàn
- `app/src/main/java/io/legado/app/ui/book/read/sheet/BgTextConfigSheet.kt` — Lưới chọn ảnh nền đọc sách từ `assets/bg/`
- `app/src/main/java/io/legado/app/ui/replace/ReplaceRuleScreen.kt` — Hộp thoại/sheet Trợ giúp Quy tắc thay thế
- `app/src/main/java/io/legado/app/lib/cronet/CronetCoroutineInterceptor.kt` — Hoàn thiện `waitForDone` không còn `TODO()`
- `modules/web/src/App.vue` (& `app/src/main/assets/web/vue/`) — Hiển thị đếm ngược `429 Retry-After` khi khóa Pairing
- `app/src/test/java/io/legado/app/help/config/ThemeImportExportTest.kt` — Unit tests cho đọc `content://` URI & giới hạn kích thước

## 5. Tiêu Chí Kiểm Thử (Test Criteria)
- [ ] `ThemeImportExportTest` xác nhận xuất chủ đề với ảnh nền `content://` tạo chuỗi Base64 khớp byte gốc và từ chối an toàn tệp vượt quá ngưỡng giới hạn mà không văng crash.
- [ ] Không còn bất kỳ lệnh `TODO("Not yet implemented")` hay nút bấm rỗng `/*TODO*/ dismiss()` nào trong `app/src/main/java/`.

---
Next Phase: [phase-05-cultivation-game-persistence-and-workspace-toggle.md](phase-05-cultivation-game-persistence-and-workspace-toggle.md)
