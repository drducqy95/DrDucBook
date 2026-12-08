# PHASE 03 — ICON NGUỒN TRỰC TUYẾN & TÌM KIẾM TRONG KHO VBOOK

> **Mục tiêu:**
> 1. Hiển thị đầy đủ icon trực quan của từng nguồn sách trong Kho nguồn trực tuyến (`BookSourceHubScreen`): Cả nguồn Legado (Yckceo/MiaoGongZi) và VBook.
> 2. Bổ sung tính năng Tìm kiếm (`SearchBar`) cho tab Kho nguồn VBook, cho phép tìm lọc nhanh theo tên nguồn, tác giả, mô tả hoặc tag.

---

## 1. PHÂN TÍCH HIỆN TRẠNG & NGUYÊN NHÂN

### A. Thiếu icon nguồn trực quan
- Trong `YckceoSourceCard` (`BookSourceHubScreen.kt:448`):
  Icon chỉ là biểu tượng mặc định `Icons.Default.Language` hoặc `Icons.Default.Check` trong một hình tròn màu. Ứng dụng chưa hiển thị logo/favicon thực tế của website nguồn truyện.
- Trong `VbookTabContent` (`BookSourceHubScreen.kt:707`):
  Card của từng plugin VBook không hề có icon nào, chỉ có chữ tiêu đề và tác giả. Trong khi đó, mỗi plugin VBook từ kho `https://www.vbookext.me/api/plugin.json` đều có trường `icon` (URL ảnh đại diện của plugin, ví dụ `https://raw.githubusercontent.com/.../icon.png`).

### B. Thiếu ô tìm kiếm trong Kho VBook
- Tab Legado Yckceo có `SearchBar` cho phép tìm kiếm từ khóa.
- Tab VBook hoàn toàn thiếu ô `SearchBar`. Khi danh sách plugin VBook lên đến hàng chục nguồn, người dùng phải cuộn thủ công rất bất tiện.

---

## 2. KẾ HOẠCH TRIỂN KHAI CHI TIẾT

### Bước 1: Bổ sung Tìm kiếm cho Tab VBook
- Trong `BookSourceHubContract.kt`:
  - Thêm trường `vbookSearchQuery: String = ""` vào `BookSourceHubUiState`.
  - Thêm Intent `ChangeVbookSearchQuery(val query: String) : BookSourceHubIntent`.
- Trong `BookSourceHubViewModel.kt`:
  - Xử lý intent `ChangeVbookSearchQuery`: Cập nhật `_uiState`.
- Trong `BookSourceHubScreen.kt` (`VbookTabContent`):
  - Thêm `item(key = "vbook_search_bar")` vào đầu `LazyColumn`.
  - Render `SearchBar` tương tự như tab Yckceo, liên kết với `state.vbookSearchQuery`.
  - Lọc danh sách `state.vbookSources` dựa trên `vbookSearchQuery` (so khớp không phân biệt hoa thường với `name`, `author`, `description`, `pluginId`).

### Bước 2: Hiển thị Icon Nguồn Thực Tế cho VBook
- Trong `VbookTabContent` / `VbookSourceCard`:
  - Thêm component `OnlineSourceAvatar`:
    - Sử dụng `AsyncImage` (Coil) để tải ảnh từ URL `item.icon`.
    - Thêm hình nền bo tròn `CircleShape` hoặc `RoundedCornerShape(8.dp)` với kích thước 40dp x 40dp.
    - Fallback: Nếu không có ảnh hoặc tải lỗi, hiển thị 2 chữ cái đầu của tên nguồn với màu nền ngẫu nhiên theo hash (`displayName.hashCode()`), tương tự `BookSourceAvatar`.

### Bước 3: Hiển thị Icon/Favicon cho Nguồn Legado
- Trong `YckceoSourceCard`:
  - Thay thế `Box` chứa `Icons.Default.Language` bằng `OnlineSourceAvatar`:
    - Nếu item có trường icon hoặc trích xuất favicon từ `item.originUrl` (ví dụ `favicon.ico` hoặc thông qua Google Favicon service / Coil image loader).
    - Giữ lại huy hiệu dấu tích nhỏ (badge check) ở góc nếu nguồn đã được cài đặt (`isInstalled`).

---

## 3. TIÊU CHÍ NGHIỆM THU (ACCEPTANCE CRITERIA)

1. [ ] Cả tab Legado và tab VBook trong Kho nguồn trực tuyến đều hiển thị avatar/icon trực quan cho từng nguồn sách.
2. [ ] Nguồn có ảnh thì hiển thị ảnh sắc nét, nguồn không có ảnh thì hiển thị avatar chữ cái đầu bo tròn gọn gàng.
3. [ ] Tab VBook có ô tìm kiếm hoạt động mượt mà, gõ từ khóa là danh sách nguồn tự động lọc ngay lập tức.
