# PHASE 08 — TỐI ƯU TOÀN DIỆN UI, KIỂM THỬ ĐƠN VỊ & BUILD DEBUG APK

> **Mục tiêu:**
> 1. Rà soát và áp dụng tối ưu hiển thị vừa khung hình, tự động xuống dòng (`softWrap`), không vỡ chữ, không tràn layout trên toàn bộ các màn hình UI.
> 2. Viết và chạy bộ kiểm thử đơn vị (Unit Tests) tự động cho:
>    - Luận âm G2P & trích xuất audio buffer TTS Piper.
>    - Thuật toán phân tách từ & dấu câu trong dịch QT.
>    - Bộ lọc từ dừng Stop Words & tính toán sigmoid trong NER UIE-Micro.
> 3. Biên dịch Kotlin (`.\gradlew.bat :app:compileAppDebugKotlin`) đảm bảo 0 lỗi biên dịch.
> 4. Đóng gói bản build debug (`.\gradlew.bat assembleAppDebug`).
> 5. Cài đặt APK lên thiết bị LDPlayer (`emulator-5554`) và kiểm thử nghiệm thu trực quan.

---

## 1. RÀ SOÁT TỐI ƯU HIỂN THỊ TOÀN BỘ GIAO DIỆN UI

### A. Nguyên tắc thiết kế Responsive trong Jetpack Compose
1. **Không dùng chiều rộng cố định (`width(X.dp)`):**
   - Thay thế bằng `Modifier.fillMaxWidth()` kết hợp `padding` hợp lý, hoặc sử dụng `weight(1f)` khi đặt trong `Row`.
2. **Text không bao giờ bị cắt vỡ vụn:**
   - Kích hoạt `softWrap = true`.
   - Với các tiêu đề, đường dẫn, URL dài: cấu hình `maxLines = 1` hoặc `2` kết hợp `overflow = TextOverflow.Ellipsis`.
3. **Cột thông tin & Item danh sách (`ModelItemRow`, `BookSourceItem`, `ExploreGridItem`):**
   - Đảm bảo cột chứa văn bản có `Modifier.weight(1f)` để đẩy các nút hành động/icon trạng thái sang mép phải mà không gây co ép chữ.
4. **Dialogs & BottomSheets:**
   - Sử dụng `Modifier.navigationBarsPadding()` và `Modifier.imePadding()` để bàn phím và thanh điều hướng ảo không che khuất các nút xác nhận.

---

## 2. KẾ HOẠCH KIỂM THỬ ĐƠN VỊ (UNIT TESTS)

### Test Suite 1: `CascadingG2pFrontendTest.kt`
- Test từ tiếng Việt không dấu: `"xin"`, `"chao"`, `"cam"`, `"on"`.
- Đảm bảo từ tiếng Việt được định tuyến đúng vào nhánh ngữ âm tiếng Việt, không bị Tier 3b (English LTS) chuyển đổi thành phoneme tiếng Anh.
- Test câu có dấu: `"Xin chào bạn đọc"` $\to$ sinh danh sách ID âm vị hợp lệ.

### Test Suite 2: `QuickTranslationSpacingTest.kt`
- Test phân tách sau dấu ngoặc kép: `“Đi thôi!” hắn nói` $\to$ có dấu cách giữa `”` và `hắn`.
- Test phân tách trước dấu mở ngoặc: `hắn nói: “Ta hiểu”` $\to$ có dấu cách trước `“`.
- Test phân tách gạch đầu dòng thoại: `- Ta hiểu rồi` $\to$ có dấu cách sau `-`.
- Test số thập phân: `3.14` $\to$ không bị chèn dấu cách thành `3. 14`.
- Test dấu ba chấm: `Chờ một chút… hắn dừng lại` $\to$ có dấu cách sau `…`.

### Test Suite 3: `AnalyzeDownloadedEntitiesTest.kt` & `UieMicroTest.kt`
- Test bộ lọc Chinese Stop Words:
  - Cụm từ `"可以"`, `"什么"`, `"知道"`, `"因为"`, `"没有"`, `"的一"`, `"他在"` $\to$ bị chặn 100%, không xuất hiện trong danh sách thực thể.
- Test loại bỏ fallback `PERSON`:
  - Từ 2-4 ký tự thông thường không bị tự động gắn mác `PERSON`.
  - Tên nhân vật chỉ được gán khi có tiền tố xưng hô (`Tiêu Viêm ca ca`, `Dược Lão`, `Hải Ba Đông tiền bối`).
- Test hàm `sigmoid`:
  - $\sigma(0.0) = 0.5$
  - $\sigma(0.2) \approx 0.5498$ (đảm bảo $\ge 0.5$, không bị trả về $0.2$)
  - $\sigma(-2.0) \approx 0.1192$

---

## 3. QUY TRÌNH BUILD & TRIỂN KHAI

### Bước 1: Chạy kiểm tra biên dịch nhanh
```powershell
.\gradlew.bat :app:compileAppDebugKotlin
```

### Bước 2: Chạy bộ Unit Tests
```powershell
.\gradlew.bat test
```

### Bước 3: Đóng gói APK Debug
```powershell
.\gradlew.bat assembleAppDebug
```

### Bước 4: Cài đặt và nghiệm thu trên LDPlayer
```powershell
adb -s emulator-5554 install -r app\build\outputs\apk\app\debug\app-app-debug.apk
adb -s emulator-5554 shell monkey -p io.legato.kazusa -c android.intent.category.LAUNCHER 1
```

### Bước 5: Kiểm tra trực quan trên màn hình LDPlayer
- Mở tab **Khám phá**: Kiểm tra icon avatar nguồn bo tròn không viền đục + cuộn xem sticky header ghim cố định.
- Mở **Cài đặt TTS**: Kiểm tra nhập model Piper tiếng Việt qua file zip thành công 100% không văng lỗi IO.
- Mở **Kho nguồn trực tuyến**: Kiểm tra hiển thị icon nguồn Legado + VBook, thử thanh tìm kiếm trong kho VBook.
- Mở giao diện **Audiobook (Đọc to)**: Kiểm tra thanh điều khiển dòng cuối thu gọn, không bị che mất nút Cài đặt.
- Mở một chương truyện tiếng Trung và dịch bằng **Dịch QT**: Đảm bảo không còn bất kỳ hiện tượng dính chữ nào sau dấu ngoặc kép hay dấu câu.
- Chạy thử tính năng **Bóc tách thực thể NER**: Danh sách thực thể sạch sẽ, không còn từ vựng rác thông dụng bị biến thành tên người.
- Mở **Cài đặt Dịch** & **Danh mục Voice**: Kiểm tra vị trí kho tải model AI & TTS rõ ràng, dễ truy cập.

---

## 4. VERIFICATION CHECKLIST

- [ ] Toàn bộ unit tests pass 100%.
- [ ] Lệnh compile Kotlin không phát sinh lỗi cú pháp hay import.
- [ ] Build APK thành công và cài đặt lên LDPlayer trơn tru.
- [ ] 7 vấn đề ban đầu + 3 vấn đề điều chỉnh bổ sung được giải quyết triệt để.
