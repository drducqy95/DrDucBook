# PHASE 04 — THU GỌN THANH ĐIỀU KHIỂN CUỐI MÀN HÌNH ĐỌC TO (AUDIOBOOK)

> **Mục tiêu:**
> 1. Thu gọn kích thước và căn chỉnh lại 5 nút chức năng ở dòng cuối giao diện Audiobook/Đọc to (`ReadAloudSheet.kt`).
> 2. Đảm bảo hiển thị đầy đủ 100% tất cả các nút (Menu chính, Mục lục, Chế độ sách nói, Chạy nền, Cài đặt) trên mọi kích thước màn hình thiết bị thật mà không bị tràn hay che mất mục Cài đặt.

---

## 1. PHÂN TÍCH HIỆN TRẠNG & NGUYÊN NHÂN

- Trong `ReadAloudSheet.kt:220-273`:
  ```kotlin
  Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceEvenly,
  ) {
      ActionButton(icon = Icons.Default.Menu, label = stringResource(R.string.main_menu), onClick = onOpenMainMenu)
      ActionButton(icon = Icons.AutoMirrored.Filled.List, label = stringResource(R.string.chapter_list), onClick = onOpenChapterList)
      ActionButton(icon = Icons.Default.Headphones, label = stringResource(R.string.audiobook_mode), onClick = onOpenAudiobookMode)
      ActionButton(icon = Icons.Default.VisibilityOff, label = stringResource(R.string.to_backstage), onClick = onGoToBackground)
      ActionButton(icon = Icons.Default.Settings, label = stringResource(R.string.setting), onClick = onShowReadAloudConfig)
  }
  ```
- Hàm `ActionButton`:
  ```kotlin
  @Composable
  private fun ActionButton(icon: ImageVector, label: String, onClick: () -> Unit) {
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
          MediumTonalButton(onClick = onClick, icon = icon, contentDescription = label)
          Spacer(Modifier.height(4.dp))
          Text(text = label, style = MaterialTheme.typography.labelSmall)
      }
  }
  ```
- **Vấn đề trên thiết bị thật:**
  - `MediumTonalButton` có padding và kích thước tối thiểu lớn (khoảng 52-56dp).
  - Chuỗi văn bản tiếng Việt "Chế độ sách nói" khá dài.
  - Không có `Modifier.weight(1f)` cho mỗi nút, dẫn đến tổng chiều rộng 5 nút vượt quá chiều rộng màn hình (thường là 360-390dp trên điện thoại chuẩn).
  - Nút thứ 5 ("Cài đặt") bị đẩy ra ngoài mép màn hình bên phải, người dùng không thể nhìn thấy hoặc chỉ bấm được một phần.

---

## 2. KẾ HOẠCH TRIỂN KHAI CHI TIẾT

### Bước 1: Tối ưu hóa layout `ActionButton` với tỷ lệ linh hoạt
- Truyền `modifier: Modifier = Modifier` vào `ActionButton`.
- Trong `Row`, bọc hoặc gán `Modifier.weight(1f)` cho cả 5 nút:
  ```kotlin
  Row(
      modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 4.dp),
      horizontalArrangement = Arrangement.spacedBy(4.dp),
      verticalAlignment = Alignment.CenterVertically,
  ) {
      ActionButton(
          icon = Icons.Default.Menu,
          label = stringResource(R.string.main_menu),
          onClick = onOpenMainMenu,
          modifier = Modifier.weight(1f),
      )
      ...
  }
  ```

### Bước 2: Thay thế nút bấm bằng Compact Tonal Button
- Thay thế `MediumTonalButton` bằng nút bo tròn nhỏ gọn (`SmallTonalButton` hoặc `Surface` tròn kích thước 40.dp x 40.dp với icon 20.dp).
- Giúp khoảng cách giữa các nút rộng rãi, thanh thoát.

### Bước 3: Đảm bảo nhãn chữ không vỡ hàng
- Cho phần nhãn Text bên dưới:
  ```kotlin
  Text(
      text = label,
      style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      textAlign = TextAlign.Center,
      modifier = Modifier.fillMaxWidth(),
  )
  ```
- Rút gọn nhãn hiển thị nếu cần (ví dụ "Sách nói" thay vì "Chế độ sách nói" trong ngữ cảnh thanh điều khiển đọc to, trong khi contentDescription vẫn giữ nguyên đầy đủ để hỗ trợ Accessibility).

---

## 3. TIÊU CHÍ NGHIỆM THU (ACCEPTANCE CRITERIA)

1. [ ] Cả 5 nút chức năng hiển thị đầy đủ, cân đối, đẹp mắt trên mọi thiết bị (từ màn hình 360dp đến máy tính bảng).
2. [ ] Nút "Cài đặt" hiển thị nguyên vẹn 100%, không bị che khuất hay tràn mép màn hình.
3. [ ] Nhãn văn bản dưới từng icon hiển thị rõ ràng, không bị nhảy dòng kỳ quặc hay vỡ layout.
