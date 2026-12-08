# Phase 02: Tối Ưu Giao Diện Màn Hình Khám Phá (Explore Screen UI) & Hộp Thoại Chọn Nguồn Sách Chuẩn VBook

Status: ⬜ Pending  
Dependencies: Phase 01  
Estimated Time: 1 session  

---

## 1. Mục Tiêu & Vấn Đề Thực Tế (Phân Tích Từ Ảnh media_1792086074419_e6b227e6.png)

Màn hình Khám phá hiện tại đang gặp 4 điểm trừ lớn về trải nghiệm người dùng (UX/UI):
1. **Tiêu đề TopAppBar bị co giật/cắt chữ ("Khám ..."):**
   - Hàng TopAppBar nhồi nhét quá nhiều nút hành động (Nút Tìm kiếm, Trình duyệt Web, AI Router, Cài đặt Dịch, Đổi nguồn, Menu 3 chấm) khiến không gian hiển thị tiêu đề bị ép hẹp lại, làm từ `"Khám phá"` bị cắt ngắn thành `"Khám ..."`.
2. **Header nguồn sách hiển thị chuỗi URL plugin thô và rườm rà:**
   - Dưới tên nguồn xuất hiện dòng văn bản thô: `vbook://plugin/cc5cf16b2f4945aa4e417801...` gây mất thẩm mỹ, chiếm dụng diện tích hiển thị danh sách sách bên dưới.
3. **Thiếu Avatar / Icon nhận diện thương hiệu nguồn sách:**
   - Nguồn sách chỉ là một ô chữ đơn điệu, không có hình ảnh đại diện (icon VBook plugin hay favicon của trang web truyện).
4. **Hộp thoại chọn nguồn sách còn đơn sơ:**
   - Khi có nhiều nguồn (hàng chục đến hàng trăm nguồn sách VBook / Web), việc cuộn danh sách chọn nguồn rất mất thời gian vì thiếu thanh tìm kiếm và bộ lọc theo nhóm.

---

## 2. Thiết Kế Chi Tiết & Giải Pháp Kỹ Thuật

### 2.1. Tinh Gọn TopAppBar (`ExploreScreen.kt`)
* **Bố cục mới:**
  - Tiêu đề chính: `"Khám phá"` (cỡ chữ TitleLarge / HeadlineSmall, in đậm).
  - Tiêu đề phụ (Subtitle): Tên nguồn hiện tại hoặc trạng thái (ví dụ: `69shu • Đang hoạt động`).
  - Nút hành động cố định trên TopBar (chỉ giữ 2 nút quan trọng nhất):
    1. `IconButton` Tìm kiếm nguồn / Tìm sách toàn cục (`AppIcons.Search`).
    2. `IconButton` Menu mở rộng (`AppIcons.MoreVert`).
  - Di chuyển các tính năng phụ trợ (Mở trình duyệt nguồn, Cài đặt AI Router, Cài đặt Dịch) vào bên trong Menu mở rộng (DropdownMenu).
  * 🎯 **Kết quả:** Tiêu đề `"Khám phá"` hiển thị đầy đủ 100%, thoáng đãng trên mọi kích thước màn hình điện thoại.

### 2.2. Thiết Kế Lại Thẻ Thông Tin Nguồn (`ExploreSourceCard`)
* **Avatar Nguồn Sách (48dp x 48dp, bo góc mềm mại Circle hoặc Squircle):**
  - **Với nguồn VBook:**
    + Tìm file icon tại thư mục plugin nội bộ: `File(context.filesDir, "vbook_plugins/${source.pluginId}/icon.png")`.
    + Hoặc đọc URL icon từ manifest của plugin. Nạp qua Coil `AsyncImage`.
  - **Với nguồn Web BookSource:**
    + Trích xuất hostname từ `bookSourceUrl` (ví dụ: `69shu.me`) và tải favicon hoặc sử dụng Letter Avatar sinh động (vòng tròn nền gradient kèm 2 chữ cái đầu viết hoa của tên nguồn).
  - **Huy hiệu nhỏ góc dưới (Badge):** Hiển thị nhãn nhỏ `"VBook"` (màu tím/xanh ngọc) hoặc `"Web"` (màu xanh dương) để người đọc nhận biết ngay loại nguồn.
* **Thông tin Nguồn Tinh Gọn:**
  - Dòng 1: Tên nguồn sách (`source.bookSourceName`) kiểu chữ `titleMedium`, màu chữ nổi bật.
  - Dòng 2: Domain hoặc Nhóm nguồn (`69shu.me • Nhóm: VBook Extensions`), bỏ hoàn toàn raw URL `vbook://plugin/...`.
* **Tương tác nhanh:** Chạm vào bất kỳ vị trí nào trên thẻ nguồn sẽ mở ngay `BookSourceSelectSheet`. Nút icon đổi nguồn (`SwapHoriz`) ở cạnh phải tạo điểm nhấn rõ ràng.

### 2.3. Xây Dựng `BookSourceSelectSheet.kt` (ModalBottomSheet Chọn Nguồn Đỉnh Cao)
* **Thanh Tìm Kiếm Nhanh (Search Bar Sticky ở trên cùng):**
  - `OutlinedTextField` bo tròn với placeholder: *"Tìm kiếm nguồn sách theo tên, nhóm, URL..."*.
  - Tự động lọc real-time danh sách nguồn khi người dùng gõ phím.
* **Hàng Chip Lọc Nhóm (Horizontal Scrollable Chips):**
  - Tự động trích xuất tất cả các nhóm nguồn có trong máy: `Tất cả`, `VBook Extensions`, `Web Sources`, các nhóm tùy chỉnh (`Convert`, `Dịch`, `Ngôn tình`...).
  - Bấm vào chip để lọc nguồn tức thì.
* **Danh Sách Nguồn (`LazyColumn`):**
  - Mỗi hàng nguồn sách gồm:
    + Avatar nguồn (có icon VBook/Web).
    + Tên nguồn + Số lượng khám phá có sẵn.
    + Nhãn nhóm nguồn.
    + Biểu tượng dấu tick (`CheckCircle`) nếu là nguồn hiện tại đang được chọn.
  - Bấm chọn nguồn: Tự động cập nhật `currentSource`, kích hoạt nạp danh mục khám phá mới và đóng BottomSheet mượt mà.

---

## 3. Danh Sách Files Cần Sửa Đổi & Tạo Mới

- `app/src/main/java/io/legado/app/ui/main/explore/ExploreScreen.kt` (Tinh gọn TopBar & tích hợp SourceCard mới)
- `app/src/main/java/io/legado/app/ui/main/explore/ExploreViewModel.kt` (Quản lý state tìm kiếm & nhóm lọc)
- `app/src/main/java/io/legado/app/ui/main/explore/ExploreContract.kt` (Bổ sung Intent & UiState cho Sheet chọn nguồn)
- `app/src/main/java/io/legado/app/ui/widget/components/explore/BookSourceSelectSheet.kt` (Tạo mới Composable Sheet)

---

## 4. Tiêu Chí Nghiệm Thu
- [ ] Tiêu đề trên cùng hiển thị trọn vẹn chữ `"Khám phá"`, không còn bị cắt thành `"Khám ..."`.
- [ ] Header nguồn sách hiển thị icon/avatar VBook sắc nét, không còn xuất hiện dòng URL `vbook://plugin/...`.
- [ ] Bấm vào thẻ nguồn mở ra `BookSourceSelectSheet` nhanh chóng.
- [ ] Thanh tìm kiếm và các chip lọc nhóm hoạt động mượt mà, lọc chính xác khi có hàng trăm nguồn.
- [ ] Chọn nguồn mới cập nhật ngay lập tức giao diện Khám phá.
