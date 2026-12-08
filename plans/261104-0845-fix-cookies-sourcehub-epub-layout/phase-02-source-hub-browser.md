# Phase 02: Tính Năng Mở Kho Nguồn Trực Tuyến Bằng Trình Duyệt Ngoài

## 1. Phân Tích Nguyên Nhân Gốc (Root Cause)
1. **Thiếu Action Mở Trình Duyệt Trên `BookSourceHubScreen.kt`:**
   - Trong `GlassMediumFlexibleTopAppBar`, chỉ có nút Refresh và Back.
   - Hoàn toàn không có nút hoặc menu để mở kho nguồn trên trình duyệt Chrome/mặc định của máy.
   - Khi mạng Việt Nam bị chậm hoặc YCKCEO / GitHub bị chặn DNS/timeout, người dùng hoàn toàn bị "kẹt", không có cách nào bấm ra trình duyệt để xem hoặc tải nguồn.
2. **Không Có Action Trên Màn Hình Báo Lỗi Mạng:**
   - Khi gặp lỗi "Không thể kết nối máy chủ YCKCEO", màn hình chỉ hiển thị nút "Thử lại" và "Kho Miêu Công Tử", không cho người dùng mở website nguồn trực tiếp bằng trình duyệt ngoài để kiểm tra.
3. **Thẻ Nguồn Cá Nhân Không Có Lối Mở URL:**
   - Mỗi nguồn truyện có `originUrl` hoặc repository URL, nhưng không có nút icon mở trang web nguồn đó.
4. **`BookSourceActivity` (Màn hình Quản Lý Nguồn Sách) Bị Cô Lập:**
   - Menu `menu_import_onLine` chỉ bật dialog `EditText` nhập URL, không có liên kết trực tiếp mở Kho nguồn trực tuyến hoặc mở website tìm nguồn.

---

## 2. Kế Hoạch Triển Khai Chi Tiết

### Bước 1: Thêm Action Mở Trình Duyệt Trên TopAppBar `BookSourceHubScreen.kt`
- Thêm `TopBarActionButton` với `Icons.Default.OpenInBrowser` trên thanh tiêu đề:
  ```kotlin
  TopBarActionButton(
      imageVector = Icons.Default.OpenInBrowser,
      contentDescription = stringResource(R.string.open_in_browser),
      onClick = {
          val url = when (state.currentTab) {
              BookSourceHubTab.YCKCEO -> "https://www.yckceo.com/yuedu/shuyuan/index.html"
              BookSourceHubTab.MIAOGONGZI -> "https://github.com/mgz0227/yuedushuyuan"
              BookSourceHubTab.VBOOK -> "https://github.com/vbook-community"
          }
          context.openUrl(url)
      }
  )
  ```

### Bước 2: Bổ Sung Nút Mở Trình Duyệt Khi Lỗi Kết Nối
- Trong Card hiển thị lỗi của Yckceo và MiaoGongZi:
  - Thêm nút OutlinedButton `Mở trên trình duyệt ngoài` (`Icons.Default.OpenInBrowser`) gọi `context.openUrl(url)`.

### Bước 3: Hỗ Trợ Mở Trang Web Nguồn Trên Từng Thẻ Nguồn
- Trên `YckceoSourceCard`, `MiaoGongZiCollectionCard`, `VbookSourceCard`:
  - Thêm một nút phụ hoặc cho phép click vào URL để mở website gốc của nguồn bằng trình duyệt ngoài (`context.openUrl(item.originUrl)`).

### Bước 4: Thêm Lối Dẫn Từ Menu Quản Lý Nguồn Sách (`BookSourceActivity.kt`)
- Trong `showImportDialog()` hoặc trong menu `book_source.xml`:
  - Bổ sung nút "Kho nguồn trực tuyến" để chuyển hướng ngay tới màn hình `MainRouteBookSourceHub` hoặc mở trình duyệt ngoài nếu người dùng yêu cầu.
