# PHASE 01 — AVATAR TRONG SUỐT & STICKY HEADER TRÊN TAB KHÁM PHÁ

> **Mục tiêu:**
> 1. Xóa bỏ hoàn toàn viền vuông/nền đục quanh avatar nguồn sách trên thanh Khám phá, đảm bảo bo tròn hoàn hảo (`CircleShape`) và trong suốt (`Color.Transparent`).
> 2. Đưa hàng danh mục (`urlKinds`) và icon avatar nguồn sách ra khỏi danh sách cuộn (`LazyVerticalGrid`), đặt làm Sticky/Pinned Header luôn cố định ở trên cùng khi người dùng cuộn xem truyện.

---

## 1. PHÂN TÍCH HIỆN TRẠNG & NGUYÊN NHÂN

### A. Viền đục che phủ avatar
- Trong `ExploreScreen.kt:727`:
  ```kotlin
  Surface(
      onClick = onClick,
      shape = CircleShape,
      color = LegadoTheme.colorScheme.surfaceVariant, // <-- Gây nền xám đục
      tonalElevation = 2.dp,                          // <-- Gây bóng mờ vuông ở một số theme
      modifier = modifier.size(40.dp),
  )
  ```
- Trong `BookSourceSelectSheet.kt:338` (`BookSourceAvatar`):
  ```kotlin
  AsyncImage(
      model = iconFile,
      contentDescription = displayName,
      contentScale = ContentScale.Crop,
      modifier = modifier.clip(RoundedCornerShape(10.dp)), // <-- Ép bo góc 10dp vuông thay vì hình tròn!
  )
  ```
  Khi nút bên ngoài là tròn 40dp nhưng bên trong lại clip `RoundedCornerShape(10.dp)` với nền `surfaceVariant`, 4 góc của hình tròn bị lộ mảng xám vuông vức rất khó chịu.

### B. Thanh danh mục bị cuộn mất
- Trong `ExploreScreen.kt:418-435`:
  Hàng danh mục (`urlKinds.forEach { FilterChip(...) }`) và nút `ExploreDiscoverySourceAvatarButton` được đặt trong:
  ```kotlin
  LazyVerticalGrid(...) {
      item(
          key = "kind-chips-and-source:${selectedSource.bookSourceUrl}",
          span = { GridItemSpan(maxLineSpan) },
      ) {
          Row(...) { ... }
      }
      ...
  }
  ```
  Vì nằm trong `item` đầu tiên của `LazyVerticalGrid`, khi người dùng vuốt lên để xem các cuốn sách bên dưới thì hàng danh mục và avatar nguồn bị đẩy trôi ra khỏi màn hình.

---

## 2. KẾ HOẠCH TRIỂN KHAI CHI TIẾT

### Bước 1: Chuẩn hóa `BookSourceAvatar`
- Mở rộng hàm `BookSourceAvatar` để chấp nhận tham số `shape: Shape = RoundedCornerShape(10.dp)`.
- Khi gọi từ `ExploreDiscoverySourceAvatarButton`, truyền `shape = CircleShape`.
- Hỗ trợ tải icon online cho nguồn Legado nếu có `source.bookSourceComment` hoặc `source.icon` (nếu có trường icon trong entity `BookSource`), kèm cơ chế fallback về chữ cái đầu tiên với nền bo tròn cùng hình dạng.

### Bước 2: Tinh chỉnh `ExploreDiscoverySourceAvatarButton`
- Đổi màu nền của `Surface` thành `Color.Transparent` (hoặc bề mặt hòa hợp với TopBar) và bỏ `tonalElevation` thừa.
- Thêm `clip(CircleShape)` trực tiếp vào `Surface`.
- Thêm viền mỏng tinh tế `border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))` để icon nổi bật trên mọi nền giao diện mà không bị đục.

### Bước 3: Đưa Hàng Danh Mục & Avatar Nguồn ra ngoài `LazyVerticalGrid` (Sticky Pinned Header)
- Tái cấu trúc layout trong `ExploreScreen.kt`:
  ```kotlin
  Column(modifier = Modifier.fillMaxSize()) {
      // ── Pinned Header: Luôn cố định trên cùng ──
      Surface(
          modifier = Modifier.fillMaxWidth(),
          color = LegadoTheme.colorScheme.surface,
          tonalElevation = 1.dp,
      ) {
          Row(
              modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 12.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
              // Row chứa các FilterChip cuộn ngang
              Row(
                  modifier = Modifier
                      .weight(1f)
                      .horizontalScroll(rememberScrollState()),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalAlignment = Alignment.CenterVertically,
              ) {
                  urlKinds.forEach { kind -> ... }
              }

              // Avatar nguồn tròn nhỏ bên phải
              ExploreDiscoverySourceAvatarButton(
                  source = selectedSource,
                  name = selectedSourceName,
                  onClick = { isSourceSheetVisible = true },
              )
          }
      }

      // ── Danh sách sách cuộn độc lập bên dưới ──
      LazyVerticalGrid(
          columns = GridCells.Fixed(3),
          state = previewGridState,
          modifier = Modifier.fillMaxSize(),
          contentPadding = adaptiveContentPadding(top = 4.dp, bottom = 120.dp),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
          // Bỏ item "kind-chips-and-source" khỏi grid
          gridItemsIndexed(...) { ... }
      }
  }
  ```

---

## 3. TIÊU CHÍ NGHIỆM THU (ACCEPTANCE CRITERIA)

1. [ ] Avatar nguồn sách trên tab Khám phá hiển thị tròn 100%, không còn bất kỳ góc vuông hay mảng màu đục nào xung quanh viền.
2. [ ] Khi cuộn danh sách truyện trong Khám phá xuống hàng chục cuốn sách, hàng FilterChip danh mục và avatar nguồn sách vẫn luôn ghim cố định ở đầu màn hình.
3. [ ] Bấm vào avatar nguồn sách mở `BookSourceSelectSheet` nhanh chóng, mượt mà.
